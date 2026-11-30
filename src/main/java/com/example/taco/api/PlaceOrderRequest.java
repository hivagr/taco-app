package com.example.taco.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

/** Request body for placing an order. */
public record PlaceOrderRequest(
        @NotBlank(message = "customerName is required") String customerName,
        @NotEmpty(message = "at least one item is required") List<Item> items) {

    public record Item(
            @NotBlank(message = "tacoId is required") String tacoId,
            @Min(value = 1, message = "quantity must be at least 1")
            @Max(value = 50, message = "quantity must be at most 50") int quantity) {
    }
}
