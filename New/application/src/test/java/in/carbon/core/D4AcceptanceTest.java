package in.carbon.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class D4AcceptanceTest {
    @Test
    void submittedD3SyntheticElectricityOracleCarriesItsOwnProvenance() {
        Factor factor = FactorCatalogue.electricityFixture();
        Activity activity = electricity("120", false, factor);

        Estimate estimate = activity.estimate();
        assertEquals(0, new BigDecimal("98.40").compareTo(estimate.value()));
        assertEquals("CO2E", estimate.metric());
        assertEquals(FactorStatus.ILLUSTRATIVE, factor.status());
        assertEquals("kWh", factor.denominatorUnit());
        assertTrue(estimate.explanation().contains(factor.source()));
        assertTrue(estimate.explanation().contains(factor.year()));
        assertTrue(estimate.explanation().contains(factor.geography()));
        assertTrue(estimate.explanation().contains(factor.boundary()));
    }

    @Test
    void protectionWithholdsAdviceWhilePreservingTheExactEstimate() {
        Factor factor = FactorCatalogue.electricityFixture();
        Activity optional = electricity("120", false, factor);
        Activity protectedActivity = electricity("120", true, factor);

        assertEquals(optional.estimate(), protectedActivity.estimate());
        assertTrue(ActionPlanner.suggestion(optional).isPresent());
        assertTrue(ActionPlanner.suggestion(protectedActivity).isEmpty());
        assertThrows(IllegalArgumentException.class,
                () -> CarbonService.compare(protectedActivity, new BigDecimal("119")));
    }

    @Test
    void repairRecordsQuantityWithoutImpliedSavings() {
        Activity repair = new Activity("repair", Category.REPAIR_REUSE, BigDecimal.ONE,
                Scope.HOUSEHOLD, false, null, "Repair mixer", LocalDate.of(2026, 12, 4));
        assertEquals(BigDecimal.ONE, repair.quantity());
        assertFalse(repair.estimate().available());
        assertNull(repair.estimate().value());
        assertTrue(ActionPlanner.suggestion(repair).orElseThrow().explanation()
                .contains("no unsupported carbon credit"));
        assertThrows(IllegalArgumentException.class, () -> new Activity("repair", Category.REPAIR_REUSE,
                BigDecimal.ONE, Scope.HOUSEHOLD, false, FactorCatalogue.electricityFixture(),
                "Repair mixer", LocalDate.of(2026, 12, 4)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "1", "1000000"})
    void acceptedQuantityPartitions(String quantity) {
        assertEquals(new BigDecimal(quantity),
                electricity(quantity, false, FactorCatalogue.electricityFixture()).quantity());
    }

    @ParameterizedTest
    @ValueSource(strings = {"-0.01", "1000000.01"})
    void rejectedQuantityPartitions(String quantity) {
        assertThrows(IllegalArgumentException.class, () ->
                electricity(quantity, false, FactorCatalogue.electricityFixture()));
    }

    @Test
    void rejectsFactorsWithIncompatibleUnitsOrMissingEvidence() {
        assertThrows(IllegalArgumentException.class, () -> new Factor(BigDecimal.ONE,
                "miles", "CO2E", "Fixture", "2026", "India", "Grid use", FactorStatus.ILLUSTRATIVE));
        assertThrows(IllegalArgumentException.class, () -> new Factor(BigDecimal.ONE,
                "kWh", "CO2E", "Fixture", "2026", "India", "", FactorStatus.ILLUSTRATIVE));
    }

    private static Activity electricity(String quantity, boolean protectedChoice, Factor factor) {
        return new Activity("synthetic", Category.ELECTRICITY, new BigDecimal(quantity),
                Scope.HOUSEHOLD, protectedChoice, factor, "", LocalDate.of(2026, 12, 4));
    }
}
