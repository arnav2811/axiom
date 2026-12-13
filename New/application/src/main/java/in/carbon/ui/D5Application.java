package in.carbon.ui;

import in.carbon.core.Activity;
import in.carbon.core.CarbonService;
import in.carbon.core.Category;
import in.carbon.core.EntryPreset;
import in.carbon.core.Estimate;
import in.carbon.core.Factor;
import in.carbon.core.FactorCatalogue;
import in.carbon.core.FactorStatus;
import in.carbon.core.Scope;
import in.carbon.core.Workspace;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.StringBinding;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.VPos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.ResourceBundle;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

/** Increment 2 desktop view. A draft projection cannot write to the record store. */
public class D5Application extends Application {
    private enum FactorChoice { NONE, FIXTURE, CUSTOM }
    private record Destination(Tab tab, KeyCombination shortcut, Runnable focus, String descriptionKey) { }

    private static final BigDecimal MAX_QUANTITY = new BigDecimal("1000000");
    private static final String BUNDLE = "in.carbon.ui.D5Messages";
    private static final Locale HINDI = Locale.forLanguageTag("hi");
    private final ObjectProperty<Locale> locale = new SimpleObjectProperty<>(Locale.ENGLISH);
    private final DesktopViewOptions view = new DesktopViewOptions();
    private final List<Destination> destinations = new ArrayList<>();
    private final boolean finalIncrement;
    private final Set<String> sessionPersonalRecords = new HashSet<>();

    private final ComboBox<Category> category = new ComboBox<>(FXCollections.observableArrayList(Category.values()));
    private final ComboBox<Scope> scope = new ComboBox<>(FXCollections.observableArrayList(Scope.values()));
    private final ComboBox<FactorChoice> factorChoice = new ComboBox<>(FXCollections.observableArrayList(FactorChoice.values()));
    private final ComboBox<String> metric = new ComboBox<>(FXCollections.observableArrayList("CO2", "CO2E"));
    private final TextField quantity = decimalField("d5-quantity");
    private final TextField tariff = decimalField("d5-tariff");
    private final TextField rate = decimalField("d5-rate");
    private final TextField source = new TextField();
    private final TextField year = new TextField();
    private final TextField geography = new TextField();
    private final TextField boundary = new TextField();
    private final TextField note = new TextField();
    private final CheckBox protect = new CheckBox();
    private final Label feedback = new Label();
    private final Label status = new Label();
    private final Label liveEmissions = new Label();
    private final Label liveCost = new Label();
    private final Label liveVolume = new Label();
    private final Label personalTotal = new Label();
    private final Label householdTotal = new Label();
    private final ListView<Activity> records = new ListView<>();
    private final VBox inspector = new VBox(8);

    private Workspace workspace;
    private Stage stage;
    private TabPane tabs;
    private Tab saved;
    private Button recent;
    private Button example;
    private Button review;
    private boolean loadFailed;
    private String statusKey = "ready";
    private String feedbackKey;

    public D5Application() {
        this(false);
    }

    D5Application(boolean finalIncrement) {
        this.finalIncrement = finalIncrement;
    }

