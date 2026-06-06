package com.gcomproject.app;

import java.util.ArrayList;
import java.util.Scanner;

import com.gcomproject.core.GCom;
import com.gcomproject.core.GComImpl;
import com.gcomproject.core.MulticastType;
import com.gcomproject.core.OrderingType;
import com.gcomproject.core.data.GroupRegistryData;
import com.gcomproject.groupmanagement.GroupManager;
import com.gcomproject.groupmanagement.GroupManagerModule;
import com.gcomproject.network.CommunicationModule;
import com.gcomproject.network.GrpcCommunication;
import com.gcomproject.ordering.MessageOrderer;

import io.grpc.StatusRuntimeException;

public class Main {
    private CommunicationModule communicationModule;
    private MessageOrderer messageOrderer;
    private GroupManagerModule groupManager;
    private GCom gcom;
    private ArrayList<String> groupIds = new ArrayList<>();

    public Main(int port) {
        this.communicationModule = new GrpcCommunication();
        this.messageOrderer = new MessageOrderer();
        this.groupManager = new GroupManager("192.168.1.100:9090");
        this.gcom = new GComImpl(communicationModule, messageOrderer, groupManager, port);
    }

    public void run(String username) {
        gcom.setUsername(username);
        Scanner scanner = new Scanner(System.in);
        boolean running = true;

        System.out.println("Welcome, " + username + "!");

        while (running) {
            System.out.println("\n--- GCom Menu ---");
            System.out.println("1. Create Group");
            System.out.println("2. Join Group");
            System.out.println("3. Leave Group");
            System.out.println("4. Send Message");
            System.out.println("5. List My Groups");
            System.out.println("6. Quit");
            System.out.print("Choose an option: ");

            String choice = scanner.nextLine();

            switch (choice) {
                case "1":
                    System.out.print("Enter group name to create: ");
                    String newGroupName = scanner.nextLine();
                    // Handling spaces by using nextLine() above
                    GroupRegistryData groupData = gcom.createGroup(newGroupName, MulticastType.BASIC, OrderingType.UNORDERED);
                    groupIds.add(groupData.getGroupId());
                    System.out.println("Created and joined group: " + groupData.getGroupId());
                    break;

				case "2":
					System.out.print("Enter group ID to join: ");
					String joinId = scanner.nextLine();
					try {
						gcom.joinGroup(joinId, "dsdas");
						groupIds.add(joinId);
						System.out.println("Successfully joined " + joinId);
					} catch (StatusRuntimeException e) {
						System.err.println("Failed to join group: " + e.getStatus().getCode() + " - " + e.getStatus().getDescription());
					} catch (Exception e) {
						System.err.println("An unexpected error occurred: " + e.getMessage());
					}
					break;

                case "3":
                    if (groupIds.isEmpty()) {
                        System.out.println("You aren't in any groups.");
                        break;
                    }
                    System.out.println("Active groups: " + groupIds);
                    System.out.print("Enter group ID to leave: ");
                    String leaveId = scanner.nextLine();
                    gcom.leaveGroup(leaveId);
                    groupIds.remove(leaveId);
                    break;

                case "4":
                    if (groupIds.isEmpty()) {
                        System.out.println("Join a group first!");
                        break;
                    }
                    System.out.println("Select group: " + groupIds);
                    String targetGroup = scanner.nextLine();
                    if (groupIds.contains(targetGroup)) {
                        System.out.print("Message: ");
                        String msg = scanner.nextLine();
                        gcom.multicastMessage(targetGroup, msg);
                    } else {
                        System.out.println("Invalid group ID.");
                    }
                    break;

                case "5":
                    System.out.println("My Groups: " + groupIds);
                    break;

                case "6":
                    running = false;
                    break;

                default:
                    System.out.println("Invalid option.");
            }
        }

        // Cleanup
        System.out.println("Cleaning up and exiting...");
        for (String gid : groupIds) {
            try {
                gcom.leaveGroup(gid);
            } catch (Exception e) {
                System.out.println("Error leaving " + gid);
            }
        }
        
        scanner.close();
        communicationModule.stopServer();
        System.out.println("Stopped.");
    }

    public static void main(String[] args) {
        if (args.length < 1) {
            System.out.println("Usage: mvn exec:java ... -Dexec.args=\"<username port>\"");
            return;
        }
        Main app = new Main(Integer.parseInt(args[1]));
        app.run(args[0]);
    }


}
