package com.gcomproject.core;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;

import com.gcomproject.core.data.GroupRegistryData;
import com.gcomproject.core.data.MembershipMessage;
import com.gcomproject.core.data.MembershipMessage.UpdateType;
import com.gcomproject.core.data.Message;
import com.gcomproject.groupmanagement.GroupManagerModule;
import com.gcomproject.groupmanagement.Member;
import com.gcomproject.groupmanagement.MemberList;
import com.gcomproject.network.CommunicationModule;
import com.gcomproject.network.DebugCommunicationModule;
import com.gcomproject.network.NetworkListener;
import com.gcomproject.network.NetworkUtils;
import com.gcomproject.network.generated.MembershipUpdate;
import com.gcomproject.ordering.MessageOrderingModule;
import com.gcomproject.ordering.MessageOrderingModuleDbug;
import com.gcomproject.ordering.VectorClock;

public class GComImpl implements GCom, NetworkListener, GComDebug {
    private final CommunicationModule communicator;
    private final MessageOrderingModule messageOrderer;
    private final GroupManagerModule groupManager;
    private final DuplicateMessageChecker duplicateChecker;
    private final List<GComListener> listeners = new ArrayList<>();
    private final Member selfMember;

    public GComImpl(CommunicationModule communicator, MessageOrderingModule messageOrderer, GroupManagerModule groupManager, int port) {
        this.communicator = communicator;
        this.communicator.setNetworkListener(this);
        this.messageOrderer = messageOrderer;
        this.groupManager = groupManager;
        this.duplicateChecker = new DuplicateMessageChecker();
        this.selfMember = new Member("self", NetworkUtils.getRealLocalIp() + ":" + port);

        setMessageDeliveryCallback();

        communicator.startServer(port);
    }

    public void onMessageReceived(Message message) {
        if (duplicateChecker.isDuplicate(message))
        {
            System.err.println("Duplicate message detected: <"+ message.getUniqueKey()+">");
            return;
        }

        messageOrderer.handleIncomingMessage(message);

        // Notify listeners that a message was received (may still be in hold-back)
        // Differs from callback
        for (GComListener listener : listeners) {
            listener.onMessageHeld(message.getGroupId());
        }

        if (message.getMulticast() == MulticastType.BASIC
                || message.getForwarder().getIp().equals(selfMember.getIp())
                || message.getOriginalSender().getIp().equals(selfMember.getIp()))
            return;


        MemberList members = groupManager.getMembers(message.getGroupId());
        members.remove(message.getForwarder().getIp());
        members.remove(message.getOriginalSender().getIp());
        members.remove(selfMember.getIp());

        if (members.isEmpty()) {
            System.err.println("No members in group " + message.getGroupId() + " to send the message to.");
            return;
        }
        var newMessage = message.copy();
        newMessage.setForwarder(selfMember);
        newMessage.addRouteMember(selfMember);
        System.out.println("Forwarding message to members: " + members.getAllIps());
        var crashes= communicator.sendMessage(members.getAllIps(), newMessage);
        handleCrashedMembers(newMessage.getGroupId(), members, crashes);

    }
    
    public void onMemberShipUpdateReceived(MembershipMessage message){
        if (duplicateChecker.isDuplicate(message))
        {
            System.err.println("Duplicate message detected: <"+ message.getUniqueKey()+">");
            return;
        }
        if (message.getSender().getIp().equals(selfMember.getIp()))
            return;
        System.err.println("Got membership update of type <"+message.getType() +"> from: "+message.getSender().getUsername());
		
        // Handle group operation
        var type = message.getType();
        if (type == UpdateType.JOIN) {
            groupManager.addMemberToGroup(message.getGroupId(), message.getSender());
            if (message.isRequireStateTransfer()) {
                GroupRegistryData groupData = buildGroupRegistryData(message.getGroupId());
                List<String> requester = new ArrayList<>();
                requester.add(message.getSender().getIp());
                var crashes = communicator.sendGroupInfo(requester, groupData);
                handleCrashedMembers(message.getGroupId(), groupManager.getMembers(message.getGroupId()), crashes);
            }

        } else if (type == UpdateType.LEAVE || type == UpdateType.CRASH) {
            groupManager.removeMemberFromGroup(message.getGroupId(), message.getSender(), communicator);
        }

        // Notify GUI
        for (GComListener listener : listeners) {
            listener.onMembershipChanged(message.getGroupId(), groupManager.getMembers(message.getGroupId()));
        }

        //message.get
        if (message.getMulticast() == MulticastType.BASIC)
            return;

        MemberList members = groupManager.getMembers(message.getGroupId());
        members.remove(message.getForwarder().getIp());
        members.remove(message.getSender().getIp());
        members.remove(selfMember.getIp());

        if (members.isEmpty()) {
            System.err.println("No members in group " + message.getGroupId() + " to send the message to.");
            return;
        }
        var newMessage = message.copy();
        newMessage.setForwarder(selfMember);
        newMessage.setRequireStateTransfer(false);
        System.out.println("Forwarding memberShipUpdate to members: " + members.getAllIps());
        var crashes = communicator.sendMembershipUpdate(members.getAllIps(), newMessage);
        handleCrashedMembers(newMessage.getGroupId(), members, crashes);	
    }
	
