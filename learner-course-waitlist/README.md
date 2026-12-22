# Course Waitlist — Java 17

A deliberately small, thread-safe service slice for one course offering: enrollment, dropping, and FIFO waitlist promotion. No web UI, database, identity provider, or external service is required.

## Assumptions and policy

- One `CourseOfferingService` instance represents exactly one offering.
- A learner is eligible when their registered profile contains the offering's `prerequisiteCourseId` in `completedCourseIds`. If the offering has no prerequisite (`null`), all registered learners are eligible.
- Eligibility is checked when `enroll` is called and checked again immediately before promotion, using the latest learner profile.
- An ineligible learner is rejected at initial enrollment and is not added to the waitlist.
- If a learner already on the waitlist later becomes ineligible, that learner **remains in their original queue position but is skipped** during promotion. The first currently eligible learner is promoted. This means FIFO is preserved among eligible learners and an ineligible learner does not block an available seat.
- A learner can have only one active state for this offering: enrolled or waitlisted. After dropping, they can request enrollment again.
- `drop` applies only to enrolled learners. Dropping a waitlisted learner returns `NOT_ENROLLED`; queue cancellation is outside this slice.
- Learner profile updates are supported to make promotion-time eligibility meaningful. Existing enrolled learners are not automatically removed if a profile later changes; eligibility is enforced at enrollment and promotion boundaries.

## Requirements

- JDK 17+
- Maven 3.9+

## Run

```bash
mvn clean test
mvn exec:java
```

The interactive console manages one configured offering (`JAVA-201`). At the main menu, choose **Manage a learner**, enter a learner ID, and then choose **Enroll**, **Drop enrollment**, or **Check enrollment status**. A successful drop triggers waitlist promotion inside the service; the CLI reports the learner promoted. Choose **View course and waitlist details** to inspect capacity, enrolled learners, and FIFO queue order.

Demo learners are preloaded for repeatable testing:
- `learner-101`, `learner-102`, and `learner-103` have completed `JAVA-101` and are eligible.
- `learner-104` has not completed `JAVA-101` and is ineligible.

The configured capacity is 2, so enrolling the first two eligible learners fills the course; the third eligible learner is waitlisted. Dropping an enrolled learner then demonstrates automatic promotion.

## Project layout

```text
src/main/java/com/example/waitlist/  # domain records, service, demo
src/test/java/com/example/waitlist/ # focused JUnit 5 tests
 docs/                               # design and AI-use evidence
```

## Key behavior

`CourseOfferingService` serializes state-changing operations with a `ReentrantLock`. The lock covers capacity checks, enrollment state changes, queue operations, drop, and promotion, so two concurrent requests cannot both claim the final seat. The snapshot is immutable and copied while holding the same lock.

## Verification coverage

The JUnit suite covers available capacity, full capacity, duplicate enrollment, FIFO promotion, prerequisite rejection, ineligible-at-promotion skip/retention, invalid and repeated drops, unknown learners, and concurrent enrollment capacity/uniqueness.

## Limitations / follow-up risks

- State is in memory and is lost on process restart; this is intentional for the no-starter fallback.
- The lock is process-local. Multiple application instances would need a transactional database/row lock or equivalent distributed coordination.
- The single lock favors correctness and simplicity over throughput; it is appropriate for one offering in this bounded exercise.
- There is no API transport, authentication, persistence, audit log, waitlist cancellation, or multi-offering support.
- Promotion scans the queue linearly. This is simple and preserves skipped learners' positions; a large production queue may need indexing while preserving the same semantics.
- The provided `Course-Registration-Rubric-Score.md` was not included with the task materials available here, so no rubric-specific numeric score is claimed. The evidence is summarized in `docs/AI-USE-RECORD.md`.
