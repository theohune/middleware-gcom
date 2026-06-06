package com.gcomproject.core.data;

import com.gcomproject.core.MulticastType;
import com.gcomproject.core.OrderingType;
import com.gcomproject.groupmanagement.Member;
import com.gcomproject.network.generated.ProtoMulticastType;
import com.gcomproject.network.generated.ProtoOrderingType;
import com.gcomproject.network.generated.RegistryMember;
import com.gcomproject.network.generated.VectorClockEntry;

import java.util.Map.Entry;
import java.util.Map;

public class ProtoConverter {

    public static ProtoOrderingType toProtoOrdering(OrderingType type) {
        if (type == OrderingType.CAUSAL) {
            return ProtoOrderingType.CAUSAL;
        } else {
            return ProtoOrderingType.UNORDERED;
        }
    }

    public static OrderingType fromProtoOrdering(ProtoOrderingType type) {
        if (type == ProtoOrderingType.CAUSAL) {
            return OrderingType.CAUSAL;
        } else {
            return OrderingType.UNORDERED;
        }
    }

    public static ProtoMulticastType toProtoMulticast(MulticastType type) {
        if (type == MulticastType.RELIABLE) {
            return ProtoMulticastType.RELIABLE;
        } else {
            return ProtoMulticastType.BASIC;
        }
    }

    public static MulticastType fromProtoMulticast(ProtoMulticastType type) {
        if (type == ProtoMulticastType.RELIABLE) {
            return MulticastType.RELIABLE;
        } else {
            return MulticastType.BASIC;
        }
    }

    public static RegistryMember toProtoMember(Member member) {
        return RegistryMember.newBuilder()
                .setUsername(member.getUsername())
                .setIp(member.getIp())
                .build();
    }

    public static Member fromProtoMember(RegistryMember proto) {
        return new Member(proto.getUsername(), proto.getIp());
    }

    public static VectorClockEntry toProtoVectorClockEntry(Entry<String, Integer> clockEntry) {
        return VectorClockEntry.newBuilder()
                .setClientIpPort(clockEntry.getKey())
                .setClockValue(clockEntry.getValue())
                .build();
    }

    public static Entry<String, Integer> fromProtoVectorClockEntry(VectorClockEntry proto) {
        return Map.entry(proto.getClientIpPort(), proto.getClockValue());
    }
}
