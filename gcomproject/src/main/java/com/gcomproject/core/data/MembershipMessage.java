package com.gcomproject.core.data;

import java.time.Instant;

import com.gcomproject.core.MulticastType;
import com.gcomproject.groupmanagement.Member;

public class MembershipMessage implements Deduplicatable {

	public enum UpdateType {
		JOIN, LEAVE, CRASH
	}

	private final UpdateType type;
	private final String groupId;
	private Member sender;
	private Member forwarder;
	private final Instant timestamp;
	private final MulticastType multicastType;
	private boolean requireStateTransfer;

	// Constructor for creating a new outgoing membership message
	public MembershipMessage(UpdateType type, String groupId, Member sender, MulticastType multicastType, Member forwarder, boolean requireStateTransfer) {
		this.type = type;
		this.groupId = groupId;
		this.sender = sender;
		this.timestamp = Instant.now();
		this.multicastType = multicastType;
		this.forwarder = forwarder;
		this.requireStateTransfer = requireStateTransfer;
	}

	// Constructor for rebuilding a received membership message from the network
	public MembershipMessage(UpdateType type, String groupId, String senderUsername, String senderIp,
			Instant timestamp, MulticastType multicastType, String forwarderIp, String forwarderUsername, boolean requireStateTransfer) {
		this.type = type;
		this.groupId = groupId;
		this.sender = new Member(senderUsername, senderIp);
		this.timestamp = timestamp;
		this.multicastType = multicastType;
		this.forwarder = new Member(forwarderUsername, forwarderIp);
		this.requireStateTransfer = requireStateTransfer;
	}

	// Getters
	public UpdateType getType()             { return type; }
	public String getGroupId()              { return groupId; }
	public Member getSender()               { return sender; }
	public void setSender(Member member) {this.sender = member;}
	public Member getForwarder()            { return forwarder; }
	public Instant getTimestamp()           { return timestamp; }
	public MulticastType getMulticast()     { return multicastType; }
	public String getUniqueKey()            { return groupId+":"+type+":"+timestamp; }
	public boolean isRequireStateTransfer() { return requireStateTransfer; }
	public MembershipMessage copy() {
		return new MembershipMessage(type, groupId, sender.getUsername(), sender.getIp(),
				timestamp, multicastType, forwarder.getIp(), forwarder.getUsername(), requireStateTransfer);
	}

	public void setRequireStateTransfer(boolean require) { this.requireStateTransfer = require; }
	public void setForwarder(Member forwarder)    { this.forwarder = forwarder; }

}