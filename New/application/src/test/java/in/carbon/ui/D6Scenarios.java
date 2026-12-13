package in.carbon.ui;

import in.carbon.core.Category;
import in.carbon.core.LocalStore;
import in.carbon.core.Scope;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Labeled;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Slider;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextField;
import javafx.scene.image.PixelFormat;
import javafx.scene.input.KeyCode;
import javafx.scene.robot.Robot;
import javafx.stage.Stage;
import javafx.stage.Window;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.YearMonth;
import java.util.Arrays;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

/** D6 display-backed checks. The bundled demonstration data is copied before use. */
public final class D6Scenarios {
    private final Path output;
    private final Path store;
    private Stage window;

    private D6Scenarios(Path output, Path store) {
        this.output = output;
        this.store = store;
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 1) throw new IllegalArgumentException("Usage: D6Scenarios <evidence directory>");
        Path output = Files.createDirectories(Path.of(args[0]).toAbsolutePath());
        Path directory = Files.createTempDirectory("footprint-lens-d6-scenarios-");
        Path store = directory.resolve("records.csv");
        try (var fixture = D6Scenarios.class.getResourceAsStream("/in/carbon/ui/d6-demo.csv")) {
            check(fixture != null, "Missing packaged fixture");
            Files.copy(fixture, store);
        }
        System.setProperty("footprint.lens.store", store.toString());
        CountDownLatch started = new CountDownLatch(1);
        Platform.startup(() -> {
            Platform.setImplicitExit(false);
            started.countDown();
        });
        check(started.await(10, TimeUnit.SECONDS), "JavaFX did not start");
        try {
            new D6Scenarios(output, store).verify();
        } finally {
            Platform.exit();
            Files.deleteIfExists(directory.resolve("audit.csv"));
            Files.deleteIfExists(store);
            Files.delete(directory);
        }
    }

    private void verify() throws Exception {
        byte[] original = Files.readAllBytes(store);
        open();
        tab(1);
        check(size("d5-records") == 5 && text("d5-personal-total").equals("Unavailable"),
                "Historical personal record is visible in the saved view");
        monthly();
        verifyPeriod();
        verifyReviewNavigation();
        verifyComparison();
        verifyConsent();
        verifyCoach();
        verifyExport();
        check(Arrays.equals(original, Files.readAllBytes(store)), "A review feature modified the live store");
        close();

        open();
        monthly();
        check(text("d6-own-output").contains("hidden"), "Own data survived restart");
        check(!disabled("d6-defer") && text("d6-decision").isBlank(), "Coaching state survived restart");
        verifyPersonalEntry();
        close();
        open();
        tab(1);
        check(size("d5-records") == 5, "Prior-session personal entry was visible after restart");
        check(new LocalStore(store).load().size() == 7, "Visibility restriction removed saved records");
        System.out.println("PASS CR-07 — old personal history stayed hidden, a new personal entry was visible during its own session, and restart hid it without deleting it");
        close();
    }

    private void verifyPeriod() throws Exception {
        check(size("d6-records") == 4, "Review did not filter February and private records");
        String rows = fx(() -> ((ListView<?>) node("d6-totals")).getItems().toString());
        check(rows.contains("188 kWh") && rows.contains("134.61 kg CO₂")
                && rows.contains("0.00 kg CO₂e") && rows.contains("120 litres") && rows.contains("Unavailable"),
                "Monthly scope, metric, zero or unavailable output was incorrect");
        check(text("d6-mass-CO2").equals("134.61 kg") && text("d6-mass-CO2E").equals("0.00 kg")
                && text("d6-coverage").equals("3 / 4"), "Incorrect metric or coverage tile");
        screenshot(window.getScene(), "01-monthly.png");
        fx(() -> { choose("d6-scope", Scope.PERSONAL.ordinal()); return null; });
        check(size("d6-records") == 0 && disabled("d6-export"), "Historical personal rows crossed the scope boundary");
        check(fx(() -> window.getScene().lookup("#d6-coverage") == null
                && window.getScene().lookup("#d6-mass-CO2") == null), "Stale household snapshot");
        System.out.println("PASS snapshot — separate metrics, genuine zero, 3/4 coverage and scope reset");
        set("d6-month", "2027-04");
        fx(() -> { choose("d6-scope", Scope.HOUSEHOLD.ordinal()); return null; });
        check(size("d6-records") == 0 && disabled("d6-export"), "Empty month showed stale data");
        set("d6-month", "2027-13");
        check(disabled("d6-export") && text("d6-period-status").contains("calendar month"), "Invalid month was accepted");
        set("d6-month", "2027-03");
        System.out.println("PASS CR-05 — March boundary, household scope, distinct CO2 and CO2e with true zero, unavailable water and empty/invalid months");
    }

    private void verifyReviewNavigation() throws Exception {
        double width = fx(() -> window.getWidth());
        double height = fx(() -> window.getHeight());
        fx(() -> {
            window.setWidth(window.getMinWidth());
            window.setHeight(window.getMinHeight());
            return null;
        });
        await(() -> window.getScene().getWidth() <= window.getMinWidth(), "Compact review did not finish resizing");
        fx(() -> { fire("d6-jump-compare"); return null; });
        await(() -> {
            Node input = node("d6-alternative");
            Node heading = node("d6-comparison-heading");
            Node viewport = node("d6-review-scroll").lookup(".viewport");
            var clip = viewport.localToScene(viewport.getLayoutBounds());
            var inputBounds = input.localToScene(input.getLayoutBounds());
            var titleBounds = heading.localToScene(heading.getLayoutBounds());
            return window.getScene().getFocusOwner() == input
                    && clip.contains(inputBounds.getCenterX(), inputBounds.getCenterY())
                    && clip.contains(titleBounds.getCenterX(), titleBounds.getCenterY());
        }, "Jump to comparison did not show the heading and focus the quantity field");
        check(text("d6-comparison-selection").contains("168 kWh"), "Comparison lost its baseline context");
        screenshot(window.getScene(), "06-review-shortcut.png");
        set("d6-own-input", "40");
        fx(() -> { fire("d6-grant"); return null; });
        check(text("d6-own-output").contains("40 kWh"), "Navigation setup failed to grant measured use");
        fx(() -> { fire("d6-previous-month"); return null; });
        check(value("d6-month").equals("2027-02") && size("d6-records") == 1
                && text("d6-own-output").contains("hidden") && value("d6-own-input").isEmpty(),
                "Month navigation retained previous records or the temporary reading");
        fx(() -> { fire("d6-next-month"); return null; });
        check(value("d6-month").equals("2027-03") && size("d6-records") == 4, "Next month missed the March scope");
        set("d6-month", "2027-13");
        check(disabled("d6-previous-month") && disabled("d6-next-month"), "Invalid month allowed relative navigation");
        fx(() -> { fire("d6-current-month"); return null; });
        check(value("d6-month").equals(YearMonth.now().toString()), "This month did not recover the invalid input");
        set("d6-month", "0000-01");
        check(disabled("d6-previous-month"), "Previous month could leave the supported year range");
        set("d6-month", "9999-12");
        check(disabled("d6-next-month"), "Next month could leave the supported year range");
        set("d6-month", "2027-03");
        fx(() -> {
            window.setWidth(width);
            window.setHeight(height);
            return null;
        });
        scrollTo(0);
        System.out.println("PASS review navigation — compact shortcut focused the comparison field; month paging retained scope and cleared temporary own use");
    }

    private void verifyComparison() throws Exception {
        set("d6-alternative", "1000001");
        fx(() -> { fire("d6-compare"); return null; });
        check(text("d6-assumptions").contains("1,000,000"), "Above-limit quantity was accepted");
        check(fx(() -> window.getScene().getFocusOwner() == node("d6-alternative")), "No focus on invalid quantity");
        fx(() -> { ((Slider) node("d6-alternative-slider")).setValue(147); return null; });
        check(text("d6-baseline").contains("120.29 kg CO₂") && text("d6-alternate").contains("105.25 kg CO₂")
                && text("d6-difference").contains("21 kWh") && text("d6-difference").contains("15.04 kg CO₂")
                && text("d6-difference").contains("INR 168.00"), "Comparison did not reproduce the submitted D2 oracle");
        scrollTo(0.45);
        screenshot(window.getScene(), "02-what-if.png");
        select(1);
        check(disabled("d6-compare") && disabled("d6-alternative-slider") && text("d6-assumptions").contains("protected"),
                "Protected comparison stayed available");
        select(2);
        check(disabled("d6-compare") && text("d6-assumptions").contains("compatible factor"),
                "Factorless record was comparable");
        select(0);
        System.out.println("PASS CR-06 — 168 to 147 kWh using the same factor and tariff, difference 15.04 kg CO2 and INR 168; invalid, protected and factorless cases guarded");
    }

    private void verifyConsent() throws Exception {
        check(text("d6-own-output").contains("hidden"), "Own data was shown without grant");
        set("d6-own-input", "169");
        fx(() -> { fire("d6-grant"); return null; });
        check(text("d6-own-output").contains("shared quantity"), "Out-of-range own reading was accepted");
        set("d6-own-input", "40");
        check(!text("d6-own-output").contains("40"), "Typing revealed a reading before grant");
        fx(() -> { fire("d6-grant"); return null; });
        check(text("d6-own-output").contains("40 kWh") && text("d6-own-shared").contains("168 kWh"),
                "Explicit own reading or independent communal amount was wrong");
        scrollTo(0.76);
        screenshot(window.getScene(), "03-own-use.png");
        fx(() -> { fire("d6-revoke"); return null; });
        check(text("d6-own-output").contains("hidden") && value("d6-own-input").isEmpty(), "Revoke did not clear both labels and form");
        set("d6-own-input", "40");
        fx(() -> { fire("d6-grant"); return null; });
        select(2);
        check(text("d6-own-output").contains("hidden"), "Record switch did not revoke");
        select(0);
        set("d6-own-input", "40");
        fx(() -> { fire("d6-grant"); return null; });
        tab(1);
        monthly();
        check(text("d6-own-output").contains("hidden"), "Leaving the review did not revoke");
        System.out.println("PASS CR-07 — explicit 40 kWh alongside unchanged communal 168 kWh, revoke, record change and tab exit");
    }

    private void verifyCoach() throws Exception {
        check(!disabled("d6-choose") && !disabled("d6-defer") && !disabled("d6-not-feasible"), "Missing voluntary choices");
        fx(() -> { fire("d6-defer"); return null; });
        check(text("d6-decision").contains("Deferred") && disabled("d6-choose"), "Defer did not keep a single session outcome");
        select(1);
        check(disabled("d6-choose") && text("d6-challenge").contains("protected"), "Protected choice showed a prompt");
        select(0);
        System.out.println("PASS US-08 / AT08 — three choices available, Defer recorded for this session, no second prompt, protection overrides");
    }

    private void verifyExport() throws Exception {
        Path destination = store.resolveSibling("audit.csv");
        openDialog("d6-export", "d6-export-dialog");
        setDialogField("d6-export-dialog", "d6-export-path", destination.toString());
        fx(() -> { new Robot().keyType(KeyCode.ESCAPE); return null; });
        await(() -> dialog("d6-export-dialog") == null, "Escape did not cancel the export");
        check(Files.notExists(destination), "Cancelled export created a file");

        openDialog("d6-export", "d6-export-dialog");
        setDialogField("d6-export-dialog", "d6-export-path", store.toString());
        clickDialog("d6-export-dialog", "d6-export-save");
        check(text("d6-export-status").contains("new full filename"), "Source-file replacement was not refused");

        openDialog("d6-export", "d6-export-dialog");
        setDialogField("d6-export-dialog", "d6-export-path", destination.toString());
        Scene preview = fx(() -> dialog("d6-export-dialog"));
        check(fx(() -> !((Labeled) preview.lookup("#d6-export-save")).isTextTruncated()
                        && !((Labeled) preview.lookup("#d6-export-disclosure")).isTextTruncated()),
                "Export confirmation or disclosure was clipped");
        screenshot(preview, "04-export-preview.png");
        clickDialog("d6-export-dialog", "d6-export-save");
        String csv = Files.readString(destination);
        check(csv.lines().count() == 5 && csv.contains("168,kWh,AVAILABLE,120.288,CO2,0.716")
                && csv.contains("D2 illustrative scenario") && csv.contains("Purchased electricity,8,1344")
                && csv.contains("WATER,HOUSEHOLD,120,litres,UNAVAILABLE")
                && !csv.contains("PERSONAL") && !csv.contains("2027-02") && !csv.contains("Synthetic household baseline")
                && !csv.contains("demo-bill"), "Export fields or scope were incorrect");
        System.out.println("PASS CR-08 — Escape cancels without a file, source filename refused, four March household rows exported with units and provenance");
    }

    private void verifyPersonalEntry() throws Exception {
        fx(() -> { window.setWidth(780); window.setHeight(670); fire("d5-language"); return null; });
        check(fx(() -> ((TabPane) node("d5-tabs")).getTabs().get(2).getText().contains("समीक्षा")), "D6 tab did not localise");
        check(text("d6-period-status").contains("2027-03"), "Locale reset the selected month");
        screenshot(window.getScene(), "05-hindi.png");
        fx(() -> { fire("d5-language"); return null; });
        tab(0);
        fx(() -> {
            choose("d5-category", Category.WATER.ordinal());
            choose("d5-scope", Scope.PERSONAL.ordinal());
            return null;
        });
        set("d5-quantity", "7");
        openDialog("d5-review", "d5-confirm-dialog");
        clickDialog("d5-confirm-dialog", "d5-confirm");
        check(size("d5-records") == 6, "The newly logged personal record was not visible");
        tab(2);
        set("d6-month", YearMonth.now().toString());
        fx(() -> { choose("d6-scope", Scope.PERSONAL.ordinal()); return null; });
        check(size("d6-records") == 1, "Personal scope did not show only the active session's record");
        System.out.println("PASS release journey — Hindi review at 780 by 670 retained month, then inherited preview/save produced a session personal record");
    }

    private void open() throws Exception {
        window = fx(() -> {
            Stage stage = new Stage();
            new D6Application().start(stage);
            stage.requestFocus();
            return stage;
        });
    }

    private void close() throws Exception {
        fx(() -> { window.close(); return null; });
    }

    private void monthly() throws Exception {
        tab(2);
        set("d6-month", "2027-03");
    }

    private void tab(int index) throws Exception {
        fx(() -> { ((TabPane) node("d5-tabs")).getSelectionModel().select(index); return null; });
    }

    private void select(int index) throws Exception {
        fx(() -> { ((ListView<?>) node("d6-records")).getSelectionModel().select(index); return null; });
    }

    private void choose(String id, int index) {
        ((ComboBox<?>) node(id)).getSelectionModel().select(index);
    }

    private void set(String id, String value) throws Exception {
        fx(() -> { ((TextField) node(id)).setText(value); return null; });
    }

    private String value(String id) throws Exception {
        return fx(() -> ((TextField) node(id)).getText());
    }

    private String text(String id) throws Exception {
        return fx(() -> ((Label) node(id)).getText());
    }

    private boolean disabled(String id) throws Exception {
        return fx(() -> node(id).isDisabled());
    }

    private int size(String id) throws Exception {
        return fx(() -> ((ListView<?>) node(id)).getItems().size());
    }

    private Node node(String id) {
        Node found = window.getScene().lookup("#" + id);
        check(found != null, "Missing control " + id);
        return found;
    }

    private void fire(String id) {
        Button button = (Button) node(id);
        check(!button.isDisabled(), id + " is disabled");
        button.fire();
    }

    private Scene dialog(String id) {
        return Window.getWindows().stream().filter(Window::isShowing).map(Window::getScene)
                .filter(scene -> id.equals(scene.getRoot().getId())).findFirst().orElse(null);
    }

    private void openDialog(String trigger, String id) throws Exception {
        check(!disabled(trigger), trigger + " is disabled");
        Platform.runLater(() -> fire(trigger));
        await(() -> dialog(id) != null, "Dialog did not open: " + id);
    }

    private void setDialogField(String dialogId, String fieldId, String value) throws Exception {
        fx(() -> { ((TextField) dialog(dialogId).lookup("#" + fieldId)).setText(value); return null; });
    }

    private void clickDialog(String dialogId, String buttonId) throws Exception {
        fx(() -> { ((Button) dialog(dialogId).lookup("#" + buttonId)).fire(); return null; });
        await(() -> dialog(dialogId) == null, "Dialog did not close: " + dialogId);
        fx(() -> null);
    }

    private void scrollTo(double value) throws Exception {
        fx(() -> { ((ScrollPane) node("d6-review-scroll")).setVvalue(value); return null; });
    }

    private void screenshot(Scene scene, String filename) throws Exception {
        var image = fx(() -> scene.snapshot(null));
        int width = (int) image.getWidth();
        int height = (int) image.getHeight();
        int[] pixels = new int[width * height];
        image.getPixelReader().getPixels(0, 0, width, height, PixelFormat.getIntArgbInstance(), pixels, 0, width);
        BufferedImage outputImage = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        outputImage.setRGB(0, 0, width, height, pixels, 0, width);
        if (!ImageIO.write(outputImage, "png", output.resolve(filename).toFile())) throw new IOException("No PNG writer");
    }

    private static void await(Callable<Boolean> condition, String error) throws Exception {
        for (int run = 0; run < 60; run++) {
            if (fx(condition)) return;
            Thread.sleep(35);
        }
        throw new AssertionError(error);
    }

    private static <T> T fx(Callable<T> action) throws Exception {
        FutureTask<T> task = new FutureTask<>(action);
        Platform.runLater(task);
        return task.get(12, TimeUnit.SECONDS);
    }

    private static void check(boolean condition, String error) {
        if (!condition) throw new AssertionError(error);
    }
}
