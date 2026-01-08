package storage;

import model.Metric;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.text.DateFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class MetricSaver {

    private List<Metric> metricList;
    private String url;
    private String user;
    private String password;
    private Connection connection;

    public MetricSaver(Connection connection) {
        this.metricList = new ArrayList<>();
        this.connection = connection;
    }

    public List<Metric> getMetricList() {
        return metricList;
    }

    public void setMetricList(List<Metric> metricList) {
        this.metricList = metricList;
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

    public Connection getConnection() {
        return connection;
    }

    public void setConnection(Connection connection) {
        this.connection = connection;
    }

    public void insertMetric(Metric metric){
        try {
            String query = "insert into metrics (agent_id, cpu_usage, total_cpu, ram_usage, ram_size, disk_usage, disk_size, timestamp) values (?, ?, ?, ?, ?, ?, ?, ?)";

            PreparedStatement preparedStatement = this.connection.prepareStatement(query);

            String agentId = metric.getAgentId();
            double cpuUsage = metric.getCpuUsage();
            double totalCpu = metric.getTotalCpu();
            double ramUsage = metric.getRamUsage();
            double ramSize = metric.getRamSize();
            double diskUsage = metric.getDiskUsage();
            double diskSize = metric.getDiskSize();
            String time = metric.getTimestamp();

            SimpleDateFormat simpleDateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSSSSSSSS");

            Timestamp timestamp = null;
            try {
                Date date = simpleDateFormat.parse(time);
                timestamp = new Timestamp(date.getTime());
            } catch (ParseException exception) {
                throw new RuntimeException(exception);
            }

            preparedStatement.setString(1, agentId);
            preparedStatement.setDouble(2, cpuUsage);
            preparedStatement.setDouble(3, totalCpu);
            preparedStatement.setDouble(4, ramUsage);
            preparedStatement.setDouble(5, ramSize);
            preparedStatement.setDouble(6, diskUsage);
            preparedStatement.setDouble(7, diskSize);
            preparedStatement.setTimestamp(8, timestamp);

            int isInserted = preparedStatement.executeUpdate();

            if (isInserted == 0) {
                System.out.println("failed to insert");
            }

        } catch (SQLException exception) {
            System.out.println("failed to insert");
            throw new RuntimeException(exception);
        }
    }

    public synchronized void addMetric(Metric metric) {
        if (this.metricList.size() == 20) {
            for (Metric storedMetric : this.metricList) {
                try {
                    this.insertMetric(storedMetric);
                } catch (Exception exception) {
                    throw new RuntimeException(exception);
                }
            }
            this.metricList.clear();
        }

        this.metricList.add(metric);
        System.out.println("Metric added...");
    }
}
