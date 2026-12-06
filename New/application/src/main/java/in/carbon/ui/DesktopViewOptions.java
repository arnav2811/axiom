package in.carbon.ui;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.css.PseudoClass;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.DialogPane;

/** Session-only display preferences applied consistently to a window and its dialogs. */
final class DesktopViewOptions {
    private static final String SURFACE = "accessibility-surface";
    private static final PseudoClass LARGE_TEXT = PseudoClass.getPseudoClass("large-text");
    private static final PseudoClass HIGH_CONTRAST = PseudoClass.getPseudoClass("high-contrast");

    final BooleanProperty largeText = new SimpleBooleanProperty();
    final BooleanProperty highContrast = new SimpleBooleanProperty();

    void install(Scene scene) {
        scene.getStylesheets().add(DesktopViewOptions.class.getResource("/desktop-accessibility.css").toExternalForm());
        Parent root = scene.getRoot();
        root.getStyleClass().add(SURFACE);
        largeText.addListener((obs, old, selected) -> root.pseudoClassStateChanged(LARGE_TEXT, selected));
        highContrast.addListener((obs, old, selected) -> root.pseudoClassStateChanged(HIGH_CONTRAST, selected));
    }

    static void copyTo(DialogPane pane, Scene owner) {
        pane.getStylesheets().setAll(owner.getStylesheets());
        if (!pane.getStyleClass().contains(SURFACE)) {
            pane.getStyleClass().add(SURFACE);
        }
        var states = owner.getRoot().getPseudoClassStates();
        pane.pseudoClassStateChanged(LARGE_TEXT, states.contains(LARGE_TEXT));
        pane.pseudoClassStateChanged(HIGH_CONTRAST, states.contains(HIGH_CONTRAST));
    }
}
