package com.gcomproject.network;

import java.net.DatagramSocket;
import java.net.InetAddress;

public class NetworkUtils {

    public static String getRealLocalIp() {
        try (final DatagramSocket socket = new DatagramSocket()) {
            
            socket.connect(InetAddress.getByName("8.8.8.8"), 10002);
            
            return socket.getLocalAddress().getHostAddress();
            
        } catch (Exception e) {
            System.err.println("Socket method failed, falling back to localhost.");
            try {
                return InetAddress.getLocalHost().getHostAddress();
            } catch (Exception ex) {
                return "127.0.0.1"; 
            }
        }
    }
}