    @Override
    public void start(Stage window) {
        stage = window;
        String filename = finalIncrement ? "d6-records.csv" : "d5-records.csv";
        String store = System.getProperty("footprint.lens.store",
                Path.of(System.getProperty("user.home"), ".footprint-lens", filename).toString());
        workspace = new Workspace(Path.of(store));
        try {
            workspace.load();
        } catch (IOException error) {
            loadFailed = true;
            statusKey = "load.error";
        }

        category.setValue(Category.ELECTRICITY);
        scope.setValue(finalIncrement ? Scope.HOUSEHOLD : Scope.PERSONAL);
        factorChoice.setValue(FactorChoice.NONE);
        metric.setValue("CO2");
        BorderPane root = new BorderPane();
        root.getStyleClass().addAll("app-root", "d5-mode");
        root.setTop(header());
        root.setCenter(buildTabs());
        status.setId("d5-status");
        status.getStyleClass().add("status-bar");
        status.setWrapText(true);
        status.setMaxWidth(Double.MAX_VALUE);
        root.setBottom(status);
        Scene scene = new Scene(root, 1080, 790);
        scene.getStylesheets().add(getClass().getResource("/style.css").toExternalForm());
        view.install(scene);
        for (Destination destination : destinations) {
            scene.getAccelerators().put(destination.shortcut(), () -> navigate(destination));
        }
        scene.getAccelerators().put(new KeyCodeCombination(KeyCode.F1), this::showGuide);
        stage.setTitle("Footprint Lens — " + (finalIncrement ? "D6 Increment 3" : "D5 Increment 2"));
        stage.setMinWidth(780);
        stage.setMinHeight(670);
        stage.setScene(scene);

        category.valueProperty().addListener((obs, previous, current) -> {
            quantity.clear();
            factorChoice.setValue(FactorChoice.NONE);
            tariff.clear();
            updateDraft();
        });
        locale.addListener((obs, old, selected) -> {
            refreshRecordDetails();
            records.refresh();
            projectDraft();
            status.setText(message(statusKey));
            setFeedback(feedbackKey);
        });
        for (TextField field : new TextField[]{quantity, tariff, rate, source, year, geography, boundary}) {
            field.textProperty().addListener((obs, old, current) -> updateDraft());
        }
        scope.valueProperty().addListener((obs, old, current) -> updateDraft());
        factorChoice.valueProperty().addListener((obs, old, current) -> updateDraft());
        metric.valueProperty().addListener((obs, old, current) -> updateDraft());
        setStatus(statusKey);
        refreshRecords(null);
        updateDraft();
        stage.show();
    }

    private HBox header() {
        Label title = label("title");
        title.getStyleClass().add("title");
        // A decorative leaf scales cleanly with the screen pixel density.
        javafx.scene.shape.SVGPath leaf = new javafx.scene.shape.SVGPath();
        leaf.setContent("M2 21 Q-2 5 24 1 Q25 24 6 23 L18 8 Z");
        leaf.setFill(javafx.scene.paint.Color.web("#a7f3d0"));
        leaf.setMouseTransparent(true);
        title.setGraphic(leaf);
        title.setGraphicTextGap(10);
        Label subtitle = finalIncrement ? releaseLabel("header.subtitle") : label("subtitle");
        subtitle.getStyleClass().add("subtitle");
        subtitle.setWrapText(true);
        VBox copy = new VBox(3, title, subtitle);
        HBox.setHgrow(copy, Priority.ALWAYS);
        Button language = button("locale", "d5-language");
        language.accessibleHelpProperty().bind(translated("locale.help"));
        language.setOnAction(event -> locale.set(locale.get().equals(HINDI) ? Locale.ENGLISH : HINDI));
        Button options = button("display", "d5-view-options");
        options.setOnAction(event -> showDisplayOptions());
        Button guide = button("guide", "d5-guide");
        Tooltip shortcut = new Tooltip();
        shortcut.textProperty().bind(translated("guide.tooltip"));
        guide.setTooltip(shortcut);
        guide.accessibleHelpProperty().bind(translated("guide.tooltip"));
        guide.setOnAction(event -> showGuide());
        FlowPane tools = new FlowPane(8, 6, language, options, guide);
        tools.setPrefWrapLength(370);
        tools.setAlignment(Pos.CENTER_RIGHT);
        HBox header = new HBox(16, copy, tools);
        header.getStyleClass().add("header");
        header.setAlignment(Pos.CENTER_LEFT);
        return header;
    }