	public void onGroupDataResponseReceived(GroupRegistryData groupData)
	{
        System.out.println("Received group data from " + groupData.getSenderIpPort() + " for group " + groupData.getGroupId());
        // Update the vector clocks to the newest.
        if (groupData.getVectorClock() != null)
            messageOrderer.mergeGroupClock(groupData.getGroupId(), groupData.getVectorClock());
		// Check so that we dont redundantly send the same announcement on each recieve 
		if(!groupManager.isAllertedGroup(groupData.getGroupId()))
		{
			groupManager.updateLocalState(groupData);
			groupManager.addAllertedGroup(groupData.getGroupId());
			for(GComListener listener : listeners){
				listener.onGroupDataReceived(groupData);
			}

			if(groupData.getMembers().isEmpty())
				    throw new IllegalStateException("Received group data with no members for group: " + groupData.getGroupId());
			List<String> targetIpPorts = new ArrayList<>();

			for(Member member : groupData.getMembers())
			    targetIpPorts.add(member.getIp());

            targetIpPorts.remove(selfMember.getIp());
            targetIpPorts.remove(groupData.getSenderIpPort());

			MembershipMessage joinAnnouncement = buildMembershipMessage(groupData.getGroupId(), MembershipMessage.UpdateType.JOIN);
            joinAnnouncement.setRequireStateTransfer(true); // We want to get the vector clocks from everyone
			var crashes = communicator.sendMembershipUpdate(targetIpPorts, joinAnnouncement);
            var groupId = groupData.getGroupId();
            handleCrashedMembers(groupId, groupManager.getMembers(groupId), crashes);	
		}
				
	}

    public GroupRegistryData createGroup(String groupName, MulticastType multicastType, OrderingType orderingType) {
        if (groupName == null || groupName.trim().isEmpty())
            throw new IllegalArgumentException("Group name cannot be null or empty.");

        String groupId = groupManager.createGroup(groupName, selfMember, multicastType, orderingType, communicator);
        messageOrderer.addGroup(groupId);
        System.out.println("Created group with ID: " + groupId);
        return new GroupRegistryData(groupId, groupName, selfMember.getIp(), multicastType, orderingType, List.of(selfMember), null);
    }

