package in.carbon.ui;

import in.carbon.core.ActionDecision;
import in.carbon.core.Activity;
import in.carbon.core.AuditExport;
import in.carbon.core.CarbonService;
import in.carbon.core.Category;
import in.carbon.core.MonthlyCategoryTotal;
import in.carbon.core.OwnDataView;
import in.carbon.core.ScenarioComparison;
import in.carbon.core.Scope;
import in.carbon.core.Workspace;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.value.ObservableValue;
import javafx.collections.FXCollections;
import javafx.geometry.Bounds;
import javafx.geometry.Insets;
import javafx.geometry.VPos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Slider;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Path;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.ResourceBundle;
import java.util.function.Supplier;

/** The release review, with read-only scenario and own-use projections scoped to the selected rows. */
final class D6ReviewPane extends ScrollPane {
    private static final String BUNDLE = "in.carbon.ui.D6Messages";
    private static final YearMonth EARLIEST_MONTH = YearMonth.of(0, 1);
    private static final YearMonth LATEST_MONTH = YearMonth.of(9999, 12);
    private final Stage owner;
    private final Workspace workspace;
    private final Supplier<List<Activity>> visibleActivities;
    private final ObservableValue<Locale> locale;
    private final TextField month = new TextField(YearMonth.now().toString());
    private final ComboBox<Scope> scope = new ComboBox<>(FXCollections.observableArrayList(Scope.values()));
    private final FlowPane overview = wrapping();
    private final ListView<String> totals = new ListView<>();
    private final ListView<Activity> records = new ListView<>();
    private final TextField alternative = numericInput("d6-alternative");
    private final Slider alternativeSlider = new Slider(0, 1, 0);
    private final TextField ownInput = numericInput("d6-own-input");
    private final Label periodStatus = output("d6-period-status");
    private final Label comparisonSelection = output("d6-comparison-selection");
    private final Label assumptions = output("d6-assumptions");
    private final Label baseline = output("d6-baseline");
    private final Label alternate = output("d6-alternate");
    private final Label difference = output("d6-difference");
    private final Label ownOutput = output("d6-own-output");
    private final Label sharedOutput = output("d6-own-shared");
    private final Label exportStatus = output("d6-export-status");
    private final Label challengeOutput = output("d6-challenge");
    private final Label decisionOutput = output("d6-decision");
    private final OwnDataView ownData = new OwnDataView();
    private final Button compare;
    private final Button grant;
    private final Button revoke;
    private final Button export;
    private final Button choose;
    private final Button defer;
    private final Button notFeasible;
    private final Button previousMonth;
    private final Button nextMonth;
    private YearMonth selectedMonth;
    private ScenarioComparison currentComparison;
    private String compareMessage;
    private String ownMessage;
    private String exportMessage;
    private boolean configuringSlider;

