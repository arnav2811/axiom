package in.carbon.core;

import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.FileSystemException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.YearMonth;
import java.util.List;
import java.util.Objects;

/** Local CSV projection of explicitly authorised, saved activities for a single month and scope. */
public final class AuditExport {
    private static final String HEADER = "recorded_on,category,scope,quantity,unit,estimate_status,"
            + "estimated_kg,metric,factor_rate,denominator,factor_status,source,reference_year,"
            + "geography,boundary,tariff_inr_per_kwh,cost_inr\r\n";

    private AuditExport() { }

    public record Snapshot(int count, String csv, YearMonth month, Scope scope) { }

    /** The caller supplies only records the active viewer is authorised to access. */
    public static Snapshot prepare(List<Activity> authorisedVisible, YearMonth month, Scope scope) {
        Objects.requireNonNull(authorisedVisible, "Authorised records");
        Objects.requireNonNull(month, "Selected month");
        Objects.requireNonNull(scope, "Selected scope");
        StringBuilder csv = new StringBuilder(HEADER);
        int count = 0;
        for (Activity activity : authorisedVisible) {
            if (activity.scope() != scope || !month.equals(YearMonth.from(activity.recordedOn()))) continue;
            Factor factor = activity.factor();
            Estimate estimate = activity.estimate();
            appendRow(csv, activity.recordedOn().toString(), activity.category().name(), scope.name(),
                    activity.quantity().toPlainString(), activity.category().unit(),
                    estimate.available() ? "AVAILABLE" : "UNAVAILABLE", decimal(estimate.value()),
                    estimate.available() ? estimate.metric() : "", factor == null ? "" : decimal(factor.value()),
                    factor == null ? "" : factor.denominatorUnit(),
                    factor == null ? "UNAVAILABLE" : factor.status().name(),
                    factor == null ? "" : factor.source(), factor == null ? "" : factor.year(),
                    factor == null ? "" : factor.geography(), factor == null ? "" : factor.boundary(),
                    decimal(activity.tariffInrPerKwh()),
                    CarbonService.electricityCost(activity).map(BigDecimal::toPlainString).orElse(""));
            count++;
        }
        return new Snapshot(count, csv.toString(), month, scope);
    }

    private static String decimal(BigDecimal value) {
        return value == null ? "" : value.toPlainString();
    }

    private static void appendRow(StringBuilder csv, String... cells) {
        for (int i = 0; i < cells.length; i++) {
            if (i > 0) csv.append(',');
            String cell = cells[i];
            if (cell.isEmpty()) continue;
            // Neutralise spreadsheet formulas, including after whitespace or an invisible BOM.
            int first = 0;
            while (first < cell.length() && (Character.isWhitespace(cell.charAt(first))
                    || Character.isSpaceChar(cell.charAt(first)) || cell.charAt(first) == '\uFEFF')) first++;
            if (Character.isISOControl(cell.charAt(0))
                    || (first < cell.length() && "=+-@".indexOf(cell.charAt(first)) >= 0)) {
                cell = "'" + cell;
            }
            if (cell.indexOf(',') >= 0 || cell.indexOf('"') >= 0
                    || cell.indexOf('\r') >= 0 || cell.indexOf('\n') >= 0) {
                csv.append('"').append(cell.replace("\"", "\"\"")).append('"');
            } else {
                csv.append(cell);
            }
        }
        csv.append("\r\n");
    }

    /** Publish to a new filename. Existing files, links and the application's store are reserved. */
    public static void writeNew(Snapshot snapshot, Path destination, Path recordStore) throws IOException {
        Objects.requireNonNull(snapshot, "Export snapshot");
        Path target = Objects.requireNonNull(destination, "Export destination").toAbsolutePath();
        Path store = Objects.requireNonNull(recordStore, "Record store").toAbsolutePath();
        if (target.getFileName() == null || Files.exists(target, LinkOption.NOFOLLOW_LINKS)) {
            throw new FileAlreadyExistsException(target.toString());
        }
        // A store can be absent before the first save, even behind a directory or file symlink.
        int links = 0;
        while (Files.isSymbolicLink(store)) {
            if (++links > 40) throw new IOException("Could not resolve the record store");
            store = store.resolveSibling(Files.readSymbolicLink(store));
        }
        if (target.toFile().getCanonicalFile().equals(store.toFile().getCanonicalFile())) {
            throw new IOException("Choose a destination different from the record store.");
        }
        Path temporary = Files.createTempFile(target.getParent(), ".footprint-export-", ".tmp");
        try {
            Files.writeString(temporary, snapshot.csv(), StandardCharsets.UTF_8);
            try {
                // A hard link publishes all bytes together and cannot replace a concurrent writer.
                Files.createLink(target, temporary);
            } catch (FileAlreadyExistsException exists) {
                throw exists;
            } catch (UnsupportedOperationException | FileSystemException unsupported) {
                // E.g. FAT volumes lack hard links. CREATE_NEW still protects existing documents.
                copyToNewFile(temporary, target);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private static void copyToNewFile(Path temporary, Path target) throws IOException {
        OutputStream opened = Files.newOutputStream(target, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
        try (OutputStream output = opened) {
            Files.copy(temporary, output);
        } catch (IOException failed) {
            Files.deleteIfExists(target);
            throw failed;
        }
    }
}
