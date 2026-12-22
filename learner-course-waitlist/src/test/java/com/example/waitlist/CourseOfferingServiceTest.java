package com.example.waitlist;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class CourseOfferingServiceTest {
    private CourseOfferingService service;
    private static final String PREREQ = "JAVA-101";

    @BeforeEach void setUp() {
        service = new CourseOfferingService(new CourseOffering("JAVA-201", 2, PREREQ));
        for (int i = 1; i <= 8; i++) service.upsertLearner(eligible("L" + i));
    }
    private Learner eligible(String id) { return new Learner(id, Set.of(PREREQ)); }

    @Test void enrollsWhenCapacityIsAvailable() {
        assertEquals(OperationResult.Code.ENROLLED, service.enroll("L1").code());
        assertEquals(1, service.snapshot().enrolledCount());
        assertEquals(1, service.snapshot().availableSeats());
    }

    @Test void fullCourseAddsEligibleLearnerToWaitlist() {
        service.enroll("L1"); service.enroll("L2");
        assertEquals(OperationResult.Code.WAITLISTED, service.enroll("L3").code());
        assertEquals(java.util.List.of("L3"), service.snapshot().waitlistOrder());
        assertEquals(2, service.snapshot().enrolledCount());
    }

    @Test void duplicateRequestsDoNotCreateDuplicateRecords() {
        assertEquals(OperationResult.Code.ENROLLED, service.enroll("L1").code());
        assertEquals(OperationResult.Code.ALREADY_ENROLLED, service.enroll("L1").code());
        service.enroll("L2"); service.enroll("L3");
        assertEquals(OperationResult.Code.ALREADY_WAITLISTED, service.enroll("L3").code());
        assertEquals(2, service.snapshot().enrolledCount());
        assertEquals(java.util.List.of("L3"), service.snapshot().waitlistOrder());
    }

    @Test void dropPromotesEarliestEligibleWaitlistedLearner() {
        service.enroll("L1"); service.enroll("L2");
        service.enroll("L3"); service.enroll("L4");
        assertEquals(OperationResult.Code.DROPPED, service.drop("L1").code());
        assertEquals(2, service.snapshot().enrolledCount());
        assertEquals(EnrollmentStatus.ENROLLED, service.snapshot().learnerStatuses().get("L3"));
        assertEquals(java.util.List.of("L4"), service.snapshot().waitlistOrder());
    }

    @Test void ineligibleLearnerIsRejectedAtEnrollment() {
        service.upsertLearner(new Learner("NO-PREREQ", Set.of("OTHER")));
        assertEquals(OperationResult.Code.INELIGIBLE, service.enroll("NO-PREREQ").code());
        assertFalse(service.snapshot().learnerStatuses().containsKey("NO-PREREQ"));
    }

    @Test void ineligibleAtPromotionIsRetainedButSkippedForNextEligibleLearner() {
        service.enroll("L1"); service.enroll("L2");
        service.enroll("L3"); service.enroll("L4");
        // A learner can lose eligibility before promotion (e.g. an upstream record correction).
        service.upsertLearner(new Learner("L3", Set.of("OTHER")));
        assertEquals(OperationResult.Code.DROPPED, service.drop("L1").code());
        var snapshot = service.snapshot();
        assertEquals(EnrollmentStatus.ENROLLED, snapshot.learnerStatuses().get("L4"));
        assertEquals(java.util.List.of("L3"), snapshot.waitlistOrder());
        assertEquals(2, snapshot.enrolledCount());
    }

    @Test void invalidUnknownAndRepeatedDropsDoNotChangeState() {
        assertEquals(OperationResult.Code.INVALID_REQUEST, service.drop(" ").code());
        assertEquals(OperationResult.Code.UNKNOWN_LEARNER, service.drop("missing").code());
        service.enroll("L1");
        assertEquals(OperationResult.Code.DROPPED, service.drop("L1").code());
        var before = service.snapshot();
        assertEquals(OperationResult.Code.NOT_ENROLLED, service.drop("L1").code());
        assertEquals(before, service.snapshot());
    }

    @Test void unknownAndInvalidEnrollmentRequestsAreRejected() {
        assertEquals(OperationResult.Code.INVALID_REQUEST, service.enroll("").code());
        assertEquals(OperationResult.Code.UNKNOWN_LEARNER, service.enroll("missing").code());
        assertEquals(0, service.snapshot().enrolledCount());
    }

    @Test void concurrentEnrollmentsNeverExceedCapacityOrDuplicateQueueEntries() throws Exception {
        var concurrent = new CourseOfferingService(new CourseOffering("JAVA-201", 3, PREREQ));
        int count = 40;
        int workerCount=8;
        for (int i = 0; i < count; i++) concurrent.upsertLearner(eligible("C" + i));
        var ready = new CountDownLatch(workerCount);
        var start = new CountDownLatch(1);
        var pool = Executors.newFixedThreadPool(8);
        try {
            var futures = new ArrayList<java.util.concurrent.Future<?>>();
            for (int i = 0; i < count; i++) {
                final String id = "C" + i;
                futures.add(pool.submit(() -> { ready.countDown(); start.await(); concurrent.enroll(id); return null; }));
            }
            assertTrue(ready.await(3, TimeUnit.SECONDS));
            start.countDown();
            for (var future : futures) future.get(5, TimeUnit.SECONDS);
        } finally { pool.shutdownNow(); }
        var snapshot = concurrent.snapshot();
        assertEquals(3, snapshot.enrolledCount());
        assertEquals(count - 3, snapshot.waitlistOrder().size());
        assertEquals(count, snapshot.learnerStatuses().size());
        assertEquals(snapshot.waitlistOrder().size(), snapshot.waitlistOrder().stream().distinct().count());
        assertEquals(snapshot.capacity(), snapshot.enrolledCount() + snapshot.availableSeats());
    }
}
