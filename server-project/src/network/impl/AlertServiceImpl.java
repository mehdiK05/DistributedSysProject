package network.impl;



import interfaces.AlertService;
import model.Alert;

import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class AlertServiceImpl extends UnicastRemoteObject implements AlertService {

    private Connection connection;

    public AlertServiceImpl(Connection connection) throws RemoteException {
        super();
        this.connection = connection;
    }

    private List<Alert> getFromResultSet(ResultSet rs) {

        try {
            List<Alert> alerts = new ArrayList<>();

            while (rs.next()) {

                String agentId = rs.getString(2);
                String type = rs.getString(3);
                Double value = rs.getDouble(4);
                Double threshold = rs.getDouble(5);
                Timestamp timestamp = rs.getTimestamp(6);

                Alert alert = new Alert(
                        agentId,
                        type,
                        value,
                        threshold,
                        timestamp.toString()
                );

                alerts.add(alert);

            }

            return alerts;

        } catch (SQLException sqlException) {
            throw new RuntimeException(sqlException);
        }

    }

    @Override
    public List<Alert> getAlertsByAgent(String agentId) throws RemoteException {
        try {
            List<Alert> alertList;

            String query = "select * from alerts where agent_id = ?";

            PreparedStatement preparedStatement = this.connection.prepareStatement(query);

            preparedStatement.setString(1, agentId);

            ResultSet resultSet = preparedStatement.executeQuery();

            try {

                alertList = this.getFromResultSet(resultSet);
                return alertList;

            } catch (Exception e) {
                throw new RuntimeException(e);
            }

        } catch (SQLException sqlException){
            throw new RuntimeException(sqlException);
        }
    }

    @Override
    public List<Alert> getLastNAlerts(String agentId, int n, String orderWay) throws RemoteException {
        try {
            List<Alert> alertList;

            String query;
            orderWay = orderWay.toLowerCase();
            if (Objects.equals(orderWay, "desc"))

                query = "select * from alerts where agent_id = ? order by timestamp desc limit ?";

            else if (Objects.equals(orderWay, "asc")) {

                query = "select * from alerts where agent_id = ? order by timestamp asc limit ?";
            }

            else
                throw new RuntimeException("asc or desc for orderWay...");

            PreparedStatement preparedStatement = this.connection.prepareStatement(query);

            preparedStatement.setString(1, agentId);
            preparedStatement.setInt(2, n);

            ResultSet resultSet = preparedStatement.executeQuery();

            try {

                alertList = this.getFromResultSet(resultSet);
                return alertList;

            } catch (Exception e) {
                throw new RuntimeException(e);
            }

        } catch (SQLException sqlException) {
            throw new RuntimeException(sqlException);
        }
    }

}
