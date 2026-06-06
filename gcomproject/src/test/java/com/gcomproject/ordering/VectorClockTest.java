package com.gcomproject.ordering;


import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;


public class VectorClockTest {
    private VectorClock localClock;
    private final String LOCAL_ID = "node-A";
    private final String REMOTE_ID = "node-B";

    @BeforeEach
    void setUp() {
        localClock = new VectorClock();
    }

    @Test
    @DisplayName("increment: Should increment correctly for a specific process ID")
    void testIncrement() {
        localClock.increment(LOCAL_ID);
        assertEquals(1, localClock.get(LOCAL_ID));

        localClock.increment(LOCAL_ID);
        assertEquals(2, localClock.get(LOCAL_ID));
    }

    @Test
    @DisplayName("merge: Should merge clocks by taking the maximum of each entry")
    void testMerge() {
        localClock.increment(LOCAL_ID); // A=1

        VectorClock remoteClock = new VectorClock();
        remoteClock.increment(REMOTE_ID);
        remoteClock.increment(REMOTE_ID); // B=2
        remoteClock.increment(LOCAL_ID);
        remoteClock.increment(LOCAL_ID);
        remoteClock.increment(LOCAL_ID); // A=3

        localClock.merge(remoteClock);

        assertEquals(3, localClock.get(LOCAL_ID), "Should take max value 3 for A");
        assertEquals(2, localClock.get(REMOTE_ID), "Should take max value 2 for B");
    }

    @Test
    @DisplayName("Should correctly export and import from Map")
    void testToAndFromMap() {
        localClock.increment(LOCAL_ID);
        localClock.increment(REMOTE_ID);

        Map<String, Integer> map = localClock.toMap();
        VectorClock newClock = VectorClock.fromMap(map);

        assertEquals(localClock.get(LOCAL_ID), newClock.get(LOCAL_ID));
        assertEquals(localClock.get(REMOTE_ID), newClock.get(REMOTE_ID));
        assertNotSame(localClock, newClock, "Should be a new instance");
    }

    @Test
    void testToString(){
        localClock.increment(LOCAL_ID);
        localClock.increment(REMOTE_ID);

        System.out.println(localClock.toString());
        assertTrue(true);
    }
}
