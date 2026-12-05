package in.carbon.core;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/** Pure domain rules; no JavaFX or filesystem dependencies. */
public final class CarbonService {
    public static final BigDecimal MODELLED_BUCKET_CAPACITY_LITRES = BigDecimal.valueOf(15);

    private CarbonService() { }

    public static Estimate estimate(Activity activity) {
        Objects.requireNonNull(activity, "Activity");
        return estimate(activity.quantity(), activity.factor());
    }

    static Estimate estimate(BigDecimal quantity, Factor factor) {
        if (factor == null) {
            return Estimate.unavailable("No defensible factor is configured for this record. The quantity is retained.");
        }
        return Estimate.numeric(quantity.multiply(factor.value()), factor.metric(),
                "quantity × factor; " + factor.summary());
    }

    /**
     * Compatibility helper for a homogeneous metric set. New callers should use
     * {@link #totalsByMetric(List)} so CO2 and CO2E cannot be combined silently.
     */
    @Deprecated
    public static Map<Scope, BigDecimal> totals(List<Activity> activities) {
        Objects.requireNonNull(activities, "Activities");
        Map<Scope, Map<String, BigDecimal>> byMetric = totalsByMetric(activities);
        EnumMap<Scope, BigDecimal> totals = new EnumMap<>(Scope.class);
        for (Scope scope : Scope.values()) totals.put(scope, BigDecimal.ZERO);
        for (Scope scope : Scope.values()) {
            Map<String, BigDecimal> metrics = byMetric.get(scope);
            if (metrics.size() > 1) throw new IllegalArgumentException("Use totalsByMetric when a scope contains CO2 and CO2E records");
            if (metrics.size() == 1) totals.put(scope, metrics.values().iterator().next());
        }
        return totals;
    }

    /** Totals are partitioned by metric so CO2 and CO2E are never silently combined. */
    public static Map<Scope, Map<String, BigDecimal>> totalsByMetric(List<Activity> activities) {
        Objects.requireNonNull(activities, "Activities");
        EnumMap<Scope, Map<String, BigDecimal>> totals = new EnumMap<>(Scope.class);
        for (Scope scope : Scope.values()) totals.put(scope, new java.util.HashMap<>());
        for (Activity activity : activities) {
            Estimate estimate = estimate(activity);
            if (estimate.available()) {
                totals.get(activity.scope()).merge(estimate.metric(), estimate.value(), BigDecimal::add);
            }
        }
        for (Map<String, BigDecimal> metrics : totals.values()) {
            metrics.replaceAll((metric, value) -> value.setScale(3, RoundingMode.HALF_UP));
        }
        return totals;
    }

    /** Exact category totals for one calendar month and scope, in category order. */
    public static List<MonthlyCategoryTotal> monthlyReview(List<Activity> visibleRecords, YearMonth month, Scope scope) {
        requireMonthlySelection(visibleRecords, month, scope);
        EnumMap<Category, List<Activity>> recordsByCategory = new EnumMap<>(Category.class);
        for (Activity activity : visibleRecords) {
            if (matchesMonthAndScope(activity, month, scope)) {
                recordsByCategory.computeIfAbsent(activity.category(), category -> new ArrayList<>()).add(activity);
            }
        }
        return recordsByCategory.entrySet().stream()
                .map(entry -> summarizeCategory(entry.getKey(), entry.getValue()))
                .toList();
    }

    private static MonthlyCategoryTotal summarizeCategory(Category category, List<Activity> records) {
        BigDecimal quantity = BigDecimal.ZERO;
        Map<String, BigDecimal> estimatesByMetric = new java.util.HashMap<>();
        int unavailableCount = 0;
        for (Activity record : records) {
            quantity = quantity.add(record.quantity());
            Estimate estimate = record.estimate();
            if (estimate.available()) {
                estimatesByMetric.merge(estimate.metric(), estimate.value(), BigDecimal::add);
            } else {
                unavailableCount++;
            }
        }
        return new MonthlyCategoryTotal(category, quantity, records.size(), unavailableCount, estimatesByMetric);
    }

    /** Pick the latest eligible entry in the caller's visible records and selected month and scope. */
    public static Optional<ActionPlan> monthlyChallenge(List<Activity> visibleRecords, YearMonth month, Scope scope) {
        requireMonthlySelection(visibleRecords, month, scope);
        return visibleRecords.reversed().stream()
                .filter(activity -> matchesMonthAndScope(activity, month, scope))
                .flatMap(activity -> ActionPlanner.suggestion(activity).stream())
                .findFirst();
    }

    private static void requireMonthlySelection(List<Activity> records, YearMonth month, Scope scope) {
        Objects.requireNonNull(records, "Visible records");
        Objects.requireNonNull(month, "Month");
        Objects.requireNonNull(scope, "Scope");
    }

    private static boolean matchesMonthAndScope(Activity activity, YearMonth month, Scope scope) {
        return activity.scope() == scope && month.equals(YearMonth.from(activity.recordedOn()));
    }

    public static BigDecimal waterBuckets(BigDecimal litres, BigDecimal bucketCapacity) {
        requireNonNegative(litres, "Water volume");
        requirePositive(bucketCapacity, "Bucket capacity");
        return litres.divide(bucketCapacity, 2, RoundingMode.HALF_UP);
    }

    /** Estimated cost in INR, derived independently of the carbon factor. */
    public static Optional<BigDecimal> electricityCost(Activity activity) {
        Objects.requireNonNull(activity, "Activity");
        return Optional.ofNullable(activity.tariffInrPerKwh()).map(activity.quantity()::multiply);
    }

    /** Modelled count of 15-litre buckets for a water record. */
    public static Optional<BigDecimal> modelledWaterBuckets(Activity activity) {
        Objects.requireNonNull(activity, "Activity");
        if (activity.category() != Category.WATER) return Optional.empty();
        return Optional.of(waterBuckets(activity.quantity(), MODELLED_BUCKET_CAPACITY_LITRES));
    }

    /** Positive means the alternative would avoid this amount under the same factor. */
    public static BigDecimal compare(Activity baseline, BigDecimal alternativeQuantity) {
        Objects.requireNonNull(baseline, "Baseline");
        requireNonNegative(alternativeQuantity, "Alternative quantity");
        if (baseline.protectedChoice()) throw new IllegalArgumentException("Protected activities cannot be ranked as discretionary changes");
        if (baseline.factor() == null) throw new IllegalArgumentException("A compatible factor is required for comparison");
        return baseline.quantity().subtract(alternativeQuantity).multiply(baseline.factor().value())
                .setScale(3, RoundingMode.HALF_UP);
    }

    /** Compare a bounded alternative using the saved record's assumptions. */
    public static ScenarioComparison compareScenario(Activity baseline, BigDecimal alternativeQuantity) {
        return new ScenarioComparison(baseline, alternativeQuantity);
    }

    public static void validateCollection(List<Activity> activities) {
        Objects.requireNonNull(activities, "Activities");
        HashSet<String> ids = new HashSet<>();
        for (Activity activity : activities) {
            Objects.requireNonNull(activity, "Activity");
            if (!ids.add(activity.id())) throw new IllegalArgumentException("Duplicate activity id: " + activity.id());
        }
    }

    public static void requireNonNegative(BigDecimal value, String label) {
        if (value == null || value.signum() < 0) throw new IllegalArgumentException(label + " must be zero or greater");
    }

    public static void requirePositive(BigDecimal value, String label) {
        if (value == null || value.signum() <= 0) throw new IllegalArgumentException(label + " must be greater than zero");
    }
}
