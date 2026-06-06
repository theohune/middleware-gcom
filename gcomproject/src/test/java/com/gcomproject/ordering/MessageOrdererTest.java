package com.gcomproject.ordering;

import com.gcomproject.core.MulticastType;
import com.gcomproject.core.OrderingType;
import com.gcomproject.core.data.Message;
import com.gcomproject.groupmanagement.Member;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.*;

class MessageOrdererTest {

    private MessageOrderer orderer;
    private List<Message> deliveredMessages;

    private static final String GROUP_ID = "group1";
    private static final String SENDER   = "TheoHunSjo";

    @BeforeEach
    void setUp() {
        orderer = new MessageOrderer();
        deliveredMessages = new ArrayList<>();
        // Set the delivery callback to capture delivered messages for assertions
        orderer.setDeliveryCallback(message -> deliveredMessages.add(message));
    }

    // addGroup
    // -------------------------------------------------------------------------

    @Test
    void addGroupExists() {
        orderer.addGroup(GROUP_ID);
        assertTrue(orderer.groupExists(GROUP_ID));
    }

    @Test
    void addDuplicateGroupThrowsExcpt() {
        orderer.addGroup(GROUP_ID);
        assertThrows(IllegalStateException.class, () -> orderer.addGroup(GROUP_ID));
    }

    @Test
    void addDuplicateGroupNoCorrupt() {
        orderer.addGroup(GROUP_ID);
        try { orderer.addGroup(GROUP_ID); } catch (IllegalStateException ignored) {}
        assertTrue(orderer.groupExists(GROUP_ID));
    }

    // removeGroup
    // -------------------------------------------------------------------------

    @Test
    void groupGoneAfterRemove() {
        orderer.addGroup(GROUP_ID);
        orderer.removeGroup(GROUP_ID);
        assertFalse(orderer.groupExists(GROUP_ID));
    }

    @Test
    void excptOnUnknownGroup() {
        assertThrows(IllegalArgumentException.class, () -> orderer.removeGroup("unknown"));
    }

    // groupExists
    // -------------------------------------------------------------------------

    @Test
    void unknownGroupDoesNotExist() {
        assertFalse(orderer.groupExists("nonexistent"));
    }

    @Test
    void groupExistAfterAdd() {
        orderer.addGroup(GROUP_ID);
        assertTrue(orderer.groupExists(GROUP_ID));
    }

    @Test
    void groupDoesNotExistAfterRemove() {
        orderer.addGroup(GROUP_ID);
        orderer.removeGroup(GROUP_ID);
        assertFalse(orderer.groupExists(GROUP_ID));
    }

    // handleIncomingMessage
    // -------------------------------------------------------------------------

    @Test
    void messageToUnknownGroupDiscards() {
        Message msg = makeDeliverableMessage("nonexistent", SENDER);
        assertDoesNotThrow(() -> orderer.handleIncomingMessage(msg), "Should not throw even if group doesn't exist");
    }

    @Test
    void deliverableMessagesAreDelivered() {
        orderer.addGroup(GROUP_ID);
        Message msg = makeDeliverableMessage(GROUP_ID, SENDER);

        orderer.handleIncomingMessage(msg);

        assertEquals(1, deliveredMessages.size());
        assertSame(msg, deliveredMessages.get(0));
    }

    @Test
    void nonDeliverableMessageIsNotDelivered() {
        orderer.addGroup(GROUP_ID);
        Message msg = makeNonDeliverableMessage(GROUP_ID, SENDER);

        orderer.handleIncomingMessage(msg);

        assertTrue(deliveredMessages.isEmpty());
    }

    @Test
    void cascadingDeliveriesWithDependencyWork() {
        orderer.addGroup(GROUP_ID);

        // msg2 requires sender clock = 2, but group clock is at 0 — not deliverable yet
        // msg1 requires sender clock = 1, group clock is at 0 — deliverable
        // After msg1 delivered, group clock advances to sender=1, unblocking msg2
        Message msg2 = makeMessageWithSenderCount(GROUP_ID, SENDER, 2);
        Message msg1 = makeMessageWithSenderCount(GROUP_ID, SENDER, 1);

        orderer.handleIncomingMessage(msg2); // goes to waiting
        assertTrue(deliveredMessages.isEmpty());

        orderer.handleIncomingMessage(msg1); // delivered, then recheck delivers msg2
        assertEquals(2, deliveredMessages.size());
    }

    @Test
    void multipleGroupsDeliverToRightQueue() {
        String group2 = "group2";
        orderer.addGroup(GROUP_ID);
        orderer.addGroup(group2);

        // Deliver one message in group1, advancing its clock
        orderer.handleIncomingMessage(makeDeliverableMessage(GROUP_ID, SENDER));

        // group2 clock is still at zero — msg with count=1 should still be deliverable
        Message msg = makeDeliverableMessage(group2, SENDER);
        orderer.handleIncomingMessage(msg);

        assertEquals(2, deliveredMessages.size());
    }

    // Helpers
    // -------------------------------------------------------------------------

    private Member makeMember(String username) {
        return new Member(username, "127.0.0.1");
    }

    /** A message whose clock is exactly one ahead of a fresh group clock */
    private Message makeDeliverableMessage(String groupId, String senderUsername) {
        return makeMessageWithSenderCount(groupId, senderUsername, 1);
    }

    /** A message whose clock is two ahead of a fresh group clock so canDeliver() will return fals */
    private Message makeNonDeliverableMessage(String groupId, String senderUsername) {
        return makeMessageWithSenderCount(groupId, senderUsername, 2);
    }

    private Message makeMessageWithSenderCount(String groupId, String senderUsername, int senderCount) {
        Member sender = makeMember(senderUsername);

        VectorClock clock = new VectorClock();
        for (int i = 0; i < senderCount; i++) {
            clock.increment(senderUsername);
        }

        return new Message(
                groupId,
                "test content",
                sender,
                sender,
                OrderingType.CAUSAL,
                MulticastType.RELIABLE,
                clock
        );
    }
}