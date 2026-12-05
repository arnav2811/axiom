package in.carbon.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import static in.carbon.core.Category.ELECTRICITY;
import static in.carbon.core.Category.REPAIR_REUSE;
import static in.carbon.core.Category.WATER;
import static in.carbon.core.Scope.HOUSEHOLD;
import static in.carbon.core.Scope.PERSONAL;
import static org.junit.jupiter.api.Assertions.*;

class D6AcceptanceTest {
    private static final YearMonth MARCH = YearMonth.of(2027, 3);
    private static final LocalDate MARCH_START = MARCH.atDay(1);
    private static final LocalDate MARCH_END = MARCH.atEndOfMonth();
    private static final Factor ILLUSTRATIVE_CO2E = FactorCatalogue.electricityFixture();
    private static final Factor D2_GRID_ASSUMPTION = new Factor(decimal("0.716"), "kWh", "CO2",
            "D2 electricity illustration", "2026", "India, illustrative", "Purchased electricity",
            FactorStatus.ILLUSTRATIVE);

    @TempDir Path temporaryDirectory;

    @Test
    void cr05MonthlyReviewUsesCalendarBoundariesAndMaintainsScopeCategoryAndMetric() {
        List<Activity> records = List.of(
                electricity("before", "900", HOUSEHOLD, MARCH_START.minusDays(1), D2_GRID_ASSUMPTION),
                electricity("first-day", "168", HOUSEHOLD, MARCH_START, D2_GRID_ASSUMPTION),
                electricity("last-day", "120", HOUSEHOLD, MARCH_END, ILLUSTRATIVE_CO2E),
                electricity("missing-factor", "20", HOUSEHOLD, MARCH_START, null),
                electricity("after", "900", HOUSEHOLD, MARCH_END.plusDays(1), D2_GRID_ASSUMPTION),
                electricity("personal", "40", PERSONAL, MARCH_START, D2_GRID_ASSUMPTION),
                new Activity("water", WATER, decimal("120"), HOUSEHOLD,
                        false, null, "", MARCH_START));

        var household = CarbonService.monthlyReview(records, MARCH, HOUSEHOLD);
        assertEquals(List.of(ELECTRICITY, WATER), household.stream().map(MonthlyCategoryTotal::category).toList());
        MonthlyCategoryTotal electricity = household.getFirst();
        assertDecimal("308", electricity.quantity());
        assertEquals(3, electricity.recordCount());
        assertEquals(1, electricity.unavailableCount());
        assertEquals(2, electricity.estimatesByMetric().size());
        assertDecimal("120.288", electricity.estimatesByMetric().get("CO2"));
        assertDecimal("98.400", electricity.estimatesByMetric().get("CO2E"));

        MonthlyCategoryTotal water = household.getLast();
        assertDecimal("120", water.quantity());
        assertEquals(1, water.recordCount());
        assertEquals(1, water.unavailableCount());
        assertTrue(water.estimatesByMetric().isEmpty());

        var personal = CarbonService.monthlyReview(records, MARCH, PERSONAL);
        assertEquals(1, personal.size());
        assertEquals(ELECTRICITY, personal.getFirst().category());
        assertEquals(1, personal.getFirst().recordCount());
        assertDecimal("40", personal.getFirst().quantity());
        assertDecimal("28.64", personal.getFirst().estimatesByMetric().get("CO2"));
    }

