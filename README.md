# GCom-middleware

GCom-middleware is a Java-based Group Communication middleware designed for decentralized, peer-to-peer (P2P) messaging within dynamic groups. The system enables multiple clients to join groups and communicate reliably, with support for different multicast delivery guarantees and message ordering policies.

The architecture is divided into two primary subsystems: a centralized Naming Service for initial bootstrap and group registry, and the peer-to-peer GCom client middleware running on each node, communicating directly via gRPC.

## Key Features

### Group Management and Coordination
- Centralized Naming Service: Serves as a coordination server to track created groups, group configurations (multicast and ordering types), and the current membership lists of active peers.
- P2P Membership Updates: Once peer addresses are fetched via the Naming Service, membership changes (joins, leaves, and crashes) are propagated directly peer-to-peer among the group members.
- Dynamic Crash Detection: Monitored gRPC network communication allows nodes to detect crashed peers and dynamically trigger a distributed membership update to exclude faulty members from the active topology.

### Multicast Delivery Modes
- Basic Multicast: Provides a straightforward, low-latency, best-effort multicast delivery where the message is sent individually to each member with no delivery guarantees in the event of sender or peer crashes.
- Reliable Multicast: Guarantees that if a non-faulty node delivers a message, all non-faulty nodes in the group will eventually deliver it. This is implemented using peer-to-peer re-multicasting (flooding) upon receipt.
- Duplicate Prevention: A global message deduplication mechanism tracks UUID-based message identifiers to discard duplicate packets resulting from flooding.

### Message Ordering Guarantees
- Unordered Delivery: Messages are processed and delivered to the application layer immediately upon receipt.
- Causal Delivery: Implements causal consistency using Vector Clocks. Nodes track the logical clock values of all group members, attach logical timestamps to outgoing messages, and buffer out-of-order messages in a hold-back queue until all causally preceding messages have been delivered.

### Advanced Debugging and Fault Injection
- Internal State Visualizer: Displays live information on hold-back queues, message counters, and current Vector Clock values.
- Artificial Delay Injection: Simulates latency and out-of-order networks by setting milliseconds-based delays on messages destined for specific users.
- Connection Severing: Allows users to sever connections to specific members to simulate network partitions or node failures.
- Message Inspection: Double-clicking on any chat message displays a detailed popup showing the underlying message ID, original sender, forwarder, routing route, vector clock state, and duplicate count.


## Commands

### Compile to jar

- cd gcomproject
- mvn clean package -Dmaven.test.skip=true

### Run Naming Service

- java -jar target/gcomproject-1.0-namingservice.jar

### Run GCom Application

- java -jar target/gcomproject-1.0-gcom.jar

### Run Tests

- mvn test