    D6ReviewPane(Stage owner, Workspace workspace, Supplier<List<Activity>> visibleActivities,
                 ObservableValue<Locale> locale) {
        this.owner = owner;
        this.workspace = workspace;
        this.visibleActivities = visibleActivities;
        this.locale = locale;
        setFitToWidth(true);
        setId("d6-review-scroll");

        month.setId("d6-month");
        month.setPrefColumnCount(9);
        scope.setId("d6-scope");
        scope.setValue(Scope.HOUSEHOLD);
        scope.setCellFactory(list -> scopeCell());
        scope.setButtonCell(scopeCell());
        totals.setId("d6-totals");
        totals.setPrefHeight(144);
        totals.setPlaceholder(label("groups.empty"));
        totals.setCellFactory(list -> new ListCell<>() {
            {
                setWrapText(true);
                maxWidthProperty().bind(Bindings.max(0, list.widthProperty().subtract(26)));
            }

            @Override
            protected void updateItem(String value, boolean empty) {
                super.updateItem(value, empty);
                setText(empty ? null : value);
            }
        });
        records.setId("d6-records");
        records.setPrefHeight(137);
        records.setPlaceholder(label("records.empty"));
        records.setCellFactory(list -> new ListCell<>() {
            {
                setWrapText(true);
                maxWidthProperty().bind(Bindings.max(0, list.widthProperty().subtract(26)));
            }

            @Override
            protected void updateItem(Activity value, boolean empty) {
                super.updateItem(value, empty);
                setText(empty || value == null ? null : recordText(value));
            }
        });

        compare = button("compare.run", "d6-compare", this::compareSelected);
        grant = button("own.grant", "d6-grant", this::grantOwnUse);
        revoke = button("own.revoke", "d6-revoke", this::clearOwnUse);
        export = button("export.review", "d6-export", this::reviewExport);
        alternativeSlider.setId("d6-alternative-slider");
        alternativeSlider.setBlockIncrement(1);
        alternativeSlider.setPrefWidth(340);
        choose = button("coaching.choose", "d6-choose", () -> decide(ActionDecision.CHOSEN));
        defer = button("coaching.defer", "d6-defer", () -> decide(ActionDecision.DEFERRED));
        notFeasible = button("coaching.notfeasible", "d6-not-feasible", () -> decide(ActionDecision.NOT_FEASIBLE));
        previousMonth = button("month.previous", "d6-previous-month", () -> changeMonth(-1));
        nextMonth = button("month.next", "d6-next-month", () -> changeMonth(1));
        Button currentMonth = button("month.current", "d6-current-month", () -> month.setText(YearMonth.now().toString()));

        Label recordHeading = heading("records");
        recordHeading.setLabelFor(records);
        Label totalsHeading = heading("groups");
        totalsHeading.setLabelFor(totals);
        Label comparisonHeading = heading("compare");
        comparisonHeading.setId("d6-comparison-heading");
        Label ownHeading = heading("own");
        Label coachingHeading = heading("coaching");
        Label exportHeading = heading("export");
        VBox navigation = card(heading("nav.heading"), wrapping(
                button("nav.records", "d6-jump-records", () -> jump(recordHeading, records)),
                button("nav.compare", "d6-jump-compare", () -> jump(comparisonHeading, alternative)),
                button("nav.own", "d6-jump-own", () -> jump(ownHeading, ownInput)),
                button("nav.coaching", "d6-jump-coaching", () -> jump(coachingHeading, choose)),
                button("nav.export", "d6-jump-export", () -> jump(exportHeading, export))));
        VBox summary = card(heading("period"), wrapping(field("month", month), field("scope", scope)),
                wrapping(previousMonth, currentMonth, nextMonth),
                periodStatus, overview, label("session.help"), totalsHeading, label("partial"), totals, recordHeading, records);
        VBox comparison = card(comparisonHeading, comparisonSelection, label("compare.help"),
                wrapping(field("alternative", alternative), compare),
                field("compare.slider", alternativeSlider), assumptions,
                wrapping(measure("compare.base", baseline), measure("compare.alt", alternate), measure("compare.delta", difference)),
                label("compare.preview"));
        VBox own = card(ownHeading, label("own.help"), sharedOutput,
                field("own.input", ownInput), wrapping(grant, revoke), ownOutput);
        VBox coaching = card(coachingHeading, label("coaching.help"), challengeOutput,
                wrapping(choose, defer, notFeasible), decisionOutput);
        VBox exporting = card(exportHeading, label("export.help"), export, exportStatus);
        navigation.getStyleClass().add("review-nav");
        VBox content = new VBox(13, navigation, summary, comparison, own, coaching, exporting);
        content.setPadding(new Insets(18));
        setContent(content);

        month.textProperty().addListener((obs, old, value) -> refresh());
        scope.valueProperty().addListener((obs, old, value) -> refresh());
        records.getSelectionModel().selectedItemProperty().addListener((obs, old, value) -> resetSelection());
        alternative.textProperty().addListener((obs, old, value) -> {
            currentComparison = null;
            compareMessage = null;
            renderComparison();
        });
        alternativeSlider.valueProperty().addListener((obs, old, value) -> {
            if (!configuringSlider && !alternativeSlider.isDisabled()) {
                alternative.setText(decimal(BigDecimal.valueOf(value.doubleValue()).setScale(2, RoundingMode.HALF_UP)));
                compareSelected();
            }
        });
        locale.addListener((obs, old, value) -> {
            records.refresh();
            renderPeriod();
            renderSelection();
        });
        refresh();
    }

    void focusFilters() {
        setVvalue(getVmin());
        month.requestFocus();
    }