    private TabPane buildTabs() {
        Tab entry = new Tab();
        entry.setId("d5-entry-tab");
        entry.textProperty().bind(translated("entry"));
        entry.setContent(buildEntry());
        saved = new Tab();
        saved.setId("d5-saved-tab");
        saved.textProperty().bind(translated("saved"));
        saved.setContent(buildSaved());
        tabs = new TabPane(entry, saved);
        destinations.add(new Destination(entry, tabShortcut(KeyCode.DIGIT1), category::requestFocus, "guide.log"));
        destinations.add(new Destination(saved, tabShortcut(KeyCode.DIGIT2), records::requestFocus, "guide.saved"));
        if (finalIncrement) {
            D6ReviewPane reviewPane = new D6ReviewPane(stage, workspace, this::visibleActivities, locale);
            Tab monthly = new Tab();
            monthly.setId("d6-monthly-tab");
            monthly.textProperty().bind(Bindings.createStringBinding(
                    () -> D6ReviewPane.message(locale.get(), "tab"), locale));
            monthly.setContent(reviewPane);
            monthly.selectedProperty().addListener((obs, wasSelected, selected) -> {
                if (selected) {
                    reviewPane.refresh();
                } else {
                    reviewPane.clearOwnUse();
                }
            });
            tabs.getTabs().add(monthly);
            destinations.add(new Destination(monthly, tabShortcut(KeyCode.DIGIT3), reviewPane::focusFilters,
                    "guide.monthly"));
        }
        String[] symbols = {
            "M2 8 H14 M8 2 V14", "M2 3 H14 V14 H2 Z M5 7 H11 M5 10 H9",
            "M2 14 V9 M8 14 V2 M14 14 V6"
        };
        for (int i = 0; i < tabs.getTabs().size(); i++) {
            var icon = new javafx.scene.shape.SVGPath();
            icon.setContent(symbols[i]);
            icon.getStyleClass().add("route-symbol");
            tabs.getTabs().get(i).setGraphic(icon);
        }
        var fade = new javafx.animation.FadeTransition(javafx.util.Duration.millis(145));
        tabs.getSelectionModel().selectedItemProperty().addListener((obs, old, current) -> {
            fade.stop();
            if (old != null) old.getContent().setOpacity(1);
            if (current == null || view.reduceMotion.get()) return;
            fade.setNode(current.getContent());
            fade.setFromValue(.82);
            fade.setToValue(1);
            fade.playFromStart();
        });
        tabs.setId("d5-tabs");
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        return tabs;
    }

    private static KeyCombination tabShortcut(KeyCode number) {
        return new KeyCodeCombination(number, KeyCombination.SHORTCUT_DOWN);
    }

    private void navigate(Destination destination) {
        tabs.getSelectionModel().select(destination.tab());
        Platform.runLater(() -> {
            if (tabs.getSelectionModel().getSelectedItem() == destination.tab()) {
                destination.focus().run();
            }
        });
    }

    private void showGuide() {
        Node previous = stage.getScene().getFocusOwner();
        Dialog<Destination> dialog = new Dialog<>();
        DialogPane pane = configureToolDialog(dialog, "guide.title", "d5-guide-dialog");
        dialog.setResultConverter(button -> null);
        boolean first = visibleActivities().isEmpty() && !loadFailed;
        Label prompt = heading(first ? "guide.first" : "guide.return");
        Label context = label(first ? "guide.start" : "guide.intro");
        VBox journeys = new VBox(10, prompt, context);
        Button firstRoute = null;
        for (Destination destination : destinations) {
            Button open = new Button();
            open.setId(destination.tab().getId() + "-guide");
            open.textProperty().bind(destination.tab().textProperty());
            open.accessibleHelpProperty().bind(translated(destination.descriptionKey()));
            open.setOnAction(event -> dialog.setResult(destination));
            Label keys = new Label(destination.shortcut().getDisplayText());
            keys.getStyleClass().add("guide-shortcut");
            FlowPane route = new FlowPane(10, 5, open, keys);
            route.setAlignment(Pos.CENTER_LEFT);
            journeys.getChildren().add(card(route, label(destination.descriptionKey())));
            if (firstRoute == null) {
                firstRoute = open;
            }
        }
        pane.setContent(toolContent(journeys, finalIncrement ? 465 : 315));
        Button initial = firstRoute;
        dialog.setOnShown(event -> Platform.runLater(initial::requestFocus));
        dialog.showAndWait().ifPresentOrElse(this::navigate, () -> returnFocus(previous));
    }

