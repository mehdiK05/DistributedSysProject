package ui;

import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.ButtonType;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.util.Duration;
import model.Alert;
import model.Metric;
import ui.model.AgentRow;
import ui.model.AlertRow;
import ui.util.MetricFormat;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

public class DashboardApp extends Application {

    private static final int RMI_PORT = 1111;
    private static final String RMI_HOST = "localhost";
    private static final int REFRESH_SECONDS = 5;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final RmiClient client = new RmiClient(RMI_HOST, RMI_PORT);

    private final ObservableList<AgentRow> agents = FXCollections.observableArrayList();
    private final ObservableList<AlertRow> alerts = FXCollections.observableArrayList();
    private final FilteredList<AgentRow> filteredAgents = new FilteredList<>(agents, item -> true);

    private Label statAgents;
    private Label statAlerts;
    private Label statCpu;
    private Label statRam;
    private Label rmiStatus;
    private TableView<AgentRow> agentTable;
    private LineChart<Number, Number> chart;
    private XYChart.Series<Number, Number> cpuSeries;
    private XYChart.Series<Number, Number> ramSeries;
    private XYChart.Series<Number, Number> diskSeries;

    @Override
    public void start(Stage stage) {
        BorderPane root = new BorderPane();
        root.getStyleClass().add("page");

        VBox hero = buildHero();
        root.setTop(hero);

        GridPane main = buildMainContent();
        root.setCenter(main);

        Scene scene = new Scene(root, 1200, 760);
        scene.getStylesheets().add(Objects.requireNonNull(
                getClass().getResource("/ui/dashboard.css")).toExternalForm());

        stage.setTitle("Surveillance Distribuee");
        stage.setScene(scene);
        stage.show();

        Timeline timeline = new Timeline(new KeyFrame(Duration.seconds(REFRESH_SECONDS), event -> refreshData()));
        timeline.setCycleCount(Animation.INDEFINITE);
        timeline.play();

        refreshData();

        stage.setOnCloseRequest(event -> executor.shutdownNow());
    }

    private VBox buildHero() {
        Label eyebrow = new Label("Distributed Systems");
        eyebrow.getStyleClass().add("eyebrow");

        Label title = new Label("Surveillance Distribuee");
        title.getStyleClass().add("title");

        Label subhead = new Label("Vue globale des agents, alertes critiques et tendances d'utilisation.");
        subhead.getStyleClass().add("subhead");

        Button addAgent = new Button("Ajouter un agent");
        addAgent.getStyleClass().addAll("btn", "primary");
        addAgent.setOnAction(event -> showAddAgentDialog());

        Button export = new Button("Exporter CSV");
        export.getStyleClass().addAll("btn", "ghost");
        export.setOnAction(event -> exportCsv());

        Button thresholds = new Button("Configurer seuils");
        thresholds.getStyleClass().addAll("btn", "ghost");
        thresholds.setOnAction(event -> showThresholdDialog());

        HBox actions = new HBox(10, addAgent, export, thresholds);
        actions.getStyleClass().add("hero-actions");

        VBox text = new VBox(8, eyebrow, title, subhead, actions);

        statAgents = new Label("0");
        statAlerts = new Label("0");
        statCpu = new Label("0%");
        statRam = new Label("0%");

        HBox stats = new HBox(14,
                buildStatCard("Agents actifs", statAgents),
                buildStatCard("Alertes", statAlerts),
                buildStatCard("CPU moyen", statCpu),
                buildStatCard("RAM moyenne", statRam)
        );
        stats.getStyleClass().add("stat-grid");

        rmiStatus = new Label("RMI: en attente");
        rmiStatus.getStyleClass().add("rmi-status");

        VBox panel = new VBox(12, stats, rmiStatus);
        panel.getStyleClass().add("hero-panel");

        HBox heroRow = new HBox(24, text, panel);
        heroRow.getStyleClass().add("hero");
        HBox.setHgrow(text, Priority.ALWAYS);
        HBox.setHgrow(panel, Priority.ALWAYS);

        VBox container = new VBox(heroRow);
        container.getStyleClass().add("hero-wrap");
        return container;
    }

    private GridPane buildMainContent() {
        GridPane grid = new GridPane();
        grid.setHgap(18);
        grid.setVgap(18);
        grid.getStyleClass().add("main-grid");

        VBox alertsCard = buildAlertsCard();
        VBox chartCard = buildChartCard();
        VBox agentsCard = buildAgentsCard();

        grid.add(alertsCard, 0, 0);
        grid.add(chartCard, 1, 0);
        grid.add(agentsCard, 0, 1, 2, 1);

        GridPane.setHgrow(alertsCard, Priority.ALWAYS);
        GridPane.setHgrow(chartCard, Priority.ALWAYS);
        GridPane.setHgrow(agentsCard, Priority.ALWAYS);
        GridPane.setVgrow(agentsCard, Priority.ALWAYS);

        return grid;
    }

