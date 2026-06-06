package com.gcomproject.core;

import com.gcomproject.core.data.GroupRegistryData;
import com.gcomproject.core.data.Message;
import com.gcomproject.groupmanagement.GroupManager;
import com.gcomproject.groupmanagement.Member;
import com.gcomproject.naming.NamingServiceServer;
import com.gcomproject.network.CommunicationModule;
import com.gcomproject.network.GrpcCommunication;
import com.gcomproject.ordering.MessageOrderer;

import org.junit.jupiter.api.*;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;

@DisplayName("GCom Integration Tests")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class GComTests {

    private static final String CLIENT_1_USERNAME = "client1";
    private static final String CLIENT_2_USERNAME = "client2";
    private static final String CLIENT_3_USERNAME = "client3";

    private static final String TEST_GROUP_NAME   = "TestGroup";
    private static final String HELLO_WORLD       = "Hello World";

    private static final int NAMING_SERVICE_PORT  = 9090;
    private static final int CLIENT_1_PORT        = 9000;
    private static final int CLIENT_2_PORT        = 9001;
    private static final int CLIENT_3_PORT        = 9003;

    private static final int STARTUP_WAIT_MS      = 500;
    private static final int MESSAGE_WAIT_MS      = 500;
    private static final int DELAY_WAIT_MS        = 5000;

    private static final String NAMING_SERVICE_ADDRESS = "127.0.0.1:" + NAMING_SERVICE_PORT;

    private NamingServiceServer namingServiceServer;

    private CommunicationModule comModule1;
    private GComImpl client1;

    private CommunicationModule comModule2;
    private GComImpl client2;

    private CommunicationModule comModule3;
    private GComImpl client3;

    private List<Message> c1Messages;
    private List<Message> c2Messages;
    private List<Message> c3Messages;

    private GroupRegistryData c1GroupData;
    private GroupRegistryData c2GroupData;
    private GroupRegistryData c3GroupData;

    @BeforeEach
    void setUp() throws InterruptedException {
        namingServiceServer = new NamingServiceServer();
        Thread namingServiceThread = new Thread(namingServiceServer::start);
        namingServiceThread.setDaemon(true);
        namingServiceThread.start();
        Thread.sleep(STARTUP_WAIT_MS);

        createClient1();
        createClient2();
        client3 = null;
    }

    @AfterEach
    void cleanUp(){
        // Close everything
        namingServiceServer.stop();
        comModule1.stopServer();
        comModule2.stopServer();
        if(client3 != null) {
            comModule3.stopServer();
        }
    }



    // Helpers
    // -------------------------------------------------------------------------

    private void createClient1() {
        comModule1 = new GrpcCommunication();
        client1    = new GComImpl(comModule1, new MessageOrderer(), new GroupManager(NAMING_SERVICE_ADDRESS), CLIENT_1_PORT);
        client1.setUsername(CLIENT_1_USERNAME);
        c1Messages = new ArrayList<>();
        client1.setMessageDeliveryCallbackList(c1Messages);
    }

    private void createClient2() {
        comModule2 = new GrpcCommunication();
        client2    = new GComImpl(comModule2, new MessageOrderer(), new GroupManager(NAMING_SERVICE_ADDRESS), CLIENT_2_PORT);
        client2.setUsername(CLIENT_2_USERNAME);
        c2Messages = new ArrayList<>();
        client2.setMessageDeliveryCallbackList(c2Messages);
    }

    private void createClient3() {
        comModule3 = new GrpcCommunication();
        client3    = new GComImpl(comModule3, new MessageOrderer(), new GroupManager(NAMING_SERVICE_ADDRESS), CLIENT_3_PORT);
        client3.setUsername(CLIENT_3_USERNAME);
        c3Messages = new ArrayList<>();
        client3.setMessageDeliveryCallbackList(c3Messages);
    }

    private void createReliableCausalGroupAndJoin(){
        System.out.println("\n[Creating group <TestGroup>  at client 1 and joining with client 2]");
        c1GroupData = client1.createGroup(TEST_GROUP_NAME, MulticastType.RELIABLE, OrderingType.CAUSAL);
        c2GroupData = client2.joinGroup(c1GroupData.getGroupId(), null);
    }
    private void createBasicCausalGroupAndJoin(){
        System.out.println("\n[Creating group <TestGroup>  at client 1 and joining with client 2]");
        c1GroupData = client1.createGroup(TEST_GROUP_NAME, MulticastType.BASIC, OrderingType.CAUSAL);
        c2GroupData = client2.joinGroup(c1GroupData.getGroupId(), null);
    }

    private void assertMessageReceived(MulticastType multicastType, OrderingType orderingType) throws InterruptedException {
        GroupRegistryData groupData = client1.createGroup(TEST_GROUP_NAME, multicastType, orderingType);

        client2.joinGroup(groupData.getGroupId(), null);
        client1.multicastMessage(groupData.getGroupId(), HELLO_WORLD);
        Thread.sleep(MESSAGE_WAIT_MS);
        assertEquals(1, c2Messages.size(), "client2 should have received exactly 1 message");
        assertEquals(HELLO_WORLD, c2Messages.get(0).getContent(), "message content should match");
    }
    //
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("Client can send and receive a causal message")
    void canSendAndReceiveCausal() throws InterruptedException {
        assertMessageReceived(MulticastType.BASIC, OrderingType.CAUSAL);
    }

    @Test
    @DisplayName("Sender also receives its own multicast message")
    void deliversOwnMessage() throws InterruptedException {
        GroupRegistryData groupData = client1.createGroup(TEST_GROUP_NAME, MulticastType.BASIC, OrderingType.CAUSAL);
        client2.joinGroup(groupData.getGroupId(), null);
        client1.multicastMessage(groupData.getGroupId(), HELLO_WORLD);
        Thread.sleep(MESSAGE_WAIT_MS);
        assertEquals(1, c1Messages.size(), "sender should also receive its own message");
        assertEquals(HELLO_WORLD, c1Messages.get(0).getContent());
    }

    @Test
    @DisplayName("Client can send and receive an unordered message")
    void canSendAndReceiveUnordered() throws InterruptedException {
        assertMessageReceived(MulticastType.BASIC, OrderingType.UNORDERED);
    }

    @Test
    @DisplayName("Client can send and receive a reliable message")
    void canSendAndReceiveReliable() throws InterruptedException {
        assertMessageReceived(MulticastType.RELIABLE, OrderingType.CAUSAL);
    }

    @Test
    @DisplayName("Group contains both members after client2 joins")
    void canCreateGroup(){
        GroupRegistryData c1Data = client1.createGroup(TEST_GROUP_NAME, MulticastType.BASIC, OrderingType.CAUSAL);
        GroupRegistryData c2Data = client2.joinGroup(c1Data.getGroupId(), null);
        List<Member> memberList = c2Data.getMembers();
        assertEquals(2, memberList.size(),"group should have exactly 2 members");

        List<String> usernames = memberList.stream()
                .map(Member::getUsername)
                .toList();

        assertTrue(usernames.contains(CLIENT_1_USERNAME), "member list should contain client1");
        assertTrue(usernames.contains(CLIENT_2_USERNAME), "member list should contain client2");
    }

    @Test
    @DisplayName("Client that left the group no longer receives messages")
    void canLeave() throws InterruptedException {
        GroupRegistryData groupData = client1.createGroup(TEST_GROUP_NAME, MulticastType.BASIC, OrderingType.CAUSAL);
        client2.joinGroup(groupData.getGroupId(), null);

        client1.multicastMessage(groupData.getGroupId(), HELLO_WORLD);
        Thread.sleep(MESSAGE_WAIT_MS);
        assertEquals(1, c2Messages.size(), "client2 should receive first message before leaving");

        client2.leaveGroup(groupData.getGroupId());
        Thread.sleep(MESSAGE_WAIT_MS);

        client1.multicastMessage(groupData.getGroupId(), "Hello World 2");
        Thread.sleep(MESSAGE_WAIT_MS);
        assertEquals(1, c2Messages.size(), "client2 should not receive any more messages after leaving");
    }

    @Test
    @DisplayName("Reliable multicast delivers message to all group members")
    void multiCastsToMultipleClients() throws InterruptedException {
        GroupRegistryData groupData = client1.createGroup(TEST_GROUP_NAME, MulticastType.RELIABLE, OrderingType.CAUSAL);

        createClient3();
        client2.joinGroup(groupData.getGroupId(), null);
        client3.joinGroup(groupData.getGroupId(), null);

        client1.multicastMessage(groupData.getGroupId(), HELLO_WORLD);

        Thread.sleep(MESSAGE_WAIT_MS);

        assertEquals(1, c2Messages.size(), "client2 should receive exactly 1 message");
        assertEquals(HELLO_WORLD, c2Messages.get(0).getContent());
        assertEquals(1, c3Messages.size(), "client3 should receive exactly 1 message");
        assertEquals(HELLO_WORLD, c3Messages.get(0).getContent());
    }

    //
    // -------------------------------------------------------------------------


    @Test
    @DisplayName("Delayed message is held back and delivered in causal order")
    void remoteOrdersMessagesCorrect() throws InterruptedException {
        createReliableCausalGroupAndJoin();

        client1.multicastMessage(c1GroupData.getGroupId(), HELLO_WORLD);
        client1.multicastMessageWithUserDelay(c1GroupData.getGroupId(), "delayed_message",CLIENT_2_USERNAME,DELAY_WAIT_MS);
        client1.multicastMessage(c1GroupData.getGroupId(), "after_delayed_message");

        // Make sure third message is received
        Thread.sleep(100);
        assertEquals(1, c2Messages.size(), "only the first message should be delivered before delay expires");

        // Make sure all are received
        Thread.sleep(DELAY_WAIT_MS);
        assertEquals(3, c2Messages.size(), "all 3 messages should be delivered after delay expires");
        assertEquals("Hello World", c2Messages.get(0).getContent());
        assertEquals("delayed_message", c2Messages.get(1).getContent());
        assertEquals("after_delayed_message", c2Messages.get(2).getContent());
    }

    @Test
    @DisplayName("Multiple senders — messages are held until causal dependencies are fullfilled")
    void multipleClientsOrderCorrectly() throws InterruptedException {
        createBasicCausalGroupAndJoin();

        createClient3();
        client3.joinGroup(c1GroupData.getGroupId(), null);

        client1.multicastMessage(c1GroupData.getGroupId(), "First from c1");
        client1.multicastMessageWithUserDelay(c1GroupData.getGroupId(), "partially delayed_message from c1",
                CLIENT_2_USERNAME, DELAY_WAIT_MS);

        // Client 3 has seend message 2 and sends a new message to all clients, client 2 has not yet seen the second message
        // From client 1 and should not deliver this.
        Thread.sleep(100);
        client3.multicastMessage(c1GroupData.getGroupId(), "message_from_3");

        // Make sure third message is received
        Thread.sleep(100);
        assertEquals(1,c2Messages.size()); // only first should be delivered

        // Make sure all are received
        Thread.sleep(DELAY_WAIT_MS);
        assertEquals(3,c2Messages.size(), "all 3 messages should arrive in causal order after delay");

        assertEquals("First from c1", c2Messages.get(0).getContent());
        assertEquals("partially delayed_message from c1", c2Messages.get(1).getContent());
        assertEquals("message_from_3", c2Messages.get(2).getContent());
    }

    @Test
    @DisplayName("Reliable multicast forwards messages when a member's connection is severed")
    void reliableMulticastForwards() throws InterruptedException {
        // Arrange
        createReliableCausalGroupAndJoin();
        createClient3();
        c3GroupData = client3.joinGroup(c1GroupData.getGroupId(), null);

        // Sever client1 → client3 direct connection so delivery must go via client2
        List<Member> client3AsList = c3GroupData.getMembers().stream()
                .filter(m -> m.getUsername().equals(CLIENT_3_USERNAME))
                .toList();
        client1.severConnections(c1GroupData.getGroupId(), client3AsList);

        // Act
        client1.multicastMessage(c1GroupData.getGroupId(), HELLO_WORLD);
        Thread.sleep(MESSAGE_WAIT_MS);

        // Assert
        assertEquals(1, c3Messages.size(), "client3 should receive the message forwarded via client2");
        assertEquals(HELLO_WORLD, c3Messages.get(0).getContent());
    }
    @Test
    void worksWithoutNamingService(){

    }


    // Message passing from module
    // -------------------------------------------------------------------------

    // Route Members tests
    @Test
    @DisplayName("Message route tracks the network hops it takes")
    void messageRouteIsTrackedCorrectly() throws InterruptedException {
        // Arrange: Create a group and sever the direct connection between 1 and 3
        createReliableCausalGroupAndJoin();
        createClient3();
        c3GroupData = client3.joinGroup(c1GroupData.getGroupId(), null);

        List<Member> client3AsList = c3GroupData.getMembers().stream()
                .filter(m -> m.getUsername().equals(CLIENT_3_USERNAME))
                .toList();
        client1.severConnections(c1GroupData.getGroupId(), client3AsList);

        // Act: Send the message
        client1.multicastMessage(c1GroupData.getGroupId(), HELLO_WORLD);
        Thread.sleep(MESSAGE_WAIT_MS);

        // Assert: Ensure client 3 got the message
        assertEquals(1, c3Messages.size(), "client3 should receive the forwarded message");
        Message receivedMsg = c3Messages.get(0);
        
        // Extract the usernames from the route
        List<String> routeUsernames = receivedMsg.getRoute().stream()
                .map(Member::getUsername)
                .toList();

        // Because client1 couldn't reach client3, client2 HAD to forward it.
        // Therefore, client2 must be recorded in the route list
        assertTrue(routeUsernames.contains(CLIENT_2_USERNAME), "Route should contain the forwarder (client2)");
        
        // it should likely contain the original sender too
        assertTrue(routeUsernames.contains(CLIENT_1_USERNAME), "Route should contain the original sender (client1)");

        // Only two members should be in the route.
        assertEquals(2, routeUsernames.size(), "Route should contain exactly 2 members");
    }
    
}



