package in.carbon.ui;

import in.carbon.core.Category;
import in.carbon.core.LocalStore;
import in.carbon.core.Scope;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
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
import java.util.Arrays;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

/** Executes D3 T6 and T7 against a display-backed D5 stage and isolated CSV. */
public final class D5Scenarios {
    private final Path output;
    private final Path store;
    private Stage window;

    private D5Scenarios(Path output, Path store) {
        this.output = output;
        this.store = store;
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 1) {
            throw new IllegalArgumentException("Usage: D5Scenarios <evidence directory>");
        }
        Path output = Files.createDirectories(Path.of(args[0]).toAbsolutePath());
        Path isolated = Files.createTempDirectory("footprint-lens-d5-scenarios-");
        Path store = isolated.resolve("records.csv");
        System.setProperty("footprint.lens.store", store.toString());
        CountDownLatch started = new CountDownLatch(1);
        Platform.startup(() -> {
            Platform.setImplicitExit(false);
            started.countDown();
        });
        check(started.await(10, TimeUnit.SECONDS), "JavaFX did not start");
        try {
            new D5Scenarios(output, store).verify();
        } finally {
            Platform.exit();
            Files.deleteIfExists(store);
            Files.delete(isolated);
        }
    }

    private void verify() throws Exception {
        open();
        verifyT7();
        verifyT6();
        verifyLocaleAndWater();
        close();
        open();
        fx(() -> {
            ((TabPane) node("d5-tabs")).getSelectionModel().select(1);
            return null;
        });
        int records = fx(() -> ((ListView<?>) node("d5-records")).getItems().size());
        check(records == 4, "Reopen did not load all records");
        check(label("d5-household-total").equals("109.20 kg CO₂  /  98.40 kg CO₂e"),
                "Household totals combined metrics or counted an unavailable estimate");
        check(label("d5-personal-total").equals("Unavailable"), "Personal total includes a household estimate");
        screenshot(window.getScene(), "05-reopened-scopes.png");
        System.out.println("PASS US-05 / US-06 — four records reopened, distinct household CO2 and CO2e totals, personal water excluded");
        close();
    }

    private void verifyT7() throws Exception {
        setupElectricityDraft();
        requireLabel("d5-live-emissions", "109.20 kg CO₂");
        requireLabel("d5-live-cost", "INR 1344.00");
        screenshot(window.getScene(), "01-t7-projections.png");
        set("d5-tariff", "10");
        requireLabel("d5-live-emissions", "109.20 kg CO₂");
        requireLabel("d5-live-cost", "INR 1680.00");
        set("d5-rate", "0.700");
        requireLabel("d5-live-emissions", "117.60 kg CO₂");
        requireLabel("d5-live-cost", "INR 1680.00");
        check(Files.notExists(store), "Editing live assumptions wrote to disk");

        set("d5-rate", "0.650");
        set("d5-tariff", "8");
        openReview("d5-review");
        confirm("d5-confirm");
        var first = new LocalStore(store).load().getFirst();
        check(first.scope() == Scope.HOUSEHOLD && first.protectedChoice(), "Saved scope or protection changed");
        check(first.factor().source().equals("Scenario T7 fictional fixture"), "Saved provenance changed");
        check(first.tariffInrPerKwh().toPlainString().equals("8"), "Saved tariff changed");
        byte[] baseline = Files.readAllBytes(store);

        entry();
        setupElectricityDraft();
        set("d5-tariff", "10");
        openReview("d5-review");
        screenshot(fx(this::dialog), "02-t7-review.png");
        confirm("d5-cancel");
        check(Arrays.equals(baseline, Files.readAllBytes(store)), "Cancelling modified the existing CSV");
        check(value("d5-tariff").equals("10"), "Cancelling did not retain the edited draft");
        System.out.println("PASS T7 / CR-01 / CR-02 — 109.20 kg CO2 and INR 1344.00; independent live edits, provenance, byte-identical cancel");
    }

    private void verifyT6() throws Exception {
        entry();
        fx(() -> { fire("d5-language"); return null; });
        check(fx(() -> ((Button) node("d5-language")).getText().equals("English")), "Hindi did not activate");
        long start = System.nanoTime();
        openReview("d5-recent");
        confirm("d5-confirm");
        var saved = new LocalStore(store).load().getLast();
        double seconds = (System.nanoTime() - start) / 1_000_000_000.0;
        check(seconds <= 60, "Automated repeat exceeded 60 seconds");
        check(saved.category() == Category.ELECTRICITY && saved.scope() == Scope.HOUSEHOLD
                        && saved.quantity().intValueExact() == 168, "Preset changed category, scope or quantity");
        check(saved.factor() == null && saved.tariffInrPerKwh() == null && saved.note().isEmpty(),
                "Preset copied historical assumptions or notes");
        check(value("d5-tariff").equals("10"), "Preset overwrote the separate unfinished draft");
        System.out.printf(java.util.Locale.ROOT,
                "PASS T6 / CR-03 — activate preset, activate Save: 2 actions, %.2f s automated; preset carries no saved assumptions%n", seconds);
    }

    private void verifyLocaleAndWater() throws Exception {
        entry();
        fx(() -> { window.setWidth(780); window.setHeight(670); return null; });
        set("d5-quantity", "१२.५");
        set("d5-note", "Keep this note unchanged");
        requireLabel("d5-live-cost", "INR 125.00");
        fx(() -> { fire("d5-language"); return null; });
        requireLabel("d5-live-cost", "INR 125.00");
        check(value("d5-quantity").equals("१२.५") && value("d5-rate").equals("0.650")
                        && value("d5-source").equals("Scenario T7 fictional fixture")
                        && value("d5-note").equals("Keep this note unchanged"), "Locale changed draft values");
        check(fx(() -> ((ComboBox<?>) node("d5-scope")).getValue() == Scope.HOUSEHOLD
                && ((CheckBox) node("d5-protect")).isSelected()), "Locale changed scope or protection");
        fx(() -> { fire("d5-language"); return null; });
        check(value("d5-tariff").equals("10"), "Switching back changed the tariff");
        screenshot(window.getScene(), "03-hindi-draft.png");
        check(fx(() -> node("d5-category-label").getBoundsInLocal().getWidth() > 100),
                "Minimum window collapses the category label");

        set("d5-quantity", "१२..५");
        fx(() -> { fire("d5-review"); return null; });
        check(fx(() -> window.getScene().getFocusOwner() == node("d5-quantity")), "Invalid input did not focus quantity");
        check(fx(this::dialog) == null, "Invalid input opened review");
        fx(() -> {
            new Robot().keyType(KeyCode.TAB);
            return null;
        });
        await(() -> window.getScene().getFocusOwner() == node("d5-scope"), "Tab did not reach the scope");
        fx(() -> {
            Robot keyboard = new Robot();
            keyboard.keyPress(KeyCode.SHIFT);
            keyboard.keyType(KeyCode.TAB);
            keyboard.keyRelease(KeyCode.SHIFT);
            return null;
        });
        await(() -> window.getScene().getFocusOwner() == node("d5-quantity"), "Shift+Tab did not return to quantity");
        fx(() -> { fire("d5-language"); return null; });
        System.out.println("PASS CR-04 — English/Hindi switches at 780×670 preserve draft, scope, protection and Devanagari decimal; keyboard recovery and reverse traversal");

        fx(() -> { choose("d5-factor-choice", 1); return null; });
        set("d5-quantity", "120");
        set("d5-tariff", "");
        openReview("d5-review");
        confirm("d5-confirm");

        entry();
        fx(() -> {
            choose("d5-category", Category.WATER.ordinal());
            choose("d5-scope", Scope.PERSONAL.ordinal());
            return null;
        });
        set("d5-quantity", "120");
        requireLabel("d5-live-volume", "8.00 × 15 L");
        requireLabel("d5-live-emissions", "Unavailable");
        screenshot(window.getScene(), "04-water-context.png");
        openReview("d5-review");
        confirm("d5-confirm");
        var persisted = new LocalStore(store).load();
        check(persisted.get(2).category().unit().equals("kWh") && persisted.getLast().category().unit().equals("litres"),
                "Consecutive records lost their category units");
        System.out.println("PASS CR-01 / US-06 — 120 L → 8 modelled 15 L buckets, no emissions; kWh and litres saved consecutively");
    }

    private void setupElectricityDraft() throws Exception {
        fx(() -> {
            choose("d5-scope", Scope.HOUSEHOLD.ordinal());
            choose("d5-factor-choice", 2);
            ((CheckBox) node("d5-protect")).setSelected(true);
            return null;
        });
        set("d5-quantity", "168");
        set("d5-tariff", "8");
        set("d5-rate", "0.650");
        set("d5-source", "Scenario T7 fictional fixture");
        set("d5-year", "2026");
        set("d5-geography", "Fictional region");
        set("d5-boundary", "Household electricity use");
    }

    private void open() throws Exception {
        window = fx(() -> {
            Stage stage = new Stage();
            new D5Application().start(stage);
            stage.requestFocus();
            return stage;
        });
    }

    private void close() throws Exception {
        fx(() -> { window.close(); return null; });
    }

    private void entry() throws Exception {
        fx(() -> {
            ((TabPane) node("d5-tabs")).getSelectionModel().select(0);
            return null;
        });
    }

    private void choose(String id, int index) {
        ((ComboBox<?>) node(id)).getSelectionModel().select(index);
    }

    private void set(String id, String value) throws Exception {
        fx(() -> {
            ((TextField) node(id)).setText(value);
            return null;
        });
    }

    private String value(String id) throws Exception {
        return fx(() -> ((TextField) node(id)).getText());
    }

    private void fire(String id) {
        Button button = (Button) node(id);
        check(!button.isDisabled(), id + " is disabled");
        button.fire();
    }

    private Node node(String id) {
        Node node = window.getScene().lookup("#" + id);
        check(node != null, "Missing " + id);
        return node;
    }

    private String label(String id) throws Exception {
        return fx(() -> ((Label) node(id)).getText());
    }

    private void requireLabel(String id, String expected) throws Exception {
        String observed = label(id);
        check(observed.equals(expected), id + ": expected " + expected + ", observed " + observed);
    }

    private void openReview(String trigger) throws Exception {
        check(fx(() -> !node(trigger).isDisabled()), trigger + " is disabled");
        Platform.runLater(() -> fire(trigger));
        await(() -> dialog() != null, "Review did not open after " + trigger);
    }

    private Scene dialog() {
        return Window.getWindows().stream().filter(Window::isShowing).map(Window::getScene)
                .filter(scene -> "d5-confirm-dialog".equals(scene.getRoot().getId()))
                .findFirst().orElse(null);
    }

    private void confirm(String id) throws Exception {
        fx(() -> {
            ((Button) dialog().lookup("#" + id)).fire();
            return null;
        });
        await(() -> dialog() == null, "Review did not close after " + id);
        // Let the modal listener return and the store write complete.
        fx(() -> null);
    }

    private void screenshot(Scene scene, String filename) throws Exception {
        var snapshot = fx(() -> scene.snapshot(null));
        int width = (int) snapshot.getWidth();
        int height = (int) snapshot.getHeight();
        int[] pixels = new int[width * height];
        snapshot.getPixelReader().getPixels(0, 0, width, height, PixelFormat.getIntArgbInstance(), pixels, 0, width);
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        image.setRGB(0, 0, width, height, pixels, 0, width);
        if (!ImageIO.write(image, "png", output.resolve(filename).toFile())) {
            throw new IOException("No PNG writer");
        }
    }

    private static void await(Callable<Boolean> condition, String error) throws Exception {
        for (int attempt = 0; attempt < 60; attempt++) {
            if (fx(condition)) {
                return;
            }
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
        if (!condition) {
            throw new AssertionError(error);
        }
    }
}
