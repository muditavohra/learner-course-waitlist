# AI-Assisted Engineering Usage Record
## Course Waitlist Management Application

## 1. Purpose and Approach

AI tools were used selectively throughout the development of the Course Waitlist Management application to support requirement analysis, design reviews, concurrency considerations, test development, debugging, and documentation.

The application was not treated as a black-box AI-generated solution. AI was used as an engineering assistant to explore implementation approaches, identify potential edge cases, and review technical decisions.

The developer retained responsibility for:
- Understanding and interpreting the assessment requirements.
- Selecting the application architecture and implementation approach.
- Reviewing AI-generated suggestions before incorporating them.
- Validating business logic against the expected behavior.
- Running and investigating automated tests.
- Making final implementation and design decisions.

The following sections document the specific AI-assisted activities, representative prompts, developer contributions, and outcomes.

---

# 2. AI-Assisted Engineering Activities and Prompts

## Activity 1: Requirement Analysis and Solution Design

**Objective:** Understand the assessment requirements and identify the minimum implementation necessary to satisfy the expected functionality.

### Representative AI prompt

```text
Analyze the Course Waitlist assessment requirements.

I need to implement a Java application that supports:
1. Enrollment into a course offering.
2. Prerequisite eligibility validation.
3. Capacity validation.
4. FIFO waitlist management.
5. Automatic promotion when an enrolled learner drops.
6. Handling invalid requests and duplicate enrollment attempts.

The assessment allows a minimal in-memory service or CLI
implementation if no starter project is provided.

Suggest a clean Java architecture with appropriate domain
classes, service responsibilities, data structures, and
business rules.

Keep the solution focused on the assessment. Avoid introducing
a database, frontend, or unnecessary infrastructure.
```

### AI contribution
- Helped break down the assessment into functional requirements.
- Suggested separating domain objects from service-layer business logic.
- Recommended an in-memory implementation.
- Identified important scenarios such as duplicate requests, ineligible learners, full capacity, and promotion.

### Developer contribution
- Reviewed the proposed architecture against the assessment instructions.
- Decided to implement a single course offering rather than a complete course catalogue.
- Selected the service-oriented design with separate domain classes.
- Evaluated the suggested business rules and retained only those relevant to the assessment.

### Outcome
Established a minimal Java architecture that addresses the core assessment requirements without unnecessary application complexity.

---

## Activity 2: Data Structures and Business Logic Review

**Objective:** Evaluate appropriate data structures for managing enrolled learners, learner statuses, and the waitlist.

### Representative AI prompt

```text
For a Java course enrollment and waitlist service, recommend
appropriate data structures for:

- Registered learners.
- Currently enrolled learners.
- Learner enrollment statuses.
- FIFO waitlist.

Consider duplicate prevention, lookup performance, insertion
order, and promotion behavior.

Explain the trade-offs between ArrayDeque, HashSet, HashMap,
and LinkedHashMap.

Also explain how to promote the next eligible learner without
breaking FIFO ordering.
```

### AI contribution
- Explained the trade-offs between the Java collection types.
- Suggested `ArrayDeque` for FIFO waitlist management.
- Suggested `HashSet` for enrolled learner membership.
- Suggested maps for learner lookup and enrollment status.
- Helped reason about skipping ineligible learners while retaining their queue entries.

### Developer contribution
- Reviewed the proposed data structures based on the application's operations.
- Selected the collection combination used in `CourseOfferingService`.
- Ensured that waitlist removal and promotion did not introduce duplicate enrollment.
- Reviewed the promotion algorithm to preserve the relative order of remaining waitlisted learners.

### Outcome
Established a collection-based in-memory implementation suitable for the required enrollment and promotion operations.

---

## Activity 3: Concurrency and Thread-Safety Review

**Objective:** Prevent race conditions when multiple learners attempt enrollment or dropping operations simultaneously.

### Representative AI prompt

```text
Review the concurrency risks in a Java course enrollment service.

The service maintains:
- A fixed course capacity.
- An enrolled learner collection.
- A learner status map.
- A FIFO waitlist.

Multiple threads may attempt to enroll or drop learners
concurrently.

Identify possible race conditions, particularly around:
1. Checking available seats.
2. Adding learners to enrollment.
3. Adding learners to the waitlist.
4. Dropping an enrolled learner.
5. Promoting the next eligible learner.

Suggest a simple synchronization strategy that ensures
capacity is never exceeded and related state transitions
remain consistent.

Explain the trade-offs between synchronized and ReentrantLock.
```

