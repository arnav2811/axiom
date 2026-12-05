import in.carbon.ui.D6Application;
import javafx.application.Platform;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.robot.Robot;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

/** Keyboard input smoke for the extracted release. Lookups only inspect the rendered state. */
public final class D6KeyboardRelease {
    private Stage stage;
    private Robot robot;
    private final List<String> clippedFocus = new ArrayList<>();

    public static void main(String[] arguments) throws Exception {
        if (arguments.length != 1) throw new IllegalArgumentException("Supply an unused synthetic store path");
        Path store = Path.of(arguments[0]);
        try (var fixture = D6Application.class.getResourceAsStream("/in/carbon/ui/d6-demo.csv")) {
            check(fixture != null, "The archive has no demo fixture");
            Files.copy(fixture, store);
        }
        byte[] before = Files.readAllBytes(store);
        System.setProperty("footprint.lens.store", store.toString());
        CountDownLatch started = new CountDownLatch(1);
        Platform.startup(() -> {
            Platform.setImplicitExit(false);
            started.countDown();
        });
        check(started.await(10, TimeUnit.SECONDS), "JavaFX did not start");
        try {
            new D6KeyboardRelease().verify();
            check(Arrays.equals(before, Files.readAllBytes(store)), "The keyboard journey changed the record bytes");
            System.out.println("PASS filesystem — records CSV byte-identical after the entire journey");
        } finally {
            Platform.exit();
        }
    }

    private void verify() throws Exception {
        fx(() -> {
            stage = new Stage();
            new D6Application().start(stage);
            if (Boolean.getBoolean("footprint.lens.keyboard.min-window")) {
                stage.setWidth(stage.getMinWidth());
                stage.setHeight(stage.getMinHeight());
            }
            stage.requestFocus();
            robot = new Robot();
            return null;
        });
        await(() -> stage.isFocused() && stage.getScene().getFocusOwner() != null, "The release window never acquired focus");
        System.out.println("Initial window: " + fx(() -> Math.round(stage.getWidth()) + "×" + Math.round(stage.getHeight())));
        reach("d5-tabs", false);
        press(KeyCode.RIGHT);
        press(KeyCode.RIGHT);
        await(() -> "d6-monthly-tab".equals(((TabPane) node("d5-tabs")).getSelectionModel().getSelectedItem().getId()),
                "Two Right presses did not enter Monthly review");
        reach("d6-month", false);
        replaceText(KeyCode.DIGIT2, KeyCode.DIGIT0, KeyCode.DIGIT2, KeyCode.DIGIT7, KeyCode.MINUS, KeyCode.DIGIT0, KeyCode.DIGIT3);
        await(() -> label("d6-period-status").contains("2027-03") && label("d6-period-status").contains("Household")
                && list("d6-records").getItems().size() == 4, "Keyboard month entry did not find the four March household records");
        String totals = fx(() -> list("d6-totals").getItems().toString());
        check(totals.contains("188 kWh") && totals.contains("134.61 kg CO₂") && totals.contains("120 litres"),
                "March figures differ from the archive fixture: " + totals);
        System.out.println("PASS CR-05 — Tab and Right opened Monthly review; keyboard entered March 2027; four household records and category totals");

        reach("d6-alternative", false);
        reach("d6-records", true);
        press(KeyCode.DOWN);
        await(() -> node("d6-compare").isDisabled() && label("d6-assumptions").contains("protected"),
                "Down did not select the protected comparison guard");
        press(KeyCode.UP);
        await(() -> !node("d6-compare").isDisabled(), "Up did not restore the eligible baseline");
        reach("d6-alternative", false);
        replaceText(KeyCode.DIGIT1, KeyCode.DIGIT4, KeyCode.DIGIT7);
        reach("d6-compare", false);
        press(KeyCode.SPACE);
        await(() -> label("d6-baseline").contains("120.29 kg CO₂") && label("d6-alternate").contains("105.25 kg CO₂")
                && label("d6-difference").contains("15.04 kg CO₂") && label("d6-difference").contains("INR 168.00"),
                "Keyboard comparison did not reproduce the submitted D2 oracle");
        System.out.println("PASS CR-06 — Shift+Tab returned to records; Down/Up checked the protected guard; Space compared 168 to 147 kWh with 15.04 kg CO₂ / INR 168.00 difference");

        reach("d6-own-input", false);
        replaceText(KeyCode.DIGIT4, KeyCode.DIGIT0);
        check(fx(() -> label("d6-own-output").contains("hidden")), "Typed own use became visible before explicit grant");
        reach("d6-grant", false);
        press(KeyCode.SPACE);
        await(() -> label("d6-own-output").contains("40 kWh") && label("d6-own-shared").contains("168 kWh"),
                "Keyboard grant did not show the 40 / 168 kWh split of measured and communal readings");
        reach("d6-revoke", false);
        press(KeyCode.SPACE);
        await(() -> label("d6-own-output").contains("hidden") && ((TextField) node("d6-own-input")).getText().isEmpty(),
                "Keyboard revocation did not clear the own-use display and input");
        System.out.println("PASS CR-07 — Tab and Space granted 40 kWh beside unchanged communal 168 kWh, then revoked and cleared the own-use input");

        reach("d6-export", false);
        press(KeyCode.SPACE);
        await(() -> exportDialog() != null, "Space did not open export preview");
        Path destination = fx(() -> {
            DialogPane dialog = exportDialog();
            String header = dialog.getHeaderText();
            check(header.contains("2027-03") && header.contains("Household") && header.contains("4"), "Wrong export selection: " + header);
            return Path.of(((TextField) dialog.lookup("#d6-export-path")).getText());
        });
        check(Files.notExists(destination), "The isolated export destination must begin absent");
        press(KeyCode.ESCAPE);
        await(() -> exportDialog() == null, "Escape did not cancel the export");
        check(Files.notExists(destination), "Cancelled export created a file");
        System.out.println("PASS CR-08 — Space opened preview for four March household records; Escape closed it and created no CSV");
        if (!clippedFocus.isEmpty()) {
            System.out.println("OBSERVED VIEWPORT LIMIT — focused controls outside the visible area: " + clippedFocus);
        } else {
            System.out.println("PASS viewport — reached month, review and action controls visible at keyboard focus");
        }
    }

