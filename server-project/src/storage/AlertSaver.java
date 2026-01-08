package storage;

import model.Alert;

import java.sql.*;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class AlertSaver {

    private List<Alert> alertList;
    private String url;
    private String user;
    private String password;
    private Connection connection;

    public AlertSaver(Connection connection){

        this.alertList = new ArrayList<>();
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

    public void connect() throws SQLException {
        try {
            this.connection = DriverManager.getConnection(this.url, this.user, this.password);
            System.out.println("Connection is open...");
        } catch (SQLException exception){
            throw new RuntimeException(exception);

        }
    }

    public void closeConnection() throws SQLException {
        try{
            this.connection.close();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public void insertAlert(Alert alert) throws SQLException{
        try {

            String query = "insert into alerts (agent_id, type, value, threshold, timestamp, message) values (?, ?, ?, ?, ?, ?)";

            PreparedStatement preparedStatement = this.connection.prepareStatement(query);

            String agentId = alert.getAgentId();
            String type = alert.getType();
            Double value = alert.getValue();
            Double threshold = alert.getThreshold();
            String time = alert.getTimestamp();

            SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSSSSSSSS");

            Timestamp timestamp = null;
            try {
                Date parseDate = dateFormat.parse(time);
                timestamp = new Timestamp(parseDate.getTime());
            } catch (ParseException e) {
                throw new RuntimeException(e);
            }

            preparedStatement.setString(1, agentId);
            preparedStatement.setString(2, type);
            preparedStatement.setDouble(3, value);
            preparedStatement.setDouble(4, threshold);
            preparedStatement.setTimestamp(5, timestamp);

            int isInserted = preparedStatement.executeUpdate();

            if (isInserted == 0) {
                System.out.println("failed to insert");
            }

        } catch (SQLException e) {
            throw new RuntimeException(e);
        }

    }

    public synchronized void addAlert(Alert alert) {
        if (this.alertList.size() == 20) {
            for(Alert storedAlert : this.alertList){
                try {
                    this.insertAlert(storedAlert);
                } catch (SQLException exception) {
                    throw new RuntimeException(exception);
                }
            }
                this.alertList.clear();

        }
        this.alertList.add(alert);
        System.out.println("Alert added...");

    }

    public int getAlertListSize() {
        return this.alertList.size();
    }

}
