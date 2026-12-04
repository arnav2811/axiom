package in.carbon.core;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Small versioned CSV store that prefers atomic replacement and has no network dependency. */
public final class LocalStore implements RecordStore {
    private static final List<String> V1_HEADER = List.of("FOOTPRINT-LENS", "1");
    private static final List<String> V2_HEADER = List.of("FOOTPRINT-LENS", "2");
    private static final List<String> LEGACY_HEADER = List.of("CARBON-SAATHI", "1");
    private static final int V2_TARIFF_COLUMN = 16;
    private final Path path;
    private final FileMove moveFile;

    public LocalStore(Path path) {
        this(path, Files::move);
    }

    LocalStore(Path path, FileMove moveFile) {
        if (path == null) throw new IllegalArgumentException("Store path is required");
        this.path = path.toAbsolutePath().normalize();
        this.moveFile = Objects.requireNonNull(moveFile, "Store file move");
    }

    @FunctionalInterface
    interface FileMove {
        void move(Path source, Path target, CopyOption... options) throws IOException;
    }

    public Path path() { return path; }

    @Override
    public List<Activity> load() throws IOException {
        if (Files.notExists(path)) return new ArrayList<>();
        if (!Files.isRegularFile(path)) throw new IOException("Store is not a regular file");
        List<List<String>> rows = parse(Files.readString(path, StandardCharsets.UTF_8));
        if (rows.isEmpty()) throw new IOException("Unsupported Footprint Lens store version");
        List<String> header = rows.getFirst();
        boolean legacy = LEGACY_HEADER.equals(header);
        boolean hasTariffColumn = V2_HEADER.equals(header);
        if (!(legacy || hasTariffColumn || V1_HEADER.equals(header)))
            throw new IOException("Unsupported Footprint Lens store version");
        int factorEnd = legacy ? 15 : 16;
        int expectedColumns = hasTariffColumn ? V2_TARIFF_COLUMN + 1 : factorEnd;
        List<Activity> result = new ArrayList<>();
        for (int i = 1; i < rows.size(); i++) {
            List<String> row = rows.get(i);
            if (!(row.size() == expectedColumns && row.getFirst().equals("A")))
                throw new IOException("Invalid store row " + (i + 1));
            if (row.get(8).isBlank() && row.subList(9, factorEnd).stream().anyMatch(value -> !value.isBlank()))
                throw new IOException("Factor metadata has no rate on store row " + (i + 1));
            try {
                Factor factor = row.get(8).isBlank() ? null : new Factor(
                        new BigDecimal(row.get(8)), legacy ? "kWh" : row.get(9),
                        legacy ? row.get(9) : row.get(10), legacy ? row.get(10) : row.get(11),
                        legacy ? row.get(11) : row.get(12), legacy ? row.get(12) : row.get(13),
                        legacy ? row.get(13) : row.get(14), FactorStatus.valueOf(legacy ? row.get(14) : row.get(15)));
                BigDecimal tariff = hasTariffColumn && !row.get(V2_TARIFF_COLUMN).isBlank()
                        ? new BigDecimal(row.get(V2_TARIFF_COLUMN)) : null;
                result.add(new Activity(row.get(1), Category.valueOf(row.get(2)), new BigDecimal(row.get(3)),
                        Scope.valueOf(row.get(4)), parseBoolean(row.get(5)), factor,
                        row.get(7), LocalDate.parse(row.get(6)), tariff));
            } catch (RuntimeException ex) {
                throw new IOException("Invalid activity row " + (i + 1) + ": " + ex.getMessage(), ex);
            }
        }
        try {
            CarbonService.validateCollection(result);
        } catch (IllegalArgumentException ex) {
            throw new IOException("Invalid record store: " + ex.getMessage(), ex);
        }
        return result;
    }

    @Override
    public void save(List<Activity> activities) throws IOException {
        CarbonService.validateCollection(activities);
        boolean writeTariffs = activities.stream().anyMatch(activity -> activity.tariffInrPerKwh() != null);
        Path parent = path.getParent();
        if (parent != null) Files.createDirectories(parent);
        List<List<String>> rows = new ArrayList<>();
        rows.add(writeTariffs ? V2_HEADER : V1_HEADER);
        for (Activity activity : activities) {
            Factor factor = activity.factor();
            List<String> row = new ArrayList<>(List.of("A", activity.id(), activity.category().name(), activity.quantity().toPlainString(),
                    activity.scope().name(), Boolean.toString(activity.protectedChoice()), activity.recordedOn().toString(), activity.note(),
                    factor == null ? "" : factor.value().toPlainString(), factor == null ? "" : factor.denominatorUnit(),
                    factor == null ? "" : factor.metric(), factor == null ? "" : factor.source(),
                    factor == null ? "" : factor.year(), factor == null ? "" : factor.geography(),
                    factor == null ? "" : factor.boundary(), factor == null ? "" : factor.status().name()));
            if (writeTariffs) {
                BigDecimal tariff = activity.tariffInrPerKwh();
                row.add(tariff == null ? "" : tariff.toString());
            }
            rows.add(row);
        }
        Path temp = Files.createTempFile(parent == null ? Path.of(".") : parent, ".footprint-lens-", ".tmp");
        try {
            Files.writeString(temp, write(rows), StandardCharsets.UTF_8, StandardOpenOption.TRUNCATE_EXISTING);
            try {
                moveFile.move(temp, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException unsupported) {
                moveFile.move(temp, path, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    private static String write(List<List<String>> rows) {
        StringBuilder out = new StringBuilder();
        for (List<String> row : rows) {
            for (int i = 0; i < row.size(); i++) {
                if (i > 0) out.append(',');
                out.append(escape(row.get(i)));
            }
            out.append('\n');
        }
        return out.toString();
    }

    private static String escape(String value) {
        String safe = value == null ? "" : value;
        return safe.contains(",") || safe.contains("\"") || safe.contains("\n") || safe.contains("\r")
                ? "\"" + safe.replace("\"", "\"\"") + "\"" : safe;
    }

    private static boolean parseBoolean(String value) throws IOException {
        if (!value.equals("true") && !value.equals("false"))
            throw new IOException("Boolean field must be true or false");
        return Boolean.parseBoolean(value);
    }

    private static List<List<String>> parse(String text) throws IOException {
        List<List<String>> rows = new ArrayList<>();
        List<String> row = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean quoted = false;
        boolean closedQuote = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (quoted) {
                if (c == '"' && i + 1 < text.length() && text.charAt(i + 1) == '"') { field.append('"'); i++; }
                else if (c == '"') { quoted = false; closedQuote = true; }
                else field.append(c);
            } else if (c == '"' && field.isEmpty() && !closedQuote) quoted = true;
            else if (closedQuote && c != ',' && c != '\n' && c != '\r') throw new IOException("Malformed CSV after closing quote");
            else if (c == ',') { row.add(field.toString()); field.setLength(0); closedQuote = false; }
            else if (c == '\n' || c == '\r') {
                row.add(field.toString());
                rows.add(row);
                row = new ArrayList<>();
                field.setLength(0);
                closedQuote = false;
                if (c == '\r' && i + 1 < text.length() && text.charAt(i + 1) == '\n') i++;
            }
            else if (c == '"') throw new IOException("Unexpected quote in unquoted CSV field");
            else field.append(c);
        }
        if (quoted) throw new IOException("Unclosed quoted CSV field");
        if (!field.isEmpty() || !row.isEmpty() || closedQuote) { row.add(field.toString()); rows.add(row); }
        return rows;
    }
}
