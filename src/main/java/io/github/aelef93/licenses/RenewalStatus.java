package io.github.aelef93.licenses;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public enum RenewalStatus {
    EXPIRED("Expired"), DUE_SOON("Due in 0–30 days"), UPCOMING("Due in 31–60 days"), ACTIVE("Active");
    private final String label;
    RenewalStatus(String label) { this.label = label; }
    @Override public String toString() { return label; }
    public static RenewalStatus of(LocalDate expiry, LocalDate today) {
        long days = ChronoUnit.DAYS.between(today, expiry);
        if (days < 0) return EXPIRED;
        if (days <= 30) return DUE_SOON;
        if (days <= 60) return UPCOMING;
        return ACTIVE;
    }
}