    private void reach(String id, boolean backward) throws Exception {
        List<String> route = new ArrayList<>();
        for (int step = 0; step < 18; step++) {
            String current = fx(this::focus);
            route.add(current);
            if (id.equals(current)) {
                System.out.println((backward ? "Shift+Tab" : "Tab") + " focus: " + String.join(" -> ", route));
                if (id.startsWith("d6-") && !fx(() -> visibleInReview(node(id)))) {
                    clippedFocus.add(id);
                }
                return;
            }
            if (backward) pressWith(KeyCode.SHIFT, KeyCode.TAB);
            else press(KeyCode.TAB);
        }
        throw new AssertionError("Cannot reach #" + id + " by " + (backward ? "Shift+Tab" : "Tab") + ": " + route);
    }

    private String focus() {
        Node owner = stage.getScene().getFocusOwner();
        if (owner == null) return "no focus";
        return owner.getId() == null ? owner.getClass().getSimpleName() : owner.getId();
    }

    private boolean visibleInReview(Node input) {
        Node viewport = node("d6-review-scroll").lookup(".viewport");
        check(viewport != null, "Review scroll viewport is missing");
        Bounds clip = viewport.localToScreen(viewport.getLayoutBounds());
        Bounds bounds = input.localToScreen(input.getLayoutBounds());
        return clip != null && bounds != null && clip.contains(bounds.getCenterX(), bounds.getCenterY());
    }

    private Node node(String id) {
        Node node = stage.getScene().lookup("#" + id);
        check(node != null, "Missing control #" + id);
        return node;
    }

    private String label(String id) {
        return ((Label) node(id)).getText();
    }

    private ListView<?> list(String id) {
        return (ListView<?>) node(id);
    }

    private static DialogPane exportDialog() {
        return Window.getWindows().stream().filter(Window::isShowing).map(window -> window.getScene().getRoot())
                .filter(root -> "d6-export-dialog".equals(root.getId())).map(DialogPane.class::cast).findFirst().orElse(null);
    }

    private void replaceText(KeyCode... keys) throws Exception {
        pressWith(KeyCode.CONTROL, KeyCode.A);
        for (KeyCode key : keys) press(key);
    }

    private void press(KeyCode key) throws Exception {
        fx(() -> { robot.keyType(key); return null; });
        Thread.sleep(85);
    }

    private void pressWith(KeyCode modifier, KeyCode key) throws Exception {
        fx(() -> {
            robot.keyPress(modifier);
            try {
                robot.keyType(key);
            } finally {
                robot.keyRelease(modifier);
            }
            return null;
        });
        Thread.sleep(85);
    }

    private static void await(Callable<Boolean> condition, String error) throws Exception {
        for (int poll = 0; poll < 60; poll++) {
            if (fx(condition)) return;
            Thread.sleep(35);
        }
        throw new AssertionError(error);
    }

    private static <T> T fx(Callable<T> action) throws Exception {
        FutureTask<T> work = new FutureTask<>(action);
        Platform.runLater(work);
        return work.get(12, TimeUnit.SECONDS);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
