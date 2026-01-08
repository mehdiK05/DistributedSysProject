package ui.model;

import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import model.Alert;
import model.Metric;
import ui.util.MetricFormat;

public class AgentRow {

    private final StringProperty agentId = new SimpleStringProperty();
    private final StringProperty displayName = new SimpleStringProperty();
    private final DoubleProperty cpuPercent = new SimpleDoubleProperty(0);
    private final DoubleProperty ramPercent = new SimpleDoubleProperty(0);
    private final DoubleProperty diskPercent = new SimpleDoubleProperty(0);
    private final StringProperty status = new SimpleStringProperty("OK");
    private final StringProperty lastUpdate = new SimpleStringProperty("-");

    private final StringProperty cpuText = new SimpleStringProperty("-");
    private final StringProperty ramText = new SimpleStringProperty("-");
    private final StringProperty diskText = new SimpleStringProperty("-");

    public AgentRow(String agentId, String displayName) {
        this.agentId.set(agentId);
        this.displayName.set(displayName == null || displayName.isEmpty() ? agentId : displayName);
    }

    public void updateFromMetric(Metric metric) {
        double cpuValue = MetricFormat.toPercent(metric.getCpuUsage());
        double ramValue = MetricFormat.toPercent(MetricFormat.safeRatio(metric.getRamSize() - metric.getRamUsage(), metric.getRamSize()));
        double diskValue = MetricFormat.toPercent(MetricFormat.safeRatio(metric.getDiskUsage(), metric.getDiskSize()));

        cpuPercent.set(cpuValue);
        ramPercent.set(ramValue);
        diskPercent.set(diskValue);

        cpuText.set(MetricFormat.percentText(cpuValue));
        ramText.set(MetricFormat.percentText(ramValue));
        diskText.set(MetricFormat.percentText(diskValue));

        String state = "OK";
        if (MetricFormat.safeRatio(metric.getCpuUsage(), 1) >= Alert.getCpuThreshold()
                || MetricFormat.safeRatio(metric.getRamSize() - metric.getRamUsage(), metric.getRamSize()) >= Alert.getRamThreshold()
                || MetricFormat.safeRatio(metric.getDiskUsage(), metric.getDiskSize()) >= Alert.getDiskThreshold()) {
            state = "Critique";
        } else if (cpuValue >= Alert.getCpuThreshold() * 100 * 0.9
                || ramValue >= Alert.getRamThreshold() * 100 * 0.9
                || diskValue >= Alert.getDiskThreshold() * 100 * 0.9) {
            state = "Alerte";
        }

        status.set(state);
        lastUpdate.set(metric.getTimestamp());
    }

    public String getAgentId() {
        return agentId.get();
    }

    public String getDisplayName() {
        return displayName.get();
    }

    public double getCpuPercent() {
        return cpuPercent.get();
    }

    public double getRamPercent() {
        return ramPercent.get();
    }

    public double getDiskPercent() {
        return diskPercent.get();
    }

    public String getStatus() {
        return status.get();
    }

    public String getLastUpdate() {
        return lastUpdate.get();
    }

    public String getCpuText() {
        return cpuText.get();
    }

    public String getRamText() {
        return ramText.get();
    }

    public String getDiskText() {
        return diskText.get();
    }

    public StringProperty displayNameProperty() {
        return displayName;
    }

    public StringProperty statusProperty() {
        return status;
    }

    public StringProperty lastUpdateProperty() {
        return lastUpdate;
    }

    public StringProperty cpuTextProperty() {
        return cpuText;
    }

    public StringProperty ramTextProperty() {
        return ramText;
    }

    public StringProperty diskTextProperty() {
        return diskText;
    }
}
