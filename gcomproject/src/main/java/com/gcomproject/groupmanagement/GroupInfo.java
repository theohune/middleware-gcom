package com.gcomproject.groupmanagement;

import com.gcomproject.core.MulticastType;
import com.gcomproject.core.OrderingType;

public class GroupInfo {
    private final String groupId;
    private final String groupName;
    private final MulticastType multicastType;
    private final OrderingType orderingType;

    public GroupInfo(String groupId, String groupName, MulticastType multicastType, OrderingType orderingType) {
        this.groupId = groupId;
        this.groupName = groupName;
        this.multicastType = multicastType;
        this.orderingType = orderingType;
    }

    public String getGroupId() { return groupId; }
    public String getGroupName() { return groupName; }
    public MulticastType getMulticastType() { return multicastType; }
    public OrderingType getOrderingType() { return orderingType; }
}