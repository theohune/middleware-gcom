package com.gcomproject.ordering;

import com.gcomproject.core.data.Message;

import java.util.Queue;

public interface MessageOrderingModuleDbug extends MessageOrderingModule {
     Queue<Message> getGroupQueue(String groupId);
}
