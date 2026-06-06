package com.gcomproject.network;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;

public class ChannelBuilder {
    
    public static ManagedChannel buildChannel(String targetIpPort) {
        String[] parts = targetIpPort.split(":");
        String ip = parts[0];
        int port = Integer.parseInt(parts[1]);
        return ManagedChannelBuilder.forAddress(ip, port).usePlaintext().build();
    }
}