### AI contribution
- Helped identify race conditions involving capacity checks and enrollment updates.
- Highlighted the need to protect related state transitions together.
- Explained the use of `ReentrantLock` and its trade-offs.
- Suggested concurrent tests to validate the implementation.

### Developer contribution
- Evaluated the synchronization strategy.
- Retained a single lock around state-changing operations and snapshot retrieval.
- Ensured that dropping and promotion execute within the same protected operation.
- Considered the limitations of an in-memory, single-JVM synchronization mechanism.

### Outcome
The service uses `ReentrantLock` to protect shared state and maintain consistency during concurrent operations.

---

## Activity 4: Automated Test Scenario Design

**Objective:** Ensure that the application covers expected business scenarios and important edge cases.

### Representative AI prompt

```text
Act as a senior Java engineer reviewing a course waitlist service.

Suggest focused JUnit 5 test cases for the following behavior:

1. Successful enrollment when capacity is available.
2. Waitlisting when the course is full.
3. Rejecting a learner who has not completed the prerequisite.
4. Handling an unknown learner ID.
5. Preventing duplicate enrollment.
6. Preventing duplicate waitlist entries.
7. Dropping an enrolled learner.
8. Promoting the next eligible learner.
9. Skipping an ineligible learner during promotion while
   preserving their waitlist position relative to other
   remaining learners.
10. Handling concurrent enrollment requests.

For each scenario, explain the expected state before and
after the operation.

Prefer focused unit tests instead of unnecessary integration
test infrastructure.
```

### AI contribution
- Helped identify positive, negative, and edge-case scenarios.
- Suggested assertions for capacity, learner status, and waitlist ordering.
- Helped organize test cases around individual business behaviors.
- Suggested a concurrent enrollment test to validate capacity constraints.

### Developer contribution
- Reviewed the test scenarios against the implementation.
- Evaluated expected results and assertions.
- Used the test suite to investigate actual implementation behavior.
- Ensured that the tests validate business outcomes rather than merely checking method execution.

### Outcome
Developed a focused test strategy covering enrollment, eligibility, dropping, FIFO promotion, and concurrency.

---

## Activity 5: Debugging a Concurrency Test Failure

**Objective:** Investigate a failing concurrent enrollment test.

### Problem encountered

The concurrency test failed with the following assertion:

```text
Tests run: 9, Failures: 1, Errors: 0, Skipped: 0

AssertionFailedError:
expected: <true> but was: <false>

at CourseOfferingServiceTest.java:102
```

The failure occurred while waiting for worker threads to become ready.

### Representative AI prompt

```text
I am getting a failure in my JUnit concurrency test:

AssertionFailedError: expected true but was false.

The test submits 40 enrollment tasks to a fixed thread pool
of 8 threads.

It uses:
- CountDownLatch ready = new CountDownLatch(40)
- CountDownLatch start = new CountDownLatch(1)

Each task decrements the ready latch and then waits on the
start latch.

The main test thread waits for ready.await() before releasing
the start latch.

Analyze why this test is failing and suggest the smallest
correct fix.

Please distinguish between a test synchronization issue
and a possible defect in the application service.
```

### AI contribution
- Identified a thread-pool starvation issue in the test setup.
- Explained that the first eight worker threads decrement the latch and then block on the start latch.
- Identified that the remaining 32 tasks cannot execute because all worker threads are occupied.
- Suggested initializing the readiness latch with the worker count rather than the total task count.

### Developer contribution
- Executed the test suite and inspected the failure output.
- Shared the assertion location and relevant test implementation.
- Reviewed the suggested correction.
- Retained the need to rerun the test suite to establish whether the fix resolves the failure.

### Outcome
Identified the root cause as a synchronization problem in the test harness rather than automatically attributing the failure to the service's locking implementation.

**Verification note:** The corrected test must be executed successfully before claiming that the concurrency test passes.

---

## Activity 6: CLI Interaction and Usability Improvements

**Objective:** Improve the console application's usability while preserving the assessment's limited scope.

### Representative AI prompt

