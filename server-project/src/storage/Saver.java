package storage;

import model.Alert;
import model.Metric;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class Saver {

    private Connection connection;
    private String url;
    private String user;
    private String password;
    private AlertSaver alertSaver;
    private MetricSaver metricSaver;

    public Saver(String url, String user, String password) throws SQLException {
        this.url = url;
        this.user = user;
        this.password = password;
        this.connect();
    }

    public Saver() {

    }

    public void connect() {
        try {
            this.connection = DriverManager.getConnection(this.url, this.user, this.password);
            System.out.println("Connected to database...");
        } catch (SQLException exception) {
            throw new RuntimeException(exception);
        }
    }

    public void activateMetricSaver() {
        this.metricSaver = new MetricSaver(this.connection);
    }

    public void activateAlertSaver() {
        this.alertSaver = new AlertSaver(this.connection);
    }

    public Connection getConnection() {
        return connection;
    }

    public void setConnection(Connection connection) {
        this.connection = connection;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public String getUser() {
        return user;
    }

    public void setUser(String user) {
        this.user = user;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public void closeConnection() throws SQLException {
        this.connection.close();
    }

    public void addMetric(Metric metric) {
        this.metricSaver.addMetric(metric);
    }

    public void addAlert(Alert alert) {
        this.alertSaver.addAlert(alert);
    }

    public AlertSaver getAlertSaver() {
        return alertSaver;
    }

    public void setAlertSaver(AlertSaver alertSaver) {
        this.alertSaver = alertSaver;
    }

    public MetricSaver getMetricSaver() {
        return metricSaver;
    }

    public void setMetricSaver(MetricSaver metricSaver) {
        this.metricSaver = metricSaver;
    }
}
