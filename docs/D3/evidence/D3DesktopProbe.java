import in.carbon.core.Activity;
import in.carbon.core.FactorStatus;
import in.carbon.core.Scope;
import in.carbon.ui.FootprintLensApp;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ListView;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Predicate;

public final class D3DesktopProbe extends Application {
    @Override
    public void start(Stage stage) throws Exception {
        Path fixture = Files.createTempDirectory("footprint-lens-d3-").resolve("records.csv");
        System.setProperty("footprint.lens.store", fixture.toString());
        new FootprintLensApp().start(stage);
        require(stage.isShowing(), "The JavaFX window opened");
        System.out.println("Window: " + stage.getTitle());

        TabPane tabs = tabs(stage);
        tabs.getSelectionModel().select(1);
        Parent entry = (Parent) tabs.getTabs().get(1).getContent();
        entry.applyCss();
        entry.layout();
        fill(entry, "e.g. 168", "120");
        select(entry, Scope.HOUSEHOLD);
        find(entry, CheckBox.class, box -> box.getText().startsWith("This activity is protected")).fire();
        find(entry, CheckBox.class, box -> box.getText().startsWith("Use my own unverified")).fire();
        fill(entry, "e.g. 0.716", "0.820");
        select(entry, "CO2E");
        fill(entry, "Source and version", "Synthetic D3 engineering fixture");
        fill(entry, "Reference year", "2026");
        fill(entry, "Region or geography", "Fictional test region");
        fill(entry, "System boundary or method", "Synthetic household electricity");
        button(entry, "Save activity").fire();
        require(Files.isRegularFile(fixture), "The form saved a record to the isolated CSV");

        Stage reopened = new Stage();
        new FootprintLensApp().start(reopened);
        stage.close();
        TabPane reopenedTabs = tabs(reopened);
        Parent overview = (Parent) reopenedTabs.getTabs().get(0).getContent();
        ListView<?> records = find(overview, ListView.class,
                node -> "Saved activity records".equals(node.getAccessibleText()));
        require(records.getItems().size() == 1, "A fresh application instance reloaded exactly one record");
        Activity saved = (Activity) records.getItems().getFirst();
        records.getSelectionModel().selectFirst();
        require(saved.protectedChoice() && saved.scope() == Scope.HOUSEHOLD,
                "Household scope and the protected-choice flag survived reload");
        require(saved.estimate().value().compareTo(new BigDecimal("98.40")) == 0
                        && "CO2E".equals(saved.estimate().metric())
                        && saved.factor().status() == FactorStatus.USER_SUPPLIED,
                "120 kWh at the synthetic 0.820 rate produced 98.40 kg CO2e with user-supplied provenance");

        reopenedTabs.getSelectionModel().select(2);
        Parent actions = (Parent) reopenedTabs.getTabs().get(2).getContent();
        actions.applyCss();
        actions.layout();
        button(actions, "Show eligible action").fire();
        TextArea explanation = find(actions, TextArea.class,
                node -> "Action explanation and result".equals(node.getAccessibleText()));
        require(explanation.getText().startsWith("This activity is protected.")
                        && button(actions, "Choose action").isDisabled()
                        && button(actions, "Compare selected electricity").isDisabled(),
                "The JavaFX actions view explained protection and disabled advice and comparison");
        System.out.println("UI response: " + explanation.getText());
        var snapshot = reopened.getScene().snapshot(null);
        int width = (int) snapshot.getWidth();
        int height = (int) snapshot.getHeight();
        var image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                image.setRGB(x, y, snapshot.getPixelReader().getArgb(x, y));
            }
        }
        ImageIO.write(image, "png", Path.of(getParameters().getRaw().getFirst()).toFile());
        System.out.println("Desktop verification: PASS");
        reopened.close();
        Platform.exit();
    }

    private static TabPane tabs(Stage stage) {
        return (TabPane) ((BorderPane) stage.getScene().getRoot()).getCenter();
    }

    private static Button button(Parent root, String caption) {
        return find(root, Button.class, control -> caption.equals(control.getText()));
    }

    private static void fill(Parent root, String prompt, String value) {
        find(root, TextField.class, control -> prompt.equals(control.getPromptText())).setText(value);
    }

    private static void select(Parent root, Object value) {
        ComboBox<?> combo = find(root, ComboBox.class, control -> control.getItems().contains(value));
        combo.getSelectionModel().select(combo.getItems().indexOf(value));
    }

    private static <T extends Node> T find(Parent root, Class<T> type, Predicate<T> match) {
        return root.lookupAll("*").stream().filter(type::isInstance).map(type::cast).filter(match)
                .findFirst().orElseThrow(() -> new IllegalStateException("Missing control: " + type.getSimpleName()));
    }

    private static void require(boolean condition, String check) {
        if (!condition) throw new IllegalStateException("FAIL: " + check);
        System.out.println("PASS: " + check);
    }

    public static void main(String[] args) {
        launch(args);
    }
}
