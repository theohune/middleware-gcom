package com.gcomproject.groupmanagement;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class MemberListTest {

    private MemberList memberList;
    private Member member1;
    private Member member2;

    @BeforeEach
    public void setUp() {
        memberList = new MemberList();
        member1 = new Member("Noel", "192.168.0.10");
        member2 = new Member("Viktor", "192.168.0.20");
    }


    @Test
    public void testNewListIsEmpty() {
        assertTrue(memberList.isEmpty(), "Newly created MemberList should be empty");
        assertEquals(0, memberList.getAll().size(), "Newly created MemberList should have 0 members");
    }

    @Test
    public void testAddMember() {
        memberList.add(member1);
        assertFalse(memberList.isEmpty(), "MemberList should not be empty after adding a member");
        assertTrue(memberList.contains(member1.getIp()), "MemberList should contain the added member");
        assertEquals(1, memberList.getAll().size(), "MemberList should have 1 member after adding one member");
        assertEquals(1, memberList.getAllIps().size(), "MemberList should have 1 IP after adding one member");
    }

    @Test
    public void testRemoveExistingMember() {
        memberList.add(member1);
        memberList.add(member2);
        Member removed = memberList.remove(member1.getIp());
        assertEquals(member1, removed, "Removed member should be the one that was added");
        assertFalse(memberList.contains(member1.getIp()), "MemberList should not contain the removed member");
        assertTrue(memberList.contains(member2.getIp()), "MemberList should still contain the other member");
        assertEquals(1, memberList.getAll().size(), "MemberList should have 1 member after removing one of two members");
    }

    @Test
    public void testRemoveNonExistingMember() {
        memberList.add(member1);
        Member removed = memberList.remove(member2.getIp());
        assertNull(removed, "Removing a non-existing member should return null");
        assertTrue(memberList.contains(member1.getIp()), "MemberList should still contain the existing member");
    }

    @Test
    public void testGetAllMembers() {
        memberList.add(member1);
        memberList.add(member2);
        assertTrue(memberList.getAll().contains(member1), "getAll should return the added member1");
        assertTrue(memberList.getAll().contains(member2), "getAll should return the added member2");
    }

    @Test
    public void testGetAllIps() {
        memberList.add(member1);
        memberList.add(member2);
        assertTrue(memberList.getAllIps().contains(member1.getIp()), "getAllIps should return the IP of member1");
        assertTrue(memberList.getAllIps().contains(member2.getIp()), "getAllIps should return the IP of member2");
    }

    @Test
    public void testDuplicateIpOverwritesPreviousMember() {
        memberList.add(member1);
        Member duplicateMember = new Member("NoelDuplicate", member1.getIp());
        memberList.add(duplicateMember);
        assertTrue(memberList.contains(member1.getIp()), "MemberList should contain the IP of the duplicate member");
        assertEquals(1, memberList.getAll().size(), "MemberList should still have only 1 member after adding a duplicate IP");
        assertEquals(duplicateMember, memberList.getAll().get(0), "The member with the duplicate IP should overwrite the previous member");
    }
}