    @Test
    void cr05LeapDayTrueZeroAndEmptyMonthHaveDistinctResults() {
        YearMonth leapMonth = YearMonth.of(2028, 2);
        List<Activity> records = List.of(
                electricity("true-zero-on-leap-day", "0", HOUSEHOLD, leapMonth.atEndOfMonth(), D2_GRID_ASSUMPTION),
                electricity("unavailable", "10", HOUSEHOLD, leapMonth.atDay(1), null),
                electricity("outside", "100", HOUSEHOLD, leapMonth.atEndOfMonth().plusDays(1), D2_GRID_ASSUMPTION));

        var result = CarbonService.monthlyReview(records, leapMonth, HOUSEHOLD);
        assertEquals(1, result.size());
        assertEquals(2, result.getFirst().recordCount());
        assertEquals(1, result.getFirst().unavailableCount());
        assertEquals(1, result.getFirst().estimatesByMetric().size());
        assertDecimal("0", result.getFirst().estimatesByMetric().get("CO2"));
        assertTrue(CarbonService.monthlyReview(records, leapMonth, PERSONAL).isEmpty());
        assertTrue(CarbonService.monthlyReview(records, leapMonth.minusMonths(1), HOUSEHOLD).isEmpty());
    }

    @Test
    void cr05AggregatesBeforeAnyDisplayRounding() {
        List<Activity> records = List.of(
                electricity("small-one", "0.0006", HOUSEHOLD, MARCH_START, D2_GRID_ASSUMPTION),
                electricity("small-two", "0.0006", HOUSEHOLD, MARCH_START, D2_GRID_ASSUMPTION));

        var result = CarbonService.monthlyReview(records, MARCH, HOUSEHOLD).getFirst();
        assertDecimal("0.0012", result.quantity());
        assertDecimal("0.0008592", result.estimatesByMetric().get("CO2"));
    }

    @Test
    void cr06SubmittedD2ComparisonUsesSavedFactorTariffAndLeavesTheBaselineUnchanged() throws IOException {
        Path path = temporaryDirectory.resolve("records.csv");
        Workspace workspace = new Workspace(path);
        workspace.load();
        Activity baseline = new Activity("d2-baseline", ELECTRICITY, decimal("168"), HOUSEHOLD, false,
                D2_GRID_ASSUMPTION, "Fictional household electricity", MARCH_START, decimal("8"));
        workspace.add(baseline);
        byte[] before = Files.readAllBytes(path);

        var comparison = CarbonService.compareScenario(workspace.activities().getFirst(), decimal("147"));

        assertEquals(baseline, comparison.baseline());
        assertDecimal("147", comparison.alternativeQuantity());
        assertDecimal("15.036", comparison.emissionsDifference());
        assertDecimal("1344", comparison.baselineCostInr().orElseThrow());
        assertDecimal("1176", comparison.alternativeCostInr().orElseThrow());
        assertDecimal("168", comparison.costDifferenceInr().orElseThrow());
        assertEquals(List.of(baseline), workspace.activities());
        assertEquals(List.of(baseline), new LocalStore(path).load());
        assertArrayEquals(before, Files.readAllBytes(path));
    }

    @ParameterizedTest
    @CsvSource({"0, 120.288", "168, 0", "169, -0.716", "1000000, -715879.712"})
    void cr06SupportsLowerEqualHigherAndMaximumAlternativesWithAnAbsentTariff(String alternative, String difference) {
        Activity baseline = electricity("baseline", "168", HOUSEHOLD, MARCH_START, D2_GRID_ASSUMPTION);

        var comparison = CarbonService.compareScenario(baseline, decimal(alternative));

        assertDecimal(difference, comparison.emissionsDifference());
        assertTrue(comparison.baselineCostInr().isEmpty());
        assertTrue(comparison.alternativeCostInr().isEmpty());
        assertTrue(comparison.costDifferenceInr().isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"-0.01", "1000000.01"})
    void cr06RejectsAlternativesOutsideTheQuantityBoundaries(String alternative) {
        Activity baseline = electricity("baseline", "168", HOUSEHOLD, MARCH_START, D2_GRID_ASSUMPTION);

        assertThrows(IllegalArgumentException.class, () -> CarbonService.compareScenario(baseline, decimal(alternative)));
    }

