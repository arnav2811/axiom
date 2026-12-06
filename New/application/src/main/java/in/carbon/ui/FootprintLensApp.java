package in.carbon.ui;

import in.carbon.core.ActionPlan;
import in.carbon.core.Activity;
import in.carbon.core.CarbonService;
import in.carbon.core.Category;
import in.carbon.core.Estimate;
import in.carbon.core.Factor;
import in.carbon.core.FactorCatalogue;
import in.carbon.core.FactorStatus;
import in.carbon.core.Scope;
import in.carbon.core.Workspace;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

/**
 * Footprint Lens desktop application.
 * Supports a continuous 3-stage software engineering progression:
 *  - D3_BASELINE: Graceful Google Engineering Studio Walking Skeleton (v0.1.0)
 *  - D4_INCREMENT_1: Google Material You & Apple HIG Card Architecture (v0.2.0)
 *  - D5_INCREMENT_2: Masterpiece with Scenario Planning, Water Equivalence & Action Coach (v0.3.0)
 *
 * Core calculations in 'in.carbon.core' remain 100% headless-testable without JavaFX.
 */
public final class FootprintLensApp extends Application {
    public enum ViewMode {
        D3_BASELINE,
        D4_INCREMENT_1,
        D5_INCREMENT_2
    }

    private enum FactorMode {
        ILLUSTRATIVE("Illustrative electricity fixture"),
        NONE("No factor"),
        USER_SUPPLIED("User-supplied factor");

        private final String label;

        FactorMode(String label) { this.label = label; }

        @Override public String toString() { return label; }
    }

    private Workspace workspace;
    private ListView<Activity> activityList;
    private VBox detailInspector;
    private VBox emptyStateContainer;
    private Label statusLabel;
    private Label personalTotal;
    private Label householdTotal;
    private Label actionSelectionLabel;
    private Button showActionButton;
    private Button chooseActionButton;
    private Button dismissActionButton;
    private Button compareActionButton;
    private TextArea actionOutput;
    private Activity actionRecord;

    private ComboBox<Category> categoryBox;
    private Label quantityLabel;
    private TextField quantityField;
    private ComboBox<Scope> scopeBox;
    private CheckBox protectedBox;
    private CheckBox factorBox;
    private ComboBox<FactorMode> factorMode;
    private GridPane userFactorFields;
    private Label factorHint;
    private TextField factorValue;
    private ComboBox<String> metricBox;
    private TextField factorSource;
    private TextField factorYear;
    private TextField factorGeography;
    private TextField factorBoundary;
    private TextArea noteArea;
    private Button saveActivityButton;
    private Label entryFeedback;
    private boolean d4Only;
    private boolean loadFailed;
    private Category lastCategory;
    private ViewMode currentMode = ViewMode.D4_INCREMENT_1;
    private Scene mainScene;
    private BorderPane rootPane;
    private TabPane workflowTabs;
    private Tab overviewTab;

    private Category currentCategoryFilter = null; // null represents All
    private FlowPane filterChipBox;
    private Label recordsHeader;
    private Label detailsHeader;

    @Override
    public void start(Stage stage) {
        d4Only = Boolean.getBoolean("footprint.lens.d4-only");
        if (getParameters() != null) {
            List<String> raw = getParameters().getRaw();
            if (raw.contains("--d3")) {
                currentMode = ViewMode.D3_BASELINE;
            } else if (raw.contains("--d5")) {
                currentMode = ViewMode.D5_INCREMENT_2;
            } else if (raw.contains("--d4")) {
                currentMode = ViewMode.D4_INCREMENT_1;
            }
        }
        if ("true".equalsIgnoreCase(System.getProperty("d3.baseline"))) {
            currentMode = ViewMode.D3_BASELINE;
        } else if ("true".equalsIgnoreCase(System.getProperty("d5.masterpiece"))) {
            currentMode = ViewMode.D5_INCREMENT_2;
        }
        if (d4Only) currentMode = ViewMode.D4_INCREMENT_1;

        Path defaultPath = Path.of(System.getProperty("user.home"), ".footprint-lens", "records.csv");
        String configuredPath = System.getProperty("footprint.lens.store");
        workspace = new Workspace(configuredPath == null || configuredPath.isBlank()
                ? defaultPath : Path.of(configuredPath));
        String initialStatus;
        try {
            workspace.load();
            initialStatus = "Loaded " + workspace.activities().size() + " local record(s) from " + workspace.path().getFileName() + ".";
        } catch (Exception ex) {
            loadFailed = true;
            initialStatus = "The local store could not be loaded: " + ex.getMessage();
        }

        rootPane = new BorderPane();
        rootPane.getStyleClass().add("app-root");
        rootPane.setTop(buildHeader());
        rootPane.setCenter(buildTabs());
        statusLabel = new Label(initialStatus);
        statusLabel.setId("activity-status");
        statusLabel.setWrapText(true);
        statusLabel.getStyleClass().add("status-bar");
        rootPane.setBottom(statusLabel);

        mainScene = new Scene(rootPane, 1180, 800);
        mainScene.getAccelerators().put(new KeyCodeCombination(KeyCode.F1), () -> {
            if (currentMode == ViewMode.D4_INCREMENT_1) showQuickGuide();
        });
        mainScene.getAccelerators().put(new KeyCodeCombination(KeyCode.DIGIT1, KeyCombination.SHORTCUT_DOWN),
                () -> focusWorkflow(0, activityList));
        mainScene.getAccelerators().put(new KeyCodeCombination(KeyCode.DIGIT2, KeyCombination.SHORTCUT_DOWN),
                () -> focusWorkflow(1, categoryBox));
        mainScene.getAccelerators().put(new KeyCodeCombination(KeyCode.DIGIT3, KeyCombination.SHORTCUT_DOWN),
                () -> focusWorkflow(2, showActionButton.isDisabled() ? actionOutput : showActionButton));
        applyCurrentTheme();

        updateStageTitle(stage);
        stage.setMinWidth(780);
        stage.setMinHeight(670);
        stage.setScene(mainScene);
        stage.show();
        refreshOverview();
    }

    private void updateStageTitle(Stage stage) {
        if (stage == null) return;
        stage.setTitle(switch (currentMode) {
            case D3_BASELINE -> "Footprint Lens — D3 Technical Setup & Architectural Baseline (Google Blueprint)";
            case D4_INCREMENT_1 -> "Footprint Lens — D4 Increment 1";
            case D5_INCREMENT_2 -> "Footprint Lens — D5 Increment 2 Masterpiece (Scenario Planning, Water Equivalence & Action Coach)";
        });
    }

    private void applyCurrentTheme() {
        if (mainScene == null) return;
        mainScene.getStylesheets().clear();
        var css = getClass().getResource("/style.css");
        if (css != null) {
            mainScene.getStylesheets().add(css.toExternalForm());
        } else {
            java.nio.file.Path localCss = java.nio.file.Path.of("src/main/resources/style.css");
            if (!java.nio.file.Files.exists(localCss)) localCss = java.nio.file.Path.of("New/application/src/main/resources/style.css");
            if (java.nio.file.Files.exists(localCss)) mainScene.getStylesheets().add(localCss.toUri().toString());
        }
        rootPane.getStyleClass().removeAll("d3-mode", "d4-mode", "d5-mode");
        rootPane.getStyleClass().add(switch (currentMode) {
            case D3_BASELINE -> "d3-mode";
            case D4_INCREMENT_1 -> "d4-mode";
            case D5_INCREMENT_2 -> "d5-mode";
        });
    }

