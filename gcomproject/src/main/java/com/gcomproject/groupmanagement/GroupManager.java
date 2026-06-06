package com.gcomproject.groupmanagement;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.gcomproject.core.IDGenerator;
import com.gcomproject.core.MulticastType;
import com.gcomproject.core.OrderingType;
import com.gcomproject.core.data.GroupRegistryData;
import com.gcomproject.core.data.MembershipMessage;
import com.gcomproject.network.CommunicationModule;

public class GroupManager implements GroupManagerModule {

	private final Map<String, MemberList> groupsMembersMap = new ConcurrentHashMap<>();
	private final Map<String, GroupInfo> groupInfoMap = new ConcurrentHashMap<>();
	private final List<String> allertedGroups = new ArrayList<>(); 
	private String namingServiceIpPort;

	public GroupManager(String namingServiceIpPort) {
		this.namingServiceIpPort = namingServiceIpPort;
	}

	public MemberList getMembers(String groupId) {
		MemberList members = groupsMembersMap.get(groupId);
		if (members == null || members.isEmpty())
			return new MemberList();
		return MemberList.copyOf(members);
	}

	public void addMemberToGroup(String groupId, Member member) {
		MemberList groupMembers = groupsMembersMap.computeIfAbsent(groupId, k -> new MemberList());
		groupMembers.add(member);
	}

	public void removeMemberFromGroup(String groupId, Member member, CommunicationModule communicator) {
		MemberList groupMembers = groupsMembersMap.get(groupId);
		if (groupMembers != null) {
			groupMembers.remove(member.getIp());
			if (groupMembers.isEmpty()) {
				groupsMembersMap.remove(groupId);
			}
		}

		if(!isIpPortInAnyGroup(member.getIp())) {
			communicator.closeChannel(member.getIp());
		}
	}

	public boolean isMemberInGroup(String groupId, Member member) {
		MemberList groupMembers = groupsMembersMap.get(groupId);
		if (groupMembers == null)
			return false;
		return groupMembers.contains(member.getIp());
	}

	public String createGroup(String groupName, Member selfMember, MulticastType multicastType, OrderingType orderingType, CommunicationModule communicator) {
		String groupId = null;
		
		if (NamingServiceActive())
			groupId = communicator.createGroupInNamingService(namingServiceIpPort, selfMember, groupName, multicastType, orderingType);

		if (groupId == null) // Fallback to local group creation if naming service is not reachable.
			groupId = IDGenerator.generateGroupId(groupName);

		groupsMembersMap.putIfAbsent(groupId, new MemberList());
		groupInfoMap.putIfAbsent(groupId, new GroupInfo(groupId, groupName, multicastType, orderingType));
		addMemberToGroup(groupId, selfMember);
		return groupId;
	}

	public String getGroupName(String groupId) {
		GroupInfo info = groupInfoMap.get(groupId);
		return info != null ? info.getGroupName() : null;
	}

	public MulticastType getGroupMulticastType(String groupId) {
		GroupInfo info = groupInfoMap.get(groupId);
		return info != null ? info.getMulticastType() : null;
	}

	public OrderingType getGroupOrderingType(String groupId) {
		GroupInfo info = groupInfoMap.get(groupId);
		return info != null ? info.getOrderingType() : null;
	}

	public Boolean groupIsJoined(String groupId) {
		return groupInfoMap.containsKey(groupId);
	}

	public void addAllertedGroup(String groupId){
		allertedGroups.add(groupId);
	}

	public void removeAllertedGroup(String groupId){
		allertedGroups.remove(groupId);
	}

	public boolean isAllertedGroup(String groupId)
	{
		return allertedGroups.contains(groupId);
	}

	public GroupRegistryData joinGroup(String groupId, Member selfMember, CommunicationModule communicator, String clientIpPort) {
		if (groupId == null || groupId.trim().isEmpty())
			throw new IllegalArgumentException("Group id cannot be null or empty.");
		if (groupIsJoined(groupId))
			throw new IllegalArgumentException("Already joined group with ID " + groupId);

		List<String> targetIpPorts = new ArrayList<>();
		if (clientIpPort == null || clientIpPort.trim().isEmpty()) { // fetch from namingservice
			GroupRegistryData groupData = communicator.fetchGroupDataFromNamingService(namingServiceIpPort, groupId,
					selfMember);
					
			if (groupData != null)
				targetIpPorts = updateLocalState(groupData);
			else throw new IllegalStateException("Failed to fetch group data from naming service for group ID: ");
		} else
			targetIpPorts.add(clientIpPort);

		if (targetIpPorts.isEmpty())
			throw new IllegalStateException("Could not find any members in target group.");

		addMemberToGroup(groupId, selfMember);
		MembershipMessage updateMessage = new MembershipMessage(MembershipMessage.UpdateType.JOIN, groupId, selfMember, MulticastType.RELIABLE, selfMember, true);

		communicator.sendMembershipUpdate(targetIpPorts, updateMessage);
		return new GroupRegistryData(groupId, getGroupName(groupId), "", getGroupMulticastType(groupId), getGroupOrderingType(groupId), getMembers(groupId).getAll(), null);
	}

	public void leaveGroup(String groupId, Member selfMember, CommunicationModule communicator) {
		if (groupId == null || groupId.trim().isEmpty())
			throw new IllegalArgumentException("Group id cannot be null or empty.");
		if (!groupIsJoined(groupId))
			throw new IllegalArgumentException("Group with ID " + groupId + " is not joined.");

		communicator.leaveGroupInNamingService(namingServiceIpPort, groupId, selfMember);
		MembershipMessage updateMessage = new MembershipMessage(MembershipMessage.UpdateType.LEAVE, groupId, selfMember, MulticastType.RELIABLE, selfMember, false);
		
		MemberList groupMembers = getMembers(groupId);
		List<String> targetIpPorts = new ArrayList<>();
		for (Member member : groupMembers.getAll()) {
			targetIpPorts.add(member.getIp());
		}
		
		groupsMembersMap.remove(groupId);
		groupInfoMap.remove(groupId);
		if (!targetIpPorts.isEmpty())
			communicator.sendMembershipUpdate(targetIpPorts, updateMessage);

		// If any of the group members are not in any other group, 
		// we can close the channel to them.
		for (var ip : targetIpPorts)
			if (!ip.equals(selfMember.getIp()) && !isIpPortInAnyGroup(ip))
				communicator.closeChannel(ip);
	}

	public void setNamingServiceIpPort(String namingServiceIpPort) {
		this.namingServiceIpPort = namingServiceIpPort;
	}

	public List<String> updateLocalState(GroupRegistryData groupData) {

		GroupInfo groupInfo = new GroupInfo(
				groupData.getGroupId(),
				groupData.getGroupName(),
				groupData.getMulticastType(),
				groupData.getOrderingType());

		MemberList memberList = new MemberList();
		List<String> targetIps = new ArrayList<>();

		for (Member member : groupData.getMembers()) {
			memberList.add(member);
			targetIps.add(member.getIp());
		}
		groupInfoMap.put(groupData.getGroupId(), groupInfo);
		groupsMembersMap.put(groupData.getGroupId(), memberList);

		return targetIps;
	}

	private boolean NamingServiceActive() {
		var active = namingServiceIpPort != null && !namingServiceIpPort.trim().isEmpty();
		return active;
	}

	private boolean isIpPortInAnyGroup(String ip) {
		for (MemberList groupMembers : groupsMembersMap.values())
			if (groupMembers.contains(ip))
				return true;

		return false;
	}
}
