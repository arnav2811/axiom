package in.carbon.core;

import java.math.BigDecimal;
import java.util.Map;

/** Totals and evidence coverage for one category in a selected month and scope. */
public record MonthlyCategoryTotal(Category category, BigDecimal quantity, int recordCount,
                                   int unavailableCount, Map<String, BigDecimal> estimatesByMetric) {
    public MonthlyCategoryTotal {
        estimatesByMetric = Map.copyOf(estimatesByMetric);
    }
}
