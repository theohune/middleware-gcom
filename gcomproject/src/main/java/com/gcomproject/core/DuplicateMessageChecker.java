package com.gcomproject.core;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import com.gcomproject.core.data.Deduplicatable;

public class DuplicateMessageChecker {

    private final Set<String> receivedMessageIds;
	private final Map<String, Integer> receivedMessageCount;

    public DuplicateMessageChecker() { 
		this.receivedMessageIds = ConcurrentHashMap.newKeySet(); 
		this.receivedMessageCount = new ConcurrentHashMap<>();
	}
	
    public boolean isDuplicate(Deduplicatable message) {
        String uniqueMessageKey = message.getUniqueKey();
        boolean isDuplicate = !receivedMessageIds.add(uniqueMessageKey);
        receivedMessageCount.merge(uniqueMessageKey, 1, Integer::sum);
        return isDuplicate;
    }

	public int getDuplicateCount(String uniqueMessageKey) {
        return receivedMessageCount.getOrDefault(uniqueMessageKey, 0);
    }
}