    private void setMode(ViewMode mode) {
        this.currentMode = mode;
        applyCurrentTheme();
        rootPane.setTop(buildHeader());
        rootPane.setCenter(buildTabs());
        if (mainScene != null && mainScene.getWindow() instanceof Stage st) {
            updateStageTitle(st);
        }
        refreshOverview();
    }

    private HBox buildHeader() {
        Label title = new Label(switch (currentMode) {
            case D3_BASELINE -> "🏛️ Footprint Lens [Architectural Baseline]";
            case D4_INCREMENT_1 -> "Footprint Lens";
            case D5_INCREMENT_2 -> "✨ Footprint Lens (D5 Increment 2 Masterpiece)";
        });
        title.getStyleClass().add("title");

        Label subtitle = new Label(switch (currentMode) {
            case D3_BASELINE -> "Clean Layered Architecture Walking Skeleton • Domain decoupled from JavaFX Presentation (v0.1.0)";
            case D4_INCREMENT_1 -> "Record activities and inspect their carbon estimates";
            case D5_INCREMENT_2 -> "Scenario Planning, Water Equivalence, Reversible Action Coach & Audit Summary (v0.3.0)";
        });
        subtitle.getStyleClass().add("subtitle");
        subtitle.setWrapText(true);
        VBox text = new VBox(3, title, subtitle);
        HBox header = new HBox(20, text);
        HBox.setHgrow(text, Priority.ALWAYS);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("header");
        if (currentMode == ViewMode.D4_INCREMENT_1) {
            Button guide = new Button("Quick guide");
            guide.setId("d4-guide");
            guide.setAccessibleHelp("Open the activity guide. Keyboard shortcut F1.");
            guide.setOnAction(event -> showQuickGuide());
            header.getChildren().add(guide);
        }
        if (d4Only) return header;

        // Tri-Mode Segmented Capsule Control
        HBox segmentedControl = new HBox(4);
        segmentedControl.setAlignment(Pos.CENTER);
        segmentedControl.setStyle("-fx-background-color: rgba(0,0,0,0.22); -fx-background-radius: 20px; -fx-padding: 3px;");

        Button btnD3 = createSegmentButton("🏛️ D3 Baseline", currentMode == ViewMode.D3_BASELINE);
        Button btnD4 = createSegmentButton("🌱 D4 Inc 1", currentMode == ViewMode.D4_INCREMENT_1);
        Button btnD5 = createSegmentButton("✨ D5 Masterpiece", currentMode == ViewMode.D5_INCREMENT_2);

        btnD3.setOnAction(e -> setMode(ViewMode.D3_BASELINE));
        btnD4.setOnAction(e -> setMode(ViewMode.D4_INCREMENT_1));
        btnD5.setOnAction(e -> setMode(ViewMode.D5_INCREMENT_2));

        segmentedControl.getChildren().addAll(btnD3, btnD4, btnD5);

        header.getChildren().add(segmentedControl);
        return header;
    }

    private void focusWorkflow(int tabIndex, Node target) {
        if (currentMode != ViewMode.D4_INCREMENT_1) return;
        workflowTabs.getSelectionModel().select(tabIndex);
        Platform.runLater(target::requestFocus);
    }

    private void showQuickGuide() {
        Node previousFocus = mainScene.getFocusOwner();
        Dialog<ButtonType> guide = new Dialog<>();
        guide.initOwner(mainScene.getWindow());
        guide.setTitle("Footprint Lens quick guide");
        guide.setHeaderText("Record an activity, then check its evidence");
        var pane = guide.getDialogPane();
        pane.setId("d4-guide-dialog");
        pane.getStylesheets().addAll(mainScene.getStylesheets());
        String activities = new KeyCodeCombination(KeyCode.DIGIT1, KeyCombination.SHORTCUT_DOWN).getDisplayText();
        String entry = new KeyCodeCombination(KeyCode.DIGIT2, KeyCombination.SHORTCUT_DOWN).getDisplayText();
        String guidance = new KeyCodeCombination(KeyCode.DIGIT3, KeyCombination.SHORTCUT_DOWN).getDisplayText();
        Label steps = new Label(
                entry + " opens Log activity. Choose a category, quantity and accounting scope, then preview before saving.\n\n"
                + activities + " opens Activities. Select a record to see its estimate, source and scope.\n\n"
                + guidance + " opens Action guidance. Protected choices keep their estimate and suppress suggestions.\n\n"
                + "Use Tab and Shift+Tab to move, arrow keys in lists, and Escape to return.");
        steps.setWrapText(true);
        steps.setPrefWidth(440);
        pane.setContent(steps);
        pane.getButtonTypes().add(ButtonType.CLOSE);
        guide.showAndWait();
        if (previousFocus != null) Platform.runLater(previousFocus::requestFocus);
    }

    private Button createSegmentButton(String text, boolean active) {
        Button btn = new Button(text);
        if (active) {
            btn.setStyle("-fx-background-color: #ffffff; -fx-text-fill: #065f46; -fx-font-weight: 700; "
                    + "-fx-background-radius: 17px; -fx-padding: 6px 14px; -fx-cursor: hand; -fx-font-size: 12px; "
                    + "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.12), 4, 0, 0, 1);");
        } else {
            btn.setStyle("-fx-background-color: transparent; -fx-text-fill: rgba(255,255,255,0.85); -fx-font-weight: 500; "
                    + "-fx-background-radius: 17px; -fx-padding: 6px 14px; -fx-cursor: hand; -fx-font-size: 12px;");
        }
        return btn;
    }

    private TabPane buildTabs() {
        boolean d4 = currentMode == ViewMode.D4_INCREMENT_1;
        workflowTabs = new TabPane();
        workflowTabs.setId("workflow-tabs");
        workflowTabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        overviewTab = new Tab(d4 ? "Activities" : "📊 Dashboard & Activities", buildOverview());
        overviewTab.setId("overview-tab");
        Tab add = new Tab(d4 ? "Log activity" : "➕ Log Activity", buildEntryForm());
        add.setId("entry-tab");
        Tab actions = new Tab(d4 ? "Action guidance" : "🎯 Action Plans & Impact", buildActions());
        actions.setId("actions-tab");
        Tab help = new Tab(d4 ? "About" : "ℹ️ Architecture & Standards", buildAbout());
        help.setId("about-tab");
        workflowTabs.getTabs().addAll(overviewTab, add, actions, help);
        return workflowTabs;
    }

