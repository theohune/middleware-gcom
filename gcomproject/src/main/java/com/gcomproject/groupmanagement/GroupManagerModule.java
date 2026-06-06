package com.gcomproject.groupmanagement;

import java.util.List;

import com.gcomproject.core.MulticastType;
import com.gcomproject.core.OrderingType;
import com.gcomproject.core.data.GroupRegistryData;
import com.gcomproject.network.CommunicationModule;

public interface GroupManagerModule {

	public MemberList getMembers(String groupId);

	public void addMemberToGroup(String groupId, Member member);

	public void removeMemberFromGroup(String groupId, Member member, CommunicationModule communicator);

	public boolean isMemberInGroup(String groupId, Member member);

	public String createGroup(String groupName, Member selfMember, MulticastType multicastType,
			OrderingType orderingType, CommunicationModule communicator);

	public String getGroupName(String groupId);

	public MulticastType getGroupMulticastType(String groupId);

	public OrderingType getGroupOrderingType(String groupId);

	public Boolean groupIsJoined(String groupId);

	public GroupRegistryData joinGroup(String groupId, Member selfMember, CommunicationModule communicator, String clientIpPort);

	public void leaveGroup(String groupId, Member selfMember, CommunicationModule communicator);

	public void setNamingServiceIpPort(String namingServiceIpPort);

	public List<String> updateLocalState(GroupRegistryData groupData);

	public void addAllertedGroup(String groupId);

	public void removeAllertedGroup(String groupId);

	public boolean isAllertedGroup(String groupId);
}