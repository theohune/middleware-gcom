package com.gcomproject.core.data;

import com.gcomproject.core.MulticastType;
import com.gcomproject.core.OrderingType;
import com.gcomproject.groupmanagement.Member;
import com.gcomproject.ordering.VectorClock;

import java.util.ArrayList;
import java.util.List;

public class GroupRegistryData {
    private final String groupId;
    private final String groupName;
    private final String senderIpPort;
    private final MulticastType multicastType;
    private final OrderingType orderingType;
    private final List<Member> existingMembers;
    private final VectorClock vectorClock;

    public GroupRegistryData(String groupId, String groupName, String senderIpPort, MulticastType multicastType, 
                             OrderingType orderingType, List<Member> existingMembers, VectorClock vectorClock) {
        this.groupId = groupId;
        this.groupName = groupName;
        this.senderIpPort = senderIpPort;
        this.multicastType = multicastType;
        this.orderingType = orderingType;
        this.existingMembers = existingMembers;
        this.vectorClock = vectorClock;
    }

    public String getGroupId() { return groupId; }
    public String getGroupName() { return groupName; }
    public String getSenderIpPort() { return senderIpPort; }
    public MulticastType getMulticastType() { return multicastType; }
    public OrderingType getOrderingType() { return orderingType; }
    public List<Member> getMembers() { return new ArrayList<>(existingMembers); }
    public VectorClock getVectorClock() { return vectorClock == null ? null : vectorClock.copy(); }
}