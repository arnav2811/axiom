package in.carbon.core;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

public record Activity(String id, Category category, BigDecimal quantity, Scope scope,
                       boolean protectedChoice, Factor factor, String note,
                       LocalDate recordedOn, BigDecimal tariffInrPerKwh) {
    private static final BigDecimal MAX_QUANTITY = new BigDecimal("1000000");

    public Activity(String id, Category category, BigDecimal quantity, Scope scope,
                    boolean protectedChoice, Factor factor, String note, LocalDate recordedOn) {
        this(id, category, quantity, scope, protectedChoice, factor, note, recordedOn, null);
    }

    public Activity {
        requireText(id, "Activity id");
        Objects.requireNonNull(category, "Category");
        requireValidQuantity(category, quantity);
        Objects.requireNonNull(scope, "Scope");
        note = note == null ? "" : note.trim();
        Objects.requireNonNull(recordedOn, "Recorded date");
        if (factor != null && category != Category.ELECTRICITY)
            throw new IllegalArgumentException("Only electricity currently has a numeric factor path");
        if (tariffInrPerKwh != null) {
            if (category != Category.ELECTRICITY)
                throw new IllegalArgumentException("An INR/kWh tariff applies only to electricity");
            CarbonService.requireNonNegative(tariffInrPerKwh, "Tariff (INR/kWh)");
        }
    }

    static void requireValidQuantity(Category category, BigDecimal quantity) {
        Objects.requireNonNull(quantity, "Quantity");
        if (quantity.signum() < 0) throw new IllegalArgumentException("Quantity must not be negative");
        if (quantity.compareTo(MAX_QUANTITY) > 0)
            throw new IllegalArgumentException("Quantity must not exceed 1,000,000 " + category.unit());
    }

    private static void requireText(String value, String label) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(label + " is required");
    }

    public Estimate estimate() { return CarbonService.estimate(this); }

    public String displayName() {
        return category.label() + " — " + quantity.stripTrailingZeros().toPlainString() + " " + category.unit()
                + " (" + scope.label() + ")";
    }
}
