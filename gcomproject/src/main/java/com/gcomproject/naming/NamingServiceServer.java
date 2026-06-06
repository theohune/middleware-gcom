package com.gcomproject.naming;

import io.grpc.Server;
import io.grpc.ServerBuilder;
import com.gcomproject.network.NetworkUtils;
import java.util.concurrent.TimeUnit;

public class NamingServiceServer {
    private Server server;
    private final int port = 9090;
    private final String localIp = NetworkUtils.getRealLocalIp();;

    public static void main(String[] args) {
        NamingServiceServer namingServiceServer = new NamingServiceServer();
        namingServiceServer.start();
    }

    public void start() {
        try {
            server = ServerBuilder.forPort(port)
                    .addService(new NamingServiceImpl(localIp + ":" + port))
                    .build()
                    .start();
            System.out.println("Naming Service server started on Ip:port: " + localIp + ":" + port);

            addShutdownHook();
            server.awaitTermination();
        } catch (Exception e) {
            System.err.println("Failed to start Naming Service server: " + e.getMessage());
        }
    }
    public void stop() {
        if (server == null || server.isShutdown())
            return;
        try {
            server.shutdownNow();
            server.awaitTermination(1, TimeUnit.SECONDS);
            System.out.println("Naming Service server stopped.");
        } catch (Exception e) {
            System.err.println("Naming Service interrupted during shutdown");
        }
    }

    private void addShutdownHook() {
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.err.println("Shutting down Naming Service server...");
            if (server != null) {
                this.stop();
            }
        }));
    }
}
