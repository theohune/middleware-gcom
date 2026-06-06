package com.gcomproject.network;

import com.gcomproject.core.data.GroupRegistryData;
import com.gcomproject.core.data.MembershipMessage;
import com.gcomproject.core.data.Message;

public interface NetworkListener {
    // Called when a chat message arrives
    void onMessageReceived(Message message);
    void onMemberShipUpdateReceived(MembershipMessage message);
	void onGroupDataResponseReceived(GroupRegistryData groupData);
    
    // Called when someone joins/leaves
    //void onMembershipUpdateReceived(MembershipUpdate update); 
}