    @Test
    void cr06RejectsProtectedAndUnavailableBaselines() {
        Activity protectedBaseline = new Activity("protected", ELECTRICITY, decimal("168"), HOUSEHOLD,
                true, D2_GRID_ASSUMPTION, "Protected choice", MARCH_START, decimal("8"));
        Activity noFactor = electricity("no-factor", "168", HOUSEHOLD, MARCH_START, null);

        assertThrows(IllegalArgumentException.class, () -> CarbonService.compareScenario(protectedBaseline, decimal("147")));
        assertThrows(IllegalArgumentException.class, () -> CarbonService.compareScenario(noFactor, decimal("147")));
        assertDecimal("120.288", protectedBaseline.estimate().value());
    }

    @ParameterizedTest
    @EnumSource(ActionDecision.class)
    void us08ChallengeHasOneEligibleProposalAndSessionDecisionsDoNotChangeRecords(ActionDecision decision) throws IOException {
        Path path = temporaryDirectory.resolve("records.csv");
        Workspace workspace = new Workspace(path);
        workspace.load();
        Activity older = electricity("older", "20", HOUSEHOLD, MARCH_START, D2_GRID_ASSUMPTION);
        Activity eligible = electricity("eligible", "168", HOUSEHOLD, MARCH_END.minusDays(1), D2_GRID_ASSUMPTION);
        Activity protectedActivity = new Activity("protected", ELECTRICITY, decimal("168"), HOUSEHOLD,
                true, D2_GRID_ASSUMPTION, "Protected choice", MARCH_END);
        Activity personal = electricity("personal", "168", PERSONAL, MARCH_END, D2_GRID_ASSUMPTION);
        Activity nextMonth = electricity("next-month", "168", HOUSEHOLD, MARCH_END.plusDays(1), D2_GRID_ASSUMPTION);
        List<Activity> records = List.of(older, eligible, protectedActivity, personal, nextMonth);
        for (Activity record : records) workspace.add(record);
        byte[] before = Files.readAllBytes(path);

        ActionPlan plan = CarbonService.monthlyChallenge(workspace.activities(), MARCH, HOUSEHOLD).orElseThrow();
        assertEquals(eligible.id(), plan.activityId());
        assertFalse(plan.explanation().isBlank());
        assertTrue(CarbonService.monthlyChallenge(List.of(protectedActivity, personal, nextMonth), MARCH, HOUSEHOLD).isEmpty());
        assertTrue(workspace.actionDecision(plan.activityId()).isEmpty());
        ActionPlan forged = new ActionPlan(plan.activityId(), "Unverified suggestion", "Changed rationale");
        assertThrows(IllegalArgumentException.class, () -> workspace.recordDecision(forged, decision));

        workspace.recordDecision(plan, decision);

        assertEquals(decision, workspace.actionDecision(plan.activityId()).orElseThrow());
        assertEquals(plan, CarbonService.monthlyChallenge(workspace.activities(), MARCH, HOUSEHOLD).orElseThrow());
        assertEquals(records, workspace.activities());
        assertArrayEquals(before, Files.readAllBytes(path));
        workspace.load();
        assertTrue(workspace.actionDecision(plan.activityId()).isEmpty());
    }

    @Test
    void us08DescriptiveProposalDoesNotImplyACalculatedCarbonCredit() {
        Activity repair = new Activity("repair", REPAIR_REUSE, decimal("1"), HOUSEHOLD,
                false, null, "Repair an appliance", MARCH_START);

        var proposal = CarbonService.monthlyChallenge(List.of(repair), MARCH, HOUSEHOLD).orElseThrow();

        assertEquals(repair.id(), proposal.activityId());
        assertTrue(proposal.explanation().contains("no unsupported carbon credit"));
        assertFalse(repair.estimate().available());
    }

    private static Activity electricity(String id, String quantity, Scope scope, LocalDate date, Factor factor) {
        return new Activity(id, ELECTRICITY, decimal(quantity), scope, false, factor, "", date);
    }

    private static BigDecimal decimal(String value) {
        return new BigDecimal(value);
    }

    private static void assertDecimal(String expected, BigDecimal actual) {
        assertNotNull(actual);
        assertEquals(0, decimal(expected).compareTo(actual), () -> "expected " + expected + " but found " + actual);
    }
}