    private void showDisplayOptions() {
        Node previous = stage.getScene().getFocusOwner();
        Dialog<ButtonType> dialog = new Dialog<>();
        DialogPane pane = configureToolDialog(dialog, "display.title", "d5-display-dialog");
        CheckBox large = new CheckBox(message("display.large"));
        large.setId("d5-large-text");
        large.setSelected(view.largeText.get());
        large.selectedProperty().addListener((obs, old, selected) -> {
            view.largeText.set(selected);
            DesktopViewOptions.copyTo(pane, stage.getScene());
        });
        CheckBox contrast = new CheckBox(message("display.contrast"));
        contrast.setId("d5-high-contrast");
        contrast.setSelected(view.highContrast.get());
        contrast.selectedProperty().addListener((obs, old, selected) -> {
            view.highContrast.set(selected);
            DesktopViewOptions.copyTo(pane, stage.getScene());
        });
        CheckBox dark = new CheckBox(message("display.dark"));
        dark.setId("d5-dark");
        dark.setSelected(view.dark.get());
        dark.disableProperty().bind(contrast.selectedProperty());
        dark.setOnAction(event -> {
            view.dark.set(dark.isSelected());
            DesktopViewOptions.copyTo(pane, stage.getScene());
        });
        CheckBox motion = new CheckBox(message("display.motion"));
        motion.setId("d5-reduce-motion");
        motion.setSelected(view.reduceMotion.get());
        motion.setOnAction(event -> view.reduceMotion.set(motion.isSelected()));
        VBox settings = new VBox(14, large, contrast, dark, motion, label("display.session"));
        pane.setContent(toolContent(settings, 244));
        dialog.setOnShown(event -> Platform.runLater(large::requestFocus));
        dialog.showAndWait();
        returnFocus(previous);
    }

    private DialogPane configureToolDialog(Dialog<?> dialog, String titleKey, String id) {
        dialog.initOwner(stage);
        dialog.setTitle(message(titleKey));
        DialogPane pane = dialog.getDialogPane();
        pane.setId(id);
        DesktopViewOptions.copyTo(pane, stage.getScene());
        ButtonType close = new ButtonType(message("close"), ButtonBar.ButtonData.CANCEL_CLOSE);
        pane.getButtonTypes().add(close);
        return pane;
    }

    private static ScrollPane toolContent(VBox content, double height) {
        content.setPadding(new Insets(12));
        ScrollPane scroll = scroll(content);
        scroll.setPrefViewportWidth(450);
        scroll.setPrefViewportHeight(height);
        return scroll;
    }

    private void returnFocus(Node previous) {
        if (previous != null && previous.getScene() == stage.getScene()) {
            Platform.runLater(previous::requestFocus);
        }
    }

    private ScrollPane buildEntry() {
        category.setId("d5-category");
        scope.setId("d5-scope");
        factorChoice.setId("d5-factor-choice");
        metric.setId("d5-metric");
        note.setId("d5-note");
        source.setId("d5-source");
        year.setId("d5-year");
        geography.setId("d5-geography");
        boundary.setId("d5-boundary");
        protect.setId("d5-protect");
        protect.textProperty().bind(translated("protect"));
        localiseItems(category, value -> "category." + value.name());
        localiseItems(scope, value -> "scope." + value.name());
        localiseItems(factorChoice, value -> "factor." + value.name().toLowerCase(Locale.ROOT));
        metric.setButtonCell(metricCell());
        metric.setCellFactory(ignored -> metricCell());

        Label units = new Label();
        units.textProperty().bind(Bindings.createStringBinding(
                () -> message("quantity") + " (" + category.getValue().unit() + ")", category.valueProperty(), locale));
        GridPane base = grid();
        Label categoryLabel = label("category");
        categoryLabel.setId("d5-category-label");
        row(base, 0, categoryLabel, category);
        row(base, 1, units, quantity);
        row(base, 2, label("scope"), scope);
        row(base, 3, label("note"), note);
        base.add(protect, 1, 4);
        protect.setWrapText(true);

        GridPane electricity = grid();
        row(electricity, 0, label("tariff"), tariff);
        row(electricity, 1, label("factor.choice"), factorChoice);
        GridPane custom = grid();
        row(custom, 0, label("factor.rate"), rate);
        row(custom, 1, label("factor.metric"), metric);
        row(custom, 2, label("factor.source"), source);
        row(custom, 3, label("factor.year"), year);
        row(custom, 4, label("factor.geography"), geography);
        row(custom, 5, label("factor.boundary"), boundary);
        VBox assumptions = new VBox(9, electricity, label("tariff.help"), custom);
        assumptions.visibleProperty().bind(category.valueProperty().isEqualTo(Category.ELECTRICITY));
        assumptions.managedProperty().bind(assumptions.visibleProperty());
        custom.visibleProperty().bind(factorChoice.valueProperty().isEqualTo(FactorChoice.CUSTOM));
        custom.managedProperty().bind(custom.visibleProperty());

        feedback.setId("d5-feedback");
        feedback.setWrapText(true);
        feedback.getStyleClass().add("form-feedback");
        Label hint = label("entry.help");
        Label presetHelp = label("preset.help");
        example = button("example", "d5-example");
        example.setOnAction(event -> reviewPreset(EntryPreset.electricityFixture()));
        recent = button("recent", "d5-recent");
        recent.setOnAction(event -> recentPreset().ifPresent(this::reviewPreset));
        review = button("review", "d5-review");
        review.getStyleClass().add("primary-button");
        review.setOnAction(event -> reviewDraft());
        VBox form = card(heading("entry.title"), hint, base, assumptions, feedback, review,
                presetHelp, new FlowPane(8, 6, example, recent));
        form.setMinWidth(0);

        liveEmissions.setId("d5-live-emissions");
        liveCost.setId("d5-live-cost");
        liveVolume.setId("d5-live-volume");
        VBox live = card(heading("live.title"), label("live.help"),
                measure("emissions", liveEmissions), measure("cost", liveCost), label("estimated.cost"),
                measure("volume", liveVolume));
        live.getStyleClass().add("estimate-panel");
        live.setPrefWidth(260);
        live.setMinWidth(200);
        live.setMaxHeight(Region.USE_PREF_SIZE);
        GridPane columns = new GridPane();
        columns.setVgap(14);
        columns.setHgap(16);
        columns.add(form, 0, 0);
        columns.add(live, 1, 0);
        GridPane.setHgrow(form, Priority.ALWAYS);
        GridPane.setValignment(live, VPos.TOP);
        columns.setPadding(new Insets(18));
        ScrollPane viewPane = scroll(columns);
        Runnable reflow = () -> {
            double width = viewPane.getViewportBounds().getWidth();
            boolean stacked = width > 0 && width < (view.largeText.get() ? 930 : 820);
            GridPane.setColumnIndex(live, stacked ? 0 : 1);
            GridPane.setRowIndex(live, stacked ? 1 : 0);
            live.setMaxWidth(stacked ? Double.MAX_VALUE : 280);
        };
        viewPane.viewportBoundsProperty().addListener((obs, old, bounds) -> reflow.run());
        view.largeText.addListener((obs, old, selected) -> reflow.run());
        return viewPane;
    }