    private void changeMonth(int step) {
        if (selectedMonth != null) {
            YearMonth target = selectedMonth.plusMonths(step);
            if (!target.isBefore(EARLIEST_MONTH) && !target.isAfter(LATEST_MONTH)) {
                month.setText(target.toString());
            }
        }
    }

    private void jump(Label heading, Node action) {
        (action.isDisabled() ? heading : action).requestFocus();
        Platform.runLater(() -> {
            applyCss();
            layout();
            Node content = getContent();
            Bounds target = content.sceneToLocal(heading.localToScene(heading.getBoundsInLocal()));
            double travel = content.getLayoutBounds().getHeight() - getViewportBounds().getHeight();
            if (travel > 0) {
                double fraction = Math.clamp((target.getMinY() - 12) / travel, 0, 1);
                setVvalue(getVmin() + (getVmax() - getVmin()) * fraction);
            }
        });
    }

    void refresh() {
        clearOwnUse();
        exportMessage = null;
        String text = month.getText().strip();
        selectedMonth = parseMonth(text);
        records.getItems().setAll(selectedMonth == null ? List.of() : visibleActivities.get().stream()
                .filter(activity -> activity.scope() == scope.getValue()
                        && selectedMonth.equals(YearMonth.from(activity.recordedOn())))
                .toList());
        records.getSelectionModel().selectFirst();
        resetSelection();
        renderPeriod();
    }

    private void renderPeriod() {
        previousMonth.setDisable(selectedMonth == null || selectedMonth.equals(EARLIEST_MONTH));
        nextMonth.setDisable(selectedMonth == null || selectedMonth.equals(LATEST_MONTH));
        overview.getChildren().clear();
        if (selectedMonth == null) {
            totals.getItems().clear();
            periodStatus.setText(text("month.help"));
        } else {
            var rows = CarbonService.monthlyReview(visibleActivities.get(), selectedMonth, scope.getValue());
            totals.getItems().setAll(rows.stream().map(this::summaryRow).toList());
            if (!rows.isEmpty()) renderSnapshot(rows);
            periodStatus.setText(selectedMonth + " · " + text("scope." + scope.getValue().name())
                    + " · " + records.getItems().size() + " " + text("count"));
        }
        export.setDisable(records.getItems().isEmpty());
        exportStatus.setText(exportMessage == null ? "" : text(exportMessage));
    }

    /** Display independent metrics. An absent metric is never silently converted to zero. */
    private void renderSnapshot(List<MonthlyCategoryTotal> rows) {
        Map<String, BigDecimal> masses = new java.util.TreeMap<>();
        int count = 0;
        int missing = 0;
        for (var row : rows) {
            row.estimatesByMetric().forEach((key, kg) -> masses.merge(key, kg, BigDecimal::add));
            count += row.recordCount();
            missing += row.unavailableCount();
        }
        for (var entry : masses.entrySet()) {
            String key = entry.getKey();
            BigDecimal kg = entry.getValue();
            String value = kg.signum() > 0 && kg.compareTo(new BigDecimal("0.005")) < 0
                    ? "<0.01" : rounded(kg);
            snapshotTile("d6-mass-" + key, text("snapshot.known") + " " + metric(key), value + " kg");
        }
        VBox coverage = snapshotTile("d6-coverage", text("snapshot.coverage"), (count - missing) + " / " + count);
        var bar = new javafx.scene.control.ProgressBar((double) (count - missing) / count);
        bar.setMaxWidth(Double.MAX_VALUE);
        bar.setAccessibleText(text("snapshot.coverage") + " " + (count - missing) + " / " + count);
        coverage.getChildren().add(bar);
    }

    private VBox snapshotTile(String id, String caption, String value) {
        Label name = new Label(caption);
        Label result = new Label(value);
        result.setId(id);
        result.getStyleClass().add("snapshot-value");
        result.setAccessibleText(caption + " " + value);
        VBox tile = new VBox(4, name, result);
        tile.setMinWidth(210);
        tile.prefWidthProperty().bind(overview.widthProperty().subtract(24).divide(3));
        name.setWrapText(true);
        result.setWrapText(true);
        tile.getStyleClass().add("snapshot");
        if (id.equals("d6-mass-CO2E")) tile.getStyleClass().add("equivalent-tile");
        if (id.equals("d6-coverage")) tile.getStyleClass().add("coverage-tile");
        overview.getChildren().add(tile);
        return tile;
    }

