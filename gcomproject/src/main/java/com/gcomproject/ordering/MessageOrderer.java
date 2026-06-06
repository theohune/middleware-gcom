package com.gcomproject.ordering;

import com.gcomproject.core.OrderingType;
import com.gcomproject.core.data.Message;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.LinkedBlockingQueue;


/**
 * Currently only increment on send. Needs rework of canDeliver if increment on release too.
 */
public class MessageOrderer implements MessageOrderingModule, MessageOrderingModuleDbug {

    public DeliveryCallback deliveryCallback;

    private final Map<String, VectorClock> groupClocks;
    private final Map<String, Queue<Message>> waitingMessages;

    public MessageOrderer() {
        this.groupClocks     = new ConcurrentHashMap<>();
        this.waitingMessages = new ConcurrentHashMap<>();
    }

    // Group Management
    // -------------------------------------------------------------------------

    public boolean groupExists(String groupId){
        return groupClocks.containsKey(groupId);
    }

    public void addGroup(String groupId) {
        if (groupClocks.containsKey(groupId)) {
            throw new IllegalStateException("Group already exists: " + groupId);
        }
        groupClocks.put(groupId, new VectorClock());
        waitingMessages.put(groupId, new LinkedBlockingQueue<>());
    }

    public void removeGroup(String groupId) {
        requireGroup(groupId);
        groupClocks.remove(groupId);
        waitingMessages.remove(groupId);
    }

    // Clock getters and setters
    // -------------------------------------------------------------------------

    public VectorClock incrementAndSnapshot(String groupId, String ownId) {
        requireGroup(groupId);
        VectorClock clock = groupClocks.get(groupId);
        clock.increment(ownId);
        return new VectorClock(clock.toMap()); // snapshot copy
    }

    public void mergeGroupClock(String groupId, VectorClock clock) {
        requireGroup(groupId);
        VectorClock myClock = groupClocks.get(groupId);
        myClock.merge(clock);
    }

    // Message handling
    // -------------------------------------------------------------------------

    public void handleIncomingMessage(Message message) {
        String groupId = message.getGroupId();
        String senderUsername = message.getOriginalSender().getUsername();

        // Discard message if group does not exist
        if(!groupExists(groupId)){
            System.err.println("Group does not exist: " + groupId);
            return;
        }

        // Does not need merge, as clock does not increment upon sending unordered
        if(message.getOrdering() == OrderingType.UNORDERED){
            deliver(message);
            return;
        }

        VectorClock clock = groupClocks.get(groupId);

        if (canDeliver(senderUsername, clock, message.getVectorClock())) {
            deliver(message, clock);
            reCheckWaiting(groupId);
        } else {
            waitingMessages.get(groupId).add(message);
        }
    }

    // Setters
    // -------------------------------------------------------------------------
    public void setDeliveryCallback(DeliveryCallback callback) {
        this.deliveryCallback = callback;
    }

    // Helpers
    // -------------------------------------------------------------------------

    /** Deliver a message: add to deliverable queue and advance the group clock. */
    private void deliver(Message message, VectorClock clock) {
        clock.merge(message.getVectorClock());   // advance the group clock
        if (deliveryCallback != null)
            deliveryCallback.onMessageReady(message);
    }

    private void deliver(Message message) {
        if (deliveryCallback != null)
            deliveryCallback.onMessageReady(message);
    }

    /**
     * After delivering a message, re-scan the waiting queue for that group.
     * Repeats until a loop finds nothing deliverable.
     */
    private void reCheckWaiting(String groupId) {
        Queue<Message> waiting = waitingMessages.get(groupId);
        VectorClock clock = groupClocks.get(groupId);

        boolean delivered = true;
        while (delivered) {
            delivered = false;
            Iterator<Message> it = waiting.iterator();
            while (it.hasNext()) {
                Message pending = it.next();
                String senderUsername = pending.getOriginalSender().getUsername();
                if (canDeliver(senderUsername, clock, pending.getVectorClock())) {
                    it.remove();
                    deliver(pending, clock);
                    delivered = true; // restart
                    break;
                }
            }
        }
    }

    /** Throw an error if no group exists */
    private void requireGroup(String groupId){
        if (!groupClocks.containsKey(groupId)) {
            throw new IllegalArgumentException("Unknown group: " + groupId);
        }
    }
    private boolean canDeliver(String senderId, VectorClock localClock, VectorClock remoteClock) {
        int localSenderValue = localClock.get(senderId);
        int msgSenderValue   = remoteClock.get(senderId);



        // Sender must be exactly next message, (IF not from myself)
        if (localSenderValue != msgSenderValue - 1 && localSenderValue != msgSenderValue) {
            return false;
        }

        // Check if the sender has seen a message that I have not!
        for (Map.Entry<String, Integer> entry : remoteClock.toMap().entrySet()) {
            String clientIdentifier = entry.getKey();
            if (clientIdentifier.equals(senderId)) continue;

            if (localClock.get(clientIdentifier) < entry.getValue()) {
                return false;
            }
        }

        return true;
    }

    // Debug
    // -------------------------------------------------------------------------

    public Map<String, Queue<Message>> getQueues(){
        Map<String, Queue<Message>> copy = new HashMap<>();
        for (Map.Entry<String, Queue<Message>> entry : waitingMessages.entrySet()) {
            copy.put(entry.getKey(), new LinkedList<>(entry.getValue()));
        }
        return copy;
    }
    public Map<String, VectorClock> getClocks(){
        Map<String, VectorClock> copy = new HashMap<>();
        for (Map.Entry<String, VectorClock> entry : groupClocks.entrySet()) {
            copy.put(entry.getKey(), new VectorClock(entry.getValue()));
        }
        return copy;
    }

    public Queue<Message> getGroupQueue(String groupId){
        return waitingMessages.get(groupId);
    }
    public VectorClock getGroupClock(String groupId){
        return new VectorClock(groupClocks.get(groupId));
    }



}