```text
Review the current Java Main class.

It currently prints raw Java record output such as:

OperationResult[code=ENROLLED, message=Enrollment confirmed...]

I want to improve the console experience.

Implement a menu-driven CLI for a single course offering.

The workflow should be:
1. Display course capacity and current enrollment.
2. Ask the user to enter a learner ID.
3. Ask the user to select an action:
   - Enroll
   - Drop
   - Check Status
   - Back to Main Menu
4. Display a user-friendly result.
5. After dropping a learner, display whether another
   eligible learner was promoted.
6. Display the updated course status.

Keep the business logic in CourseOfferingService.
Main.java should only handle input and output.

Do not introduce multiple course offerings, databases,
or frontend functionality.
```

### AI contribution
- Suggested a menu-driven console interaction.
- Helped structure user-friendly output messages.
- Suggested displaying the updated course state after operations.
- Helped separate CLI interaction from business logic.

### Developer contribution
- Defined the expected interaction flow.
- Reviewed the menu structure against the assessment requirements.
- Kept the application limited to one course offering.
- Ensured that enrollment, drop, and promotion remained service-layer responsibilities.

### Outcome
Improved the user experience without changing the core business architecture.

---

## Activity 7: Documentation and Submission Review

**Objective:** Improve technical documentation and ensure that the implementation is understandable to reviewers.

### Representative AI prompt

```text
Review the documentation for my Java Course Waitlist
application.

The application uses:
- Java 17.
- An in-memory course offering.
- A service layer for enrollment and dropping.
- FIFO waitlist management.
- Prerequisite eligibility validation.
- ReentrantLock for concurrency protection.
- JUnit 5 for automated tests.

Help structure the documentation to explain:
1. Architecture and responsibilities.
2. Business rules.
3. Data structures.
4. Concurrency strategy.
5. Test scenarios.
6. How to build and run the application.
7. Known limitations.

Do not claim that tests passed unless execution results
confirm it.
```

### AI contribution
- Suggested documentation structure.
- Helped explain the service responsibilities and collection choices.
- Suggested setup instructions and implementation limitations.
- Helped organize the AI-use record itself.

### Developer contribution
- Reviewed the documentation against the actual source code.
- Ensured that the stated architecture matched the implementation.
- Kept verification claims aligned with actual execution evidence.
- Reviewed the final submission for scope and consistency.

### Outcome
Improved the clarity of the design and setup documentation.

---

# 3. Summary of Developer-Owned Engineering Decisions

The following decisions were reviewed and owned by the developer:

| Area | Engineering decision |
|---|---|
| Application scope | Single course offering |
| Architecture | Domain model + service layer + CLI |
| Persistence | In-memory collections |
| Waitlist | FIFO using `ArrayDeque` |
| Duplicate prevention | Set-based membership and learner status checks |
| Eligibility | Validate prerequisite completion |
| Promotion | Skip currently ineligible learners and retain them in the waitlist |
| Concurrency | Protect shared state with `ReentrantLock` |
| Testing | Focused JUnit 5 tests |
| User interaction | Menu-driven console application |

AI suggestions were evaluated against the assessment requirements before being adopted.

---

# 4. Tools and Technologies

| Tool / Technology | Usage |
|---|---|
| AI assistant | Requirement analysis, design review, debugging assistance, test design, documentation |
| Java 17 | Application implementation |
| Maven | Build and dependency management |
| JUnit 5 | Automated unit testing |
| Java Collections | In-memory data management |
| ReentrantLock | Thread synchronization |

---

# 5. Verification and Limitations

The application is designed to run using Java 17 and Maven.

Build and test commands:

```bash
mvn clean test
```

Run the application:

```bash
mvn exec:java
```

The following limitations are acknowledged:

- Application data is stored in memory and is lost when the application terminates.
- Synchronization protects shared state within a single JVM instance.
- The implementation does not provide distributed locking or multi-instance consistency.
- The application supports a single configured course offering.
- The CLI is intended to demonstrate the assessment's business requirements, not to serve as a production registration platform.

Automated test results should be reported based on actual execution in the target environment.

---

# 6. Responsible AI Usage

AI was used as a supporting engineering tool rather than as a substitute for developer ownership.

The following practices were followed:

- Prompts focused on specific engineering problems and expected outcomes.
- Suggestions were reviewed before being incorporated.
- Business rules and architecture were evaluated against the assessment requirements.
- Test failures were investigated using actual error output.
- No credentials, confidential company information, or production data were included in prompts.
- Final responsibility for implementation, testing, and submission remains with the developer.

**Overall assessment:** AI assisted with selected engineering activities, while the developer retained responsibility for requirement interpretation, technical decisions, implementation review, debugging, and validation.