    private VBox buildAlertsCard() {
        Label title = new Label("Alertes critiques");
        title.getStyleClass().add("card-title");

        Label pill = new Label("0 actives");
        pill.getStyleClass().addAll("pill", "danger");

        HBox header = new HBox(10, title, pill);
        header.getStyleClass().add("card-head");

        ListView<AlertRow> listView = new ListView<>(alerts);
        listView.getStyleClass().add("alerts-list");
        listView.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(AlertRow item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    return;
                }
                Region dot = new Region();
                dot.getStyleClass().addAll("dot", item.getLevel());
                Label text = new Label(item.getMessage());
                text.getStyleClass().add("alert-text");
                Label time = new Label(item.getTimestamp());
                time.getStyleClass().add("alert-time");
                HBox row = new HBox(10, dot, new VBox(text, time));
                row.setAlignment(Pos.CENTER_LEFT);
                setGraphic(row);
            }
        });

        VBox card = new VBox(12, header, listView);
        card.getStyleClass().add("card");

        alerts.addListener((javafx.collections.ListChangeListener<AlertRow>) change -> {
            pill.setText(alerts.size() + " actives");
        });

        return card;
    }

    private VBox buildChartCard() {
        Label title = new Label("Charge globale");
        title.getStyleClass().add("card-title");

        Label pill = new Label("derniere heure");
        pill.getStyleClass().add("pill");

        HBox header = new HBox(10, title, pill);
        header.getStyleClass().add("card-head");

        NumberAxis xAxis = new NumberAxis();
        xAxis.setForceZeroInRange(false);
        xAxis.setTickLabelsVisible(false);
        xAxis.setTickMarkVisible(false);
        xAxis.setMinorTickVisible(false);

        NumberAxis yAxis = new NumberAxis(0, 100, 20);
        yAxis.setLabel("% usage");

        chart = new LineChart<>(xAxis, yAxis);
        chart.setLegendVisible(false);
        chart.setAnimated(false);
        chart.getStyleClass().add("metric-chart");

        cpuSeries = new XYChart.Series<>();
        ramSeries = new XYChart.Series<>();
        diskSeries = new XYChart.Series<>();
        chart.getData().addAll(cpuSeries, ramSeries, diskSeries);

        HBox legend = new HBox(16,
                buildLegend("CPU", "cpu"),
                buildLegend("RAM", "ram"),
                buildLegend("Disque", "disk")
        );
        legend.getStyleClass().add("legend");

        VBox card = new VBox(12, header, chart, legend);
        card.getStyleClass().add("card");

        return card;
    }

    private VBox buildAgentsCard() {
        Label title = new Label("Agents");
        title.getStyleClass().add("card-title");

        TextField search = new TextField();
        search.setPromptText("Rechercher un agent");
        search.getStyleClass().add("search-field");

        ComboBox<String> statusFilter = new ComboBox<>();
        statusFilter.getItems().addAll("Tous", "OK", "Alerte", "Critique");
        statusFilter.setValue("Tous");
        statusFilter.getStyleClass().add("status-filter");

        search.textProperty().addListener((obs, oldValue, newValue) -> updateFilter(search, statusFilter));
        statusFilter.valueProperty().addListener((obs, oldValue, newValue) -> updateFilter(search, statusFilter));

        HBox filters = new HBox(10, search, statusFilter);
        filters.getStyleClass().add("filters");
        HBox.setHgrow(search, Priority.ALWAYS);

        HBox header = new HBox(12, title, filters);
        header.getStyleClass().add("card-head");

        agentTable = new TableView<>(filteredAgents);
        agentTable.getStyleClass().add("agent-table");
        agentTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        TableColumn<AgentRow, String> agentCol = new TableColumn<>("Agent");
        agentCol.setCellValueFactory(cell -> cell.getValue().displayNameProperty());

        TableColumn<AgentRow, String> cpuCol = new TableColumn<>("CPU");
        cpuCol.setCellValueFactory(cell -> cell.getValue().cpuTextProperty());

        TableColumn<AgentRow, String> ramCol = new TableColumn<>("RAM");
        ramCol.setCellValueFactory(cell -> cell.getValue().ramTextProperty());

        TableColumn<AgentRow, String> diskCol = new TableColumn<>("Disque");
        diskCol.setCellValueFactory(cell -> cell.getValue().diskTextProperty());

        TableColumn<AgentRow, String> statusCol = new TableColumn<>("Etat");
        statusCol.setCellValueFactory(cell -> cell.getValue().statusProperty());
        statusCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    return;
                }
                Label pill = new Label(item);
                pill.getStyleClass().addAll("status-pill", statusToClass(item));
                setGraphic(pill);
            }
        });

        TableColumn<AgentRow, String> updatedCol = new TableColumn<>("Derniere mise a jour");
        updatedCol.setCellValueFactory(cell -> cell.getValue().lastUpdateProperty());

        agentTable.getColumns().addAll(agentCol, cpuCol, ramCol, diskCol, statusCol, updatedCol);
        agentTable.getSelectionModel().selectedItemProperty().addListener((obs, oldValue, newValue) -> refreshChart(newValue));

        VBox card = new VBox(12, header, agentTable);
        card.getStyleClass().add("card");
        VBox.setVgrow(agentTable, Priority.ALWAYS);

        return card;
    }

    private void updateFilter(TextField search, ComboBox<String> statusFilter) {
        String query = search.getText() == null ? "" : search.getText().toLowerCase(Locale.US).trim();
        String status = statusFilter.getValue();

        filteredAgents.setPredicate(agent -> {
            boolean matchesQuery = query.isEmpty() || agent.getDisplayName().toLowerCase(Locale.US).contains(query)
                    || agent.getAgentId().toLowerCase(Locale.US).contains(query);
            boolean matchesStatus = status == null || status.equals("Tous") || status.equalsIgnoreCase(agent.getStatus());
            return matchesQuery && matchesStatus;
        });
    }

    private VBox buildStatCard(String label, Label value) {
        Label title = new Label(label);
        title.getStyleClass().add("stat-label");
        value.getStyleClass().add("stat-value");
        VBox box = new VBox(6, title, value);
        box.getStyleClass().add("stat-card");
        return box;
    }

    private HBox buildLegend(String text, String style) {
        Region swatch = new Region();
        swatch.getStyleClass().addAll("swatch", style);
        Label label = new Label(text);
        HBox box = new HBox(6, swatch, label);
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }

    private void refreshData() {
        executor.submit(() -> {
            boolean connected = client.connectIfNeeded();
            List<AgentRow> agentSnapshot = new ArrayList<>(agents);
            List<AlertRow> alertRows = new ArrayList<>();
            Map<String, Metric> latestMetrics = new HashMap<>();

            for (AgentRow row : agentSnapshot) {
                List<Metric> metrics = client.getLastNMetrics(row.getAgentId(), 1, "desc");
                if (!metrics.isEmpty()) {
                    latestMetrics.put(row.getAgentId(), metrics.get(0));
                }

                List<Alert> latestAlerts = client.getLastNAlerts(row.getAgentId(), 3, "desc");
                for (Alert alert : latestAlerts) {
                    alertRows.add(AlertRow.fromAlert(alert));
                }
            }

            List<AlertRow> sortedAlerts = alertRows.stream()
                    .sorted(Comparator.comparing(AlertRow::getTimestamp).reversed())
                    .limit(10)
                    .collect(Collectors.toList());

            AgentRow selected = agentTable == null ? null : agentTable.getSelectionModel().getSelectedItem();
            List<Metric> trend = selected == null
                    ? List.of()
                    : client.getLastNMetrics(selected.getAgentId(), 24, "asc");

            Platform.runLater(() -> {
                rmiStatus.setText(connected ? "RMI: connecte" : "RMI: hors-ligne");
                for (AgentRow row : agentSnapshot) {
                    Metric metric = latestMetrics.get(row.getAgentId());
                    if (metric != null) {
                        row.updateFromMetric(metric);
                    }
                }
                alerts.setAll(sortedAlerts);
                updateStats();
                refreshChart(trend);
                agentTable.refresh();
            });
        });
    }

    private void refreshChart(AgentRow selected) {
        if (selected == null) {
            refreshChart(List.of());
            return;
        }
        executor.submit(() -> {
            List<Metric> trend = client.getLastNMetrics(selected.getAgentId(), 24, "asc");
            Platform.runLater(() -> refreshChart(trend));
        });
    }

    private void refreshChart(List<Metric> trend) {
        cpuSeries.getData().clear();
        ramSeries.getData().clear();
        diskSeries.getData().clear();

        int index = 0;
        for (Metric metric : trend) {
            double cpuPercent = MetricFormat.toPercent(metric.getCpuUsage());
            double ramPercent = MetricFormat.toPercent(MetricFormat.safeRatio(metric.getRamSize() - metric.getRamUsage(), metric.getRamSize()));
            double diskPercent = MetricFormat.toPercent(MetricFormat.safeRatio(metric.getDiskUsage(), metric.getDiskSize()));

            cpuSeries.getData().add(new XYChart.Data<>(index, cpuPercent));
            ramSeries.getData().add(new XYChart.Data<>(index, ramPercent));
            diskSeries.getData().add(new XYChart.Data<>(index, diskPercent));
            index++;
        }
    }

    private void updateStats() {
        statAgents.setText(String.valueOf(agents.size()));

        List<AgentRow> withData = agents.stream()
                .filter(row -> !row.getLastUpdate().equals("-"))
                .collect(Collectors.toList());

        double avgCpu = withData.stream().mapToDouble(AgentRow::getCpuPercent).average().orElse(0);
        double avgRam = withData.stream().mapToDouble(AgentRow::getRamPercent).average().orElse(0);

        statCpu.setText(MetricFormat.percentText(avgCpu));
        statRam.setText(MetricFormat.percentText(avgRam));
        statAlerts.setText(String.valueOf(alerts.size()));
    }

    private void showAddAgentDialog() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Ajouter un agent");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        TextField idField = new TextField();
        idField.setPromptText("Identifiant unique");

        TextField nameField = new TextField();
        nameField.setPromptText("Nom d'affichage (optionnel)");

        VBox content = new VBox(10, new Label("Identifiant"), idField, new Label("Nom"), nameField);
        content.setPadding(new Insets(10));
        dialog.getDialogPane().setContent(content);

        dialog.showAndWait().ifPresent(result -> {
            if (result == ButtonType.OK) {
                String id = idField.getText() == null ? "" : idField.getText().trim();
                if (id.isEmpty()) {
                    return;
                }
                String name = nameField.getText() == null ? "" : nameField.getText().trim();
                if (agents.stream().noneMatch(row -> row.getAgentId().equals(id))) {
                    AgentRow row = new AgentRow(id, name.isEmpty() ? id : name);
                    agents.add(row);
                }
            }
        });
    }

    private void showThresholdDialog() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Configurer seuils d'alerte");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        TextField cpuField = new TextField(String.valueOf(model.Alert.getCpuThreshold() * 100));
        TextField ramField = new TextField(String.valueOf(model.Alert.getRamThreshold() * 100));
        TextField diskField = new TextField(String.valueOf(model.Alert.getDiskThreshold() * 100));

        VBox content = new VBox(10,
                new Label("Seuil CPU (% usage)"), cpuField,
                new Label("Seuil RAM (% usage)"), ramField,
                new Label("Seuil Disque (% usage)"), diskField
        );
        content.setPadding(new Insets(10));
        dialog.getDialogPane().setContent(content);

        dialog.showAndWait().ifPresent(result -> {
            if (result == ButtonType.OK) {
                try {
                    model.Alert.setCpuThreshold(Double.parseDouble(cpuField.getText()) / 100.0);
                    model.Alert.setRamThreshold(Double.parseDouble(ramField.getText()) / 100.0);
                    model.Alert.setDiskThreshold(Double.parseDouble(diskField.getText()) / 100.0);
                } catch (NumberFormatException ignored) {
                }
            }
        });
    }

    private void exportCsv() {
        if (agentTable == null) {
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Exporter les agents");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV", "*.csv"));
        File target = chooser.showSaveDialog(agentTable.getScene().getWindow());
        if (target == null) {
            return;
        }

        List<AgentRow> rows = new ArrayList<>(filteredAgents);
        try (BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(target), StandardCharsets.UTF_8))) {
            writer.write("agent,cpu,ram,disk,status,last_update");
            writer.newLine();
            for (AgentRow row : rows) {
                writer.write(String.join(",",
                        row.getAgentId(),
                        row.getCpuText(),
                        row.getRamText(),
                        row.getDiskText(),
                        row.getStatus(),
                        row.getLastUpdate()
                ));
                writer.newLine();
            }
        } catch (Exception ignored) {
        }
    }

    private String statusToClass(String status) {
        if (status == null) {
            return "status-unknown";
        }
        switch (status.toLowerCase(Locale.US)) {
            case "ok":
                return "status-ok";
            case "alerte":
                return "status-warn";
            case "critique":
                return "status-danger";
            default:
                return "status-unknown";
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
