package com.example.payroll.domain.model;

import java.math.BigDecimal;
import java.util.Objects;

/** A payroll line already approved and materialized by the closing process. */
public record PayrollSnapshotItem(String itemId, String description, PayrollItemType type, BigDecimal amount) {
    public PayrollSnapshotItem {
        if (itemId == null || itemId.isBlank()) throw new IllegalArgumentException("itemId is required");
        if (description == null || description.isBlank()) throw new IllegalArgumentException("description is required");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(amount, "amount");
    }
}
