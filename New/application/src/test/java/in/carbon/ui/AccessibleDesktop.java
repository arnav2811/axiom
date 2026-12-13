package in.carbon.ui;

import javafx.application.Platform;
import javafx.css.PseudoClass;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextField;
import javafx.scene.image.PixelFormat;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.GridPane;
import javafx.scene.robot.Robot;
import javafx.stage.Stage;
import javafx.stage.Window;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/** Display-backed checks for keyboard routes and cross-dialog display preferences. */
public final class AccessibleDesktop {
    public static void main(String[] args) throws Exception {
        if (args.length > 1) {
            throw new IllegalArgumentException("Usage: AccessibleDesktop [screenshot directory]");
        }
        Path images = args.length == 0 ? null : Files.createDirectories(Path.of(args[0]));
        Path scratch = Files.createTempDirectory("footprint-accessibility-");
        Path store = scratch.resolve("records.csv");
        System.setProperty("footprint.lens.store", store.toString());
        CountDownLatch ready = new CountDownLatch(1);
        AtomicReference<Throwable> eventFailure = new AtomicReference<>();
        Platform.startup(() -> {
            Platform.setImplicitExit(false);
            Thread.currentThread().setUncaughtExceptionHandler(
                    (thread, failure) -> eventFailure.compareAndSet(null, failure));
            ready.countDown();
        });
        require(ready.await(10, TimeUnit.SECONDS), "JavaFX startup timed out");
        try {
            verify(store, images);
            if (eventFailure.get() != null) {
                throw new AssertionError("An unhandled JavaFX event failed", eventFailure.get());
            }
        } finally {
            Platform.exit();
            Files.deleteIfExists(store);
            Files.delete(scratch);
        }
    }

    private static void verify(Path store, Path images) throws Exception {
        Stage stage = fx(() -> {
            Stage window = new Stage();
            new D6Application().start(window);
            window.setWidth(780);
            window.setHeight(670);
            window.requestFocus();
            return window;
        });
        Scene main = stage.getScene();
        TextField quantity = fx(() -> (TextField) node(main, "d5-quantity"));
        fx(() -> {
            quantity.setText("12.5");
            quantity.requestFocus();
            return null;
        });
        keys(KeyCode.F1);
        await(() -> dialog("d5-guide-dialog") != null, "F1 did not open the guide");
        await(() -> focus(dialog("d5-guide-dialog"), "d5-entry-tab-guide"), "Guide focus did not start at its first route");
        screenshot(dialogOnFx("d5-guide-dialog"), images, "desktop-guide.png");
        shortcut(KeyCode.DIGIT2);
        require(fx(() -> selected(main) == 0), "A main-window shortcut acted inside the guide");
        keys(KeyCode.ESCAPE);
        await(() -> dialog("d5-guide-dialog") == null && main.getFocusOwner() == quantity,
                "Escape did not restore the original field focus");
        require(fx(() -> quantity.getText().equals("12.5")), "The guide modified the draft");

        keys(KeyCode.F1);
        await(() -> dialog("d5-guide-dialog") != null, "Guide did not reopen");
        await(() -> focus(dialog("d5-guide-dialog"), "d5-entry-tab-guide"), "Guide did not restore its first route");
        keys(KeyCode.TAB);
        await(() -> focus(dialog("d5-guide-dialog"), "d5-saved-tab-guide"), "Tab did not move through guide routes");
        keys(KeyCode.SPACE);
        await(() -> dialog("d5-guide-dialog") == null && selected(main) == 1 && focus(main, "d5-records"),
                "The guide route did not close and focus Saved records");
        shortcut(KeyCode.DIGIT3);
        await(() -> selected(main) == 2 && focus(main, "d6-month"), "Monthly shortcut did not focus the month field");
        shortcut(KeyCode.DIGIT1);
        await(() -> selected(main) == 0 && focus(main, "d5-category"), "Activity shortcut did not focus the category");
        shortcut(KeyCode.DIGIT2);
        await(() -> selected(main) == 1 && focus(main, "d5-records"), "Saved shortcut did not focus records");
        shortcut(KeyCode.DIGIT1);
        await(() -> selected(main) == 0 && focus(main, "d5-category"), "Activity shortcut did not return to the form");
        System.out.println("PASS: F1, modal keyboard isolation, Escape focus return, guide route and navigation shortcuts");

        focusRequest(main, "d5-language");
        keys(KeyCode.SPACE);
        keys(KeyCode.F1);
        await(() -> dialog("d5-guide-dialog") != null, "The Hindi guide did not open");
        await(() -> ((Button) node(dialog("d5-guide-dialog"), "d5-entry-tab-guide"))
                .getText().equals("गतिविधि दर्ज करें"), "Guide route did not switch to Hindi");
        keys(KeyCode.ESCAPE);
        await(() -> focus(main, "d5-language"), "Guide did not return focus to Language");
        keys(KeyCode.SPACE);

        focusRequest(main, "d5-view-options");
        keys(KeyCode.SPACE);
        await(() -> dialog("d5-display-dialog") != null, "Display settings did not open");
        Scene options = dialogOnFx("d5-display-dialog");
        await(() -> focus(options, "d5-large-text"), "Initial settings focus missed Large text");
        focusRequest(options, "d5-dark");
        keys(KeyCode.SPACE);
        var dark = javafx.css.PseudoClass.getPseudoClass("dark");
        await(() -> main.getRoot().getPseudoClassStates().contains(dark)
                && options.getRoot().getPseudoClassStates().contains(dark), "Dark theme missing");
        keys(KeyCode.TAB);
        await(() -> focus(options, "d5-reduce-motion"), "Motion option unreachable");
        keys(KeyCode.SPACE);
        await(() -> ((CheckBox) node(options, "d5-reduce-motion")).isSelected(), "Motion option unchanged");
        screenshot(main, images, "desktop-dark.png");
        focusRequest(options, "d5-large-text");
        keys(KeyCode.SPACE);
        await(() -> ((CheckBox) node(options, "d5-large-text")).isSelected(), "Space did not enable Large text");
        keys(KeyCode.TAB);
        await(() -> focus(options, "d5-high-contrast"), "Tab did not reach High contrast");
        keys(KeyCode.SPACE);
        await(() -> !main.getRoot().getPseudoClassStates().contains(dark), "High contrast must override dark");
        System.out.println("PASS dark theme, reduced-motion control and contrast priority");
        await(() -> modes(main) && modes(options), "Display options were not applied to both windows");
        keys(KeyCode.ESCAPE);
        await(() -> dialog("d5-display-dialog") == null && focus(main, "d5-view-options"),
                "Settings did not return focus to their button");
        await(() -> quantity.getFont().getSize() >= 18 && compactLayout(main),
                "Large text did not reflow into a single-column entry view");
        screenshot(main, images, "desktop-large-contrast.png");
        fx(() -> { stage.setWidth(1080); return null; });
        await(() -> main.getWidth() >= 1000 && !compactLayout(main), "The wide layout did not restore the side-by-side estimates");
        fx(() -> { stage.setWidth(780); return null; });
        await(() -> compactLayout(main), "Reopening the compact layout did not reflow");

        focusRequest(main, "d5-review");
        keys(KeyCode.SPACE);
        await(() -> dialog("d5-confirm-dialog") != null, "Review did not open by keyboard");
        require(fx(() -> modes(dialog("d5-confirm-dialog"))), "Review did not inherit the display settings");
        keys(KeyCode.ESCAPE);
        await(() -> dialog("d5-confirm-dialog") == null, "Review did not cancel by Escape");
        require(Files.notExists(store), "Guide, display settings or review cancellation wrote a record");
        System.out.println("PASS: Hindi guide route, keyboard display settings, 18px fields, reversible reflow, inherited dialog theme and no record write");
        fx(() -> { stage.close(); return null; });
    }

