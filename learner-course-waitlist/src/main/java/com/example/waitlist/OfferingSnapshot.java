package com.example.waitlist;

import java.util.List;
import java.util.Map;

/** Immutable point-in-time view, safe to expose to callers. */
public record OfferingSnapshot(int capacity, int enrolledCount, int availableSeats,
                               Map<String, EnrollmentStatus> learnerStatuses,
                               List<String> waitlistOrder) { }
