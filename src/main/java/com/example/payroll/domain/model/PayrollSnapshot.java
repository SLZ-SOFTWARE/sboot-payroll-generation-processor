package com.example.payroll.domain.model;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;

/**
 * Immutable, approved payroll input. It deliberately contains no mutable employee profile
 * and performs no payroll calculation. Corrections are represented by a new revision.
 */
public record PayrollSnapshot(
        String snapshotId,
        String tenantId,
        String employeeId,
        int month,
        int year,
        long revision,
        String schemaVersion,
        Instant createdAt,
        String actorId,
        String correlationId,
        String previousSnapshotId,
        List<PayrollSnapshotItem> items,
        BigDecimal grossAmount,
        BigDecimal discountAmount,
        BigDecimal netAmount,
        String integrityHash
) {
    public PayrollSnapshot {
        requireText(snapshotId, "snapshotId");
        requireText(tenantId, "tenantId");
        requireText(employeeId, "employeeId");
        requireText(schemaVersion, "schemaVersion");
        Objects.requireNonNull(createdAt, "createdAt");
        requireText(actorId, "actorId");
        requireText(correlationId, "correlationId");
        if (month < 1 || month > 12) throw new IllegalArgumentException("month must be between 1 and 12");
        if (year < 2000) throw new IllegalArgumentException("year must be valid");
        if (revision < 1) throw new IllegalArgumentException("revision must be positive");
        if (previousSnapshotId != null && previousSnapshotId.isBlank()) {
            throw new IllegalArgumentException("previousSnapshotId must be null or non-blank");
        }
        if (previousSnapshotId != null && previousSnapshotId.equals(snapshotId)) {
            throw new IllegalArgumentException("snapshot cannot reference itself");
        }
        items = List.copyOf(Objects.requireNonNull(items, "items"));
        Objects.requireNonNull(grossAmount, "grossAmount");
        Objects.requireNonNull(discountAmount, "discountAmount");
        Objects.requireNonNull(netAmount, "netAmount");
        requireText(integrityHash, "integrityHash");
        if (!integrityHash.equals(calculateHash(snapshotId, tenantId, employeeId, month, year,
                revision, schemaVersion, createdAt, actorId, correlationId, previousSnapshotId,
                items, grossAmount, discountAmount, netAmount))) {
            throw new IllegalArgumentException("snapshot integrity hash does not match content");
        }
    }

    public static PayrollSnapshot freeze(
            String snapshotId, String tenantId, String employeeId, int month, int year,
            long revision, String schemaVersion, Instant createdAt, String actorId,
            String correlationId, String previousSnapshotId, List<PayrollSnapshotItem> items,
            BigDecimal grossAmount, BigDecimal discountAmount, BigDecimal netAmount) {
        List<PayrollSnapshotItem> frozenItems = List.copyOf(Objects.requireNonNull(items, "items"));
        String hash = calculateHash(snapshotId, tenantId, employeeId, month, year, revision,
                schemaVersion, createdAt, actorId, correlationId, previousSnapshotId,
                frozenItems, grossAmount, discountAmount, netAmount);
        return new PayrollSnapshot(snapshotId, tenantId, employeeId, month, year, revision,
                schemaVersion, createdAt, actorId, correlationId, previousSnapshotId,
                frozenItems, grossAmount, discountAmount, netAmount, hash);
    }

    public boolean hasValidIntegrity() {
        return integrityHash.equals(calculateHash(snapshotId, tenantId, employeeId, month, year,
                revision, schemaVersion, createdAt, actorId, correlationId, previousSnapshotId,
                items, grossAmount, discountAmount, netAmount));
    }

    private static String calculateHash(
            String snapshotId, String tenantId, String employeeId, int month, int year,
            long revision, String schemaVersion, Instant createdAt, String actorId,
            String correlationId, String previousSnapshotId, List<PayrollSnapshotItem> items,
            BigDecimal grossAmount, BigDecimal discountAmount, BigDecimal netAmount) {
        StringBuilder canonical = new StringBuilder();
        append(canonical, snapshotId); append(canonical, tenantId); append(canonical, employeeId);
        append(canonical, Integer.toString(month)); append(canonical, Integer.toString(year));
        append(canonical, Long.toString(revision)); append(canonical, schemaVersion);
        append(canonical, createdAt.toString()); append(canonical, actorId);
        append(canonical, correlationId); append(canonical, previousSnapshotId);
        for (PayrollSnapshotItem item : items) {
            append(canonical, item.itemId()); append(canonical, item.description());
            append(canonical, item.type().name()); append(canonical, item.amount().toPlainString());
        }
        append(canonical, grossAmount.toPlainString());
        append(canonical, discountAmount.toPlainString());
        append(canonical, netAmount.toPlainString());
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(canonical.toString().getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 is unavailable", impossible);
        }
    }

    private static void append(StringBuilder target, String value) {
        String safe = value == null ? "" : value;
        target.append(safe.length()).append(':').append(safe);
    }

    private static void requireText(String value, String field) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(field + " is required");
    }
}