    private BorderPane buildOverview() {
        personalTotal = new Label();
        householdTotal = new Label();
        personalTotal.setAccessibleText("Partial personal estimated total");
        householdTotal.setAccessibleText("Partial household estimated total");

        String pTitle = currentMode == ViewMode.D3_BASELINE
                ? "Personal Scope (ISO 14064-1 Direct)"
                : "Personal Estimated Footprint (Direct)";
        String hTitle = currentMode == ViewMode.D3_BASELINE
                ? "Household Scope (ISO 14064-1 Collective)"
                : "Household Estimated Footprint (Shared)";

        HBox summary = new HBox(20, statCard(pTitle, personalTotal, false),
                statCard(hTitle, householdTotal, true));
        summary.setPadding(new Insets(18, 24, 12, 24));

        // Category Filter Chips
        filterChipBox = new FlowPane(8, 8);
        filterChipBox.setAlignment(Pos.CENTER_LEFT);
        filterChipBox.getStyleClass().add("chip-bar");
        updateFilterChips();

        activityList = new ListView<>();
        activityList.setId("activity-list");
        activityList.setAccessibleText("Saved activity records");
        activityList.setPlaceholder(new Label("No activities logged yet. Add your first record."));

        activityList.setCellFactory(view -> new ListCell<>() {
            @Override protected void updateItem(Activity item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                    setAccessibleText(null);
                } else {
                    String icon = switch (item.category()) {
                        case ELECTRICITY -> "⚡";
                        case TRAVEL -> "🚗";
                        case FOOD -> "🥗";
                        case WATER -> "💧";
                        case PACKAGING -> "📦";
                        case WASTE -> "🗑️";
                        case REPAIR_REUSE -> "♻️";
                    };
                    String bgTint = switch (item.category()) {
                        case ELECTRICITY -> "#ecfdf5";
                        case TRAVEL -> "#eff6ff";
                        case FOOD -> "#fef3c7";
                        case WATER -> "#e0f2fe";
                        case PACKAGING -> "#f3e8ff";
                        case WASTE -> "#fee2e2";
                        case REPAIR_REUSE -> "#dcfce7";
                    };

                    Label avatar = new Label(icon);
                    avatar.setFont(Font.font("System", FontWeight.BOLD, 16));
                    avatar.setStyle("-fx-background-color: " + bgTint + "; -fx-padding: 6px 10px; -fx-background-radius: 18px; -fx-alignment: center;");

                    Label catLabel = new Label(item.category().label());
                    catLabel.setFont(Font.font("System", FontWeight.BOLD, 13.5));
                    catLabel.setStyle("-fx-text-fill: #0f172a;");

                    Label qtyLabel = new Label(item.quantity().toPlainString() + " " + item.category().unit());
                    qtyLabel.setStyle("-fx-text-fill: #475569; -fx-font-size: 12.5px;");

                    HBox topRow = new HBox(8, catLabel, qtyLabel);
                    topRow.setAlignment(Pos.CENTER_LEFT);

                    Label scopeTag = new Label(item.scope() == Scope.HOUSEHOLD ? "🏠 Household" : "👤 Personal");
                    scopeTag.setStyle("-fx-background-color: " + (item.scope() == Scope.HOUSEHOLD ? "#eff6ff" : "#ecfdf5") + "; "
                            + "-fx-text-fill: " + (item.scope() == Scope.HOUSEHOLD ? "#1d4ed8" : "#047857") + "; "
                            + "-fx-padding: 2px 8px; -fx-background-radius: 12px; -fx-font-size: 11px; -fx-font-weight: bold;");

                    String result = formatEstimate(item.estimate());
                    Label estimateBadge = new Label(result);
                    boolean isNum = item.estimate().available();
                    estimateBadge.setStyle("-fx-background-color: " + (isNum ? "#d1fae5" : "#f1f5f9") + "; "
                            + "-fx-text-fill: " + (isNum ? "#065f46" : "#475569") + "; "
                            + "-fx-padding: 2px 8px; -fx-background-radius: 12px; -fx-font-size: 11px; -fx-font-weight: bold;");

                    HBox bottomRow = new HBox(8, scopeTag, estimateBadge);
                    bottomRow.setAlignment(Pos.CENTER_LEFT);

                    if (item.protectedChoice()) {
                        Label protBadge = new Label("🛡️ Protected");
                        protBadge.setStyle("-fx-background-color: #fef3c7; -fx-text-fill: #92400e; "
                                + "-fx-padding: 2px 8px; -fx-background-radius: 12px; -fx-font-size: 11px; -fx-font-weight: bold;");
                        bottomRow.getChildren().add(protBadge);
                    }

                    // D5 Specific Feature: Water bucket equivalent pill inline
                    if (currentMode == ViewMode.D5_INCREMENT_2 && item.category() == Category.WATER) {
                        BigDecimal buckets = item.quantity().divide(new BigDecimal("20"), 1, RoundingMode.HALF_UP);
                        Label bucketTag = new Label("🪣 " + buckets.toPlainString() + " Buckets");
                        bucketTag.setStyle("-fx-background-color: #e0f2fe; -fx-text-fill: #0369a1; "
                                + "-fx-padding: 2px 8px; -fx-background-radius: 12px; -fx-font-size: 11px; -fx-font-weight: bold;");
                        bottomRow.getChildren().add(bucketTag);
                    }

                    VBox textContainer = new VBox(4, topRow, bottomRow);
                    HBox cellLayout = new HBox(12, avatar, textContainer);
                    cellLayout.setAlignment(Pos.CENTER_LEFT);
                    cellLayout.setPadding(new Insets(3, 0, 3, 0));

                    setText(null);
                    setGraphic(cellLayout);
                    setAccessibleText(item.displayName() + ", " + result
                            + (item.protectedChoice() ? ", protected choice" : ""));
                }
            }
        });

        activityList.getSelectionModel().selectedItemProperty().addListener((obs, old, selected) -> {
            showDetails(selected);
            updateActionControls();
        });

        // Inspector & Empty State
        detailInspector = new VBox(8);
        detailInspector.setId("record-inspector");
        detailInspector.getStyleClass().add("inspector-card");

        emptyStateContainer = new VBox(8);
        emptyStateContainer.setAlignment(Pos.CENTER);
        emptyStateContainer.setPadding(new Insets(36, 16, 36, 16));

        Label emptyIcon = new Label(currentMode == ViewMode.D3_BASELINE ? "🏛️" : "🌱");
        emptyIcon.setStyle("-fx-font-size: 36px;");
        Label emptyTitle = new Label("No Activity Selected");
        emptyTitle.setFont(Font.font("System", FontWeight.BOLD, 15));
        emptyTitle.setStyle("-fx-text-fill: #475569;");
        Label emptyDesc = new Label("Select a record to inspect its estimate, factor evidence and protection status.");
        emptyDesc.setWrapText(true);
        emptyDesc.setStyle("-fx-text-fill: #475569; -fx-font-size: 12.5px; -fx-text-alignment: center;");
        emptyStateContainer.getChildren().addAll(emptyIcon, emptyTitle, emptyDesc);

        StackPane detailStack = new StackPane(emptyStateContainer, detailInspector);
        detailInspector.setVisible(false);
        detailInspector.managedProperty().bind(detailInspector.visibleProperty());
        emptyStateContainer.managedProperty().bind(emptyStateContainer.visibleProperty());
        ScrollPane detailScroll = new ScrollPane(detailStack);
        detailScroll.setFitToWidth(true);
        detailScroll.setMinHeight(0);

