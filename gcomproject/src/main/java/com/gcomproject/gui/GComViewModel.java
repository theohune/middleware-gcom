package com.gcomproject.gui;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.gcomproject.core.GCom;
import com.gcomproject.core.GComImpl;
import com.gcomproject.core.GComListener;
import com.gcomproject.core.MulticastType;
import com.gcomproject.core.OrderingType;
import com.gcomproject.core.data.GroupRegistryData;
import com.gcomproject.core.data.Message;
import com.gcomproject.core.GComDebug;
import com.gcomproject.groupmanagement.GroupInfo;
import com.gcomproject.groupmanagement.GroupManager;
import com.gcomproject.groupmanagement.GroupManagerModule;
import com.gcomproject.groupmanagement.Member;
import com.gcomproject.groupmanagement.MemberList;
import com.gcomproject.ordering.MessageOrderingModule;
import com.gcomproject.network.CommunicationModule;
import com.gcomproject.network.GrpcCommunication;
import com.gcomproject.ordering.MessageOrderer;

import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

public class GComViewModel implements GComListener {
    private final GCom gcom;

    private final DebugViewModel gcomDebug;

    // Memory
    private final Map<String, List<Message>> groupChatHistories = new HashMap<>();
    private final Map<String, List<Member>> groupMembers = new HashMap<>();


    // UI States
    private final ObservableList<GroupInfo> joinedGroups = FXCollections.observableArrayList();
    private final ObservableList<Message> currentChatHistory = FXCollections.observableArrayList();
    private final ObservableList<Member> currentGroupMembers = FXCollections.observableArrayList();
    private final StringProperty currentGroupLabel = new SimpleStringProperty("No group");

    private final StringProperty debugStateText = new SimpleStringProperty("");


    private String currentGroupId = null;

    public GComViewModel(String username, int port) {
        CommunicationModule communicationModule = new GrpcCommunication();
        MessageOrderingModule messageOrderer = new MessageOrderer();
        GroupManagerModule groupManager = new GroupManager(null);
        this.gcom = new GComImpl(communicationModule, messageOrderer, groupManager, port);
        setUsername(username);
        this.gcom.addGComListener(this);
        this.gcomDebug = new DebugViewModel((GComDebug) gcom);
    }

    // Getters for UI
    public ObservableList<GroupInfo> getJoinedGroups() { return joinedGroups; }
    public ObservableList<Message> getCurrentChatHistory() { return currentChatHistory; }
    public ObservableList<Member> getCurrentGroupMembers() { return currentGroupMembers; }
    public StringProperty currentGroupLabelProperty() { return currentGroupLabel; }
    public DebugViewModel getGcomDebug() { return gcomDebug; }
    public StringProperty debugStateTextProperty() { return debugStateText; }

    public String getCurrentGroupID() { return currentGroupId; }

    public void createGroup(String nsIpPort, String groupName, MulticastType multicastType, OrderingType orderingType) {
        try {
            gcom.setNamingService(nsIpPort);
            GroupRegistryData groupData = gcom.createGroup(groupName, multicastType, orderingType);
            joinedGroups.add(new GroupInfo(groupData.getGroupId(), groupData.getGroupName(), groupData.getMulticastType(), groupData.getOrderingType()));
            groupMembers.put(groupData.getGroupId(), groupData.getMembers());
            selectGroup(groupData.getGroupId());
        } catch (Exception e) {
            System.err.println("Failed to create group: " + e.getMessage());
            throw e;
        }
        refreshState();
    }

    public void joinGroup(String nsIpPort, String groupId, String clientIpPort) {
        try {
			if(nsIpPort != null)
            	gcom.setNamingService(nsIpPort);

            GroupRegistryData groupData = gcom.joinGroup(groupId, clientIpPort);
            groupMembers.put(groupData.getGroupId(), groupData.getMembers());
            joinedGroups.add(new GroupInfo(groupData.getGroupId(), groupData.getGroupName(), groupData.getMulticastType(), groupData.getOrderingType()));
            selectGroup(groupId);
        } catch (Exception e) {
            System.err.println("Failed to join group " + groupId + ": " + e.getMessage());
            throw e;
        }
        refreshState();
    }

