package com.example.waitlist;

import java.util.Set;

/** A learner and the course identifiers they have already completed. */
public record Learner(String id, Set<String> completedCourseIds) {
    public Learner {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("Learner id must not be blank");
        completedCourseIds = completedCourseIds == null ? Set.of() : Set.copyOf(completedCourseIds);
    }
}
