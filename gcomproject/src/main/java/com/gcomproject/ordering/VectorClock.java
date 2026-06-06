package com.gcomproject.ordering;

import java.util.HashMap;
import java.util.Map;

public class VectorClock {
    private final Map<String, Integer> clock;

    public VectorClock() {
            this.clock = new HashMap<>();
    }

    // Copy constructor — used when attaching clock to a message
    public VectorClock(Map<String, Integer> clock) {
        this.clock = new HashMap<>(clock);
    }

    public VectorClock(VectorClock other) { this.clock = new HashMap<>(other.clock); }
    // Increment this process's own entry before sending a message
    public void increment(String processId) {
        clock.merge(processId, 1, Integer::sum);
    }

    // Get the value for a specific process
    public int get(String processId) {
        return clock.getOrDefault(processId, 0);
    }

    // Merge another clock into this one — take the max of each entry
    // Used when receiving a message
    public void merge(VectorClock other) {
        for (Map.Entry<String, Integer> entry : other.clock.entrySet()) {
            clock.merge(entry.getKey(), entry.getValue(), Math::max);
        }
    }

    // Returns a copy of the internal map — used when building a proto message
    public Map<String, Integer> toMap() {
        return new HashMap<>(clock);
    }

    // Build a VectorClock from a map received from proto
    public static VectorClock fromMap(Map<String, Integer> map) {
        return new VectorClock(map);
    }

    // Debug
    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder("<");
        clock.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(e -> sb.append(e.getValue()).append(", "));
        if (sb.length() > 1) sb.setLength(sb.length() - 2); // trim trailing ", "
        return sb.append(">").toString();
    }



    public VectorClock copy() {
        return new VectorClock(this.toMap());
    }
}
