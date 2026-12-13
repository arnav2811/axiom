import in.carbon.core.Category;
import in.carbon.core.FactorCatalogue;
import in.carbon.core.FactorStatus;
import in.carbon.core.LocalStore;
import in.carbon.core.Scope;
import in.carbon.ui.D6Application;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Labeled;
import javafx.scene.control.ListView;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

/** Verifies route availability against the frozen JAR using scripted input only. */
public final class EngineeringCheck {
    private Stage stage;

    public static void main(String[] args) throws Exception {
        if (args.length != 4) {
            throw new IllegalArgumentException("Enter primary, recovery, preset and assumptions fixture paths");
        }
        CountDownLatch ready = new CountDownLatch(1);
        Platform.startup(() -> {
            Platform.setImplicitExit(false);
            ready.countDown();
        });
        check(ready.await(10, TimeUnit.SECONDS), "JavaFX did not start");
        try {
            var run = new EngineeringCheck();
            run.primary(Path.of(args[0]));
            run.recovery(Path.of(args[1]));
            run.preset(Path.of(args[2]));
            run.assumptions(Path.of(args[3]));
        } finally {
            Platform.exit();
        }
    }

    private void primary(Path csv) throws Exception {
        LocalStore store = new LocalStore(csv);
        check(store.load().isEmpty(), "Primary fixture was pre-populated");
        open(csv);
        fx(() -> {
            choose("d5-factor-choice", 1); // Preconfigured example factor.
            field("d5-quantity").setText("120");
            return null;
        });
        save();
        var electricity = store.load().getFirst();
        check(electricity.scope() == Scope.HOUSEHOLD, "T1 scope");
        check(electricity.quantity().compareTo(new BigDecimal("120")) == 0, "T1 quantity");
        check(electricity.estimate().value().compareTo(new BigDecimal("98.40")) == 0, "T1 estimate");
        System.out.println("PASS T1 readiness — saved 120 household kWh and 98.40 kg CO2e using the example factor");
        String details = fx(() -> readable(node("d5-inspector")));
        check(details.contains("Footprint Lens D3 synthetic electricity fixture") && details.contains("Bengaluru")
                && details.contains("For illustration") && details.contains("0.82 kg CO₂e/kWh"), "T2 factor evidence");
        System.out.println("PASS T2 readiness — saved inspector exposes source, rate, geography and illustrative status");

        tab(0);
        fx(() -> {
            choose("d5-category", Category.TRAVEL.ordinal());
            field("d5-quantity").setText("12");
            ((CheckBox) node("d5-protect")).setSelected(true);
            return null;
        });
        save();
        var trip = store.load().getLast();
        check(trip.category() == Category.TRAVEL && trip.protectedChoice()
                && trip.quantity().compareTo(new BigDecimal("12")) == 0 && !trip.estimate().available(),
                "T3 protected travel");
        check(fx(() -> readable(node("d5-inspector"))).contains("Suggestions are off"), "T3 protected explanation");
        System.out.println("PASS T3 readiness — stored 12 passenger-km with protected-choice guidance and no numeric factor");

        tab(0);
        fx(() -> {
            choose("d5-category", Category.REPAIR_REUSE.ordinal());
            field("d5-quantity").setText("1");
            field("d5-note").setText("Fictional mixer-grinder");
            return null;
        });
        save();
        var repair = store.load().getLast();
        check(repair.category() == Category.REPAIR_REUSE && !repair.estimate().available()
                && repair.quantity().compareTo(BigDecimal.ONE) == 0, "T4 descriptive repair");
        check(fx(() -> readable(node("d5-inspector"))).contains("Unavailable"), "T4 missing emissions indicator");
        System.out.println("PASS T4 readiness — repair retains a descriptive unit with unavailable emissions");

        tab(2);
        String groups = fx(() -> ((ListView<?>) node("d6-totals")).getItems().toString());
        check(groups.contains("Home electricity · 120 kWh · 98.40 kg CO₂e"), "T5 shared monthly total");
        check(store.load().size() == 3, "Unexpected record count after primary journey");
        System.out.println("PASS T5 readiness — the recorded month's sole household electricity result remains 98.40 kg CO2e");
        close();
    }

    private void recovery(Path csv) throws Exception {
        var recovery = new LocalStore(csv).load();
        check(recovery.size() == 1 && recovery.getFirst().factor().equals(FactorCatalogue.electricityFixture()),
                "Recovery does not match the T1 fixture");
        check(recovery.getFirst().estimate().value().compareTo(new BigDecimal("98.40")) == 0,
                "Recovery estimate");
        System.out.println("PASS recovery readiness — exact T1 fixture available after a documented reset");
    }

