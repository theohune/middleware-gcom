package com.gcomproject.core;

import java.util.List;
import java.util.Queue;

import com.gcomproject.core.data.MembershipMessage;
import com.gcomproject.core.data.Message;
import com.gcomproject.groupmanagement.Member;
import com.gcomproject.ordering.VectorClock;


public interface GComDebug extends GCom {
    void multicastMessageWithUserDelay(String groupId, String content, String delayedUsername, int delayMs);
	void severConnections(String groupId, List<Member> toBeSevered);

	Member showForwarder(Message message);
	Member showForwarder(MembershipMessage message);
	int getTimesMessageSeen(Message message);

	// Get ordering states
	Queue<Message> getGroupQueue(String groupId);
	VectorClock getGroupClock(String groupId);

	void resetMessageCounter();
	int getMessageCounter();

}
