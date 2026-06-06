package com.gcomproject.core.data;

import java.util.HashMap;
import java.util.List;

import com.gcomproject.groupmanagement.Member;
import com.gcomproject.network.generated.GroupDataResponse;
import com.gcomproject.ordering.VectorClock;

public class GroupRegistryDataConverter {

    public static GroupDataResponse toProto(GroupRegistryData data) {
        GroupDataResponse.Builder builder = GroupDataResponse.newBuilder()
                .setGroupId(data.getGroupId())
                .setGroupName(data.getGroupName())
                .setSenderIpPort(data.getSenderIpPort())
                .setMulticastType(ProtoConverter.toProtoMulticast(data.getMulticastType()))
                .setOrderingType(ProtoConverter.toProtoOrdering(data.getOrderingType()));

        for (Member member : data.getMembers()) {
            builder.addExistingMembers(ProtoConverter.toProtoMember(member));
        }

        if (data.getVectorClock() != null) {
            for (var clockEntry : data.getVectorClock().toMap().entrySet()) {
                builder.addVectorClock(ProtoConverter.toProtoVectorClockEntry(clockEntry));
            }
        }
        return builder.build();
    }

    public static GroupRegistryData fromProto(GroupDataResponse proto) {
        List<Member> members = proto.getExistingMembersList().stream()
                .map(ProtoConverter::fromProtoMember)
                .toList();

        VectorClock vectorClock = null;
        if (proto.getVectorClockCount() > 0) {
            var map = new HashMap<String, Integer>();
            for (var protoEntry : proto.getVectorClockList()) {
                var entry = ProtoConverter.fromProtoVectorClockEntry(protoEntry);
                map.put(entry.getKey(), entry.getValue());
            }
            vectorClock = new VectorClock(map);
        }

        return new GroupRegistryData(
                proto.getGroupId(),
                proto.getGroupName(),
                proto.getSenderIpPort(),
                ProtoConverter.fromProtoMulticast(proto.getMulticastType()),
                ProtoConverter.fromProtoOrdering(proto.getOrderingType()),
                members,
                vectorClock
        );
    }
}