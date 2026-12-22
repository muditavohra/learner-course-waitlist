# Design specification

## Scope and service boundary

`CourseOfferingService` owns the complete state transition boundary for one offering. Callers register/update a learner profile, call `enroll(learnerId)` or `drop(learnerId)`, and can read an immutable `OfferingSnapshot`. No HTTP layer is introduced because the brief explicitly permits a minimal service/CLI fallback.

## Data model

- `CourseOffering(courseId, capacity, prerequisiteCourseId)`: immutable offering configuration.
- `Learner(id, completedCourseIds)`: immutable profile snapshot.
- `EnrollmentStatus`: `ENROLLED` or `WAITLISTED`.
- `statuses`: active learner state for this offering.
- `enrolled`: set used for constant-time membership and capacity count.
- `waitlist`: FIFO deque of learner IDs.

`OperationResult` uses explicit result codes rather than exceptions for normal business outcomes. Invalid constructor configuration and null object dependencies fail fast; invalid operation input returns a clear result.

## Invariants

1. `0 <= enrolledCount <= capacity`.
2. A learner ID appears at most once in `statuses` and at most once in the waitlist.
3. An enrolled learner is in `enrolled` and has status `ENROLLED`.
4. A waitlisted learner is in `waitlist` and has status `WAITLISTED`, and is not in `enrolled`.
5. An enrollment request for an already enrolled or waitlisted learner is idempotently rejected with a specific duplicate result.
6. A successful drop removes exactly one enrolled learner before attempting promotion.
7. Promotion fills at most one vacancy and selects the first currently eligible ID encountered in FIFO queue order.

## Prerequisite and waitlist policy

Eligibility means the learner's latest profile includes the configured prerequisite course ID. The prerequisite is checked before direct enrollment and before joining the waitlist. On promotion, eligibility is re-evaluated. If a previously waitlisted learner is now ineligible, they remain in place and are skipped; scanning continues to the next queue entry. Thus an ineligible learner neither gets enrolled nor blocks an eligible learner behind them. A profile update can restore eligibility; the learner then remains at their original queue position for a future promotion attempt.

## Concurrency and persistence

All reads and mutations of service state use one `ReentrantLock`. Enrollment capacity check plus insertion, and drop plus promotion, are each atomic critical sections. This prevents overbooking and duplicate queue records within one JVM. The in-memory store is intentionally chosen because the task permits it when no starter/database exists. A multi-process production implementation would need database transactions/locking and durable uniqueness constraints; the in-memory lock is not a distributed lock.

## Tradeoffs

The design uses a single lock and linear waitlist scan to make correctness easy to inspect. It has no persistence, web API, authentication, queue cancellation, or multi-offering behavior. A profile update does not retroactively unenroll an already enrolled learner; this is an explicit boundary decision rather than a continuous eligibility monitor.
