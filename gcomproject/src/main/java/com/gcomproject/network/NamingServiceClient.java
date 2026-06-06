package com.gcomproject.network;

import com.gcomproject.core.MulticastType;
import com.gcomproject.core.OrderingType;
import com.gcomproject.core.data.GroupRegistryData;
import com.gcomproject.groupmanagement.Member;
import com.gcomproject.network.generated.*;

import io.grpc.StatusRuntimeException;
import java.util.ArrayList;

public class NamingServiceClient {

    public String createGroup(String namingServiceIpPort, String groupName, Member creator,  MulticastType multicastType, OrderingType orderingType) {
        var channel = ChannelBuilder.buildChannel(namingServiceIpPort);
        var stub = NamingServiceGrpc.newBlockingStub(channel);
        // Map enums
        var protoMulticast = (multicastType == MulticastType.RELIABLE) ? ProtoMulticastType.RELIABLE : ProtoMulticastType.BASIC;
        var protoOrdering = (orderingType == OrderingType.CAUSAL) ? ProtoOrderingType.CAUSAL : ProtoOrderingType.UNORDERED;
		
		var creatorProto = RegistryMember.newBuilder()
            .setUsername(creator.getUsername())
            .setIp(creator.getIp())
            .build();

        var request = CreateGroupRequest.newBuilder()
                .setGroupName(groupName)
				.setCreator(creatorProto)
                .setMulticastType(protoMulticast)
                .setOrderingType(protoOrdering)
                .build();
        try {
            var response = stub.createGroup(request);
            channel.shutdown();
            return response.getGroupId();
        } catch (StatusRuntimeException e) {
            // Naming service is not reachable.
            System.err.println("[Warning] Failed to create group in naming service");
            return null;
        } finally {
            channel.shutdown();
        }
    }

    public GroupRegistryData fetchGroupData(String namingServiceIpPort, String groupId, Member selfMember) {
        var channel = ChannelBuilder.buildChannel(namingServiceIpPort);
        var stub = NamingServiceGrpc.newBlockingStub(channel);
        var selfMemberProto = RegistryMember.newBuilder()
                .setUsername(selfMember.getUsername())
                .setIp(selfMember.getIp())
                .build();

        var request = FetchGroupRequest.newBuilder()
                .setGroupId(groupId)
                .setJoiningMember(selfMemberProto)
                .build();

        try {
            var response = stub.joinFetchGroupData(request);
            var members = new ArrayList<Member>();
            for (var m : response.getExistingMembersList()) {
                members.add(new Member(m.getUsername(), m.getIp()));
            }

            var multicastType = (response.getMulticastType() == ProtoMulticastType.RELIABLE) ? MulticastType.RELIABLE : MulticastType.BASIC;
            var orderingType = (response.getOrderingType() == ProtoOrderingType.CAUSAL) ? OrderingType.CAUSAL : OrderingType.UNORDERED;

            var groupData = new GroupRegistryData(response.getGroupId(), response.getGroupName(), response.getSenderIpPort(), multicastType, orderingType, members, null);
            return groupData;
        } catch (StatusRuntimeException e) {
            // Naming service is not reachable.
            System.err.println("[Warning] Failed to fetch group data from naming service");
            return null;

        } finally {
            channel.shutdown();
        }
    }

    public void leaveGroup(String namingServiceIpPort, String groupId, Member leavingMember) {
        var channel = ChannelBuilder.buildChannel(namingServiceIpPort);
        var stub = NamingServiceGrpc.newBlockingStub(channel);
        var leavingMemberProto = RegistryMember.newBuilder()
                .setUsername(leavingMember.getUsername())
                .setIp(leavingMember.getIp())
                .build();

        var request = LeaveGroupRequest.newBuilder()
                .setGroupId(groupId)
                .setLeavingMember(leavingMemberProto)
                .build();
        try {
            stub.leaveGroup(request);
        } catch (StatusRuntimeException e) {
            // Naming service is not reachable.
            System.err.println("[Warning] Failed to notify naming service about leaving group");
        } finally {
            channel.shutdown();
        }
    }
}
