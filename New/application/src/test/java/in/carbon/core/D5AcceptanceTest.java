package in.carbon.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static in.carbon.core.Category.ELECTRICITY;
import static in.carbon.core.Category.WATER;
import static in.carbon.core.Scope.HOUSEHOLD;
import static in.carbon.core.Scope.PERSONAL;
import static org.junit.jupiter.api.Assertions.*;

class D5AcceptanceTest {
    private static final LocalDate FIXTURE_DATE = LocalDate.of(2026, 12, 4);
    private static final Factor ILLUSTRATIVE_ELECTRICITY = FactorCatalogue.electricityFixture();
    private static final Factor T7_FACTOR = new Factor(new BigDecimal("0.650"), "kWh", "CO2",
            "T7 fictional household statement", "2026", "Bengaluru, India",
            "Purchased household electricity use only", FactorStatus.USER_SUPPLIED);

    @TempDir Path temporaryDirectory;

    @Test
    void at06T7CostAndEmissionsRespondToTheirOwnAssumptions() {
        Activity original = electricity("t7", "168", HOUSEHOLD, ILLUSTRATIVE_ELECTRICITY, null);
        Activity preview = electricity(original.id(), "168", HOUSEHOLD, T7_FACTOR, "8");

        assertDecimal("109.20", preview.estimate().value());
        assertEquals("CO2", preview.estimate().metric());
        assertEquals(FactorStatus.USER_SUPPLIED, preview.factor().status());
        assertEquals(T7_FACTOR, preview.factor());
        assertDecimal("1344", CarbonService.electricityCost(preview).orElseThrow());

        Activity tariffChange = electricity(original.id(), "168", HOUSEHOLD, T7_FACTOR, "9");
        assertDecimal("1512", CarbonService.electricityCost(tariffChange).orElseThrow());
        assertEquals(preview.estimate(), tariffChange.estimate());
        assertEquals(preview.factor(), tariffChange.factor());

        Activity factorChange = electricity(original.id(), "168", HOUSEHOLD, ILLUSTRATIVE_ELECTRICITY, "8");
        assertDecimal("137.76", factorChange.estimate().value());
        assertEquals("CO2E", factorChange.estimate().metric());
        assertEquals(CarbonService.electricityCost(preview), CarbonService.electricityCost(factorChange));
        assertEquals(factorChange.estimate(), original.estimate());
        assertTrue(CarbonService.electricityCost(original).isEmpty());
    }

    @ParameterizedTest
    @CsvSource({"168, 0, 0", "168, 0.01, 1.68", "168, 8, 1344", "0, 8, 0"})
    void cr01ValidTariffBoundariesStayAvailableWithoutAnEmissionsFactor(String quantity, String rate, String cost) {
        Activity noFactor = electricity("only-cost", quantity, HOUSEHOLD, null, rate);

        assertDecimal(cost, CarbonService.electricityCost(noFactor).orElseThrow());
        assertFalse(noFactor.estimate().available());
        assertTrue(CarbonService.modelledWaterBuckets(noFactor).isEmpty());
    }

    @Test
    void cr02RejectsNegativeTariffsAndTariffsOutsideElectricity() {
        assertThrows(IllegalArgumentException.class,
                () -> electricity("negative", "168", HOUSEHOLD, T7_FACTOR, "-0.01"));
        assertThrows(IllegalArgumentException.class,
                () -> new Activity("wrong-category", WATER, new BigDecimal("15"), HOUSEHOLD,
                        false, null, "", FIXTURE_DATE, BigDecimal.ZERO));
    }

    @ParameterizedTest
    @CsvSource({"0, 0.00", "1, 0.07", "15, 1.00", "120, 8.00"})
    void cr01WaterUsesFifteenLitreBucketsWithoutProducingCarbonOrTariff(String litres, String buckets) {
        Activity water = water("water", litres, HOUSEHOLD);

        assertEquals("litres", water.category().unit());
        assertEquals(new BigDecimal(buckets), CarbonService.modelledWaterBuckets(water).orElseThrow());
        assertTrue(CarbonService.electricityCost(water).isEmpty());
        assertFalse(water.estimate().available());
    }

    @Test
    void at05HouseholdTotalsRemainUndividedAndSeparateFromPersonalAndEachMetric() {
        Activity protectedHousehold = new Activity("protected", ELECTRICITY, new BigDecimal("20"), HOUSEHOLD,
                true, T7_FACTOR, "Medical equipment", FIXTURE_DATE);
        Activity missing = electricity("missing-factor", "500", HOUSEHOLD, null, "8");
        Activity water = water("household-water", "120", HOUSEHOLD);
        Map<Scope, Map<String, BigDecimal>> totals = CarbonService.totalsByMetric(List.of(
                electricity("household-co2", "168", HOUSEHOLD, T7_FACTOR, "8"),
                protectedHousehold,
                electricity("household-co2e", "120", HOUSEHOLD, ILLUSTRATIVE_ELECTRICITY, null),
                electricity("personal-co2", "10", PERSONAL, T7_FACTOR, null),
                electricity("personal-co2e", "30", PERSONAL, ILLUSTRATIVE_ELECTRICITY, null),
                missing, water));

        assertEquals(Map.of("CO2", new BigDecimal("122.200"), "CO2E", new BigDecimal("98.400")),
                totals.get(HOUSEHOLD));
        assertEquals(Map.of("CO2", new BigDecimal("6.500"), "CO2E", new BigDecimal("24.600")), totals.get(PERSONAL));
        assertTrue(CarbonService.totalsByMetric(List.of(missing, water)).get(HOUSEHOLD).isEmpty());
    }

