package in.carbon.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class WorkspacePersistenceTest {
    @TempDir Path temporaryDirectory;

    @Test
    void failedSaveLeavesCommittedRecordsAndRetryAddsExactlyOne() throws IOException {
        Activity existing = record("existing", "original");
        Activity draft = record("new", "retained draft");
        FailingStore store = new FailingStore(List.of(existing));
        Workspace workspace = new Workspace(store);
        workspace.load();

        store.failWrite = true;
        assertThrows(IOException.class, () -> workspace.add(draft));
        assertEquals(List.of(existing), workspace.activities());
        assertEquals(List.of(existing), store.records);

        store.failWrite = false;
        workspace.add(draft);
        Workspace reopened = new Workspace(store);
        reopened.load();
        assertEquals(List.of(existing, draft), reopened.activities());
        assertThrows(IllegalArgumentException.class, () -> workspace.add(draft));
    }

    @Test
    void failedDeletePreservesOrderAndSessionDecision() throws IOException {
        Activity first = record("first", "");
        Activity second = record("second", "");
        FailingStore store = new FailingStore(List.of(first, second));
        Workspace workspace = new Workspace(store);
        workspace.load();
        ActionPlan suggestion = workspace.suggestion(first).orElseThrow();
        workspace.choose(suggestion);

        store.failWrite = true;
        assertThrows(IOException.class, () -> workspace.delete(first));
        assertEquals(List.of(first, second), workspace.activities());
        assertTrue(workspace.chosen(first.id()));
        assertTrue(workspace.suggestion(first).isEmpty());

        store.failWrite = false;
        workspace.delete(first);
        assertEquals(List.of(second), store.records);
        assertFalse(workspace.chosen(first.id()));
    }

    @Test
    void failedLoadBlocksWritesAndPreservesCorruptFile() throws IOException {
        Path path = temporaryDirectory.resolve("activities.csv");
        String corrupt = "FOOTPRINT-LENS,1\nA,broken";
        Files.writeString(path, corrupt);
        Workspace workspace = new Workspace(path);
        assertThrows(IOException.class, workspace::load);
        assertThrows(IOException.class, () -> workspace.add(record("new", "")));
        assertEquals(corrupt, Files.readString(path));

        Files.delete(path);
        workspace.load();
        workspace.add(record("new", ""));
        assertEquals(1, new LocalStore(path).load().size());
    }

    @Test
    void duplicateDiskRowsFailAsStoreIOError() throws IOException {
        Path path = temporaryDirectory.resolve("activities.csv");
        LocalStore store = new LocalStore(path);
        store.save(List.of(record("same", "")));
        List<String> rows = Files.readAllLines(path);
        Files.write(path, List.of(rows.getFirst(), rows.getLast(), rows.getLast()));
        IOException error = assertThrows(IOException.class, store::load);
        assertTrue(error.getMessage().contains("Duplicate activity id"));
    }

    @Test
    void missingRateWithProvenanceBlocksWritesAndPreservesTheFile() throws IOException {
        Path path = temporaryDirectory.resolve("activities.csv");
        LocalStore store = new LocalStore(path);
        store.save(List.of(record("original", "")));
        String damaged = Files.readString(path).replace(",0.820,kWh,", ",,kWh,");
        Files.writeString(path, damaged);

        Workspace workspace = new Workspace(store);
        IOException error = assertThrows(IOException.class, workspace::load);
        assertTrue(error.getMessage().contains("Factor metadata has no rate"));
        assertThrows(IOException.class, () -> workspace.add(record("new", "")));
        assertEquals(damaged, Files.readString(path));
    }

    @Test
    void quotedCarriageReturnAndRichProvenanceRoundTrip() throws IOException {
        LocalStore store = new LocalStore(temporaryDirectory.resolve("activities.csv"));
        Activity original = record("source", "line one\rline two, \"quoted\"");
        store.save(List.of(original));
        assertEquals(List.of(original), store.load());
    }

    @Test
    void readsLegacyCrLfRowsWithElectricityDenominator() throws IOException {
        Path path = temporaryDirectory.resolve("legacy.csv");
        Files.writeString(path, "CARBON-SAATHI,1\r\n"
                + "A,legacy,ELECTRICITY,120,HOUSEHOLD,false,2026-12-04,Legacy note,"
                + "0.820,CO2E,D3 illustrative fixture,2026,India,Synthetic boundary,ILLUSTRATIVE\r\n");
        Activity loaded = new LocalStore(path).load().getFirst();
        assertEquals("kWh", loaded.factor().denominatorUnit());
        assertEquals(FactorStatus.ILLUSTRATIVE, loaded.factor().status());
        assertEquals(0, new BigDecimal("98.40").compareTo(loaded.estimate().value()));
    }

    private static Activity record(String id, String note) {
        Factor factor = new Factor(new BigDecimal("0.820"), "kWh", "CO2E",
                "D3 illustrative fixture", "2026", "India", "Synthetic boundary",
                FactorStatus.ILLUSTRATIVE);
        return new Activity(id, Category.ELECTRICITY, new BigDecimal("120"),
                Scope.HOUSEHOLD, false, factor, note, LocalDate.of(2026, 12, 4));
    }

    private static final class FailingStore implements RecordStore {
        private List<Activity> records;
        private boolean failWrite;

        private FailingStore(List<Activity> records) {
            this.records = records;
        }

        @Override
        public List<Activity> load() {
            return records;
        }

        @Override
        public void save(List<Activity> activities) throws IOException {
            if (failWrite) throw new IOException("Synthetic write failure");
            records = List.copyOf(activities);
        }
    }
}
