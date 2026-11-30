package com.example.taco.api;

import com.example.taco.model.TacoOrder;
import com.example.taco.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    /** Place a new order — kept in memory, no database. */
    @PostMapping
    public ResponseEntity<TacoOrder> placeOrder(@Valid @RequestBody PlaceOrderRequest request) {
        TacoOrder order = orderService.placeOrder(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(order.getId())
                .toUri();
        return ResponseEntity.created(location).body(order);
    }

    @GetMapping
    public List<TacoOrder> listOrders() {
        return orderService.findAll();
    }

    @GetMapping("/{id}")
    public TacoOrder getOrder(@PathVariable String id) {
        return orderService.findById(id);
    }
}
