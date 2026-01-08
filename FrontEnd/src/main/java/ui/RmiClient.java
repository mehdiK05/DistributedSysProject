package ui;

import interfaces.AlertService;
import interfaces.MetricService;
import model.Alert;
import model.Metric;

import java.rmi.Naming;
import java.util.Collections;
import java.util.List;

public class RmiClient {

    private final String host;
    private final int port;
    private MetricService metricService;
    private AlertService alertService;

    public RmiClient(String host, int port) {
        this.host = host;
        this.port = port;
    }

    public synchronized boolean connectIfNeeded() {
        if (metricService != null && alertService != null) {
            return true;
        }
        try {
            metricService = (MetricService) Naming.lookup(String.format("rmi://%s:%d/metricService", host, port));
            alertService = (AlertService) Naming.lookup(String.format("rmi://%s:%d/alertService", host, port));
            return true;
        } catch (Exception e) {
            metricService = null;
            alertService = null;
            return false;
        }
    }

    public List<Metric> getLastNMetrics(String agentId, int n, String orderWay) {
        if (!connectIfNeeded()) {
            return Collections.emptyList();
        }
        try {
            return metricService.getLastNMetrics(agentId, n, orderWay);
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    public List<Alert> getLastNAlerts(String agentId, int n, String orderWay) {
        if (!connectIfNeeded()) {
            return Collections.emptyList();
        }
        try {
            return alertService.getLastNAlerts(agentId, n, orderWay);
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }
}
