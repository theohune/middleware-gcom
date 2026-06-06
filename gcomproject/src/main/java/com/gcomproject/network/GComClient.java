package com.gcomproject.network;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

import com.gcomproject.network.generated.GComCommunicationGrpc;
import com.gcomproject.network.generated.GroupDataResponse;
import com.gcomproject.network.generated.MembershipUpdate;
import com.gcomproject.network.generated.MessageData;

import io.grpc.ManagedChannel;
import io.grpc.StatusRuntimeException;

public class GComClient {

	private final Map<String, ManagedChannel> channels = new ConcurrentHashMap<>();

	private ManagedChannel getChannel(String targetIpPort) {
		return channels.computeIfAbsent(targetIpPort, ChannelBuilder::buildChannel);
	}

	public boolean sendMessage(String targetIpPort, MessageData message) {
		try {
			stubFor(targetIpPort).receiveMessage(message);
			return true;
		} catch (StatusRuntimeException e) {
			return false;
		}
	}

	public boolean sendMessage(String targetIpPort, GroupDataResponse data) {
		try {
			stubFor(targetIpPort).receiveGroupInfo(data);
			return true;
		} catch (StatusRuntimeException e) {
			return false;
		}
	}	
	public boolean sendMessage(String targetIpPort, MembershipUpdate update) {
		try {
			stubFor(targetIpPort).receiveMembershipUpdate(update);
			return true;
		} catch (StatusRuntimeException e) {
			return false;
		}
	}

// same for the other two overloads


	public void shutdownAllChannels() {
        for (ManagedChannel channel : channels.values())
            if (!channel.isShutdown())
                channel.shutdown();
        channels.clear();
        System.out.println("All gRPC channels closed.");
    }

	public void removeAndCloseChannel(String targetIpPort) {
		var channel = channels.remove(targetIpPort);
		if (channel != null && !channel.isShutdown()) {
			channel.shutdown();
			System.out.println("Closed gRPC channel to: " + targetIpPort);
		}
	}
	private GComCommunicationGrpc.GComCommunicationBlockingStub stubFor(String targetIpPort) {
        return GComCommunicationGrpc.newBlockingStub(getChannel(targetIpPort)).withDeadlineAfter(5, TimeUnit.SECONDS);
    }

}