    private static boolean compactLayout(Scene main) {
        ScrollPane entry = (ScrollPane) ((TabPane) node(main, "d5-tabs")).getTabs().getFirst().getContent();
        Node estimates = node(main, "d5-live-emissions").getParent().getParent();
        return entry.getContent().getLayoutBounds().getWidth() <= entry.getViewportBounds().getWidth() + 1
                && Integer.valueOf(0).equals(GridPane.getColumnIndex(estimates));
    }

    private static boolean modes(Scene scene) {
        var state = scene.getRoot().getPseudoClassStates();
        return state.contains(PseudoClass.getPseudoClass("large-text"))
                && state.contains(PseudoClass.getPseudoClass("high-contrast"));
    }

    private static int selected(Scene scene) {
        return ((TabPane) node(scene, "d5-tabs")).getSelectionModel().getSelectedIndex();
    }

    private static Node node(Scene scene, String id) {
        Node node = scene.lookup("#" + id);
        require(node != null, "Missing control " + id);
        return node;
    }

    private static boolean focus(Scene scene, String id) {
        return scene != null && scene.getFocusOwner() == node(scene, id);
    }

    private static void focusRequest(Scene scene, String id) throws Exception {
        fx(() -> { node(scene, id).requestFocus(); return null; });
        await(() -> focus(scene, id), "Could not focus " + id);
    }

    private static Scene dialogOnFx(String id) throws Exception {
        return fx(() -> dialog(id));
    }

    private static Scene dialog(String id) {
        return Window.getWindows().stream().filter(Window::isShowing).map(Window::getScene)
                .filter(scene -> id.equals(scene.getRoot().getId())).findFirst().orElse(null);
    }

    private static void screenshot(Scene scene, Path images, String file) throws Exception {
        if (images == null) {
            return;
        }
        var image = fx(() -> scene.snapshot(null));
        int width = (int) image.getWidth();
        int height = (int) image.getHeight();
        int[] pixels = new int[width * height];
        image.getPixelReader().getPixels(0, 0, width, height, PixelFormat.getIntArgbInstance(), pixels, 0, width);
        BufferedImage target = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        target.setRGB(0, 0, width, height, pixels, 0, width);
        if (!ImageIO.write(target, "png", images.resolve(file).toFile())) {
            throw new IOException("No PNG writer is available");
        }
    }

    private static void shortcut(KeyCode digit) throws Exception {
        KeyCode modifier = System.getProperty("os.name").startsWith("Mac") ? KeyCode.META : KeyCode.CONTROL;
        fx(() -> {
            Robot keyboard = new Robot();
            keyboard.keyPress(modifier);
            keyboard.keyType(digit);
            keyboard.keyRelease(modifier);
            return null;
        });
    }

    private static void keys(KeyCode key) throws Exception {
        fx(() -> { new Robot().keyType(key); return null; });
    }

    private static void await(Callable<Boolean> condition, String failure) throws Exception {
        for (int n = 0; n < 60; n++) {
            if (fx(condition)) {
                return;
            }
            Thread.sleep(35);
        }
        throw new AssertionError(failure);
    }

    private static <T> T fx(Callable<T> operation) throws Exception {
        FutureTask<T> task = new FutureTask<>(operation);
        Platform.runLater(task);
        return task.get(12, TimeUnit.SECONDS);
    }

    private static void require(boolean verified, String failure) {
        if (!verified) {
            throw new AssertionError(failure);
        }
    }
}