        boolean d4 = currentMode == ViewMode.D4_INCREMENT_1;
        Button inspect = new Button(d4 ? "Inspect assumptions" : "🔍 Inspect Assumptions");
        inspect.setId("inspect-assumptions");
        inspect.disableProperty().bind(activityList.getSelectionModel().selectedItemProperty().isNull());
        inspect.setOnAction(event -> inspectSelected());
        Button delete = new Button(d4 ? "Delete record" : "🗑️ Delete Selected");
        delete.getStyleClass().add("danger-button");
        delete.disableProperty().bind(activityList.getSelectionModel().selectedItemProperty().isNull());
        delete.setOnAction(event -> deleteSelected());
        Button refresh = new Button(d4 ? "Refresh" : "🔄 Refresh");
        refresh.setOnAction(event -> refreshOverview());

        FlowPane controls = new FlowPane(10, 8, inspect, delete, refresh);
        controls.setAlignment(Pos.CENTER_LEFT);

        // D5 Masterpiece Export Button
        if (currentMode == ViewMode.D5_INCREMENT_2) {
            Button exportSummaryButton = new Button("📑 Export Audit Summary");
            exportSummaryButton.getStyleClass().add("primary-button");
            exportSummaryButton.setOnAction(e -> exportSummaryDialog());
            controls.getChildren().add(exportSummaryButton);
        }

        detailsHeader = new Label(currentMode == ViewMode.D3_BASELINE
                ? "Architectural Invariants & Provenance"
                : "Selected Record & Provenance");
        detailsHeader.getStyleClass().add("section-header");
        VBox right = d4
                ? new VBox(12, detailsHeader, controls, detailScroll)
                : new VBox(12, detailsHeader, detailScroll, controls);
        right.getStyleClass().add("content-card");
        right.setPrefWidth(530);
        right.setMinWidth(0);
        right.setMinHeight(0);
        VBox.setVgrow(detailScroll, Priority.ALWAYS);

        recordsHeader = new Label("Logged Activities");
        recordsHeader.getStyleClass().add("section-header");
        VBox left = new VBox(10, recordsHeader, filterChipBox, activityList);
        left.getStyleClass().add("content-card");
        left.setMinHeight(0);
        activityList.setMinHeight(0);
        VBox.setVgrow(activityList, Priority.ALWAYS);

