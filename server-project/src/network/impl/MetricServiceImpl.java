package network.impl;

import interfaces.MetricService;
import model.Metric;

import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class MetricServiceImpl extends UnicastRemoteObject implements MetricService {

    Connection connection;

    public MetricServiceImpl(Connection connection) throws RemoteException {
        super();
        this.connection = connection;
    }

    private List<Metric> getFromResultSet(ResultSet rs) {

        try {
            List<Metric> metrics = new ArrayList<>();

            while (rs.next()) {
                String agentId = rs.getString(2);
                double cpuUsage = rs.getDouble(3);
                double totalCpu = rs.getDouble(4);
                double ramUsage = rs.getDouble(5);
                double ramSize = rs.getDouble(6);
                double diskUsage = rs.getDouble(7);
                double diskSize = rs.getDouble(8);
                Timestamp timestamp = rs.getTimestamp(9);
                Metric metric = new Metric(
                        agentId,
                        cpuUsage,
                        ramUsage,
                        diskUsage,
                        timestamp.toString(),
                        diskSize,
                        totalCpu,
                        ramSize
                );

                metrics.add(metric);
            }
            return metrics;
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }

    }

    @Override
    public List<Metric> getMetricsByAgent(String agentId) throws RemoteException {
        try {

            List<Metric> metricsList;

            String query = "slect * from agents where agent_id = ?";

            PreparedStatement preparedStatement = this.connection.prepareStatement(query);

            preparedStatement.setString(1, agentId);

            ResultSet rs = preparedStatement.executeQuery();

            try {

                metricsList = this.getFromResultSet(rs);
                return metricsList;

            } catch (Exception e) {
                throw new RuntimeException(e);
            }

        } catch (SQLException exception) {
            throw new RuntimeException(exception);
        }
    }

    @Override
    public List<Metric> getLastNMetrics(String agentId, int n, String orderWay) throws RemoteException {
        try {

            List<Metric> metricList;

            String query;
            orderWay = orderWay.toLowerCase();
            if (orderWay.equals("desc"))
                query = "select * from metrics where agent_id = ? order by timestamp desc limit ?";
            else if (orderWay.equals("asc"))
                query = "select * from metrics where agent_id = ? order by timestamp asc limit ?";
            else
                throw new RuntimeException("asc or desc for orderWay...");


            PreparedStatement preparedStatement = this.connection.prepareStatement(query);

            preparedStatement.setString(1, agentId);
            preparedStatement.setInt(2, n);

            ResultSet rs = preparedStatement.executeQuery();

            try {

                metricList = this.getFromResultSet(rs);
                return metricList;

            } catch (Exception e) {
                throw new RuntimeException(e);
            }

        } catch (SQLException sqlException) {
            throw new RuntimeException(sqlException);
        }
    }
}