    private ScrollPane buildSaved() {
        records.setId("d5-records");
        records.setPlaceholder(label("records.empty"));
        records.setPrefHeight(190);
        records.setCellFactory(ignored -> new ListCell<>() {
            @Override
            protected void updateItem(Activity record, boolean empty) {
                super.updateItem(record, empty);
                setWrapText(true);
                setText(empty || record == null ? null : recordTitle(record));
            }
        });
        records.getSelectionModel().selectedItemProperty().addListener((obs, old, selected) -> refreshRecordDetails());
        records.accessibleTextProperty().bind(translated("saved"));
        personalTotal.setId("d5-personal-total");
        householdTotal.setId("d5-household-total");
        inspector.setId("d5-inspector");
        inspector.getStyleClass().add("content-card");
        VBox summary = card(heading("totals"), label("totals.help"),
                measure("scope.PERSONAL", personalTotal), measure("scope.HOUSEHOLD", householdTotal), records);
        if (finalIncrement) {
            summary.getChildren().add(2, releaseLabel("saved.session"));
        }
        VBox layout = new VBox(14, summary, inspector);
        layout.setPadding(new Insets(18));
        return scroll(layout);
    }

    private void updateDraft() {
        setFeedback(null);
        projectDraft();
    }

    private void projectDraft() {
        Category selected = category.getValue();
        BigDecimal amount = optionalNumber(quantity);
        Factor projectedFactor = null;
        if (selected == Category.ELECTRICITY) {
            try {
                projectedFactor = factorForDraft();
            } catch (FieldProblem incomplete) {
                // The cost projection remains available while factor details are edited.
            }
        }
        BigDecimal currentTariff = selected == Category.ELECTRICITY ? optionalNumber(tariff) : null;
        if (currentTariff != null && currentTariff.signum() < 0) {
            currentTariff = null;
        }
        if (amount != null && amount.signum() >= 0 && amount.compareTo(MAX_QUANTITY) <= 0) {
            Activity draft = new Activity("projection", selected, amount, scope.getValue(),
                    protect.isSelected(), projectedFactor, "", LocalDate.now(), currentTariff);
            liveEmissions.setText(emissionsText(draft.estimate()));
            liveCost.setText(costText(draft));
            liveVolume.setText(volumeText(draft));
        } else {
            for (Label output : new Label[]{liveEmissions, liveCost, liveVolume}) {
                output.setText(message("unavailable"));
            }
        }
        review.setDisable(loadFailed);
        example.setDisable(loadFailed || selected != Category.ELECTRICITY);
        recent.setDisable(loadFailed || recentPreset().isEmpty());
    }