    private void resetSelection() {
        clearOwnUse();
        currentComparison = null;
        compareMessage = null;
        alternative.clear();
        configuringSlider = true;
        try {
            Activity record = selected();
            double quantity = record == null ? 0 : record.quantity().doubleValue();
            alternativeSlider.setMax(Math.min(1_000_000, Math.max(1, quantity * 2)));
            alternativeSlider.setValue(quantity);
        } finally {
            configuringSlider = false;
        }
        renderSelection();
    }

    private void renderSelection() {
        renderComparison();
        renderOwnUse();
        renderChallenge();
    }

    private Activity selected() {
        return records.getSelectionModel().getSelectedItem();
    }

    private void compareSelected() {
        try {
            currentComparison = CarbonService.compareScenario(selected(), readNumber(alternative));
            compareMessage = null;
        } catch (IllegalArgumentException invalid) {
            currentComparison = null;
            compareMessage = "compare.invalid";
            alternative.requestFocus();
        }
        renderComparison();
    }

    private void renderComparison() {
        Activity selected = selected();
        comparisonSelection.setText(selected == null ? text("compare.none") : text("compare.selected") + " · "
                + recordText(selected));
        boolean protectedRecord = selected != null && selected.protectedChoice();
        boolean canCompare = selected != null && !protectedRecord && selected.factor() != null;
        compare.setDisable(!canCompare);
        alternative.setDisable(!canCompare);
        alternativeSlider.setDisable(!canCompare);
        if (canCompare) {
            var factor = selected.factor();
            String tariff = selected.tariffInrPerKwh() == null ? text("unavailable")
                    : "INR " + decimal(selected.tariffInrPerKwh()) + "/kWh";
            assumptions.setText(text("compare.assumptions") + " · " + decimal(factor.value()) + " kg "
                    + metric(factor.metric()) + "/" + factor.denominatorUnit() + " · "
                    + factor.source() + " (" + factor.year() + "), " + factor.geography() + " · "
                    + factor.boundary() + " · " + tariff
                    + (compareMessage == null ? "" : "\n" + text(compareMessage)));
        } else {
            assumptions.setText(text(protectedRecord ? "compare.protected" : "compare.missing"));
        }
        if (currentComparison == null) {
            baseline.setText("—");
            alternate.setText("—");
            difference.setText("—");
            return;
        }
        ScenarioComparison result = currentComparison;
        String unit = " " + result.baseline().category().unit();
        String metric = " kg " + metric(result.baselineEstimate().metric());
        baseline.setText(decimal(result.baseline().quantity()) + unit + "\n"
                + rounded(result.baselineEstimate().value()) + metric + "\n" + cost(result.baselineCostInr()));
        alternate.setText(decimal(result.alternativeQuantity()) + unit + "\n"
                + rounded(result.alternativeEstimate().value()) + metric + "\n" + cost(result.alternativeCostInr()));
        difference.setText(decimal(result.baseline().quantity().subtract(result.alternativeQuantity())) + unit + "\n"
                + rounded(result.emissionsDifference()) + metric + "\n" + cost(result.costDifferenceInr()));
    }

    private void grantOwnUse() {
        try {
            ownData.grant(selected(), readNumber(ownInput));
            ownMessage = null;
        } catch (IllegalArgumentException invalid) {
            ownData.revoke();
            ownMessage = "own.invalid";
            ownInput.requestFocus();
        }
        renderOwnUse();
    }

    void clearOwnUse() {
        ownData.revoke();
        ownMessage = null;
        ownInput.clear();
        renderOwnUse();
    }

    private void renderOwnUse() {
        Activity record = selected();
        boolean eligible = record != null && record.scope() == Scope.HOUSEHOLD
                && (record.category() == Category.ELECTRICITY || record.category() == Category.WATER);
        ownInput.setDisable(!eligible);
        grant.setDisable(!eligible);
        revoke.setDisable(ownData.current().isEmpty());
        sharedOutput.setText(eligible ? text("own.shared") + " · " + decimal(record.quantity()) + " " + record.category().unit() : "");
        ownOutput.setText(ownData.current().map(reading -> text("own.shown") + " · "
                + decimal(reading.quantity()) + " " + reading.unit())
                .orElseGet(() -> text(ownMessage == null ? "own.hidden" : ownMessage)));
    }

