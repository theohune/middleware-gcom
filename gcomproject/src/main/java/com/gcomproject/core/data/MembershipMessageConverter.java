package com.gcomproject.core.data;

import java.time.Instant;

import com.gcomproject.network.generated.MembershipUpdate;

public class MembershipMessageConverter {

	public static MembershipUpdate toProto(MembershipMessage message) {
		return MembershipUpdate.newBuilder()
				.setType(toProtoUpdateType(message.getType()))
				.setGroupId(message.getGroupId())
				.setForwarderSenderUsername(message.getSender().getUsername())
				.setForwarderSenderIp(message.getSender().getIp())
				.setOriginalSenderUsername(message.getSender().getUsername())
				.setOriginalSenderIp(message.getSender().getIp())
				.setTimestamp(message.getTimestamp().toString())
				.setMulticast(ProtoConverter.toProtoMulticast(message.getMulticast()))
				.setRequireStateTransfer(message.isRequireStateTransfer())
				.build();
	}

	public static MembershipMessage fromProto(MembershipUpdate proto) {
		return new MembershipMessage(
				fromProtoUpdateType(proto.getType()),
				proto.getGroupId(),
				proto.getOriginalSenderUsername(),
				proto.getOriginalSenderIp(),
				Instant.parse(proto.getTimestamp()),
				ProtoConverter.fromProtoMulticast(proto.getMulticast()),
				proto.getForwarderSenderIp(),
				proto.getForwarderSenderUsername(),
				proto.getRequireStateTransfer()
		);

	}

	private static MembershipUpdate.UpdateType toProtoUpdateType(MembershipMessage.UpdateType type) {
        return switch (type) {
            case JOIN -> MembershipUpdate.UpdateType.JOIN;
            case LEAVE -> MembershipUpdate.UpdateType.LEAVE;
            case CRASH -> MembershipUpdate.UpdateType.CRASH;
            default -> MembershipUpdate.UpdateType.JOIN;
        };
	}

	private static MembershipMessage.UpdateType fromProtoUpdateType(MembershipUpdate.UpdateType type) {
        return switch (type) {
            case JOIN -> MembershipMessage.UpdateType.JOIN;
            case LEAVE -> MembershipMessage.UpdateType.LEAVE;
            case CRASH -> MembershipMessage.UpdateType.CRASH;
            default -> MembershipMessage.UpdateType.JOIN;
        };


	}
}