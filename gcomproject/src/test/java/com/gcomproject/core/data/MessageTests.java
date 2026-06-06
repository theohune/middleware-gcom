package com.gcomproject.core.data;

import com.gcomproject.core.MulticastType;
import com.gcomproject.core.OrderingType;
import com.gcomproject.groupmanagement.Member;
import com.gcomproject.ordering.VectorClock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Message Tests")
class MessageTest {

    private Member sender;
    private Member forwarder;
    private VectorClock emptyClock;
    private final String testGroupId = "group-123";
    private final String testContent = "Hello, world!";

    @BeforeEach
    void setUp() {
        sender = new Member("Alice", "192.168.1.1:8080");
        forwarder = new Member("Bob", "192.168.1.2:8081");
        emptyClock = new VectorClock();
    }

    @Test
    @DisplayName("New outgoing message is initialized with random UUID, timestamp, and empty route")
    void testNewMessageInitialization() {
        Message msg = new Message(testGroupId, testContent, forwarder, sender,
                OrderingType.CAUSAL, MulticastType.RELIABLE, emptyClock);

        // Assert generated fields
        assertNotNull(msg.getMessageId(), "Message ID should be automatically generated");
        assertNotNull(msg.getTimestamp(), "Timestamp should be automatically generated");
        assertNotNull(msg.getRoute(), "Route list should be initialized");
        assertTrue(msg.getRoute().isEmpty(), "New messages should have an empty route history");

        // Assert assigned fields
        assertEquals(testGroupId, msg.getGroupId());
        assertEquals(testContent, msg.getContent());
        assertEquals(forwarder, msg.getForwarder());
        assertEquals(sender, msg.getOriginalSender());
        assertEquals(OrderingType.CAUSAL, msg.getOrdering());
        assertEquals(MulticastType.RELIABLE, msg.getMulticast());
        assertEquals(emptyClock, msg.getVectorClock());
    }

    @Test
    @DisplayName("Network rebuilt message correctly restores all fields")
    void testRebuiltMessageInitialization() {
        String expectedId = "msg-999";
        Instant expectedTime = Instant.now();
        Map<String, Integer> expectedClockMap = Map.of("Alice", 1);
        
        List<Member> incomingRoute = new ArrayList<>();
        incomingRoute.add(sender);

        Message msg = new Message(
                expectedId, testGroupId, testContent,
                forwarder.getUsername(), forwarder.getIp(),
                sender.getUsername(), sender.getIp(),
                OrderingType.UNORDERED, MulticastType.BASIC,
                expectedTime, expectedClockMap, incomingRoute
        );

        assertEquals(expectedId, msg.getMessageId());
        assertEquals(testGroupId, msg.getGroupId());
        assertEquals(expectedTime, msg.getTimestamp());
        
        assertEquals(forwarder.getUsername(), msg.getForwarder().getUsername());
        assertEquals(sender.getUsername(), msg.getOriginalSender().getUsername());
        
        assertEquals(1, msg.getRoute().size(), "Route should contain the members passed in from the network");
        assertEquals(sender.getUsername(), msg.getRoute().get(0).getUsername());
    }

    @Test
    @DisplayName("copy() creates a copy of the route list to prevent pass-by-reference mutation")
    void testCopyCreatesIndependentRouteList() {
        // Arrange: Create a message and add Alice to its route
        Message originalMsg = new Message(testGroupId, testContent, forwarder, sender,
                OrderingType.UNORDERED, MulticastType.BASIC, emptyClock);
        originalMsg.addRouteMember(sender);

        // Act: Copy the message, and add Bob to the COPY's route
        Message copiedMsg = originalMsg.copy();
        copiedMsg.addRouteMember(forwarder);

        // Assert: 
        // Original should have 1 member (Alice).
        // Copy should have 2 members (Alice, Bob).
        assertEquals(1, originalMsg.getRoute().size(), "Original message route should not be mutated by the copy");
        assertEquals(2, copiedMsg.getRoute().size(), "Copied message should have the new route member appended");
        
        assertEquals("Alice", originalMsg.getRoute().get(0).getUsername());
        assertEquals("Alice", copiedMsg.getRoute().get(0).getUsername());
        assertEquals("Bob", copiedMsg.getRoute().get(1).getUsername());
    }

    @Test
    @DisplayName("Unique key is correctly formatted as groupId:messageId")
    void testUniqueKeyFormatting() {
        Message msg = new Message(testGroupId, testContent, sender, sender,
                OrderingType.CAUSAL, MulticastType.RELIABLE, emptyClock);

        String expectedKey = testGroupId + ":" + msg.getMessageId();
        assertEquals(expectedKey, msg.getUniqueKey());
    }

    @Test
    @DisplayName("setForwarder() correctly updates the forwarder field")
    void testSetForwarder() {
        Message msg = new Message(testGroupId, testContent, sender, sender,
                OrderingType.UNORDERED, MulticastType.BASIC, emptyClock);
        
        // Assert initial state is sender
        assertEquals(sender, msg.getForwarder());
        
        // Act: Update to new forwarder
        Member newForwarder = new Member("Charlie", "192.168.1.3:8082");
        msg.setForwarder(newForwarder);
        
        // Assert state updated
        assertEquals(newForwarder, msg.getForwarder());
        assertEquals(sender, msg.getOriginalSender(), "Original sender should remain unchanged");
    }
}