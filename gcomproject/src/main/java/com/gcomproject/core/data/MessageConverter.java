package com.gcomproject.core.data;

import com.gcomproject.network.generated.MessageData;
import com.gcomproject.groupmanagement.Member;

import java.time.Instant;
import java.util.List;

public class MessageConverter {

    // Convert internal Message to proto MessageData for sending
    public static MessageData toProto(Message message) {
        MessageData.Builder builder = MessageData.newBuilder()
                .setMessageId(message.getMessageId())
                .setGroupId(message.getGroupId())
                .setMessageContent(message.getContent())
                .setForwarderSenderUsername(message.getForwarder().getUsername())
                .setForwarderSenderIp(message.getForwarder().getIp())
                .setOriginalSenderUsername(message.getOriginalSender().getUsername())
                .setOriginalSenderIp(message.getOriginalSender().getIp())
                .setOrdering(ProtoConverter.toProtoOrdering(message.getOrdering()))
                .setMulticast(ProtoConverter.toProtoMulticast(message.getMulticast()))
                .setTimestamp(message.getTimestamp().toString())
                .putAllVectorClock(message.getVectorClock().toMap());
        
        for (Member member : message.getRoute())
            builder.addRouteMembers(ProtoConverter.toProtoMember(member));

        return builder.build();
    }

    // Convert received proto MessageData → internal Message
    public static Message fromProto(MessageData proto) {
        List<Member> routeMembers = proto.getRouteMembersList().stream()
                .map(ProtoConverter::fromProtoMember)
                .toList();
        return new Message(
                proto.getMessageId(),
                proto.getGroupId(),
                proto.getMessageContent(),
                proto.getForwarderSenderUsername(),
                proto.getForwarderSenderIp(),
                proto.getOriginalSenderUsername(),
                proto.getOriginalSenderIp(),
                ProtoConverter.fromProtoOrdering(proto.getOrdering()),
                ProtoConverter.fromProtoMulticast(proto.getMulticast()),
                Instant.parse(proto.getTimestamp()),
                proto.getVectorClockMap(),
                routeMembers
        );
    }
}
