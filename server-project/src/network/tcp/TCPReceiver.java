package network.tcp;

import com.google.gson.Gson;
import model.Alert;
import storage.AlertSaver;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.ServerSocket;
import java.net.Socket;
import java.sql.SQLException;

public class TCPReceiver implements Runnable{

    private Socket socket;
    private AlertSaver alertSaver;

    public TCPReceiver(Socket socket, AlertSaver alertSaver) throws IOException {
        this.socket = socket;
        this.alertSaver = alertSaver;
    }

    public void run() {

        while (true){
            try {
                BufferedReader bufferedReader = new BufferedReader(
                        new InputStreamReader(
                                this.socket.getInputStream()
                        )
                );

                String jsonAlert = null;
                try {
                    jsonAlert = bufferedReader.readLine();
                } catch (IOException e) {
                    System.out.println("Failed to read from stream : " + this.socket.getInputStream().toString() + "...");;
                    return;
                }

                Gson gson = new Gson();
                Alert alert = gson.fromJson(jsonAlert, Alert.class);


                try{
                    System.out.println("Totale alert (" + Thread.currentThread().getName() + ") : " + this.alertSaver.getAlertListSize());
                    this.alertSaver.addAlert(alert);
                } catch (Exception exception) {
                    System.out.println("Failed to insert into db...");
                }


            } catch (IOException e) {
                System.out.println("Failed to get input stream...");
                return;
            }
        }
    }

//    public static void main(String[] args) throws IOException {
//        ServerSocket serverSocket = new ServerSocket(1212);
//
//        while (true) {
//            Socket client = serverSocket.accept();
//            TCPReceiver tcpReceiver = new TCPReceiver(client);
//            Thread tcpReceiverThread = new Thread(tcpReceiver   );
//            tcpReceiverThread.start();
//
//        }
//    }
}