    public GroupRegistryData joinGroup(String groupId, String clientIpPort) {
        if (groupManager.groupIsJoined(groupId))
            throw new IllegalArgumentException("Group with ID " + groupId + " already joined.");

        try {
            GroupRegistryData data = groupManager.joinGroup(groupId, selfMember, communicator, clientIpPort);
            messageOrderer.addGroup(groupId);
            return data;
        }
        catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    public void leaveGroup(String groupId) {
        if (groupId == null || groupId.trim().isEmpty())
            throw new IllegalArgumentException("Group id cannot be null or empty.");
        if (!groupManager.groupIsJoined(groupId))
            throw new IllegalArgumentException("Group with ID " + groupId + " is not joined.");

        messageOrderer.removeGroup(groupId);
        groupManager.leaveGroup(groupId, selfMember, communicator);
    }

    public MemberList getGroupMembers(String groupId){
        return groupManager.getMembers(groupId);
    }

    public void multicastMessage(String groupId, String content) {
        MemberList members = groupManager.getMembers(groupId);
        if (members.isEmpty()) return;

        var crashes = communicator.sendMessage(members.getAllIps(), buildMessage(groupId, content));
		handleCrashedMembers(groupId, members, crashes);	
    }

	

    public void setUsername(String username) {
        this.selfMember.setUsername(username);
    }

    public void setNamingService(String namingServiceIpPort) {
        groupManager.setNamingServiceIpPort(namingServiceIpPort);
    }

    public void addGComListener(GComListener listener) {
        listeners.add(listener);
    }

    public void setMessageDeliveryCallbackList(List <Message> messages) {
        messageOrderer.setDeliveryCallback(messages::add);
    }

    // Dbug function
    // -------------------------------------------------------------------------
    public void multicastMessageWithUserDelay(String groupId, String content, String delayedUsername, int delayMs) {
        MemberList members = groupManager.getMembers(groupId);
		
        if (members.isEmpty()) return;

        Message msg = buildMessage(groupId, content);
        for (Member member : members.getAll()) {
            if (member.getUsername().equals(delayedUsername)) {
                members.remove(member.getIp());
                new Thread(() -> {
                    try {
                        Thread.sleep(delayMs);
                        var crash = communicator.sendMessage(List.of(member.getIp()), msg);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                }).start();
            }
        }
        var crashes = communicator.sendMessage(members.getAllIps(), msg);
        handleCrashedMembers(groupId, members, crashes);		
    }

	public void severConnections(String groupId, List<Member> toBeSevered)
	{
		for(Member member : toBeSevered)
		{
            if(member.equals(selfMember))
                break;
			groupManager.removeMemberFromGroup(groupId, member, communicator);
		}
		
	}

	public Member showForwarder(Message message)
	{
		return message.getForwarder();
	}

	public Member showForwarder(MembershipMessage message)
	{
		return message.getForwarder();

	}

	public int getTimesMessageSeen(Message message)
	{
		return duplicateChecker.getDuplicateCount(message.getUniqueKey());
	}

    public int getMessageCounter(){
        DebugCommunicationModule dcom = (DebugCommunicationModule) communicator;
        return dcom.getMessageCounter();
    }

    public void resetMessageCounter(){
        DebugCommunicationModule dcom = (DebugCommunicationModule) communicator;
        dcom.resetMessageCounter();
    }

    public Queue<Message> getGroupQueue(String groupId){
        MessageOrderingModuleDbug dbug = (MessageOrderingModuleDbug) messageOrderer;
        if (dbug == null) {
            System.err.println("MessageOrderingModule does not support debugging features.");
            return null;
        }
        return dbug.getGroupQueue(groupId);
    }
    public VectorClock getGroupClock(String groupId){
        return messageOrderer.getGroupClock(groupId);
    }

    public Member getSelfMember(){
        return selfMember;
    }



    // Private Helpers
    // -------------------------------------------------------------------------

    private void setMessageDeliveryCallback() {
        messageOrderer.setDeliveryCallback(message -> {
            for (GComListener listener : listeners) {
                listener.onMessageReceived(message.getGroupId(), message);
            }
        });
    }

    private Message buildMessage(String groupId, String content) {
        var multicastType = groupManager.getGroupMulticastType(groupId);
        var orderingType  = groupManager.getGroupOrderingType(groupId);
        var vectorClock   = messageOrderer.incrementAndSnapshot(groupId, selfMember.getUsername());
        var message = new Message(groupId, content, selfMember, selfMember, orderingType, multicastType, vectorClock);
        message.addRouteMember(selfMember);
        return message;
    }

	private GroupRegistryData buildGroupRegistryData(String groupId) {
		return new GroupRegistryData(
			groupId,
			groupManager.getGroupName(groupId),
            selfMember.getIp(),
			groupManager.getGroupMulticastType(groupId),
			groupManager.getGroupOrderingType(groupId),
			groupManager.getMembers(groupId).getAll(),
            messageOrderer.getGroupClock(groupId)
		);
	}

	private MembershipMessage buildMembershipMessage(String groupId, MembershipMessage.UpdateType type) {
		return new MembershipMessage(type, groupId, selfMember, MulticastType.RELIABLE, selfMember, false);
	}


	private void handleCrashedMembers(String groupId, MemberList memberList, List<String> crashes){
		for (var crashedIp : crashes) {
            Member crashedMember = memberList.get(crashedIp);
            if (crashedMember == null)
                continue;
            var message = buildMembershipMessage(groupId, UpdateType.CRASH);
            message.setSender(crashedMember);
            message.setForwarder(crashedMember);
            onMemberShipUpdateReceived(message);
        }
	}
}	
