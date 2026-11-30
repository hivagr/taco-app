package com.example.taco.model;

import java.math.BigDecimal;

/** A taco on the menu. */
public record Taco(String id, String name, String description, BigDecimal price) {
}
