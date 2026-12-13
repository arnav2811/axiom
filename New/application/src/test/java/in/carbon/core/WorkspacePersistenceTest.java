package in.carbon.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static java.nio.file.StandardCopyOption.ATOMIC_MOVE;
import static java.nio.file.StandardCopyOption.REPLACE_EXISTING;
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
    void unsupportedAtomicMoveFallsBackToReplacingTheExistingCsv() throws IOException {
        Path path = temporaryDirectory.resolve("activities.csv");
        LocalStore realStore = new LocalStore(path);
        Activity existing = record("existing", "original");
        Activity added = record("added", "line one\nline two");
        List<Activity> saved = List.of(existing, added);
        realStore.save(List.of(existing));
        List<List<CopyOption>> attempts = new ArrayList<>();
        LocalStore fallbackStore = new LocalStore(path, (source, target, options) -> {
            List<CopyOption> attempt = List.of(options);
            attempts.add(attempt);
            assertEquals(path, target);
            assertEquals(path.getParent(), source.getParent());
            assertEquals(saved, new LocalStore(source).load());
            assertEquals(List.of(existing), realStore.load());
            if (attempt.contains(ATOMIC_MOVE)) {
                throw new AtomicMoveNotSupportedException(source.toString(), target.toString(), "Simulated provider limitation");
            }
            Files.move(source, target, options);
        });

        fallbackStore.save(saved);

        assertEquals(List.of(List.of(ATOMIC_MOVE, REPLACE_EXISTING), List.of(REPLACE_EXISTING)), attempts);
        assertEquals(saved, realStore.load());
        assertOnlyStoreFileRemains(path);
    }

    @ParameterizedTest(name = "failed replacement preserves prior data when atomic move is unsupported = {0}")
    @ValueSource(booleans = {true, false})
    void failedMoveBeforeReplacementPreservesCommittedCsvAndWorkspace(boolean atomicUnsupported) throws IOException {
        Path path = temporaryDirectory.resolve("activities.csv");
        LocalStore realStore = new LocalStore(path);
        Activity existing = record("existing", "original");
        Activity added = record("added", "draft");
        realStore.save(List.of(existing));
        byte[] before = Files.readAllBytes(path);
        IOException blocked = new IOException("Simulated failure before replacing the destination");
        List<List<CopyOption>> attempts = new ArrayList<>();
        Workspace workspace = new Workspace(new LocalStore(path, (source, target, options) -> {
            List<CopyOption> attempt = List.of(options);
            attempts.add(attempt);
            assertArrayEquals(before, Files.readAllBytes(target));
            if (atomicUnsupported && attempt.contains(ATOMIC_MOVE)) {
                throw new AtomicMoveNotSupportedException(source.toString(), target.toString(), "Simulated provider limitation");
            }
            throw blocked;
        }));
        workspace.load();

        assertSame(blocked, assertThrows(IOException.class, () -> workspace.add(added)));

        List<List<CopyOption>> expectedAttempts = new ArrayList<>();
        expectedAttempts.add(List.of(ATOMIC_MOVE, REPLACE_EXISTING));
        if (atomicUnsupported) expectedAttempts.add(List.of(REPLACE_EXISTING));
        assertEquals(expectedAttempts, attempts);
        assertArrayEquals(before, Files.readAllBytes(path));
        assertEquals(List.of(existing), workspace.activities());
        assertEquals(List.of(existing), realStore.load());
        assertOnlyStoreFileRemains(path);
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

    private void assertOnlyStoreFileRemains(Path path) throws IOException {
        try (var files = Files.list(temporaryDirectory)) {
            assertEquals(List.of(path), files.toList());
        }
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