    private void renderChallenge() {
        Activity record = selected();
        boolean protectedRecord = record != null && record.protectedChoice();
        var candidate = challenge();
        var decision = candidate.flatMap(plan -> workspace.actionDecision(plan.activityId()));
        challengeOutput.setText(candidate.flatMap(plan -> visibleActivities.get().stream()
                        .filter(item -> item.id().equals(plan.activityId())).findFirst())
                .map(item -> categoryText(item.category()) + " · " + text("coaching." + item.category().name()))
                .orElseGet(() -> text(protectedRecord ? "coaching.protected" : "coaching.none")));
        decisionOutput.setText(decision.map(action -> text("coaching." + action.name())).orElse(""));
        boolean disabled = candidate.isEmpty() || decision.isPresent();
        choose.setDisable(disabled);
        defer.setDisable(disabled);
        notFeasible.setDisable(disabled);
    }

    private Optional<in.carbon.core.ActionPlan> challenge() {
        Activity record = selected();
        if (selectedMonth == null || (record != null && record.protectedChoice())) {
            return Optional.empty();
        }
        return CarbonService.monthlyChallenge(visibleActivities.get(), selectedMonth, scope.getValue());
    }

    private void decide(ActionDecision action) {
        challenge().ifPresent(plan -> workspace.recordDecision(plan, action));
        renderChallenge();
    }

    private void reviewExport() {
        if (selectedMonth == null || records.getItems().isEmpty()) {
            return;
        }
        AuditExport.Snapshot snapshot = AuditExport.prepare(visibleActivities.get(), selectedMonth, scope.getValue());
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.initOwner(owner);
        dialog.setTitle(text("export.review"));
        dialog.setHeaderText(snapshot.month() + " · " + text("scope." + snapshot.scope().name())
                + " · " + snapshot.count() + " " + text("count"));
        var pane = dialog.getDialogPane();
        pane.setId("d6-export-dialog");
        DesktopViewOptions.copyTo(pane, owner.getScene());
        TextField destination = new TextField(Path.of(System.getProperty("user.home"),
                "footprint-lens-" + snapshot.month() + "-" + snapshot.scope().name().toLowerCase(Locale.ROOT) + ".csv").toString());
        destination.setId("d6-export-path");
        destination.setPrefColumnCount(33);
        Button browse = button("export.browse", "d6-export-browse", () -> browse(destination));
        Label disclosure = label("export.help");
        disclosure.setId("d6-export-disclosure");
        disclosure.setPrefWidth(410);
        disclosure.setMaxWidth(410);
        disclosure.setMinHeight(Region.USE_PREF_SIZE);
        VBox content = new VBox(8, disclosure, field("export.path", destination), browse);
        content.setPrefWidth(440);
        pane.setContent(content);
        ButtonType save = new ButtonType(text("export.save"), ButtonBar.ButtonData.OK_DONE);
        ButtonType cancel = new ButtonType(text("export.cancel"), ButtonBar.ButtonData.CANCEL_CLOSE);
        pane.getButtonTypes().setAll(cancel, save);
        pane.lookupButton(save).setId("d6-export-save");
        pane.lookupButton(cancel).setId("d6-export-cancel");
        boolean confirmed = dialog.showAndWait().filter(save::equals).isPresent();
        export.requestFocus();
        if (!confirmed) {
            return;
        }
        try {
            Path path = Path.of(destination.getText().strip());
            if (!path.isAbsolute() || !path.toString().toLowerCase(Locale.ROOT).endsWith(".csv")) {
                throw new IllegalArgumentException("Use an absolute CSV filename");
            }
            AuditExport.writeNew(snapshot, path, workspace.path());
            exportMessage = "export.done";
            exportStatus.setText(text(exportMessage) + " · " + path);
        } catch (IllegalArgumentException | IOException error) {
            exportMessage = "export.invalid";
            exportStatus.setText(text(exportMessage));
            export.requestFocus();
        }
    }

