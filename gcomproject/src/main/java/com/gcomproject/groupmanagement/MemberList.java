package com.gcomproject.groupmanagement;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

// Thread safe collection of members
public class MemberList {
    private final Map<String, Member> members = new ConcurrentHashMap<>();

    public void add(Member member) {
        members.put(member.getIp(), member);
    }

    public Member remove(String ip) {
        return members.remove(ip);
    }

    public Member get(String ip) {
        return members.get(ip);
    }

    public boolean contains(String ip) {
        return members.containsKey(ip);
    }

    public List<Member> getAll() {
        return new ArrayList<>(members.values());
    }

    public List<String> getAllIps() {
        return new ArrayList<>(members.keySet());
    }

    public boolean isEmpty() {
        return members.isEmpty();
    }

    public static MemberList copyOf(MemberList memberList){
        MemberList copy = new MemberList();
        copy.members.putAll(memberList.members);
        return copy;
    }
}
