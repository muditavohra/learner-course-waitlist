package com.example.waitlist;

/** Immutable definition of the single offering handled by this service. */
public record CourseOffering(String courseId, int capacity, String prerequisiteCourseId) {
    public CourseOffering {
        if (courseId == null || courseId.isBlank()) throw new IllegalArgumentException("Course id must not be blank");
        if (capacity < 1) throw new IllegalArgumentException("Capacity must be at least 1");
        if (prerequisiteCourseId != null && prerequisiteCourseId.isBlank()) prerequisiteCourseId = null;
    }

    public boolean hasPrerequisite() { return prerequisiteCourseId != null; }
}
