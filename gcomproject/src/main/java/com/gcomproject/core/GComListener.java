package com.gcomproject.core;

import com.gcomproject.core.data.GroupRegistryData;
import com.gcomproject.core.data.Message;
import com.gcomproject.groupmanagement.MemberList;

public interface GComListener {
    // Called when a message has passed ordering and is ready to be delivered to the application
    void onMessageReceived(String groupId, Message message);
    // Called when the membership of a group changes (e.g., a member joins or leaves)
    void onMembershipChanged(String groupId, MemberList members);
	// Called when we recieve our info for our group 
	void onGroupDataReceived(GroupRegistryData groupData);

    void onMessageHeld(String groupId);
}