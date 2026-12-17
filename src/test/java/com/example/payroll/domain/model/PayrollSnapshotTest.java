package com.example.payroll.domain.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public class PayrollSnapshotTest {
    public static void main(String[] args) {
        var items = List.of(new PayrollSnapshotItem("line-1", "Salário base", PayrollItemType.CREDIT,
                new BigDecimal("3500.00")));
        var snapshot = PayrollSnapshot.freeze("snapshot-1", "tenant-a", "employee-a", 3, 2026,
                1, "1", Instant.parse("2026-03-31T23:00:00Z"), "actor-a", "corr-a", null,
                items, new BigDecimal("3500.00"), new BigDecimal("0.00"), new BigDecimal("3500.00"));

        if (!snapshot.hasValidIntegrity()) throw new AssertionError("new snapshot must have valid integrity");
        try {
            snapshot.items().add(new PayrollSnapshotItem("line-2", "Extra", PayrollItemType.CREDIT,
                    new BigDecimal("1.00")));
            throw new AssertionError("snapshot items must be immutable");
        } catch (UnsupportedOperationException expected) {
            // Expected: defensive immutable copy.
        }
        try {
            new PayrollSnapshot(snapshot.snapshotId(), snapshot.tenantId(), snapshot.employeeId(),
                    snapshot.month(), snapshot.year(), snapshot.revision(), snapshot.schemaVersion(),
                    snapshot.createdAt(), snapshot.actorId(), snapshot.correlationId(),
                    snapshot.previousSnapshotId(), snapshot.items(), snapshot.grossAmount(),
                    snapshot.discountAmount(), snapshot.netAmount(), "0".repeat(64));
            throw new AssertionError("tampered hash must be rejected");
        } catch (IllegalArgumentException expected) {
            if (!expected.getMessage().contains("integrity")) throw expected;
        }
        System.out.println("PayrollSnapshotTest OK");
    }
}