    private void reviewDraft() {
        Activity draft;
        try {
            BigDecimal amount = requiredNumber(quantity, "missing.quantity");
            if (amount.signum() < 0 || amount.compareTo(MAX_QUANTITY) > 0) {
                throw new FieldProblem(quantity, "zero.range");
            }
            BigDecimal currentTariff = null;
            Factor factor = null;
            if (category.getValue() == Category.ELECTRICITY) {
                factor = factorForDraft();
                if (!tariff.getText().isBlank()) {
                    currentTariff = requiredNumber(tariff, "required");
                    if (currentTariff.signum() < 0) {
                        throw new FieldProblem(tariff, "nonnegative");
                    }
                }
            }
            draft = new Activity(UUID.randomUUID().toString(), category.getValue(), amount, scope.getValue(),
                    protect.isSelected(), factor, note.getText(), LocalDate.now(), currentTariff);
        } catch (FieldProblem problem) {
            setFeedback(problem.key);
            problem.field.requestFocus();
            return;
        }
        if (confirmAndSave(draft)) {
            clearDraft();
        }
    }

    private Factor factorForDraft() {
        return switch (factorChoice.getValue()) {
            case NONE -> null;
            case FIXTURE -> FactorCatalogue.electricityFixture();
            case CUSTOM -> {
                BigDecimal value = requiredNumber(rate, "required");
                if (value.signum() <= 0) {
                    throw new FieldProblem(rate, "positive");
                }
                yield new Factor(value, Category.ELECTRICITY.unit(), metric.getValue(),
                        requiredText(source), requiredText(year), requiredText(geography), requiredText(boundary),
                        FactorStatus.USER_SUPPLIED);
            }
        };
    }

    private void reviewPreset(EntryPreset preset) {
        // The preset is a proposal. The separate in-progress form remains untouched.
        Activity proposed = new Activity(UUID.randomUUID().toString(), preset.category(), preset.quantity(),
                scope.getValue(), protect.isSelected(), null, "", LocalDate.now());
        confirmAndSave(proposed);
    }

