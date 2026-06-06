package com.gcomproject.gui;
import com.gcomproject.core.GComDebug;
import com.gcomproject.groupmanagement.Member;

import com.gcomproject.ordering.VectorClock;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import com.gcomproject.core.data.Message;

import java.util.List;
import java.util.Queue;

public class DebugViewModel {
    private final GComDebug gcomDebug;

    private final BooleanProperty isDebugMode = new SimpleBooleanProperty(false);

    public DebugViewModel(GComDebug gcomDebug) {
        this.gcomDebug = gcomDebug;
    }

    public BooleanProperty isDebugModeProperty() {
        return isDebugMode;
    }

    public boolean isDebugMode() {
        return isDebugMode.get();
    }

    public void setDebugMode(boolean debugMode) {
        isDebugMode.set(debugMode);
    }

    // Delayed Message
    public void sendMessageWithUserDelay(String groupId, String content, String delayedUsername, int delayMs) {
        try {
            if (isDebugMode()) {
                gcomDebug.multicastMessageWithUserDelay(groupId, content, delayedUsername, delayMs);
                System.out.println("[DEBUG] Sent message with delay to " + delayedUsername + " in group " + groupId);
            }
        } catch (Exception e) {
            System.err.println("Error sending delayed message: " + e.getMessage());
        }
    }

    public String getMessageDebugInfo(Message message) {
        StringBuilder sb = new StringBuilder();
        sb.append("Message ID: ").append(message.getMessageId()).append("\n");
        sb.append("Group ID: ").append(message.getGroupId()).append("\n");
        Member sender = message.getOriginalSender();
        Member forwarder = message.getForwarder();
        sb.append("Original Sender: ").append(sender.getUsername()).append(" {").append(sender.getIp()).append("}\n");
        sb.append("Forwarder: ").append(forwarder.getUsername()).append(" {").append(forwarder.getIp()).append("}\n");
        sb.append("Content: ").append(message.getContent()).append("\n");
        sb.append("Multicast Type: ").append(message.getMulticast()).append("\n");
        sb.append("Ordering Type: ").append(message.getOrdering()).append("\n\n");
        sb.append("Timestamp: ").append(message.getTimestamp()).append("\n");
        sb.append("VectorClock: ").append(message.getVectorClock()).append("\n");
        sb.append("Times Seen: ").append(gcomDebug.getTimesMessageSeen(message)).append("\n");
        sb.append("\n--- Route ---\n");
        for (Member member : message.getRoute()) {
            sb.append(member.getUsername()).append(" {").append(member.getIp()).append("}\n");
        }

        return sb.toString();
    }

    public void severConnection(String groupId,  List<Member> toBeSevered) {
        if (!isDebugMode())
                return;

        try{ gcomDebug.severConnections(groupId, toBeSevered); }
        catch (Exception e) {
            System.err.println("Failed to sever user {"+toBeSevered+"} From group {"+groupId+"} :" + e.getMessage());
        }
    }

    // Hold-back queues
    public String getSystemState(String groupId) {
        if (!isDebugMode())
            return "";

        StringBuilder sb = new StringBuilder();
        try{
            Queue<Message> groupQueue = gcomDebug.getGroupQueue(groupId);
            VectorClock groupClock =  gcomDebug.getGroupClock(groupId);

            sb.append("Sent messages: ").append(gcomDebug.getMessageCounter()).append("\n");
            sb.append("My clock: ").append(groupClock.toString()).append("\n\n");


            for (Message message : groupQueue) {
                sb.append("WAITING: \n");
                sb.append("ID: ").append(message.getMessageId()).append("\n");
                sb.append("Content: ").append(message.getContent()).append("\n");
                sb.append("Sender clock: ").append(message.getVectorClock().toString()).append("\n\n");
            }
        }
        catch (Exception e) {
            System.err.println("Failed to fetch holdBackQueue for group {"+groupId+"} :" + e.getMessage());
        }

        return sb.toString();
    }

    public void resetMessageCounter(){
        if (!isDebugMode())
            return;
        try{ gcomDebug.resetMessageCounter(); }
        catch (Exception ignored) {}
    }

    // Performance Metrics
    public String getPerformanceMetrics() {
        return "Placeholder";
    }
}
