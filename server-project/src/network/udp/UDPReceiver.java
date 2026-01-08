package network.udp;

import model.Metric;
import storage.MetricSaver;

import javax.xml.crypto.Data;
import java.io.ByteArrayInputStream;
import java.io.ObjectInputStream;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.ServerSocket;
import java.net.Socket;

public class UDPReceiver implements Runnable {

    private DatagramSocket datagramSocket;
    private MetricSaver metricSaver;

    public UDPReceiver(DatagramSocket datagramSocket, MetricSaver metricSaver) throws Exception {
        this.datagramSocket = datagramSocket;
        this.metricSaver = metricSaver;
    }

    public void run() {

        System.out.println("UDP receiver is running...");

        while (true) {

            try {

                byte[] buffer = new byte[4096];
                DatagramPacket packet = new DatagramPacket(buffer, buffer.length);

                this.datagramSocket.receive(packet);

                ByteArrayInputStream bais = new ByteArrayInputStream(packet.getData(), 0, packet.getLength());
                ObjectInputStream ois = new ObjectInputStream(bais);

                Metric metric = (Metric) ois.readObject();
                this.metricSaver.addMetric(metric);
                System.out.println("Totale metric ("+Thread.currentThread().getName()+") : "+this.metricSaver.getMetricList().size());

//                System.out.println("Metric : " + metric.toString());

            } catch (Exception exception){
                exception.printStackTrace();
            }
        }
    }

//    public static void main(String[] args) throws Exception {
//
//        DatagramSocket datagramSocket = new DatagramSocket(12345);
//
//
//        UDPReceiver receiver = new UDPReceiver(datagramSocket);
//        Thread udpSocketThread = new Thread(receiver);
//        udpSocketThread.start();
//
//
//
//    }

}
