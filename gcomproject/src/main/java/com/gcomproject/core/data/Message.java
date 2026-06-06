package com.gcomproject.core.data;

import com.gcomproject.core.MulticastType;
import com.gcomproject.core.OrderingType;
import com.gcomproject.ordering.VectorClock;
import com.gcomproject.groupmanagement.Member;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.List;
import java.util.ArrayList;

public class Message implements Deduplicatable {
    private final String messageId;           // unique ID for tracking
    private final String groupId;
    private final String content;             // the actual message contents
    private Member forwarder;    // sender
    private final Member originalSender;    // The original sender of the message
    private final OrderingType ordering;      // UNORDERED or CAUSAL
    private final MulticastType multicast;    // BASIC or RELIABLE, It this needed here? or should groupmodule decide?
    private final Instant timestamp;          // when it was created
    private final VectorClock clock; // for causal ordering
    private final List<Member> routeMembers; // for tracking the route of the message

    // Constructor for creating a new outgoing message
    public Message(String groupId, String content, Member forwarder, Member originalSender,
                   OrderingType ordering, MulticastType multicast, VectorClock clock) {
        this.messageId = UUID.randomUUID().toString();
        this.groupId = groupId;
        this.content = content;
        this.forwarder = forwarder;
        this.originalSender = originalSender;
        this.ordering = ordering;
        this.multicast = multicast;
        this.timestamp = Instant.now();
        this.clock = clock;
        this.routeMembers = new ArrayList<>();
    }

    // Constructor for rebuilding a received message from the network
    public Message(String messageId, String groupId, String content, String forwarderUsername, String forwarderIP,
                   String originalSenderUsername, String originalSenderIP, OrderingType ordering, MulticastType multicast,
                   Instant timestamp, Map<String, Integer> clockMap, List<Member> routeMembers) {
        this.messageId = messageId;
        this.groupId = groupId;
        this.content = content;
        this.forwarder = new Member(forwarderUsername, forwarderIP);
        this.originalSender = new Member(originalSenderUsername, originalSenderIP);
        this.ordering = ordering;
        this.multicast = multicast;
        this.timestamp = timestamp;
        this.clock = VectorClock.fromMap(clockMap);
        if (routeMembers != null)
            this.routeMembers = new ArrayList<>(routeMembers);
        else
            this.routeMembers = new ArrayList<>();
    }

    // Getters
    public String getMessageId()        { return messageId; }
    public String getContent()          { return content; }
    public Member getForwarder()        { return forwarder; }
    public Member getOriginalSender()   { return originalSender; }
    public String getGroupId()          { return groupId; }
    public OrderingType getOrdering()   { return ordering; }
    public MulticastType getMulticast() { return multicast; }
    public Instant getTimestamp()       { return timestamp; }
    public VectorClock getVectorClock() { return clock; }
    public String getUniqueKey()        { return groupId+":"+messageId; }
    public List<Member> getRoute()      { return routeMembers;}
    public Message copy() {
        return new Message(messageId, groupId, content, forwarder.getUsername(), forwarder.getIp(),
                originalSender.getUsername(), originalSender.getIp(), ordering, multicast, timestamp, clock.toMap(), 
                new ArrayList<>(routeMembers));
    }

    // Setters
    public void setForwarder(Member forwarder) { this.forwarder = forwarder; }
    public void addRouteMember(Member member) { this.routeMembers.add(member); }

}
