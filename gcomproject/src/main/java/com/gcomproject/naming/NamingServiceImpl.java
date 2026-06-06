package com.gcomproject.naming;

import com.gcomproject.network.generated.*;
import com.gcomproject.core.MulticastType;
import com.gcomproject.core.OrderingType;
import com.gcomproject.core.IDGenerator;
import com.google.protobuf.Empty;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import io.grpc.Status;
import io.grpc.stub.StreamObserver;

public class NamingServiceImpl extends NamingServiceGrpc.NamingServiceImplBase {
    private final Map<String, GroupRecord> groupRegistry = new ConcurrentHashMap<>();
    private final String localIpPort;

    public NamingServiceImpl(String localIpPort) {
        this.localIpPort = localIpPort;
    }

    public void createGroup(CreateGroupRequest request, StreamObserver<CreateGroupResponse> responseObserver) {
        var groupId = IDGenerator.generateGroupId(request.getGroupName());

        // Save group info in registry
		var record = new GroupRecord(
				request.getGroupName(),
				MulticastType.valueOf(request.getMulticastType().name()),
				OrderingType.valueOf(request.getOrderingType().name())
		);

		// Add creator as first member
		record.members.put(request.getCreator().getIp(), request.getCreator());

		groupRegistry.put(groupId, record);

        System.out.println("Created group: " + request.getGroupName() + " with ID: " + groupId);
		
        var response = CreateGroupResponse.newBuilder()
                .setGroupId(groupId)
                .build();
        responseObserver.onNext(response);
        responseObserver.onCompleted();
    }

    public void joinFetchGroupData(FetchGroupRequest request, StreamObserver<GroupDataResponse> responseObserver) {
        var groupId = request.getGroupId();
        var record = groupRegistry.get(groupId);
        if (record == null) {
            System.err.println("Group not found: " + groupId);
            responseObserver.onError(Status.NOT_FOUND
                .withDescription("Group not found")
                .asRuntimeException());
            return;
        }
        var joiningMember = request.getJoiningMember();
        record.members.put(joiningMember.getIp(), joiningMember);
        System.out.println("Member " + joiningMember.getUsername() + " joined group: " + record.groupName);

        var response = GroupDataResponse.newBuilder()
                .setGroupId(groupId)
                .setGroupName(record.groupName)
                .setSenderIpPort(localIpPort)
                .setMulticastType(ProtoMulticastType.valueOf(record.multicastType.name()))
                .setOrderingType(ProtoOrderingType.valueOf(record.orderingType.name()))
                .addAllExistingMembers(record.members.values())
                .build();
        responseObserver.onNext(response);
        responseObserver.onCompleted();
    }

    public void leaveGroup(LeaveGroupRequest request, StreamObserver<Empty> responseObserver) {
        var groupId = request.getGroupId();
        var record = groupRegistry.get(groupId);
        if (record == null) {
            System.err.println("Group not found for leaving: " + groupId);
            responseObserver.onError(Status.NOT_FOUND
                .withDescription("Group not found")
                .asRuntimeException());
            return;
        }
        var leavingMember = request.getLeavingMember();
        record.members.remove(leavingMember.getIp());
        System.out.println("Member " + leavingMember.getUsername() + " left group: " + record.groupName);

        // If no members left, remove the group from registry
        if (record.members.isEmpty()) {
            groupRegistry.remove(groupId);
            System.out.println("Group " + record.groupName + " with ID " + groupId + " removed from registry (no members left).");
        }

        responseObserver.onNext(Empty.newBuilder().build());
        responseObserver.onCompleted();
    }

    private static class GroupRecord {
        final String groupName;
        final MulticastType multicastType;
        final OrderingType orderingType;
        final Map<String, RegistryMember> members = new ConcurrentHashMap<>();

        GroupRecord(String groupName, MulticastType multicastType, OrderingType orderingType) {
            this.groupName = groupName;
            this.multicastType = multicastType;
            this.orderingType = orderingType;
        }
    }
}