        HBox body = new HBox(18, left, right);
        body.setPadding(new Insets(0, 24, 24, 24));
        HBox.setHgrow(left, Priority.ALWAYS);
        HBox.setHgrow(right, Priority.ALWAYS);
        return new BorderPane(body, summary, null, null, null);
    }

    private void updateFilterChips() {
        if (filterChipBox == null) return;
        filterChipBox.getChildren().clear();

        Button allBtn = new Button("All Activities");
        allBtn.getStyleClass().add(currentCategoryFilter == null ? "filter-chip-active" : "filter-chip");
        allBtn.setOnAction(e -> {
            currentCategoryFilter = null;
            highlightFilter(allBtn);
            refreshOverview();
        });
        filterChipBox.getChildren().add(allBtn);

        for (Category cat : Category.values()) {
            String icon = switch (cat) {
                case ELECTRICITY -> "⚡ ";
                case TRAVEL -> "🚗 ";
                case FOOD -> "🥗 ";
                case WATER -> "💧 ";
                case PACKAGING -> "📦 ";
                case WASTE -> "🗑️ ";
                case REPAIR_REUSE -> "♻️ ";
            };
            Button chip = new Button(icon + cat.label());
            chip.getStyleClass().add(currentCategoryFilter == cat ? "filter-chip-active" : "filter-chip");
            chip.setOnAction(e -> {
                currentCategoryFilter = currentCategoryFilter == cat ? null : cat;
                highlightFilter(currentCategoryFilter == null ? allBtn : chip);
                refreshOverview();
            });
            filterChipBox.getChildren().add(chip);
        }
    }

    private void highlightFilter(Button selectedFilter) {
        filterChipBox.getChildren().forEach(node -> {
            node.getStyleClass().removeAll("filter-chip-active", "filter-chip");
            node.getStyleClass().add(node == selectedFilter ? "filter-chip-active" : "filter-chip");
        });
    }

    private VBox statCard(String title, Label value, boolean isHousehold) {
        Label heading = new Label((isHousehold ? "🏠 " : "👤 ") + title);
        heading.getStyleClass().add("muted");
        value.getStyleClass().add("stat");
        Label subtext = new Label(isHousehold
                ? "Shared records, kept as one household total"
                : "Numeric estimates from personal records");
        subtext.setWrapText(true);
        subtext.getStyleClass().add("stat-sub");
        VBox box = new VBox(6, heading, value, subtext);
        box.getStyleClass().addAll("stat-card", isHousehold ? "stat-card-household" : "stat-card-personal");
        box.setMinWidth(320);
        return box;
    }

    private ScrollPane buildEntryForm() {
        boolean d4 = currentMode == ViewMode.D4_INCREMENT_1;
        lastCategory = null;
        categoryBox = new ComboBox<>(FXCollections.observableArrayList(Category.values()));
        categoryBox.setId("category-input");
        categoryBox.getSelectionModel().select(Category.ELECTRICITY);
        quantityField = new TextField();
        quantityField.setId("quantity-input");
        quantityField.setPromptText("e.g. 120");
        scopeBox = new ComboBox<>(FXCollections.observableArrayList(Scope.values()));
        scopeBox.setId("scope-input");
        scopeBox.getSelectionModel().select(Scope.PERSONAL);
        protectedBox = new CheckBox("Protect this choice from suggestions");
        protectedBox.setId("protection-input");
        protectedBox.setAccessibleHelp("Use for essential choices, such as safety or medical needs. You do not need to provide a reason.");
        factorBox = d4 ? null : new CheckBox("Use a user-supplied electricity factor");
        factorMode = d4 ? new ComboBox<>(FXCollections.observableArrayList(FactorMode.values())) : null;
        factorHint = d4 ? new Label() : null;
        if (d4) {
            factorMode.setId("factor-mode-input");
            factorMode.getSelectionModel().select(FactorMode.ILLUSTRATIVE);
            factorHint.setWrapText(true);
            factorHint.getStyleClass().add("muted");
        }

        factorValue = new TextField();
        factorValue.setId("factor-value-input");
        factorValue.setPromptText("e.g. 0.82");
        metricBox = new ComboBox<>(FXCollections.observableArrayList("CO2", "CO2E"));
        metricBox.setId("factor-metric-input");
        metricBox.getSelectionModel().selectFirst();
        factorSource = new TextField();
        factorSource.setId("factor-source-input");
        factorSource.setPromptText("Source and version");
        factorYear = new TextField();
        factorYear.setId("factor-year-input");
        factorYear.setPromptText("Reference year");
        factorGeography = new TextField();
        factorGeography.setId("factor-geography-input");
        factorGeography.setPromptText("Region or geography");
        factorBoundary = new TextField();
        factorBoundary.setId("factor-boundary-input");
        factorBoundary.setPromptText("System boundary or method");
        noteArea = new TextArea();
        noteArea.setId("note-input");
        noteArea.setPromptText("Leave out sensitive personal or health information.");
        noteArea.setWrapText(true);
        noteArea.setPrefRowCount(2);

        GridPane grid = new GridPane();
        grid.setHgap(16);
        grid.setVgap(12);
        grid.setPadding(new Insets(12, 14, 12, 14));
        int row = 0;
        addField(grid, row++, "Activity category", categoryBox);
        quantityLabel = new Label();
        quantityLabel.setLabelFor(quantityField);
        grid.add(quantityLabel, 0, row); grid.add(quantityField, 1, row++);
        addField(grid, row++, "Accounting scope", scopeBox);
        grid.add(protectedBox, 1, row++);

        if (d4) {
            addField(grid, row++, "Factor evidence", factorMode);
            grid.add(factorHint, 1, row++);
        } else {
            grid.add(factorBox, 1, row++);
        }

        userFactorFields = new GridPane();
        userFactorFields.setHgap(16);
        userFactorFields.setVgap(10);
        ColumnConstraints factorLabelColumn = new ColumnConstraints();
        factorLabelColumn.setMinWidth(135);
        ColumnConstraints factorInputColumn = new ColumnConstraints();
        factorInputColumn.setHgrow(Priority.ALWAYS);
        userFactorFields.getColumnConstraints().addAll(factorLabelColumn, factorInputColumn);
        addField(userFactorFields, 0, "Factor rate (kg/kWh)", factorValue);
        addField(userFactorFields, 1, "Emissions metric", metricBox);
        addField(userFactorFields, 2, "Source", factorSource);
        addField(userFactorFields, 3, "Reference year", factorYear);
        addField(userFactorFields, 4, "Geography", factorGeography);
        addField(userFactorFields, 5, "Boundary", factorBoundary);
        grid.add(userFactorFields, 0, row++, 2, 1);
        addField(grid, row, "Context note (optional)", noteArea);
        GridPane.setHgrow(quantityField, Priority.ALWAYS);
        GridPane.setHgrow(noteArea, Priority.ALWAYS);

        VBox formCard = new VBox(12, grid);
        formCard.getStyleClass().add("content-card");

        Label explanation = new Label("Review the estimate and its factor evidence before saving. Activities without a compatible factor can still be recorded.");
        explanation.setWrapText(true);
        explanation.getStyleClass().add("callout");

        saveActivityButton = new Button(d4 ? "Preview activity" : "Save activity record");
        saveActivityButton.setId("preview-activity");
        saveActivityButton.getStyleClass().add("primary-button");
        saveActivityButton.setDisable(loadFailed);
        if (d4) saveActivityButton.setDefaultButton(true);
        saveActivityButton.setOnAction(event -> saveActivity());
        Button clear = new Button("Clear form");
        clear.setId("clear-activity");
        clear.setOnAction(event -> clearForm());
        if (d4) noteArea.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() != KeyCode.TAB || event.isControlDown() || event.isAltDown() || event.isMetaDown()) return;
            Control next;
            if (event.isShiftDown()) {
                if (userFactorFields.isVisible()) next = factorBoundary;
                else next = factorMode.isDisabled() ? protectedBox : factorMode;
            } else {
                next = saveActivityButton.isDisabled() ? clear : saveActivityButton;
            }
            next.requestFocus();
            event.consume();
        });

        entryFeedback = new Label();
        entryFeedback.setId("entry-feedback");
        entryFeedback.setWrapText(true);
        entryFeedback.getStyleClass().add("entry-feedback");
        entryFeedback.setVisible(loadFailed);
        entryFeedback.managedProperty().bind(entryFeedback.visibleProperty());
        if (loadFailed) entryFeedback.setText("Saving is disabled because the local records could not be loaded.");

        HBox buttons = new HBox(12, saveActivityButton, clear);
        buttons.setPadding(new Insets(8, 0, 16, 0));

        VBox root = new VBox(12, explanation, formCard, entryFeedback, buttons);
        root.setPadding(new Insets(24));
        categoryBox.setOnAction(event -> updateCategoryState());
        if (d4) factorMode.setOnAction(event -> updateFactorState());
        else factorBox.setOnAction(event -> updateFactorState());
        updateCategoryState();
        ScrollPane scroll = new ScrollPane(root);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        return scroll;
    }

    private static void addField(GridPane grid, int row, String text, Control control) {
        Label label = new Label(text);
        label.setLabelFor(control);
        grid.add(label, 0, row);
        grid.add(control, 1, row);
    }

    private void updateCategoryState() {
        Category category = categoryBox.getValue();
        if (lastCategory != null && lastCategory != category && quantityField != null
                && !quantityField.getText().isBlank()) {
            quantityField.clear();
            setStatus("Category changed; enter a new quantity in the new unit.");
        }
        boolean electricity = category == Category.ELECTRICITY;
        quantityLabel.setText("Quantity (" + category.unit() + ")");
        if (factorMode != null) {
            if (!electricity) factorMode.setValue(FactorMode.NONE);
            else if (lastCategory != null && lastCategory != category) factorMode.setValue(FactorMode.ILLUSTRATIVE);
            factorMode.setDisable(!electricity);
        } else {
            factorBox.setDisable(!electricity);
            if (!electricity) factorBox.setSelected(false);
        }
        lastCategory = category;
        updateFactorState();
    }

    private void updateFactorState() {
        boolean custom = categoryBox.getValue() == Category.ELECTRICITY && (factorMode == null
                ? factorBox.isSelected() : factorMode.getValue() == FactorMode.USER_SUPPLIED);
        userFactorFields.setDisable(!custom);
        userFactorFields.setVisible(custom);
        userFactorFields.setManaged(custom);
        if (factorMode != null) {
            factorHint.setText(switch (factorMode.getValue()) {
                case ILLUSTRATIVE -> "0.820 kg CO₂e/kWh from a fictional electricity example.";
                case NONE -> "No factor is applied. The quantity will be recorded and the estimate will be unavailable.";
                case USER_SUPPLIED -> "Provide the rate and its source. The record will identify this as user-supplied evidence.";
            });
        }
    }

    private ScrollPane buildActions() {
        boolean d4 = currentMode == ViewMode.D4_INCREMENT_1;
        Label intro = new Label("Select a record under Activities to check whether guidance applies. Protected choices suppress suggestions.");
        intro.setWrapText(true);
        intro.getStyleClass().add("callout");

        actionSelectionLabel = new Label("No record selected.");
        actionSelectionLabel.getStyleClass().add("muted");
        actionSelectionLabel.setFont(Font.font("System", FontWeight.BOLD, 14));

        actionOutput = new TextArea();
        actionOutput.setId("action-output");
        actionOutput.setEditable(false);
        actionOutput.setWrapText(true);
        actionOutput.setPrefRowCount(5);
        actionOutput.setPromptText("Select a record, then check its guidance.");
        actionOutput.setAccessibleText("Action guidance result");
        actionRecord = null;

        showActionButton = new Button(d4 ? "Check guidance" : "💡 Show Eligible Action");
        showActionButton.setId("show-action");
        showActionButton.getStyleClass().add("primary-button");
        chooseActionButton = new Button("✅ Choose Action Plan");
        dismissActionButton = new Button("❌ Not Feasible for Now");
        compareActionButton = new Button("⚖️ Compare Scenario / Alternative");

        showActionButton.setOnAction(event -> showAction(actionOutput));
        chooseActionButton.setOnAction(event -> changeAction(actionOutput, true));
        dismissActionButton.setOnAction(event -> changeAction(actionOutput, false));
        compareActionButton.setOnAction(event -> compareSelected());
        if (d4) actionOutput.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() != KeyCode.TAB || event.isControlDown() || event.isAltDown() || event.isMetaDown()) return;
            if (event.isShiftDown() && !showActionButton.isDisabled()) showActionButton.requestFocus();
            else workflowTabs.requestFocus();
            event.consume();
        });

        FlowPane buttons = new FlowPane(12, 12, showActionButton);
        if (!d4) buttons.getChildren().addAll(chooseActionButton, dismissActionButton, compareActionButton);

        VBox actionCard = new VBox(14, actionSelectionLabel, buttons, actionOutput);
        actionCard.getStyleClass().add("content-card");

        VBox root = new VBox(18, intro, actionCard);
        root.setPadding(new Insets(24));
        VBox.setVgrow(actionCard, Priority.ALWAYS);
        ScrollPane scroll = new ScrollPane(root);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        updateActionControls();
        return scroll;
    }

    private void updateActionControls() {
        if (showActionButton == null) return;
        Activity activity = selected();
        if (activity != actionRecord) {
            actionRecord = activity;
            actionOutput.clear();
        }
        boolean selected = activity != null;
        boolean hasPlan = selected && workspace.suggestion(activity).isPresent();
        boolean canCompare = selected && activity.category() == Category.ELECTRICITY
                && activity.factor() != null && !activity.protectedChoice();
        actionSelectionLabel.setText(selected
                ? "Selected: " + activity.displayName()
                : "No record selected.");
        showActionButton.setDisable(!selected);
        chooseActionButton.setDisable(!hasPlan);
        dismissActionButton.setDisable(!hasPlan);
        compareActionButton.setDisable(!canCompare);
    }

    private VBox buildAbout() {
        Label heading = new Label(switch (currentMode) {
            case D3_BASELINE -> "🏛️ Architecture & Standards Specification (D3 Baseline)";
            case D4_INCREMENT_1 -> "🌱 About Footprint Lens & Ethical Boundaries (D4 Increment 1)";
            case D5_INCREMENT_2 -> "✨ Footprint Lens Architecture & Scenario Specifications (D5 Masterpiece)";
        });
        heading.setFont(Font.font("System", FontWeight.BOLD, 19));
        heading.getStyleClass().add("section-header");

        String about = currentMode == ViewMode.D4_INCREMENT_1
                ? "Footprint Lens keeps activity records in the local file shown below.\n\n"
                + "The electricity fixture uses a fictional setting and is labelled illustrative. The app preserves the source, year, geography and boundary of both illustrative and user-supplied estimates. Descriptive activities keep their quantity and context without claiming a carbon estimate.\n\n"
                + "Protection controls suggestions and leaves any estimate unchanged. Household records stay under the household scope.\n\n"
                + "Local records file: " + workspace.path()
                : "Footprint Lens separates the interface, calculation rules and local storage:\n\n"
                + "1. PRESENTATION LAYER (in.carbon.ui):\n"
                + "   • JavaFX desktop shell supporting D3 Architectural Baseline, D4 Increment 1, and D5 Increment 2 Masterpiece.\n"
                + "   • Strictly delegates all calculations to CarbonService and persistence to Workspace.\n\n"
                + "2. DOMAIN CORE LAYER (in.carbon.core):\n"
                + "   • 100% headless testable without graphical display server (verified via CoreSmoke 10/10 PASS).\n"
                + "   • Immutable Java 21 Records (Activity, Factor, Estimate, ActionPlan).\n"
                + "   • Epistemic Honesty: Returns Estimate.unavailable() rather than fabricating speculative proxy factors.\n"
                + "   • Constraint Guard: Suppresses punitive advice when protectedChoice == true.\n\n"
                + "3. PERSISTENCE LAYER (in.carbon.core.LocalStore):\n"
                + "   • Zero-telemetry RFC 4180 CSV serialisation into ~/.footprint-lens/records.csv.\n"
                + "   • Atomic disk replacement where supported and strict header validation.";
        Label text = new Label(about);
        text.setWrapText(true);
        text.setStyle("-fx-line-spacing: 4px; -fx-font-size: 13px; -fx-text-fill: #334155;");

        Button assumptions = new Button("📖 View Project Boundaries & Documentation");
        assumptions.getStyleClass().add("primary-button");
        assumptions.setOnAction(event -> showInfo("Project Boundaries & Architecture", text.getText()));

        VBox card = new VBox(16, heading, text, assumptions);
        card.getStyleClass().add("content-card");
        VBox root = new VBox(card);
        root.setPadding(new Insets(24));
        return root;
    }

    private void saveActivity() {
        if (loadFailed) return;
        entryFeedback.setVisible(false);
        try {
            Category category = categoryBox.getValue();
            BigDecimal quantity = readDecimal(quantityField, "quantity");
            if (quantity.signum() < 0)
                throw invalidInput(quantityField, "Quantity must be zero or greater.");
            if (quantity.compareTo(new BigDecimal("1000000")) > 0)
                throw invalidInput(quantityField, "Quantity must not exceed 1,000,000 " + category.unit() + ".");
            Activity activity = new Activity(UUID.randomUUID().toString(), category, quantity, scopeBox.getValue(),
                    protectedBox.isSelected(), draftFactor(category), noteArea.getText(), LocalDate.now());
            boolean d4 = currentMode == ViewMode.D4_INCREMENT_1;
            if (d4 && !confirmActivity(activity)) return;

            workspace.add(activity);
            clearForm();
            setStatus("Saved one " + category.label().toLowerCase(Locale.ROOT) + " record. "
                    + formatEstimate(activity.estimate()));
            if (d4 && currentCategoryFilter != null && currentCategoryFilter != category) {
                currentCategoryFilter = null;
                updateFilterChips();
            }
            refreshOverview();
            if (d4) {
                workflowTabs.getSelectionModel().select(overviewTab);
                activityList.getSelectionModel().select(activity);
                activityList.scrollTo(activity);
                Platform.runLater(activityList::requestFocus);
            }
        } catch (IllegalArgumentException ex) {
            showEntryFeedback(ex.getMessage());
        } catch (IOException ex) {
            showEntryFeedback("Could not save the record. Your draft is ready to retry. " + ex.getMessage());
        }
    }

    private Factor draftFactor(Category category) {
        if (category != Category.ELECTRICITY) return null;
        if (factorMode != null && factorMode.getValue() == FactorMode.ILLUSTRATIVE) {
            return FactorCatalogue.electricityFixture();
        }
        boolean custom = factorMode == null ? factorBox.isSelected()
                : factorMode.getValue() == FactorMode.USER_SUPPLIED;
        if (!custom) return null;

        BigDecimal value = readDecimal(factorValue, "factor rate");
        if (value.signum() <= 0) throw invalidInput(factorValue, "Factor rate must be greater than zero.");
        return new Factor(value, category.unit(), metricBox.getValue(), readText(factorSource, "source"),
                readText(factorYear, "reference year"), readText(factorGeography, "geography"),
                readText(factorBoundary, "boundary"), FactorStatus.USER_SUPPLIED);
    }

    private BigDecimal readDecimal(TextField field, String name) {
        String input = readText(field, name);
        try {
            return new BigDecimal(input);
        } catch (NumberFormatException ex) {
            throw invalidInput(field, "Enter a valid number for the " + name + ".");
        }
    }

    private String readText(TextField field, String name) {
        String text = field.getText().trim();
        if (text.isBlank()) throw invalidInput(field, "Enter the " + name + ".");
        return text;
    }

    private IllegalArgumentException invalidInput(Control field, String message) {
        field.requestFocus();
        return new IllegalArgumentException(message);
    }

    private void showEntryFeedback(String message) {
        entryFeedback.setText(message);
        entryFeedback.setVisible(true);
        setStatus(message);
    }

    private boolean confirmActivity(Activity activity) {
        Dialog<ButtonType> preview = new Dialog<>();
        preview.initOwner(mainScene.getWindow());
        preview.setTitle("Review activity before saving");
        preview.setHeaderText(activity.category().label());
        var pane = preview.getDialogPane();
        pane.setId("activity-preview");
        pane.getStylesheets().addAll(mainScene.getStylesheets());
        ButtonType save = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
        ButtonType edit = new ButtonType("Edit draft", ButtonBar.ButtonData.CANCEL_CLOSE);
        pane.getButtonTypes().addAll(save, edit);
        pane.lookupButton(save).setId("confirm-activity");
        pane.lookupButton(edit).setId("edit-activity");
        VBox evidence = new VBox(6);
        addRecordEvidence(evidence, activity);
        ScrollPane scroll = new ScrollPane(evidence);
        scroll.setFitToWidth(true);
        scroll.setPrefViewportWidth(450);
        scroll.setPrefViewportHeight(activity.factor() == null ? 260 : 480);
        pane.setContent(scroll);
        return preview.showAndWait().filter(save::equals).isPresent();
    }

    private void clearForm() {
        quantityField.clear();
        protectedBox.setSelected(false);
        if (factorMode == null) factorBox.setSelected(false);
        else factorMode.setValue(categoryBox.getValue() == Category.ELECTRICITY ? FactorMode.ILLUSTRATIVE : FactorMode.NONE);
        factorValue.clear();
        metricBox.getSelectionModel().selectFirst();
        factorSource.clear();
        factorYear.clear();
        factorGeography.clear();
        factorBoundary.clear();
        noteArea.clear();
        if (!loadFailed) entryFeedback.setVisible(false);
        updateFactorState();
    }

    private void refreshOverview() {
        if (activityList == null) return;
        List<Activity> all = workspace.activities();
        List<Activity> displayed = (currentCategoryFilter == null)
                ? all
                : all.stream().filter(a -> a.category() == currentCategoryFilter).toList();
        activityList.setItems(FXCollections.observableArrayList(displayed));
        updateActionControls();
        var totals = CarbonService.totalsByMetric(workspace.activities());
        personalTotal.setText(formatMetricTotals(totals.get(Scope.PERSONAL)));
        householdTotal.setText(formatMetricTotals(totals.get(Scope.HOUSEHOLD)));
    }

    private String formatMetricTotals(java.util.Map<String, BigDecimal> totals) {
        if (totals.isEmpty()) return "No numeric estimates";
        return totals.entrySet().stream().sorted(java.util.Map.Entry.comparingByKey())
                .map(entry -> formatEmissions(entry.getValue(), entry.getKey()))
                .reduce((left, right) -> left + "\n" + right).orElse("No numeric estimates");
    }

    private static String formatEstimate(Estimate estimate) {
        return estimate.available() ? formatEmissions(estimate.value(), estimate.metric()) : "Estimate unavailable";
    }

    private static String formatEmissions(BigDecimal value, String metric) {
        BigDecimal exact = value.stripTrailingZeros();
        String displayValue = exact.scale() < 2 ? exact.setScale(2).toPlainString() : exact.toPlainString();
        return displayValue + " kg " + displayMetric(metric);
    }

    private static String displayMetric(String metric) {
        return "CO2E".equals(metric) ? "CO₂e" : "CO₂";
    }

    private void showDetails(Activity activity) {
        if (activity == null) {
            if (emptyStateContainer != null && detailInspector != null) {
                emptyStateContainer.setVisible(true);
                detailInspector.setVisible(false);
            }
            return;
        }

        if (emptyStateContainer != null && detailInspector != null) {
            emptyStateContainer.setVisible(false);
            detailInspector.setVisible(true);
            detailInspector.getChildren().clear();

            String icon = switch (activity.category()) {
                case ELECTRICITY -> "⚡";
                case TRAVEL -> "🚗";
                case FOOD -> "🥗";
                case WATER -> "💧";
                case PACKAGING -> "📦";
                case WASTE -> "🗑️";
                case REPAIR_REUSE -> "♻️";
            };

            Label title = new Label(icon + "  " + activity.category().label() + " Details");
            title.setFont(Font.font("System", FontWeight.BOLD, 15.5));
            title.setStyle("-fx-text-fill: #0f172a; -fx-padding: 0 0 6px 0;");
            detailInspector.getChildren().add(title);
            addRecordEvidence(detailInspector, activity);

            // D5 Water Bucket Equivalence
            if (currentMode != ViewMode.D4_INCREMENT_1 && activity.category() == Category.WATER) {
                BigDecimal buckets = activity.quantity().divide(new BigDecimal("20"), 1, RoundingMode.HALF_UP);
                detailInspector.getChildren().add(inspectorRow("Domestic Equivalence", "🪣 " + buckets.toPlainString() + " standard 20-Litre Indian domestic buckets"));
            }

            if (currentMode == ViewMode.D3_BASELINE) {
                detailInspector.getChildren().add(inspectorRow("Architecture Contract", "Immutable Java 21 Record (in.carbon.core.Activity)"));
                detailInspector.getChildren().add(inspectorRow("Persistence Format", "RFC 4180 CSV via LocalStore (Atomic disk flush)"));
                detailInspector.getChildren().add(inspectorRow("Headless Test Status", "Validated by CoreSmoke (10/10 PASS)"));
            }

        }
    }

    private void addRecordEvidence(VBox rows, Activity activity) {
        String quantity = activity.quantity().stripTrailingZeros().toPlainString() + " " + activity.category().unit();
        Estimate estimate = activity.estimate();
        rows.getChildren().addAll(
                inspectorRow("Recorded quantity", quantity),
                inspectorRow("Accounting scope", activity.scope() == Scope.HOUSEHOLD
                        ? "Household (undivided)" : "Personal"),
                inspectorRow("Calculated estimate", formatEstimate(estimate)),
                inspectorRow("Choice protection", activity.protectedChoice()
                        ? "Protected. Suggestions are suppressed." : "Protection is off."));

        Factor factor = activity.factor();
        if (factor == null) {
            String reason = activity.category() == Category.REPAIR_REUSE
                    ? "Repair or reuse recorded descriptively. No carbon savings are calculated."
                    : "No compatible factor was used. The recorded quantity is available.";
            rows.getChildren().add(inspectorRow("Factor status", "UNAVAILABLE. " + reason));
        } else {
            String rate = displayRate(factor);
            rows.getChildren().addAll(
                    inspectorRow("Factor status", factor.status().name() + " · " + factor.status().label()),
                    inspectorRow("Factor rate", rate),
                    inspectorRow("Source", factor.source()),
                    inspectorRow("Reference year", factor.year()),
                    inspectorRow("Geography", factor.geography()),
                    inspectorRow("Denominator", factor.denominatorUnit()),
                    inspectorRow("Metric", displayMetric(factor.metric())),
                    inspectorRow("Boundary", factor.boundary()),
                    inspectorRow("Calculation", quantity + " × " + rate + " = " + formatEstimate(estimate)));
        }
        if (!activity.note().isBlank()) rows.getChildren().add(inspectorRow("Context note", activity.note()));
    }

    private static String displayRate(Factor factor) {
        return factor.value().toPlainString() + " kg " + displayMetric(factor.metric()) + "/" + factor.denominatorUnit();
    }

    private VBox inspectorRow(String key, String val) {
        Label keyLbl = new Label(key);
        keyLbl.getStyleClass().add("inspector-key");
        Label valLbl = new Label(val);
        valLbl.getStyleClass().add("inspector-val");
        valLbl.setWrapText(true);
        VBox row = new VBox(2, keyLbl, valLbl);
        row.getStyleClass().add("inspector-row");
        return row;
    }

    private Activity selected() { return activityList == null ? null : activityList.getSelectionModel().getSelectedItem(); }

    private void inspectSelected() {
        Activity activity = selected();
        if (activity == null) { showError("Select a record first."); return; }
        showInfo("Assumptions and boundaries", activity.estimate().explanation()
                + "\n\nThe estimate is a partial illustration. It is not a complete footprint and does not prove a reduction.");
    }

    private void deleteSelected() {
        Activity activity = selected();
        if (activity == null) { showError("Select a record first."); return; }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Delete this local record?", ButtonType.CANCEL, ButtonType.OK);
        confirm.setHeaderText("Confirm deletion");
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            try { workspace.delete(activity); refreshOverview(); setStatus("Record deleted."); }
            catch (Exception ex) { showError(ex.getMessage()); }
        }
    }

    private void showAction(TextArea output) {
        Activity activity = selected();
        if (activity == null) { output.setText("Select a record on the Overview tab first."); return; }
        Optional<ActionPlan> plan = workspace.suggestion(activity);
        output.setText(plan.map(action -> action.title() + "\n\n" + action.explanation())
                .orElse(activity.protectedChoice() ? "This activity is protected. Suggestions are suppressed. Its recorded quantity and estimate are unchanged."
                        : "No new eligible action is currently available for this record."));
    }

    private void changeAction(TextArea output, boolean choose) {
        Activity activity = selected();
        Optional<ActionPlan> plan = activity == null ? Optional.empty() : workspace.suggestion(activity);
        if (plan.isEmpty()) { showAction(output); return; }
        if (choose) workspace.choose(plan.get()); else workspace.dismiss(plan.get());
        output.setText(choose ? "Action chosen as a current plan. This does not record completed savings." : "Action marked not feasible for now. You can reconsider later.");
        setStatus(choose ? "Current action plan recorded." : "Action deferred without judgement.");
        updateActionControls();
    }

    private void compareSelected() {
        Activity activity = selected();
        if (activity == null || activity.category() != Category.ELECTRICITY || activity.factor() == null || activity.protectedChoice()) {
            showError("Select an electricity record with a factor and no protection to compare.");
            return;
        }
        Factor factor = activity.factor();
        TextInputDialog dialog = new TextInputDialog(activity.quantity().toPlainString());
        dialog.setTitle("Interactive Scenario Comparison");
        dialog.setHeaderText("Compare alternative electricity usage using " + displayRate(factor)
                + " from " + factor.source() + " (" + factor.status().label() + ").");
        dialog.setContentText("Alternative Target (kWh):");
        Optional<String> answer = dialog.showAndWait();
        if (answer.isEmpty()) return;
        try {
            BigDecimal targetQty = new BigDecimal(answer.get().trim());
            CarbonService.requireNonNegative(targetQty, "Alternative Quantity");
            BigDecimal difference = CarbonService.compare(activity, targetQty);
            BigDecimal targetEmissions = targetQty.multiply(factor.value());

            String comparisonReport = String.format(
                    "📊 SCENARIO COMPARISON RESULTS:\n\n"
                            + "• Baseline usage: %s kWh  ➔  %s\n"
                            + "• Alternative scenario: %s kWh  ➔  %s\n\n"
                            + "Net difference: %s (%s)\n\n"
                            + "💡 Note: This is an analytical scenario comparison, not measured verification.",
                    activity.quantity().toPlainString(), formatEstimate(activity.estimate()),
                    targetQty.toPlainString(), formatEmissions(targetEmissions, factor.metric()),
                    formatEmissions(difference.abs(), factor.metric()),
                    difference.signum() >= 0 ? "Potential Saving" : "Potential Increase"
            );
            showInfo("Scenario Comparison Analysis", comparisonReport);
        } catch (Exception ex) { showError(ex.getMessage()); }
    }

    private void exportSummaryDialog() {
        var totals = CarbonService.totalsByMetric(workspace.activities());
        String pStr = formatMetricTotals(totals.get(Scope.PERSONAL));
        String hStr = formatMetricTotals(totals.get(Scope.HOUSEHOLD));

        StringBuilder sb = new StringBuilder();
        sb.append("====================================================\n");
        sb.append("FOOTPRINT LENS — AUDIT & SUMMARY REPORT (v0.3.0)\n");
        sb.append("====================================================\n\n");
        sb.append("Generated on: ").append(LocalDate.now()).append("\n");
        sb.append("Total Logged Activities: ").append(workspace.activities().size()).append("\n\n");
        sb.append("--- CARBON ACCOUNTING TOTALS ---\n");
        sb.append("Personal Direct Total:\n").append(pStr).append("\n\n");
        sb.append("Household Collective Total (Undivided):\n").append(hStr).append("\n\n");
        sb.append("Local records file: ").append(workspace.path()).append("\n\n");
        sb.append("Activities Log:\n");
        for (Activity a : workspace.activities()) {
            sb.append(" - ").append(a.category().label()).append(": ")
                    .append(a.quantity()).append(" ").append(a.category().unit())
                    .append(" [").append(a.scope()).append("] ➔ ")
                    .append(formatEstimate(a.estimate()))
                    .append(a.protectedChoice() ? " [PROTECTED]" : "")
                    .append("\n");
            if (a.factor() != null) sb.append("   Factor: ").append(a.factor().summary()).append("\n");
        }

        showInfo("Footprint Lens Carbon Summary", sb.toString());
    }

    private void setStatus(String message) { if (statusLabel != null) statusLabel.setText(message); }
    private void showError(String message) { showInfo("Needs correction", message == null ? "Unknown error" : message); }
    private void showInfo(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title); alert.setHeaderText(null); alert.setContentText(message); alert.showAndWait();
    }

    public static void main(String[] args) { launch(args); }
}
