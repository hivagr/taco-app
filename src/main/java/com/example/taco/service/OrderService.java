package com.example.taco.service;

import com.example.taco.api.PlaceOrderRequest;
import com.example.taco.model.OrderLine;
import com.example.taco.model.OrderStatus;
import com.example.taco.model.Taco;
import com.example.taco.model.TacoOrder;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.DistributionSummary;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

/**
 * In-memory taco kitchen: stores orders, simulates preparation and records
 * the business metrics that show up in Prometheus.
 */
@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    /** Fixed menu — no database needed for the demo. */
    private static final List<Taco> MENU = List.of(
            new Taco("carne-asada", "Carne Asada", "Grilled steak, onion, cilantro, salsa verde", new BigDecimal("4.50")),
            new Taco("al-pastor", "Al Pastor", "Marinated pork, grilled pineapple, onion", new BigDecimal("4.25")),
            new Taco("carnitas", "Carnitas", "Slow-braised pork, salsa roja, lime", new BigDecimal("4.00")),
            new Taco("pollo", "Pollo", "Chipotle chicken, lettuce, crema", new BigDecimal("3.75")),
            new Taco("birria", "Birria", "Slow-cooked beef, melted cheese, consommé", new BigDecimal("5.00")),
            new Taco("veggie", "Veggie", "Grilled peppers, black beans, avocado", new BigDecimal("3.50")));

    private final Map<String, TacoOrder> orders = new ConcurrentHashMap<>();

    private final Counter ordersPlaced;
    private final Counter ordersReady;
    private final DistributionSummary orderValue;
    private final Timer preparationTime;
    private final ScheduledExecutorService kitchen;

    private final long minPreparationMillis;
    private final long maxPreparationMillis;

    public OrderService(MeterRegistry registry,
                        @Value("${taco.preparation.min-millis:3000}") long minPreparationMillis,
                        @Value("${taco.preparation.max-millis:8000}") long maxPreparationMillis) {
        this.minPreparationMillis = minPreparationMillis;
        this.maxPreparationMillis = maxPreparationMillis;

        this.ordersPlaced = Counter.builder("taco.orders.placed")
                .description("Total number of taco orders placed")
                .register(registry);
        this.ordersReady = Counter.builder("taco.orders.ready")
                .description("Total number of orders finished by the kitchen")
                .register(registry);
        this.orderValue = DistributionSummary.builder("taco.orders.value")
                .description("Order totals (sum = revenue in EUR)")
                .publishPercentileHistogram()
                .register(registry);
        this.preparationTime = Timer.builder("taco.orders.preparation")
                .description("Time from placing an order to it being ready")
                .publishPercentileHistogram()
                .register(registry);
        Gauge.builder("taco.orders.active", orders, m -> m.values().stream()
                        .filter(order -> order.getStatus() == OrderStatus.PREPARING)
                        .count())
                .description("Orders currently being prepared")
                .register(registry);

        this.kitchen = Executors.newScheduledThreadPool(2, runnable -> {
            Thread thread = new Thread(runnable, "taco-kitchen");
            thread.setDaemon(true);
            return thread;
        });
    }

    public List<Taco> getMenu() {
        return MENU;
    }

    public List<TacoOrder> findAll() {
        return orders.values().stream()
                .sorted(Comparator.comparing(TacoOrder::getPlacedAt).reversed())
                .toList();
    }

    public TacoOrder findById(String id) {
        TacoOrder order = orders.get(id);
        if (order == null) {
            throw new NoSuchElementException("Order " + id + " not found");
        }
        return order;
    }

    public TacoOrder placeOrder(PlaceOrderRequest request) {
        List<OrderLine> lines = request.items().stream().map(this::toLine).toList();
        BigDecimal total = lines.stream()
                .map(OrderLine::lineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        TacoOrder order = new TacoOrder(newId(), request.customerName().trim(), lines, total, Instant.now());
        orders.put(order.getId(), order);

        ordersPlaced.increment();
        orderValue.record(total.doubleValue());

        kitchen.schedule(() -> prepare(order), randomPreparationMillis(), TimeUnit.MILLISECONDS);
        log.info("Order {} placed by {} ({} line(s), EUR {})", order.getId(), order.getCustomerName(), lines.size(), total);
        return order;
    }

    private OrderLine toLine(PlaceOrderRequest.Item item) {
        Taco taco = MENU.stream()
                .filter(candidate -> candidate.id().equals(item.tacoId()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown taco: " + item.tacoId()));
        BigDecimal lineTotal = taco.price().multiply(BigDecimal.valueOf(item.quantity()));
        return new OrderLine(taco.id(), taco.name(), item.quantity(), lineTotal);
    }

    private void prepare(TacoOrder order) {
        order.markReady();
        preparationTime.record(Duration.between(order.getPlacedAt(), Instant.now()));
        ordersReady.increment();
        log.info("Order {} is ready", order.getId());
    }

    private String newId() {
        return UUID.randomUUID().toString().substring(0, 8);
    }

    private long randomPreparationMillis() {
        return ThreadLocalRandom.current().nextLong(minPreparationMillis, maxPreparationMillis + 1);
    }

    @PreDestroy
    void shutdownKitchen() {
        kitchen.shutdownNow();
    }
}
