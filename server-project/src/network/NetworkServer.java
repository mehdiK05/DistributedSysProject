package network;


import network.impl.AlertServiceImpl;
import network.impl.MetricServiceImpl;
import network.tcp.TCPReceiver;
import network.udp.UDPReceiver;
import storage.Saver;

import java.net.DatagramSocket;
import java.net.MalformedURLException;
import java.net.ServerSocket;
import java.net.Socket;
import java.rmi.Naming;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;

public class NetworkServer{

    private ServerSocket serverSocket;
    private DatagramSocket datagramSocket;
    private UDPReceiver udpReceiver;
    private int udpPort;
    private int tcpPort;
    private Saver saver;
    private String url;
    private String user;
    private String password;

    public NetworkServer(int udpPort, int tcpPort, String url, String user, String password) throws Exception {
        this.udpPort = udpPort;
        this.tcpPort = tcpPort;

        this.url = url;
        this.user = user;
        this.password = password;

        this.saver = new Saver(this.url, this.user, this.password);
        this.saver.activateMetricSaver();
        this.saver.activateAlertSaver();

        this.serverSocket = new ServerSocket(this.tcpPort);
        this.datagramSocket = new DatagramSocket(this.udpPort);
        this.udpReceiver = new UDPReceiver(this.datagramSocket, this.saver.getMetricSaver());
        new Thread(this.udpReceiver).start();

        this.activateRMIService();
    }

    private void activateRMIService(){

        try {
            LocateRegistry.createRegistry(1111);

            MetricServiceImpl metricService = new MetricServiceImpl(this.saver.getConnection());
            AlertServiceImpl alertService = new AlertServiceImpl(this.saver.getConnection());

            Naming.rebind("rmi://localhost:1111/metricService", metricService);
            Naming.rebind("rmi://localhost:1111/alertService", alertService);

            System.out.println("RMI service is ready...");

        } catch (RemoteException | MalformedURLException e) {
            throw new RuntimeException(e);
        }

    }

    public ServerSocket getServerSocket() {
        return serverSocket;
    }

    public void setServerSocket(ServerSocket serverSocket) {
        this.serverSocket = serverSocket;
    }

    public DatagramSocket getDatagramSocket() {
        return datagramSocket;
    }

    public void setDatagramSocket(DatagramSocket datagramSocket) {
        this.datagramSocket = datagramSocket;
    }

    public UDPReceiver getUdpReceiver() {
        return udpReceiver;
    }

    public void setUdpReceiver(UDPReceiver udpReceiver) {
        this.udpReceiver = udpReceiver;
    }

    public int getUdpPort() {
        return udpPort;
    }

    public void setUdpPort(int udpPort) {
        this.udpPort = udpPort;
    }

    public int getTcpPort() {
        return tcpPort;
    }

    public void setTcpPort(int tcpPort) {
        this.tcpPort = tcpPort;
    }

    public Saver getSaver() {
        return saver;
    }

    public void setSaver(Saver saver) {
        this.saver = saver;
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

    public static void main(String[] args) throws Exception {

        int udpPort = 12345;
        int tcpPort = 1212;

        String url = "jdbc:postgresql://localhost:5432/Distributed-monitoring";
        String user = "postgres";
        String password = "yahya123hader";

        NetworkServer networkServer = new NetworkServer(udpPort, tcpPort, url, user, password);

        while (true) {
            Socket client = null;
            try{
                client = networkServer.serverSocket.accept();
                System.out.println("A client is connected...");

                TCPReceiver tcpReceiver = new TCPReceiver(client, networkServer.saver.getAlertSaver());
                new Thread(tcpReceiver).start();
            } catch (Exception exception){
                exception.printStackTrace();

            }
        }



    }

}