    private boolean confirmAndSave(Activity draft) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.initOwner(stage);
        dialog.setTitle(message("review.title"));
        dialog.setHeaderText(recordTitle(draft));
        var pane = dialog.getDialogPane();
        pane.setId("d5-confirm-dialog");
        DesktopViewOptions.copyTo(pane, stage.getScene());
        ButtonType save = new ButtonType(message("save"), ButtonBar.ButtonData.OK_DONE);
        ButtonType cancel = new ButtonType(message("cancel"), ButtonBar.ButtonData.CANCEL_CLOSE);
        pane.getButtonTypes().addAll(cancel, save);
        pane.lookupButton(save).setId("d5-confirm");
        pane.lookupButton(cancel).setId("d5-cancel");
        ScrollPane content = scroll(recordEvidence(draft));
        content.setPrefViewportWidth(440);
        content.setPrefViewportHeight(360);
        pane.setContent(content);
        if (dialog.showAndWait().filter(save::equals).isEmpty()) {
            return false;
        }
        try {
            workspace.add(draft);
        } catch (IOException error) {
            setFeedback("save.error");
            setStatus("save.error");
            review.requestFocus();
            return false;
        }
        if (finalIncrement && draft.scope() == Scope.PERSONAL) {
            sessionPersonalRecords.add(draft.id());
        }
        refreshRecords(draft);
        projectDraft();
        tabs.getSelectionModel().select(saved);
        setStatus("save.ok");
        return true;
    }

    private void clearDraft() {
        quantity.clear();
        tariff.clear();
        note.clear();
        for (TextField input : new TextField[]{rate, source, year, geography, boundary}) {
            input.clear();
        }
        protect.setSelected(false);
        factorChoice.setValue(FactorChoice.NONE);
        updateDraft();
    }

    private void refreshRecords(Activity selected) {
        records.getItems().setAll(visibleActivities());
        if (selected != null) {
            records.getSelectionModel().select(selected);
            records.scrollTo(selected);
        } else if (!records.getItems().isEmpty()) {
            records.getSelectionModel().selectFirst();
        }
        refreshRecordDetails();
    }

    private void refreshRecordDetails() {
        var totals = CarbonService.totalsByMetric(visibleActivities());
        personalTotal.setText(totalsText(totals.get(Scope.PERSONAL)));
        householdTotal.setText(totalsText(totals.get(Scope.HOUSEHOLD)));
        Activity current = records.getSelectionModel().getSelectedItem();
        inspector.getChildren().setAll(current == null
                ? label(records.getItems().isEmpty() ? "records.empty" : "records.select")
                : recordEvidence(current));
    }

    private VBox recordEvidence(Activity record) {
        VBox details = new VBox(8, heading("details"), new Label(recordTitle(record)));
        details.getChildren().addAll(
                textMeasure("emissions", emissionsText(record.estimate())),
                textMeasure("cost", costText(record)),
                textMeasure("volume", volumeText(record)));
        if (record.tariffInrPerKwh() != null) {
            details.getChildren().add(textMeasure("tariff", "INR " + plain(record.tariffInrPerKwh()) + "/kWh"));
        }
        Factor factor = record.factor();
        if (factor != null) {
            details.getChildren().addAll(textMeasure("factor.choice", message("status." + factor.status().name())),
                    textMeasure("factor.rate", plain(factor.value()) + " kg " + metricText(factor.metric()) + "/kWh"),
                    textMeasure("factor.source", factor.source()), textMeasure("factor.year", factor.year()),
                    textMeasure("factor.geography", factor.geography()), textMeasure("factor.boundary", factor.boundary()));
        }
        if (!record.note().isEmpty()) {
            details.getChildren().add(textMeasure("note", record.note()));
        }
        details.getChildren().add(label(record.protectedChoice() ? "guidance.protected"
                : record.category() == Category.WATER ? "guidance.water" : "guidance.general"));
        return details;
    }

    private String recordTitle(Activity activity) {
        return message("category." + activity.category().name()) + " · " + plain(activity.quantity()) + " "
                + activity.category().unit() + " · " + message("scope." + activity.scope().name());
    }

    private List<Activity> visibleActivities() {
        if (!finalIncrement) {
            return workspace.activities();
        }
        return workspace.activities().stream()
                .filter(activity -> activity.scope() == Scope.HOUSEHOLD || sessionPersonalRecords.contains(activity.id()))
                .toList();
    }

    private Optional<EntryPreset> recentPreset() {
        if (!finalIncrement || scope.getValue() == Scope.HOUSEHOLD) {
            return workspace.recentPreset(category.getValue(), scope.getValue());
        }
        return visibleActivities().reversed().stream()
                .filter(activity -> activity.scope() == Scope.PERSONAL && activity.category() == category.getValue())
                .findFirst().map(activity -> new EntryPreset(activity.category(), activity.quantity()));
    }

    private String totalsText(Map<String, BigDecimal> totals) {
        return totals.isEmpty() ? message("unavailable") : totals.entrySet().stream().sorted(Map.Entry.comparingByKey())
                .map(entry -> fixed(entry.getValue()) + " kg " + metricText(entry.getKey()))
                .reduce((first, second) -> first + "  /  " + second).orElseThrow();
    }

    private String emissionsText(Estimate estimate) {
        return estimate.available() ? fixed(estimate.value()) + " kg " + metricText(estimate.metric()) : message("unavailable");
    }

    private String costText(Activity activity) {
        return CarbonService.electricityCost(activity).map(value -> "INR " + fixed(value))
                .orElseGet(() -> message("unavailable"));
    }

    private String volumeText(Activity activity) {
        return CarbonService.modelledWaterBuckets(activity)
                .map(value -> fixed(value) + " × " + CarbonService.MODELLED_BUCKET_CAPACITY_LITRES + " L")
                .orElseGet(() -> message("unavailable"));
    }

    private static String metricText(String value) {
        return "CO2".equals(value) ? "CO₂" : "CO₂e";
    }

    private static String fixed(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private static String plain(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString();
    }

    private static BigDecimal optionalNumber(TextField field) {
        String value = field.getText().strip();
        // BigDecimal accepts decimal digits in either script. Keep decimal syntax stable on language changes.
        if (!value.matches("[+-]?(?:\\p{Nd}+(?:\\.\\p{Nd}*)?|\\.\\p{Nd}+)")) {
            return null;
        }
        try {
            return new BigDecimal(value);
        } catch (NumberFormatException unsupportedDigit) {
            return null;
        }
    }

    private static BigDecimal requiredNumber(TextField field, String blankKey) {
        if (field.getText().isBlank()) {
            throw new FieldProblem(field, blankKey);
        }
        BigDecimal value = optionalNumber(field);
        if (value == null) {
            throw new FieldProblem(field, "invalid");
        }
        return value;
    }

    private static String requiredText(TextField field) {
        if (field.getText().isBlank()) {
            throw new FieldProblem(field, "required");
        }
        return field.getText().strip();
    }

    private static TextField decimalField(String id) {
        TextField field = new TextField();
        field.setId(id);
        // Bound rendering and arithmetic cost while preserving partially entered text and Unicode digits.
        field.setTextFormatter(new javafx.scene.control.TextFormatter<>(edit ->
                edit.getControlNewText().length() <= 32 ? edit : null));
        return field;
    }

    private static final class FieldProblem extends RuntimeException {
        private final TextField field;
        private final String key;

        private FieldProblem(TextField field, String key) {
            this.field = field;
            this.key = key;
        }
    }

    private void setStatus(String key) {
        statusKey = key;
        status.setText(message(key));
    }

    private void setFeedback(String key) {
        feedbackKey = key;
        feedback.setText(key == null ? "" : message(key));
    }

    private String message(String key) {
        return ResourceBundle.getBundle(BUNDLE, locale.get()).getString(key);
    }

    private StringBinding translated(String key) {
        return Bindings.createStringBinding(() -> message(key), locale);
    }

    private Label label(String key) {
        Label label = new Label();
        label.textProperty().bind(translated(key));
        label.setWrapText(true);
        return label;
    }

    private Label releaseLabel(String key) {
        Label label = new Label();
        label.setWrapText(true);
        label.textProperty().bind(Bindings.createStringBinding(
                () -> D6ReviewPane.message(locale.get(), key), locale));
        return label;
    }

    private Label heading(String key) {
        Label label = label(key);
        label.getStyleClass().add("section-header");
        return label;
    }

    private Button button(String key, String id) {
        Button button = new Button();
        button.setId(id);
        button.textProperty().bind(translated(key));
        return button;
    }

    private VBox measure(String key, Label value) {
        value.setWrapText(true);
        value.getStyleClass().add("measure-value");
        return new VBox(2, label(key), value);
    }

    private VBox textMeasure(String key, String value) {
        return measure(key, new Label(value));
    }

    private <T> void localiseItems(ComboBox<T> box, Function<T, String> key) {
        box.setCellFactory(ignored -> localisedCell(key));
        box.setButtonCell(localisedCell(key));
    }

    private <T> ListCell<T> localisedCell(Function<T, String> key) {
        return new ListCell<>() {
            @Override
            protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);
                textProperty().unbind();
                if (empty || item == null) {
                    setText(null);
                } else {
                    textProperty().bind(translated(key.apply(item)));
                }
            }
        };
    }

    private static ListCell<String> metricCell() {
        return new ListCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : metricText(item));
            }
        };
    }

    private static GridPane grid() {
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(7);
        ColumnConstraints labels = new ColumnConstraints(130, 155, 180);
        ColumnConstraints values = new ColumnConstraints();
        values.setMinWidth(115);
        values.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().setAll(labels, values);
        return grid;
    }

    private static void row(GridPane grid, int index, Label label, Control input) {
        label.setLabelFor(input);
        input.accessibleTextProperty().bind(label.textProperty());
        label.setMaxWidth(Double.MAX_VALUE);
        input.setMaxWidth(Double.MAX_VALUE);
        GridPane.setHgrow(input, Priority.ALWAYS);
        grid.addRow(index, label, input);
    }

    private static ScrollPane scroll(Node view) {
        ScrollPane scroll = new ScrollPane(view);
        scroll.setFitToWidth(true);
        return scroll;
    }

    private static VBox card(Node... content) {
        VBox card = new VBox(10, content);
        card.getStyleClass().add("content-card");
        return card;
    }

    public static void main(String[] args) {
        launch(args);
    }
}
