package com.gcomproject.network;

import com.gcomproject.core.data.GroupRegistryData;
import com.gcomproject.core.data.GroupRegistryDataConverter;
import com.gcomproject.core.data.MembershipMessage;
import com.gcomproject.core.data.MembershipMessageConverter;
import com.gcomproject.core.data.Message;
import com.gcomproject.core.data.MessageConverter;
import com.gcomproject.network.generated.GComCommunicationGrpc.GComCommunicationImplBase;
import com.gcomproject.network.generated.GroupDataResponse;
import com.gcomproject.network.generated.MembershipUpdate;
import com.gcomproject.network.generated.MessageData;
import com.google.protobuf.Empty;

import io.grpc.stub.StreamObserver;

public class GComServer extends GComCommunicationImplBase{

    private final NetworkListener networkListener;

    public GComServer(NetworkListener listener) {
        this.networkListener = listener;
    }

    @Override
    public void receiveMessage(MessageData message,StreamObserver<Empty> responseObserver) {

        // Convert protobuf MessageData to internal Message format
        Message internalMessage = MessageConverter.fromProto(message);

        // Trigger the callback to the message ordering module
        if (networkListener != null)
            networkListener.onMessageReceived(internalMessage);

        // ACK
        responseObserver.onNext(Empty.newBuilder().build());
        responseObserver.onCompleted();
    }

    @Override
    public void receiveMembershipUpdate(MembershipUpdate update, StreamObserver<Empty> responseObserver) {

        MembershipMessage internalMessage = MembershipMessageConverter.fromProto(update);
        if (networkListener != null)
            networkListener.onMemberShipUpdateReceived(internalMessage);

        // ACK
        responseObserver.onNext(Empty.newBuilder().build());
        responseObserver.onCompleted();
    }

	@Override
	public void receiveGroupInfo(GroupDataResponse data, StreamObserver<Empty> responseObserver)
	{
		GroupRegistryData groupData = GroupRegistryDataConverter.fromProto(data);
		if (networkListener != null)
            networkListener.onGroupDataResponseReceived(groupData);

		responseObserver.onNext(Empty.newBuilder().build());
        responseObserver.onCompleted();
	}
}
