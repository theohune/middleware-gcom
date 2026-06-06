package com.gcomproject.network;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import com.gcomproject.core.MulticastType;
import com.gcomproject.core.OrderingType;
import com.gcomproject.core.data.GroupRegistryData;
import com.gcomproject.core.data.GroupRegistryDataConverter;
import com.gcomproject.core.data.MembershipMessage;
import com.gcomproject.core.data.MembershipMessageConverter;
import com.gcomproject.core.data.Message;
import com.gcomproject.core.data.MessageConverter;
import com.gcomproject.groupmanagement.Member;
import com.gcomproject.network.generated.GroupDataResponse;
import com.gcomproject.network.generated.MembershipUpdate;
import com.gcomproject.network.generated.MessageData;

import io.grpc.Server;
import io.grpc.ServerBuilder;

public class GrpcCommunication implements CommunicationModule, DebugCommunicationModule{
	private Server server;
	private GComClient client;
	private NamingServiceClient namingServiceClient;
	private NetworkListener networkListener;

	private int messageCounter;

	public void setNetworkListener(NetworkListener listener) {
		this.networkListener = listener;
	}

	public void startServer(int port) {
		try {
			server = ServerBuilder.forPort(port)
					.addService(new GComServer(this.networkListener))
					.build()
					.start();
			System.out.println("gRPC server started on port: " + port);

			addShutdownHook();
		} catch (Exception e) {
			System.err.println("Failed to start gRPC server: " + e.getMessage());
		}
	}

	public void stopServer() {
		if (server == null || server.isShutdown())
			return;
		try {
			if (client != null)
				client.shutdownAllChannels();
			server.shutdownNow();
			server.awaitTermination(1, TimeUnit.SECONDS);
			System.out.println("gRPC server stopped.");
		} catch (Exception e) {
			System.err.println("gRPC server interrupted during shutdown");
		}
	}

	public List<String> sendMessage(List<String> targetIpPorts, Message message) {
		List<String> crashedClients = new ArrayList<>();
		if (client == null)
			client = new GComClient();

		MessageData protoMessage = MessageConverter.toProto(message);
		for (String target : targetIpPorts) {
			if(!client.sendMessage(target, protoMessage))
				crashedClients.add(target);
			messageCounter++;
		}
		return crashedClients;
	}

	public List<String> sendMembershipUpdate(List<String> targetIpPorts, MembershipMessage update) {
		List<String> crashedClients = new ArrayList<>();
		if (client == null)
			client = new GComClient();

		MembershipUpdate protoMessage = MembershipMessageConverter.toProto(update);
		for (String target : targetIpPorts) {
			if(!client.sendMessage(target, protoMessage))
				crashedClients.add(target);
			messageCounter++;
		}
		return crashedClients;

	}

	public void closeChannel(String targetIpPort) {
		if (client != null)
			client.removeAndCloseChannel(targetIpPort);
	}

	public List<String> sendGroupInfo(List<String> targetIpPorts, GroupRegistryData data){
		List<String> crashedClients = new ArrayList<>();
		if (client == null)
			client = new GComClient();

		GroupDataResponse protoMessage = GroupRegistryDataConverter.toProto(data);
		for (String target : targetIpPorts) {
			if(!client.sendMessage(target, protoMessage))
				crashedClients.add(target);
			messageCounter++;
		}
		return crashedClients;
		
	}
	private void addShutdownHook() {
		Runtime.getRuntime().addShutdownHook(new Thread(() -> {
			System.out.println("Shutting down gRPC server...");
			if (server != null) {
				this.stopServer();
			}
		}));
	}

	public String createGroupInNamingService(String namingServiceIpPort, Member creator,String groupName, MulticastType multicastType,
			OrderingType orderingType) {
		if (namingServiceClient == null)
			namingServiceClient = new NamingServiceClient();
		messageCounter++;
		return namingServiceClient.createGroup(namingServiceIpPort, groupName, creator, multicastType, orderingType);
	}

	public GroupRegistryData fetchGroupDataFromNamingService(String namingServiceIpPort, String groupId,
			Member selfMember) {
		if (namingServiceClient == null)
			namingServiceClient = new NamingServiceClient();
		messageCounter++;
		return namingServiceClient.fetchGroupData(namingServiceIpPort, groupId, selfMember);
	}

	public void leaveGroupInNamingService(String namingServiceIpPort, String groupId, Member selfMember) {
		if (namingServiceClient == null)
			namingServiceClient = new NamingServiceClient();
		messageCounter++;
		namingServiceClient.leaveGroup(namingServiceIpPort, groupId, selfMember);
	}

	public int getMessageCounter() {
		return this.messageCounter;
	}

	public void resetMessageCounter() {
		this.messageCounter = 0;

	}
}
