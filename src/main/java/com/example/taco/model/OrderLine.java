package com.example.taco.model;

import java.math.BigDecimal;

/** One line on a taco order, snapshotted at order time. */
public record OrderLine(String tacoId, String tacoName, int quantity, BigDecimal lineTotal) {
}
