package com.gcomproject.ordering;
import com.gcomproject.core.data.Message;

public interface MessageOrderingModule {
    void handleIncomingMessage(Message message);
    void addGroup(String groupId);
    void removeGroup(String groupId);
    VectorClock incrementAndSnapshot(String groupId, String ownId);
    void setDeliveryCallback(DeliveryCallback callback);
    VectorClock getGroupClock(String groupId);
    void mergeGroupClock(String groupId, VectorClock clock);
}