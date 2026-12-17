package com.example.payroll.domain.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public class PayrollSnapshotTest {
    public static void main(String[] args) {
        var amount = new BigDecimal("3500.00");
        var items = List.of(new PayrollSnapshotItem("line-1", "Salário base", PayrollItemType.CREDIT, amount));
        var snapshot = PayrollSnapshot.freeze("snapshot-1", "tenant-a", "employee-a", 3, 2026,
                1, "1", Instant.parse("2026-03-31T23:00:00Z"), "actor-a", "corr-a", null,
                items, amount, new BigDecimal("0.00"), amount);

        if (!snapshot.hasValidIntegrity()) throw new AssertionError("new snapshot must have valid integrity");
        if (!"3500.00".equals(snapshot.items().getFirst().amount().toPlainString())) {
            throw new AssertionError("BigDecimal scale must be preserved");
        }
        try {
            snapshot.items().add(new PayrollSnapshotItem("line-2", "Extra", PayrollItemType.CREDIT,
                    new BigDecimal("1.00")));
            throw new AssertionError("snapshot items must be immutable");
        } catch (UnsupportedOperationException expected) {
            // Expected: defensive immutable copy.
        }
        expectIllegalArgument(() -> PayrollSnapshot.freeze("snapshot-2", "tenant-a", "employee-a", 3, 2026,
                2, "1", Instant.parse("2026-03-31T23:00:00Z"), "actor-a", "corr-b", " ",
                items, amount, new BigDecimal("0.00"), amount), "blank predecessor must be rejected");
        expectIllegalArgument(() -> new PayrollSnapshot(snapshot.snapshotId(), snapshot.tenantId(),
                snapshot.employeeId(), snapshot.month(), snapshot.year(), snapshot.revision(),
                snapshot.schemaVersion(), snapshot.createdAt(), snapshot.actorId(), snapshot.correlationId(),
                snapshot.previousSnapshotId(), snapshot.items(), snapshot.grossAmount(),
                snapshot.discountAmount(), snapshot.netAmount(), "0".repeat(64)),
                "tampered hash must be rejected");
        System.out.println("PayrollSnapshotTest OK");
    }

    private static void expectIllegalArgument(Runnable action, String message) {
        try {
            action.run();
            throw new AssertionError(message);
        } catch (IllegalArgumentException expected) {
            // Expected validation failure.
        }
    }
}
