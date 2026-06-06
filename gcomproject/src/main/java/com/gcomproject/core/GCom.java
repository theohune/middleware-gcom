package com.gcomproject.core;

import com.gcomproject.core.data.GroupRegistryData;
import com.gcomproject.groupmanagement.Member;
import com.gcomproject.groupmanagement.MemberList;

public interface GCom {
    GroupRegistryData createGroup(String groupName, MulticastType multicastType, OrderingType orderingType);
    GroupRegistryData joinGroup(String groupId, String clientIpPort);
    MemberList getGroupMembers(String groupId);
    void leaveGroup(String groupId);
    void multicastMessage(String groupId, String message);
    void setUsername(String username);
    void setNamingService(String namingServiceIpPort);

    // Allows GUI to listen for events such as incoming messages or membership changes
    void addGComListener(GComListener listener);

    Member getSelfMember();
}
