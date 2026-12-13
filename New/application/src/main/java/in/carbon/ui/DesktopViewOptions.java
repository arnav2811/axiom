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

    private static final PseudoClass DARK = PseudoClass.getPseudoClass("dark");
    final BooleanProperty dark = new SimpleBooleanProperty();
    final BooleanProperty reduceMotion = new SimpleBooleanProperty();
    final BooleanProperty largeText = new SimpleBooleanProperty();
    final BooleanProperty highContrast = new SimpleBooleanProperty();

    private final javafx.beans.binding.BooleanBinding night = dark.and(highContrast.not());

    void install(Scene scene) {
        scene.getStylesheets().add(DesktopViewOptions.class.getResource("/desktop-accessibility.css").toExternalForm());
        Parent root = scene.getRoot();
        root.getStyleClass().add(SURFACE);
        // Contrast takes priority while preserving the preferred colour scheme.
        night.addListener((obs, old, active) -> root.pseudoClassStateChanged(DARK, active));
        largeText.addListener((obs, old, selected) -> root.pseudoClassStateChanged(LARGE_TEXT, selected));
        highContrast.addListener((obs, old, selected) -> root.pseudoClassStateChanged(HIGH_CONTRAST, selected));
    }

    static void copyTo(DialogPane pane, Scene owner) {
        pane.getStylesheets().setAll(owner.getStylesheets());
        if (!pane.getStyleClass().contains(SURFACE)) {
            pane.getStyleClass().add(SURFACE);
        }
        var states = owner.getRoot().getPseudoClassStates();
        pane.pseudoClassStateChanged(DARK, states.contains(DARK));
        pane.pseudoClassStateChanged(LARGE_TEXT, states.contains(LARGE_TEXT));
        pane.pseudoClassStateChanged(HIGH_CONTRAST, states.contains(HIGH_CONTRAST));
    }
}
