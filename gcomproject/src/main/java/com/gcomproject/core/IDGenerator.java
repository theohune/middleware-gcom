package com.gcomproject.core;

import java.util.UUID;

public class IDGenerator {
    public static String generateGroupId(String groupName) {
        return "group-"+ groupName + "-" + UUID.randomUUID().toString();
    }
}