    private void preset(Path csv) throws Exception {
        open(csv);
        review("d5-example");
        finish("d5-confirm");
        var records = new LocalStore(csv).load();
        check(records.size() == 1 && records.getFirst().scope() == Scope.HOUSEHOLD
                && records.getFirst().quantity().compareTo(new BigDecimal("120")) == 0
                && records.getFirst().factor() == null, "T6 preset path");
        tab(0);
        fx(() -> {
            choose("d5-factor-choice", 1);
            field("d5-quantity").setText("42.5");
            field("d5-tariff").setText("8");
            field("d5-note").setText("Lab example");
            ((CheckBox) node("d5-protect")).setSelected(true);
            button(stage.getScene(), "d5-language").fire();
            check(button(stage.getScene(), "d5-language").getText().equals("English"), "Hindi did not activate");
            button(stage.getScene(), "d5-language").fire();
            check(field("d5-quantity").getText().equals("42.5") && field("d5-tariff").getText().equals("8")
                            && field("d5-note").getText().equals("Lab example")
                            && ((ComboBox<?>) node("d5-scope")).getValue() == Scope.HOUSEHOLD
                            && ((CheckBox) node("d5-protect")).isSelected()
                            && ((ComboBox<?>) node("d5-factor-choice")).getSelectionModel().getSelectedIndex() == 1,
                    "T6 locale changed the staged draft");
            return null;
        });
        check(new LocalStore(csv).load().equals(records), "T6 toggling wrote a record");
        System.out.println("PASS T6 readiness — preset and Save are two scripted activations; both language changes preserve the separate draft");
        close();
    }

    private void assumptions(Path csv) throws Exception {
        byte[] original = Files.readAllBytes(csv);
        open(csv);
        fx(() -> {
            choose("d5-factor-choice", 2);
            field("d5-quantity").setText("168");
            field("d5-rate").setText("0.650");
            field("d5-tariff").setText("8");
            field("d5-source").setText("D7 fictional assumption");
            field("d5-year").setText("2026");
            field("d5-geography").setText("Fictional Bengaluru household");
            field("d5-boundary").setText("Purchased household electricity only");
            check(readable(node("d5-live-emissions")).equals("109.20 kg CO₂")
                    && readable(node("d5-live-cost")).equals("INR 1344.00"), "T7 initial projection");
            field("d5-tariff").setText("10");
            check(readable(node("d5-live-emissions")).equals("109.20 kg CO₂")
                    && readable(node("d5-live-cost")).equals("INR 1680.00"), "T7 independent tariff edit");
            return null;
        });
        review("d5-review");
        check(fx(() -> readable(dialog().getRoot())).contains("User-supplied"), "T7 preview provenance");
        finish("d5-cancel");
        check(Arrays.equals(original, Files.readAllBytes(csv)), "T7 cancellation changed the fixture");
        check(new LocalStore(csv).load().getFirst().factor().status() == FactorStatus.ILLUSTRATIVE,
                "T7 replaced the saved factor");
        System.out.println("PASS T7 readiness — separate supplied-factor preview, INR 1344 to 1680 with emissions unchanged, cancel preserves bytes");
        close();
    }

    private void save() throws Exception {
        review("d5-review");
        finish("d5-confirm");
    }

    private void open(Path csv) throws Exception {
        System.setProperty("footprint.lens.store", csv.toAbsolutePath().toString());
        stage = fx(() -> {
            Stage window = new Stage();
            new D6Application().start(window);
            return window;
        });
    }

    private void close() throws Exception {
        fx(() -> { stage.close(); return null; });
    }

    private void tab(int index) throws Exception {
        fx(() -> { ((TabPane) node("d5-tabs")).getSelectionModel().select(index); return null; });
    }

    private void choose(String id, int index) {
        ((ComboBox<?>) node(id)).getSelectionModel().select(index);
    }

    private Node node(String id) {
        Node found = stage.getScene().lookup("#" + id);
        check(found != null, "Missing control " + id);
        return found;
    }

    private TextField field(String id) {
        return (TextField) node(id);
    }

    private static Button button(Scene scene, String id) {
        return (Button) scene.lookup("#" + id);
    }

    private static Scene dialog() {
        return Window.getWindows().stream().filter(Window::isShowing).map(Window::getScene)
                .filter(scene -> "d5-confirm-dialog".equals(scene.getRoot().getId()))
                .findFirst().orElse(null);
    }

    private void review(String trigger) throws Exception {
        check(fx(() -> !node(trigger).isDisabled()), "Review trigger was disabled");
        Platform.runLater(() -> button(stage.getScene(), trigger).fire());
        waitFor(() -> dialog() != null);
    }

    private void finish(String id) throws Exception {
        fx(() -> { button(dialog(), id).fire(); return null; });
        waitFor(() -> dialog() == null);
        fx(() -> null);
    }

    private static String readable(Node node) {
        if (node instanceof Labeled label) return label.getText();
        if (node instanceof Parent parent) {
            return parent.getChildrenUnmodifiable().stream().map(EngineeringCheck::readable)
                    .reduce("", (left, right) -> left + " " + right);
        }
        return "";
    }

    private static void waitFor(Callable<Boolean> condition) throws Exception {
        for (int attempt = 0; attempt < 70; attempt++) {
            if (fx(condition)) return;
            Thread.sleep(35);
        }
        throw new AssertionError("Dialog did not reach the expected state");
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