    @Test
    void at07PresetsUseTheLastCompatibleSavedQuantityAndTheCategoryUnitAfterRestart() throws IOException {
        Path path = temporaryDirectory.resolve("activity.csv");
        Workspace workspace = new Workspace(path);
        workspace.load();
        assertTrue(workspace.recentPreset(ELECTRICITY, HOUSEHOLD).isEmpty());

        EntryPreset fixture = EntryPreset.electricityFixture();
        assertEquals(ELECTRICITY, fixture.category());
        assertEquals("kWh", fixture.unit());
        assertDecimal("120", fixture.quantity());

        workspace.add(electricity("household-old", "120", HOUSEHOLD, ILLUSTRATIVE_ELECTRICITY, null));
        workspace.add(new Activity("household-most-recent-save", ELECTRICITY, new BigDecimal("168"), HOUSEHOLD,
                true, T7_FACTOR, "Older measured date, newer save", FIXTURE_DATE.minusDays(1), new BigDecimal("8")));
        workspace.add(electricity("other-scope", "12", PERSONAL, T7_FACTOR, "9"));
        workspace.add(water("other-category", "15", HOUSEHOLD));

        Workspace reopened = new Workspace(path);
        reopened.load();
        EntryPreset household = reopened.recentPreset(ELECTRICITY, HOUSEHOLD).orElseThrow();
        assertEquals(ELECTRICITY, household.category());
        assertEquals("kWh", household.unit());
        assertDecimal("168", household.quantity());
        assertDecimal("12", reopened.recentPreset(ELECTRICITY, PERSONAL).orElseThrow().quantity());
        assertEquals("litres", reopened.recentPreset(WATER, HOUSEHOLD).orElseThrow().unit());
        assertTrue(reopened.recentPreset(WATER, PERSONAL).isEmpty());
    }

    @Test
    void cr02TariffAndProvenanceSurviveUpgradeWithConsecutiveCategoryEntry() throws IOException {
        Path path = temporaryDirectory.resolve("activity.csv");
        Files.writeString(path, "FOOTPRINT-LENS,1\n"
                + "A,legacy,ELECTRICITY,120,HOUSEHOLD,false,2026-12-04,Legacy note,0.820,kWh,CO2E,"
                + "Legacy synthetic,2026,India,Synthetic boundary,ILLUSTRATIVE\n");
        Workspace workspace = new Workspace(path);
        workspace.load();
        Activity legacy = workspace.activities().getFirst();
        assertEquals("legacy", legacy.id());
        assertEquals("Legacy note", legacy.note());
        assertDecimal("98.40", legacy.estimate().value());
        assertTrue(CarbonService.electricityCost(legacy).isEmpty());

        Activity confirmed = electricity("confirmed", "168", HOUSEHOLD, T7_FACTOR, "8");
        Activity water = water("next-category", "120", PERSONAL);
        Activity free = electricity("zero-tariff", "18", HOUSEHOLD, null, "0");
        workspace.add(confirmed);
        workspace.add(water);
        workspace.add(free);
        assertEquals("FOOTPRINT-LENS,2", Files.readAllLines(path).getFirst());

        Workspace reopened = new Workspace(path);
        reopened.load();
        assertEquals(List.of(legacy, confirmed, water, free), reopened.activities());
        Activity reloaded = reopened.activities().get(1);
        assertDecimal("1344", CarbonService.electricityCost(reloaded).orElseThrow());
        assertEquals(T7_FACTOR, reloaded.factor());
        assertEquals("kWh", reloaded.category().unit());
        assertEquals("litres", reopened.activities().get(2).category().unit());

        reopened.delete(confirmed);
        assertEquals("FOOTPRINT-LENS,2", Files.readAllLines(path).getFirst());
        reopened.delete(free);
        assertEquals("FOOTPRINT-LENS,1", Files.readAllLines(path).getFirst());
        assertEquals(List.of(legacy, water), new LocalStore(path).load());
    }

    @ParameterizedTest
    @ValueSource(strings = {"not-a-rate", "-0.01"})
    void cr02InvalidV2TariffBlocksWritesAndPreservesTheStore(String badTariff) throws IOException {
        Path path = temporaryDirectory.resolve("damaged.csv");
        String damaged = "FOOTPRINT-LENS,2\n"
                + "A,damaged,ELECTRICITY,168,HOUSEHOLD,false,2026-12-04,Test,0.650,kWh,CO2,"
                + "T7 fixture,2026,India,Synthetic boundary,USER_SUPPLIED," + badTariff + "\n";
        Files.writeString(path, damaged);
        Workspace workspace = new Workspace(path);

        assertThrows(IOException.class, workspace::load);
        assertThrows(IOException.class, () -> workspace.add(water("water", "15", HOUSEHOLD)));
        assertEquals(damaged, Files.readString(path));
    }

    private static Activity electricity(String id, String quantity, Scope scope, Factor factor, String tariff) {
        return new Activity(id, ELECTRICITY, new BigDecimal(quantity), scope, false, factor,
                "", FIXTURE_DATE, tariff == null ? null : new BigDecimal(tariff));
    }

    private static Activity water(String id, String quantity, Scope scope) {
        return new Activity(id, WATER, new BigDecimal(quantity), scope, false, null, "", FIXTURE_DATE);
    }

    private static void assertDecimal(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual), () -> "expected " + expected + " but found " + actual);
    }
}
