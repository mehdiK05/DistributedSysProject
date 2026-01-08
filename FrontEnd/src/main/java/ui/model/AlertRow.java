package ui.model;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import model.Alert;
import ui.util.MetricFormat;

public class AlertRow {

    private final StringProperty message = new SimpleStringProperty();
    private final StringProperty level = new SimpleStringProperty();
    private final StringProperty timestamp = new SimpleStringProperty();

    public AlertRow(String message, String level, String timestamp) {
        this.message.set(message);
        this.level.set(level);
        this.timestamp.set(timestamp);
    }

    public static AlertRow fromAlert(Alert alert) {
        double value = MetricFormat.toPercent(alert.getValue());
        double threshold = MetricFormat.toPercent(alert.getThreshold());
        String message = String.format("%s %s %.0f%% (seuil %.0f%%)",
                alert.getAgentId(),
                alert.getType(),
                value,
                threshold
        );
        String level = value >= threshold ? "danger" : "warn";
        return new AlertRow(message, level, alert.getTimestamp());
    }

    public String getMessage() {
        return message.get();
    }

    public String getLevel() {
        return level.get();
    }

    public String getTimestamp() {
        return timestamp.get();
    }

    public StringProperty messageProperty() {
        return message;
    }
}
