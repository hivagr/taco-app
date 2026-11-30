package com.example.taco.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** A taco order, kept in memory for the duration of the demo. */
public class TacoOrder {

    private final String id;
    private final String customerName;
    private final List<OrderLine> lines;
    private final BigDecimal total;
    private final Instant placedAt;
    private volatile OrderStatus status;

    public TacoOrder(String id, String customerName, List<OrderLine> lines, BigDecimal total, Instant placedAt) {
        this.id = id;
        this.customerName = customerName;
        this.lines = List.copyOf(lines);
        this.total = total;
        this.placedAt = placedAt;
        this.status = OrderStatus.PREPARING;
    }

    public String getId() {
        return id;
    }

    public String getCustomerName() {
        return customerName;
    }

    public List<OrderLine> getLines() {
        return lines;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public Instant getPlacedAt() {
        return placedAt;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public void markReady() {
        this.status = OrderStatus.READY;
    }
}
