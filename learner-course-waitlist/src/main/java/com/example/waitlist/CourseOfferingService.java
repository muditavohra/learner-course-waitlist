package com.example.waitlist;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.locks.ReentrantLock;

/** Thread-safe service for one course offering. All state transitions are atomic under one lock. */
public final class CourseOfferingService {
    private final CourseOffering offering;
    private final ReentrantLock lock = new ReentrantLock();
    private final Map<String, Learner> learners = new HashMap<>();
    private final Map<String, EnrollmentStatus> statuses = new LinkedHashMap<>();
    private final ArrayDeque<String> waitlist = new ArrayDeque<>();
    private final Set<String> enrolled = new HashSet<>();

    public CourseOfferingService(CourseOffering offering) {
        this.offering = Objects.requireNonNull(offering, "offering");
    }

    /** Registers or refreshes a learner profile; eligibility is checked against the latest profile. */
    public void upsertLearner(Learner learner) {
        Objects.requireNonNull(learner, "learner");
        lock.lock();
        try { learners.put(learner.id(), learner); }
        finally { lock.unlock(); }
    }

    public OperationResult enroll(String learnerId) {
        if (learnerId == null || learnerId.isBlank()) return result(OperationResult.Code.INVALID_REQUEST, "Learner id must not be blank", learnerId);
        lock.lock();
        try {
            Learner learner = learners.get(learnerId);
            if (learner == null) return result(OperationResult.Code.UNKNOWN_LEARNER, "Learner is not registered", learnerId);
            EnrollmentStatus existing = statuses.get(learnerId);
            if (existing == EnrollmentStatus.ENROLLED) return result(OperationResult.Code.ALREADY_ENROLLED, "Learner is already enrolled", learnerId);
            if (existing == EnrollmentStatus.WAITLISTED) return result(OperationResult.Code.ALREADY_WAITLISTED, "Learner is already on the waitlist", learnerId);
            if (!eligible(learner)) return result(OperationResult.Code.INELIGIBLE, "Required prerequisite has not been completed", learnerId);

            if (enrolled.size() < offering.capacity()) {
                enrolled.add(learnerId);
                statuses.put(learnerId, EnrollmentStatus.ENROLLED);
                return result(OperationResult.Code.ENROLLED, "Enrollment confirmed", learnerId);
            }
            waitlist.addLast(learnerId);
            statuses.put(learnerId, EnrollmentStatus.WAITLISTED);
            return result(OperationResult.Code.WAITLISTED, "Course is full; learner added to waitlist", learnerId);
        } finally { lock.unlock(); }
    }

    /** Drops an enrolled learner, then promotes the earliest currently eligible waitlisted learner. */
    public OperationResult drop(String learnerId) {
        if (learnerId == null || learnerId.isBlank()) return result(OperationResult.Code.INVALID_REQUEST, "Learner id must not be blank", learnerId);
        lock.lock();
        try {
            if (!learners.containsKey(learnerId)) return result(OperationResult.Code.UNKNOWN_LEARNER, "Learner is not registered", learnerId);
            if (!enrolled.remove(learnerId)) return result(OperationResult.Code.NOT_ENROLLED, "Learner is not currently enrolled", learnerId);
            statuses.remove(learnerId);
            promoteNextEligible();
            return result(OperationResult.Code.DROPPED, "Enrollment dropped; promotion check completed", learnerId);
        } finally { lock.unlock(); }
    }

    public OfferingSnapshot snapshot() {
        lock.lock();
        try {
            return new OfferingSnapshot(offering.capacity(), enrolled.size(), offering.capacity() - enrolled.size(),
                    Map.copyOf(statuses), List.copyOf(waitlist));
        } finally { lock.unlock(); }
    }

    private void promoteNextEligible() {
        // Scan in queue order. Ineligible entries are retained in place; the first eligible entry is promoted.
        var iterator = waitlist.iterator();
        while (iterator.hasNext()) {
            String candidateId = iterator.next();
            Learner candidate = learners.get(candidateId);
            if (candidate != null && eligible(candidate)) {
                iterator.remove();
                enrolled.add(candidateId);
                statuses.put(candidateId, EnrollmentStatus.ENROLLED);
                return;
            }
        }
    }

    private boolean eligible(Learner learner) {
        return !offering.hasPrerequisite() || learner.completedCourseIds().contains(offering.prerequisiteCourseId());
    }

    private static OperationResult result(OperationResult.Code code, String message, String learnerId) {
        return new OperationResult(code, message, learnerId);
    }
}
