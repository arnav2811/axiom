package in.carbon.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import static in.carbon.core.Category.ELECTRICITY;
import static in.carbon.core.Category.WATER;
import static in.carbon.core.Scope.HOUSEHOLD;
import static in.carbon.core.Scope.PERSONAL;
import static org.junit.jupiter.api.Assertions.*;

class D6PrivacyTest {
    private static final YearMonth MARCH = YearMonth.of(2027, 3);
    private static final LocalDate BILL_DATE = MARCH.atDay(4);
    private static final Factor TEST_FACTOR = new Factor(new BigDecimal("0.716"), "kWh", "CO2",
            "Synthetic, \"test\" बिजली", "2026", "Fictional", "Purchased electricity", FactorStatus.ILLUSTRATIVE);

    @TempDir Path directory;

    @ParameterizedTest
    @ValueSource(strings = {"0", "40", "168"})
    void cr07OnlyAnExplicitReadingCanGrantAndItIsRevocable(String quantity) {
        OwnDataView view = new OwnDataView();
        Activity bill = bill("shared-id", HOUSEHOLD, BILL_DATE, TEST_FACTOR);
        assertTrue(view.current().isEmpty());
        OwnDataView.OwnReading reading = view.grant(bill, new BigDecimal(quantity));
        assertEquals(new BigDecimal(quantity), reading.quantity());
        assertEquals("kWh", reading.unit());
        assertEquals(new BigDecimal("168"), bill.quantity());
        view.revoke();
        assertTrue(view.current().isEmpty());
        assertTrue(new OwnDataView().current().isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"-0.01", "168.01"})
    void cr07RejectsOutsideShareBoundsAndClearsPriorOwnReading(String input) {
        OwnDataView view = new OwnDataView();
        Activity bill = bill("shared", HOUSEHOLD, BILL_DATE, TEST_FACTOR);
        view.grant(bill, BigDecimal.TEN);
        assertThrows(IllegalArgumentException.class, () -> view.grant(bill, new BigDecimal(input)));
        assertTrue(view.current().isEmpty());
    }

    @Test
    void cr07RefusesNonHouseholdDataAndKeepsWaterInLitres() {
        OwnDataView view = new OwnDataView();
        assertThrows(IllegalArgumentException.class,
                () -> view.grant(bill("personal", PERSONAL, BILL_DATE, TEST_FACTOR), BigDecimal.TEN));
        assertThrows(IllegalArgumentException.class,
                () -> view.grant(bill("blank", HOUSEHOLD, BILL_DATE, TEST_FACTOR), null));
        Activity water = new Activity("water", WATER, new BigDecimal("120"), HOUSEHOLD, false, null, "", BILL_DATE);
        assertEquals("litres", view.grant(water, new BigDecimal("22")).unit());
    }

    @Test
    void cr08SelectedMonthAndScopeExportIncludesProvenanceAndDistinguishesZeroFromUnknown() {
        Activity household = bill("hidden-identifier", HOUSEHOLD, BILL_DATE, TEST_FACTOR);
        Activity personal = bill("personal", PERSONAL, BILL_DATE, TEST_FACTOR);
        Activity nextMonth = bill("later", HOUSEHOLD, MARCH.plusMonths(1).atDay(1), TEST_FACTOR);
        Activity water = new Activity("water", WATER, new BigDecimal("120"), HOUSEHOLD, false, null, "hidden water note", BILL_DATE);
        Activity zero = new Activity("zero", ELECTRICITY, BigDecimal.ZERO, HOUSEHOLD, false, TEST_FACTOR,
                "", BILL_DATE, BigDecimal.ZERO);
        var snapshot = AuditExport.prepare(List.of(household, personal, nextMonth, water, zero), MARCH, HOUSEHOLD);
        assertEquals(3, snapshot.count());
        assertEquals(MARCH, snapshot.month());
        assertEquals(HOUSEHOLD, snapshot.scope());
        assertTrue(snapshot.csv().contains("168,kWh,AVAILABLE,120.288,CO2,0.716,kWh,ILLUSTRATIVE,"));
        assertTrue(snapshot.csv().contains("\"Synthetic, \"\"test\"\" बिजली\""));
        assertTrue(snapshot.csv().contains("Purchased electricity,8,1344"));
        assertTrue(snapshot.csv().contains("WATER,HOUSEHOLD,120,litres,UNAVAILABLE,"));
        assertTrue(snapshot.csv().contains("0,kWh,AVAILABLE,0.000,CO2"));
        for (String excluded : List.of("hidden-identifier", "hidden water note", "private note", "PERSONAL", "2027-04")) {
            assertFalse(snapshot.csv().contains(excluded), excluded);
        }
        assertEquals(0, AuditExport.prepare(List.of(personal), MARCH, HOUSEHOLD).count());
    }

    @Test
    void cr08NewFileLeavesStoreAndOtherFilesIntact() throws IOException {
        Path store = directory.resolve("records.csv");
        Path destination = directory.resolve("report.csv");
        List<Activity> activities = List.of(bill("shared", HOUSEHOLD, BILL_DATE, TEST_FACTOR));
        new LocalStore(store).save(activities);
        byte[] original = Files.readAllBytes(store);
        var snapshot = AuditExport.prepare(activities, MARCH, HOUSEHOLD);
        assertThrows(IOException.class, () -> AuditExport.writeNew(snapshot, store, store));

        AuditExport.writeNew(snapshot, destination, store);
        assertEquals(snapshot.csv(), Files.readString(destination));
        assertThrows(IOException.class, () -> AuditExport.writeNew(snapshot, destination, store));
        assertThrows(IOException.class, () -> AuditExport.writeNew(snapshot, directory.resolve("absent/out.csv"), store));
        assertEquals(snapshot.csv(), Files.readString(destination));
        assertArrayEquals(original, Files.readAllBytes(store));
        try (var files = Files.list(directory)) {
            assertEquals(2, files.count());
        }
    }

    @Test
    void cr08AbsentStorePathRemainsReservedAndFormulaLikeTextIsNeutralised() throws IOException {
        Path absentStore = directory.resolve("reserved.csv");
        Factor factor = new Factor(new BigDecimal("0.716"), "kWh", "CO2",
                " =1+1", "2026", "Fictional", "Purchased electricity", FactorStatus.USER_SUPPLIED);
        var snapshot = AuditExport.prepare(List.of(bill("shared", HOUSEHOLD, BILL_DATE, factor)), MARCH, HOUSEHOLD);
        assertTrue(snapshot.csv().contains(",' =1+1,"));
        assertThrows(IOException.class, () -> AuditExport.writeNew(snapshot, absentStore, absentStore));
        assertFalse(Files.exists(absentStore));
    }

    private static Activity bill(String id, Scope scope, LocalDate date, Factor factor) {
        return new Activity(id, ELECTRICITY, new BigDecimal("168"), scope, false, factor,
                "private note", date, new BigDecimal("8"));
    }
}
