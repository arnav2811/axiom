package in.carbon.core;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

/** Read-only comparison using the same factor and tariff on both sides. */
public record ScenarioComparison(Activity baseline, BigDecimal alternativeQuantity) {
    public ScenarioComparison {
        Objects.requireNonNull(baseline, "Baseline");
        if (baseline.protectedChoice())
            throw new IllegalArgumentException("Protected activities cannot be compared as discretionary changes");
        Factor factor = baseline.factor();
        if (factor == null || !factor.denominatorUnit().equals(baseline.category().unit()))
            throw new IllegalArgumentException("A compatible factor is required for comparison");
        if (alternativeQuantity == null) throw new IllegalArgumentException("Enter an alternative quantity");
        Activity.requireValidQuantity(baseline.category(), alternativeQuantity);
    }

    public Estimate baselineEstimate() {
        return baseline.estimate();
    }

    public Estimate alternativeEstimate() {
        return CarbonService.estimate(alternativeQuantity, baseline.factor());
    }

    /** A positive difference means the alternative estimates less than the baseline. */
    public BigDecimal emissionsDifference() {
        return quantityDifference().multiply(baseline.factor().value());
    }

    public Optional<BigDecimal> baselineCostInr() {
        return CarbonService.electricityCost(baseline);
    }

    public Optional<BigDecimal> alternativeCostInr() {
        return Optional.ofNullable(baseline.tariffInrPerKwh()).map(alternativeQuantity::multiply);
    }

    /** Baseline minus alternative under the same tariff, if a tariff was recorded. */
    public Optional<BigDecimal> costDifferenceInr() {
        return Optional.ofNullable(baseline.tariffInrPerKwh()).map(quantityDifference()::multiply);
    }

    private BigDecimal quantityDifference() {
        return baseline.quantity().subtract(alternativeQuantity);
    }
}
