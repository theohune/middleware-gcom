package com.gcomproject.network;

import java.util.List;

import com.gcomproject.core.MulticastType;
import com.gcomproject.core.OrderingType;
import com.gcomproject.core.data.GroupRegistryData;
import com.gcomproject.core.data.MembershipMessage;
import com.gcomproject.core.data.Message;
import com.gcomproject.groupmanagement.Member;

public interface CommunicationModule {
    void startServer(int port);
    void stopServer();
    List<String> sendMessage(List<String> targetIpPorts, Message message);
    void closeChannel(String targetIpPort);
    void setNetworkListener(NetworkListener listener);

    List<String> sendMembershipUpdate(List<String> targetIpPorts, MembershipMessage update);

	List<String> sendGroupInfo(List<String> targetIpPort, GroupRegistryData data);
    
    // Naming service related methods
	public String createGroupInNamingService(String namingServiceIpPort, Member creator,String groupName, MulticastType multicastType, OrderingType orderingType);
	GroupRegistryData fetchGroupDataFromNamingService(String namingServiceIpPort, String groupId, Member selfMember);
    void leaveGroupInNamingService(String namingServiceIpPort, String groupId, Member selfMember);
}