    private void browse(TextField destination) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(text("export.review"));
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV (*.csv)", "*.csv"));
        var file = chooser.showSaveDialog(destination.getScene().getWindow());
        if (file != null) {
            destination.setText(file.getAbsolutePath());
        }
    }

    private String summaryRow(MonthlyCategoryTotal row) {
        String estimates = row.estimatesByMetric().entrySet().stream().sorted(Map.Entry.comparingByKey())
                .map(entry -> rounded(entry.getValue()) + " kg " + metric(entry.getKey()))
                .reduce((left, right) -> left + " / " + right).orElse(text("unavailable"));
        return categoryText(row.category()) + " · " + decimal(row.quantity()) + " " + row.category().unit()
                + " · " + estimates + " · " + row.unavailableCount() + "/" + row.recordCount() + " " + text("unknown");
    }

    private String recordText(Activity record) {
        return record.recordedOn() + " · " + categoryText(record.category()) + " · "
                + decimal(record.quantity()) + " " + record.category().unit();
    }

    private String categoryText(Category category) {
        return ResourceBundle.getBundle("in.carbon.ui.D5Messages", locale.getValue())
                .getString("category." + category.name());
    }

    private String cost(Optional<BigDecimal> amount) {
        return amount.map(value -> "INR " + rounded(value)).orElse(text("unavailable"));
    }

    private static YearMonth parseMonth(String input) {
        if (!input.matches("[0-9]{4}-[0-9]{2}")) {
            return null;
        }
        try {
            return YearMonth.parse(input);
        } catch (DateTimeParseException invalid) {
            return null;
        }
    }

    private static BigDecimal readNumber(TextField field) {
        String number = field.getText().strip();
        if (!number.matches("[+-]?(?:\\p{Nd}+(?:\\.\\p{Nd}*)?|\\.\\p{Nd}+)")) {
            throw new IllegalArgumentException("Enter a decimal number");
        }
        return new BigDecimal(number);
    }

    static String message(Locale locale, String key) {
        return ResourceBundle.getBundle(BUNDLE, locale).getString(key);
    }

    private String text(String key) {
        return message(locale.getValue(), key);
    }

    private static String rounded(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private static String decimal(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString();
    }

    private static String metric(String id) {
        return "CO2".equals(id) ? "CO₂" : "CO₂e";
    }

    private Label label(String key) {
        Label label = new Label();
        label.setWrapText(true);
        label.textProperty().bind(Bindings.createStringBinding(() -> text(key), locale));
        return label;
    }

    private Label heading(String key) {
        Label label = label(key);
        label.getStyleClass().add("section-header");
        return label;
    }

    private Button button(String key, String id, Runnable action) {
        Button button = new Button();
        button.setId(id);
        button.textProperty().bind(Bindings.createStringBinding(() -> text(key), locale));
        button.setWrapText(true);
        button.setOnAction(event -> action.run());
        return button;
    }

    private ListCell<Scope> scopeCell() {
        return new ListCell<>() {
            @Override
            protected void updateItem(Scope item, boolean empty) {
                super.updateItem(item, empty);
                textProperty().unbind();
                if (item == null || empty) {
                    setText(null);
                } else {
                    textProperty().bind(Bindings.createStringBinding(() -> text("scope." + item.name()), locale));
                }
            }
        };
    }

    private VBox field(String key, Node input) {
        Label label = label(key);
        label.setLabelFor(input);
        return new VBox(4, label, input);
    }

    private VBox measure(String key, Label value) {
        VBox box = new VBox(4, label(key), value);
        box.setPrefWidth(190);
        return box;
    }

    private static Label output(String id) {
        Label label = new Label();
        label.setId(id);
        label.setWrapText(true);
        return label;
    }

    private static TextField numericInput(String id) {
        TextField field = new TextField();
        field.setId(id);
        field.setPrefColumnCount(10);
        field.setTextFormatter(new TextFormatter<>(edit -> edit.getControlNewText().length() <= 32 ? edit : null));
        return field;
    }

    private static FlowPane wrapping(Node... children) {
        FlowPane row = new FlowPane(11, 8, children);
        row.setRowValignment(VPos.CENTER);
        return row;
    }

    private static VBox card(Node... children) {
        VBox box = new VBox(8, children);
        box.getStyleClass().add("content-card");
        return box;
    }
}
