package in.carbon.ui;

import in.carbon.core.Activity;
import in.carbon.core.Category;
import in.carbon.core.FactorStatus;
import in.carbon.core.LocalStore;
import in.carbon.core.Scope;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Labeled;
import javafx.scene.control.ListView;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextInputControl;
import javafx.scene.image.WritableImage;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.KeyCode;
import javafx.scene.robot.Robot;
import javafx.stage.Stage;
import javafx.stage.Window;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

/** Display-backed D4 acceptance check. Run separately from Maven's headless tests. */
public final class KeyboardAcceptance {
    private static final int WAIT_STEPS = 70;
    private final Path output;
    private final Path store;
    private Stage window;
    private Robot keyboard;

    private KeyboardAcceptance(Path output, Path store) {
        this.output = output;
        this.store = store;
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 1) throw new IllegalArgumentException("Usage: KeyboardAcceptance <evidence directory>");
        Path output = Path.of(args[0]).toAbsolutePath();
        Files.createDirectories(output);
        Path data = Files.createTempDirectory("footprint-lens-d4-keyboard-");
        Path store = data.resolve("records.csv");
        System.setProperty("footprint.lens.store", store.toString());
        System.setProperty("footprint.lens.d4-only", "true");
        CountDownLatch ready = new CountDownLatch(1);
        Platform.startup(() -> {
            Platform.setImplicitExit(false);
            ready.countDown();
        });
        check(ready.await(10, TimeUnit.SECONDS), "JavaFX toolkit did not start");
        try {
            new KeyboardAcceptance(output, store).verify();
        } finally {
            Platform.exit();
            Files.deleteIfExists(store);
            Files.delete(data);
        }
    }

    private void verify() throws Exception {
        openApplication();
        keyboard = fx(Robot::new);
        check(fx(() -> window.isShowing() && window.getTitle().contains("Footprint Lens")),
                "D4 application did not open");
        verifyQuickGuide();
        selectTabByKeyboard("entry-tab");

        focusByTab(window.getScene(), "quantity-input");
        press(KeyCode.SHIFT, KeyCode.TAB);
        check(fx(() -> window.getScene().getFocusOwner() == node("category-input")),
                "Reverse traversal did not return to the category");
        press(KeyCode.TAB);
        check(fx(() -> window.getScene().getFocusOwner() == node("quantity-input")),
                "Tab did not return to the quantity");
        focusByTab(window.getScene(), "preview-activity");
        press(KeyCode.SPACE);
        await("blank quantity validation appeared", () -> text(node("entry-feedback")).contains("quantity"));
        check(fx(() -> window.getScene().getFocusOwner() == node("quantity-input")),
                "Blank submission did not restore quantity focus");
        check(new LocalStore(store).load().isEmpty(), "Blank input created a record");
        pass("T1.1 / AT01", "Blank quantity showed inline feedback, restored focus and wrote no record");

        paste("invalid");
        focusByTab(window.getScene(), "preview-activity");
        press(KeyCode.SPACE);
        await("nonnumeric validation appeared", () -> text(node("entry-feedback")).contains("valid number"));
        check(fx(() -> window.getScene().getFocusOwner() == node("quantity-input")),
                "Invalid submission did not restore quantity focus");
        check(new LocalStore(store).load().isEmpty(), "Invalid input created a record");
        screenshot(window.getScene(), "01-keyboard-validation.png");
        pass("T1.1 / T1.7", "Tab/Space surfaced inline validation, restored input focus and wrote no record");

        replaceInput("120");
        focusByTab(window.getScene(), "scope-input");
        selectNextOption();
        check(fx(() -> ((ComboBox<?>) node("scope-input")).getValue() == Scope.HOUSEHOLD),
                "Keyboard did not select household scope");
        focusByTab(window.getScene(), "protection-input");
        press(KeyCode.SPACE);
        focusByTab(window.getScene(), "preview-activity");
        press(KeyCode.SPACE);
        await("preview opened", () -> previewScene() != null);
        Scene preview = fx(this::previewScene);
        String previewText = fx(() -> text(preview.getRoot()));
        requireText(previewText, "98.40", "household", "illustrative", "D3 synthetic electricity fixture",
                "Bengaluru", "2026", "Purchased household electricity use only", "kWh");
        check(new LocalStore(store).load().isEmpty(), "Preview modified persistent records");
        check(fx(() -> !((Labeled) preview.getRoot().lookup("#confirm-activity")).isTextTruncated()),
                "The preview save label is truncated");
        screenshot(preview, "02-protected-household-preview.png");
        focusByTab(preview, "edit-activity");
        press(KeyCode.SPACE);
        await("returned to the entry draft", () -> previewScene() == null);
        check(fx(() -> ((TextInputControl) node("quantity-input")).getText().equals("120")),
                "Returning from preview lost the draft");
        check(new LocalStore(store).load().isEmpty(), "Returning from preview created a record");
        pass("T1.2 / T1.4", "Household preview reported 98.40 kg CO2e and full illustrative provenance; editing retained the draft");

        focusByTab(window.getScene(), "preview-activity");
        press(KeyCode.SPACE);
        await("preview reopened", () -> previewScene() != null);
        focusByTab(fx(this::previewScene), "confirm-activity");
        press(KeyCode.ENTER);
        await("confirmed record opened in overview", () -> "overview-tab".equals(selectedTab()));
        List<Activity> records = new LocalStore(store).load();
        check(records.size() == 1, "Confirmed record was not written exactly once");
        Activity saved = records.getFirst();
        check(saved.scope() == Scope.HOUSEHOLD && saved.protectedChoice()
                        && saved.estimate().value().compareTo(new BigDecimal("98.40")) == 0
                        && saved.factor().status() == FactorStatus.ILLUSTRATIVE,
                "Persisted record disagreed with its preview");

        selectTabByKeyboard("actions-tab");
        focusByTab(window.getScene(), "show-action");
        press(KeyCode.SPACE);
        await("protected explanation appeared", () -> text(node("action-output")).toLowerCase(Locale.ROOT).contains("protected"));
        requireText(fx(() -> text(node("action-output"))), "protected", "suppressed");
        check(new LocalStore(store).load().getFirst().equals(saved),
                "Action view changed the stored protected record");
        screenshot(window.getScene(), "03-protected-action-explanation.png");
        pass("T1.3", "Keyboard action inspection explained protection while retaining the physical estimate");

        verifyUserSuppliedFactor();
        selectTabByKeyboard("entry-tab");
        focusByTab(window.getScene(), "category-input");
        for (int count = 0; count < Category.values().length
                && !fx(() -> ((ComboBox<?>) node("category-input")).getValue() == Category.REPAIR_REUSE); count++) {
            selectNextOption();
        }
        check(fx(() -> ((ComboBox<?>) node("category-input")).getValue() == Category.REPAIR_REUSE),
                "Keyboard did not reach repair or reuse");
        focusByTab(window.getScene(), "quantity-input");
        paste("1");
        focusByTab(window.getScene(), "preview-activity");
        press(KeyCode.SPACE);
        await("repair preview opened", () -> previewScene() != null);
        Scene repair = fx(this::previewScene);
        requireText(fx(() -> text(repair.getRoot())), "estimate unavailable");
        verifyFailedSaveKeepsDraft(repair);
        focusByTab(window.getScene(), "preview-activity");
        press(KeyCode.SPACE);
        await("repair preview reopened after restoring the store", () -> previewScene() != null);
        focusByTab(fx(this::previewScene), "confirm-activity");
        press(KeyCode.SPACE);
        await("repair record opened in overview", () -> "overview-tab".equals(selectedTab()));
        records = new LocalStore(store).load();
        check(records.size() == 3 && records.getLast().category() == Category.REPAIR_REUSE
                        && !records.getLast().estimate().available() && records.getLast().factor() == null,
                "Repair record acquired an unsupported numeric estimate");
        pass("T1.5", "Repair/reuse was recorded descriptively without numeric credit");

        fx(() -> { window.close(); return null; });
        openApplication();
        await("reopened application loaded all three records",
                () -> ((ListView<?>) node("activity-list")).getItems().size() == 3);
        focusByTab(window.getScene(), "activity-list");
        press(KeyCode.HOME);
        await("household record selected by keyboard",
                () -> ((ListView<?>) node("activity-list")).getSelectionModel().getSelectedItem() instanceof Activity activity
                         && activity.id().equals(saved.id()));
        String reopened = fx(() -> text(node("record-inspector")));
        requireText(reopened, "98.40", "illustrative", "Purchased household electricity use only", "protected");
        screenshot(window.getScene(), "04-reopened-household-record.png");
        pass("T1.6 / T1.8", "A new app instance reopened the isolated CSV and preserved estimate, provenance and protection");
        check(new LocalStore(store).load().getFirst().equals(saved), "Reopen changed the persisted household record");
        fx(() -> { window.close(); return null; });
        System.out.println("D4 desktop acceptance: PASS (synthetic fixture, automated keyboard, isolated CSV)");
    }

    private void verifyQuickGuide() throws Exception {
        KeyCode shortcut = System.getProperty("os.name", "").startsWith("Mac") ? KeyCode.META : KeyCode.CONTROL;
        press(shortcut, KeyCode.DIGIT2);
        await("Log activity shortcut moved focus to the category", () ->
                "entry-tab".equals(selectedTab()) && window.getScene().getFocusOwner() == node("category-input"));
        press(KeyCode.F1);
        await("F1 opened the quick guide", () -> dialogScene("d4-guide-dialog") != null);
        Scene guide = fx(() -> dialogScene("d4-guide-dialog"));
        requireText(fx(() -> text(guide.getRoot())), "Log activity", "Activities", "Action guidance", "Escape");
        screenshot(guide, "00-quick-guide.png");
        press(KeyCode.ESCAPE);
        await("Escape returned focus to the category", () ->
                dialogScene("d4-guide-dialog") == null && window.getScene().getFocusOwner() == node("category-input"));
        press(shortcut, KeyCode.DIGIT3);
        await("Action guidance shortcut opened the result", () ->
                "actions-tab".equals(selectedTab()) && window.getScene().getFocusOwner() == node("action-output"));
        press(shortcut, KeyCode.DIGIT1);
        await("Activities shortcut opened the record list", () ->
                "overview-tab".equals(selectedTab()) && window.getScene().getFocusOwner() == node("activity-list"));
        check(!Files.exists(store), "Using the guide or shortcuts created a store");
        pass("D4 navigation", "Ctrl/Command shortcuts focused the workflows and F1/Escape preserved focus and the empty store");
    }

    private void verifyFailedSaveKeepsDraft(Scene preview) throws Exception {
        List<Activity> previousRecords = new LocalStore(store).load();
        Path backup = store.resolveSibling("before-failed-save.csv");
        Files.move(store, backup);
        try {
            // A directory cannot be replaced by the CSV file. Use the isolated store only.
            Files.createDirectory(store);
            focusByTab(preview, "confirm-activity");
            press(KeyCode.SPACE);
            await("ready to retry message", () -> text(node("entry-feedback")).contains("ready to retry"));
            check(fx(() -> ((TextInputControl) node("quantity-input")).getText().equals("1")),
                    "A failed save cleared quantity");
            check(fx(() -> ((ComboBox<?>) node("category-input")).getValue() == Category.REPAIR_REUSE),
                    "A failed save cleared category");
            check(new LocalStore(backup).load().equals(previousRecords), "Earlier CSV contents changed");
            screenshot(window.getScene(), "05-failed-save-draft.png");
        } finally {
            Files.deleteIfExists(store);
            Files.move(backup, store);
        }
        pass("T1.6 / AT04", "Blocked file replacement retained the draft and left both earlier records intact");
    }

    private void verifyUserSuppliedFactor() throws Exception {
        selectTabByKeyboard("entry-tab");
        focusByTab(window.getScene(), "quantity-input");
        paste("10");
        focusByTab(window.getScene(), "factor-mode-input");
        for (int count = 0; count < 3 && !fx(() -> String.valueOf(((ComboBox<?>) node("factor-mode-input")).getValue())
                .toLowerCase(Locale.ROOT).contains("user-supplied")); count++) {
            selectNextOption();
        }
        enter("factor-value-input", "0.75");
        enter("factor-source-input", "Synthetic user source");
        enter("factor-year-input", "2026");
        enter("factor-geography-input", "Fictional region");
        enter("factor-boundary-input", "Synthetic test boundary");
        focusByTab(window.getScene(), "preview-activity");
        press(KeyCode.SPACE);
        await("user-supplied factor preview opened", () -> previewScene() != null);
        Scene preview = fx(this::previewScene);
        requireText(fx(() -> text(preview.getRoot())), "user", "supplied", "7.50",
                "Synthetic user source", "Fictional region", "Synthetic test boundary");
        focusByTab(preview, "confirm-activity");
        press(KeyCode.SPACE);
        await("user-supplied record opened in overview", () -> "overview-tab".equals(selectedTab()));
        Activity record = new LocalStore(store).load().getLast();
        check(record.factor().status() == FactorStatus.USER_SUPPLIED,
                "The saved user factor was relabelled");
        requireText(fx(() -> text(node("record-inspector"))), "user", "supplied", "Synthetic user source");
        pass("T1.4", "User-supplied factor stayed distinct from the illustrative fixture in preview, CSV and inspector");
    }

    private void enter(String id, String value) throws Exception {
        focusByTab(window.getScene(), id);
        replaceInput(value);
    }

    private void openApplication() throws Exception {
        window = fx(() -> {
            Stage stage = new Stage();
            new FootprintLensApp().start(stage);
            stage.requestFocus();
            return stage;
        });
        await("application window is keyboard focused", () -> window.isFocused());
    }

    private TabPane tabs() {
        return (TabPane) window.getScene().getRoot().lookup(".tab-pane");
    }

    private String selectedTab() {
        return tabs().getSelectionModel().getSelectedItem().getId();
    }

    private void selectTabByKeyboard(String id) throws Exception {
        fx(() -> { tabs().requestFocus(); return null; });
        for (int count = 0; count < 4 && !fx(() -> id.equals(selectedTab())); count++) {
            press(KeyCode.CONTROL, KeyCode.TAB);
        }
        check(fx(() -> id.equals(selectedTab())), "Keyboard did not select tab " + id);
    }

    private void selectNextOption() throws Exception {
        press(KeyCode.F4);
        press(KeyCode.DOWN);
        press(KeyCode.ENTER);
    }

    private void focusByTab(Scene scene, String id) throws Exception {
        for (int count = 0; count < 38; count++) {
            if (fx(() -> scene.getFocusOwner() != null && id.equals(scene.getFocusOwner().getId()))) return;
            press(KeyCode.TAB);
        }
        throw new AssertionError("Tab traversal could not reach #" + id + " (focus owner: "
                + fx(() -> scene.getFocusOwner()) + ")");
    }

    private Node node(String id) {
        Node node = window.getScene().getRoot().lookup("#" + id);
        if (node == null) throw new IllegalStateException("Active scene is missing #" + id);
        return node;
    }

    private Scene previewScene() {
        return dialogScene("activity-preview");
    }

    private Scene dialogScene(String id) {
        return Window.getWindows().stream()
                .filter(Window::isShowing).map(Window::getScene)
                .filter(scene -> scene != null && scene.getRoot().lookup("#" + id) != null)
                .findFirst().orElse(null);
    }

    private static String text(Node node) {
        if (node instanceof Labeled labeled) return labeled.getText() == null ? "" : labeled.getText();
        if (node instanceof TextInputControl input) return input.getText() == null ? "" : input.getText();
        if (node instanceof Parent parent) {
            return String.join(" ", parent.getChildrenUnmodifiable().stream().map(KeyboardAcceptance::text).toList());
        }
        return "";
    }

    private void replaceInput(String value) throws Exception {
        press(KeyCode.CONTROL, KeyCode.A);
        paste(value);
    }

    private void paste(String value) throws Exception {
        fx(() -> {
            ClipboardContent data = new ClipboardContent();
            data.putString(value);
            check(Clipboard.getSystemClipboard().setContent(data), "Could not put synthetic input on test display clipboard");
            return null;
        });
        press(KeyCode.CONTROL, KeyCode.V);
    }

    private void press(KeyCode... keys) throws Exception {
        fx(() -> {
            for (KeyCode key : keys) keyboard.keyPress(key);
            for (int index = keys.length - 1; index >= 0; index--) keyboard.keyRelease(keys[index]);
            return null;
        });
        // The native display queues keyboard events after Robot returns.
        Thread.sleep(55);
    }

    private void screenshot(Scene scene, String filename) throws Exception {
        WritableImage snapshot = fx(() -> scene.snapshot(null));
        int width = (int) snapshot.getWidth();
        int height = (int) snapshot.getHeight();
        var frame = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        var pixels = snapshot.getPixelReader();
        for (int row = 0; row < height; row++) {
            for (int column = 0; column < width; column++) frame.setRGB(column, row, pixels.getArgb(column, row));
        }
        check(ImageIO.write(frame, "png", output.resolve(filename).toFile()), "PNG writer is missing");
    }

    private static void requireText(String value, String... expected) {
        String actual = value.toLowerCase(Locale.ROOT);
        for (String word : expected) check(actual.contains(word.toLowerCase(Locale.ROOT)),
                "Expected display text '" + word + "' in: " + value);
    }

    private static void await(String description, Callable<Boolean> condition) throws Exception {
        for (int count = 0; count < WAIT_STEPS; count++) {
            if (fx(condition)) return;
            Thread.sleep(55);
        }
        throw new AssertionError("Timed out waiting for " + description);
    }

    private static <T> T fx(Callable<T> operation) throws Exception {
        FutureTask<T> task = new FutureTask<>(operation);
        Platform.runLater(task);
        return task.get(8, TimeUnit.SECONDS);
    }

    private static void check(boolean condition, String description) {
        if (!condition) throw new AssertionError(description);
    }

    private static void pass(String requirements, String result) {
        System.out.println("PASS " + requirements + " — " + result);
    }
}