    public void leaveGroup(String groupId) {
        try {
            gcom.leaveGroup(groupId);
            joinedGroups.removeIf(g -> g.getGroupId().equals(groupId));
            groupMembers.remove(groupId);
            groupChatHistories.remove(groupId);
            if (groupId.equals(currentGroupId)) {
                currentGroupId = null;
                currentChatHistory.clear();
                currentGroupMembers.clear();
                currentGroupLabel.set("No group");
            }
        } catch (Exception e) {
            System.err.println("Failed to leave group " + groupId + ": " + e.getMessage());
            throw e;
        }
        refreshState();
    }

    public void sendMessage(String content) {
        if (currentGroupId == null || content == null || content.trim().isEmpty())
            return;
        try {
            gcom.multicastMessage(currentGroupId, content);
        } catch (Exception e) {
            System.err.println("Failed to send message: " + e.getMessage());
            throw e;
        }
        refreshState();
    }

    public void setUsername(String username) {
        try {
            gcom.setUsername(username);
        } catch (Exception e) {
            System.err.println("Failed to set username: " + e.getMessage());
        }
    }

    private String getUsername() {
        try {
            return gcom.getSelfMember().getUsername();
        }
        catch (Exception e) {
            System.err.println("Failed to get own Username: " + e.getMessage());
        }
        return null;
    }

    private String getIp() {
        try {
            return gcom.getSelfMember().getIp();
        }
        catch (Exception e) {
            System.err.println("Failed to get own IP: " + e.getMessage());
        }
        return null;
    }

    public boolean memberIsSelf(Member compare){
        return compare.getUsername().equals(getUsername()) && compare.getIp().equals(getIp());
    }

    // UI Commands
    public void selectGroup(String groupId) {
        try {
            if (groupId == null || groupId.trim().isEmpty() || groupId.equals(currentGroupId))
                return; // or show error
            currentGroupId = groupId;
            GroupInfo info = joinedGroups.stream().filter(g -> g.getGroupId().equals(groupId)).findFirst().orElse(null);
            if (info == null)
                return; // or show error

            if (groupChatHistories.containsKey(groupId))
                currentChatHistory.setAll(groupChatHistories.get(groupId));
            else
                currentChatHistory.clear();
            if (groupMembers.containsKey(groupId))
                currentGroupMembers.setAll(groupMembers.get(groupId));
            else
                currentGroupMembers.clear();
            currentGroupLabel.set(info.getGroupName() + " (" + info.getMulticastType() + ", " + info.getOrderingType() + ")");
        } catch (Exception e) {
            System.err.println("Failed to select group: " + e.getMessage());
        }
        refreshState();
    }

    // Callbacks from GCom
    @Override
    public void onMessageReceived(String groupId, Message message) {
        Platform.runLater(() -> {
            groupChatHistories.computeIfAbsent(groupId, k -> new ArrayList<>()).add(message);
            if (groupId.equals(currentGroupId)) {
                currentChatHistory.add(message);
            } else {
                System.out.println("Received background message in " + groupId);
            }
            debugStateText.set(gcomDebug.getSystemState(groupId));
        });
        refreshState();
    }

    @Override
    public void onMessageHeld(String groupId){
        Platform.runLater(() -> {
            debugStateText.set(gcomDebug.getSystemState(groupId));
        });
        refreshState();
    }

    @Override
    public void onMembershipChanged(String groupId, MemberList members) {
        Platform.runLater(() -> {
            // Save the latest membership list for the group
            System.out.println("Membership update for group " + groupId + ": " + members.getAllIps());
            groupMembers.put(groupId, new ArrayList<>(members.getAll()));
            if (groupId.equals(currentGroupId)) {
                currentGroupMembers.setAll(members.getAll());
            } else {
                System.out.println("Received background membership update in " + groupId);
            }
        });
        refreshState();
    }

	@Override
	public void onGroupDataReceived(GroupRegistryData groupData) {
		Platform.runLater(() -> {
			String groupId = groupData.getGroupId();

			groupChatHistories.computeIfAbsent(groupId, k -> new ArrayList<>());
			groupMembers.put(groupId, new ArrayList<>(groupData.getMembers()));

			if (groupId.equals(currentGroupId)) {
				currentGroupMembers.setAll(groupData.getMembers());
			}
		});
        refreshState();
	}
    public void refreshMembers(String groupId) {
        MemberList group = gcom.getGroupMembers(groupId); // however you fetch the group
        getCurrentGroupMembers().setAll(group.getAll());
    }
    public void refreshState(){
        debugStateText.set(gcomDebug.getSystemState(currentGroupId));
    }


}
