package com.example.waitlist;

import java.util.Comparator;
import java.util.List;
import java.util.Scanner;
import java.util.Set;

/** Interactive console for one course offering. Business rules remain in CourseOfferingService. */
public final class Main {
    private static final String COURSE_ID = "JAVA-201";
    private static final int COURSE_CAPACITY = 2;
    private static final String PREREQUISITE_ID = "JAVA-101";

    private Main() { }

    public static void main(String[] args) {
        CourseOfferingService service = createDemoService();

        try (Scanner scanner = new Scanner(System.in)) {
            System.out.println("\n===============================================");
            System.out.println("          COURSE WAITLIST MANAGEMENT");
            System.out.println("===============================================");
            System.out.println("This demo manages one course offering: " + COURSE_ID);
            System.out.println("Sample learner IDs: learner-101, learner-102, learner-103, learner-104");

            boolean running = true;
            while (running) {
                printCourseSummary(service);
                System.out.println("\nMAIN MENU");
                System.out.println("1. Manage a learner (Enroll / Drop / Check Status)");
                System.out.println("2. View course and waitlist details");
                System.out.println("3. Exit");
                System.out.print("Select an option: ");

                String choice = readLine(scanner);
                switch (choice == null ? "" : choice.trim()) {
                    case "1" -> manageLearner(scanner, service);
                    case "2" -> printDetailedCourseStatus(service);
                    case "3" -> {
                        running = false;
                        System.out.println("\nThank you for using the Course Waitlist Management System.");
                    }
                    default -> System.out.println("\nInvalid selection. Please enter 1, 2, or 3.");
                }
            }
        }
    }

    private static CourseOfferingService createDemoService() {
        CourseOfferingService service = new CourseOfferingService(
                new CourseOffering(COURSE_ID, COURSE_CAPACITY, PREREQUISITE_ID));

        // Demo data: the first three learners satisfy the prerequisite; learner-104 does not.
        service.upsertLearner(new Learner("learner-101", Set.of("JAVA-101")));
        service.upsertLearner(new Learner("learner-102", Set.of("JAVA-101")));
        service.upsertLearner(new Learner("learner-103", Set.of("JAVA-101")));
        service.upsertLearner(new Learner("learner-104", Set.of()));
        return service;
    }

    private static void manageLearner(Scanner scanner, CourseOfferingService service) {
        System.out.print("\nEnter learner ID: ");
        String learnerId = readLine(scanner);
        if (learnerId == null || learnerId.isBlank()) {
            System.out.println("Learner ID cannot be blank.");
            return;
        }
        learnerId = learnerId.trim();

        System.out.println("\nLEARNER ACTION");
        System.out.println("1. Enroll");
        System.out.println("2. Drop enrollment");
        System.out.println("3. Check enrollment status");
        System.out.println("4. Back to main menu");
        System.out.print("Select an action: ");

        String action = readLine(scanner);
        if (action == null) return;

        switch (action.trim()) {
            case "1" -> enrollLearner(service, learnerId);
            case "2" -> dropLearner(service, learnerId);
            case "3" -> printLearnerStatus(service, learnerId);
            case "4" -> System.out.println("Returning to main menu.");
            default -> System.out.println("Invalid action. Please enter 1, 2, 3, or 4.");
        }
    }

    private static void enrollLearner(CourseOfferingService service, String learnerId) {
        System.out.println("\nChecking learner registration and prerequisite eligibility...");
        System.out.println("Checking available course capacity...");

        OperationResult result = service.enroll(learnerId);
        printOperationResult(result);

        OfferingSnapshot after = service.snapshot();
        if (result.code() == OperationResult.Code.WAITLISTED) {
            int position = after.waitlistOrder().indexOf(learnerId) + 1;
            System.out.println("Waitlist position : " + position);
        }
        printCapacitySummary(after);
    }

    private static void dropLearner(CourseOfferingService service, String learnerId) {
        OfferingSnapshot before = service.snapshot();
        System.out.println("\nProcessing drop request...");

        OperationResult result = service.drop(learnerId);
        printOperationResult(result);

        OfferingSnapshot after = service.snapshot();
        if (result.code() == OperationResult.Code.DROPPED) {
            List<String> promoted = newlyEnrolled(before, after);
            if (promoted.isEmpty()) {
                System.out.println("No eligible learner was available for promotion.");
            } else {
                System.out.println("\nPROMOTION SUCCESSFUL");
                for (String promotedLearner : promoted) {
                    System.out.println("Learner " + promotedLearner + " has been promoted to ENROLLED.");
                }
            }
        }
        printCapacitySummary(after);
    }

    private static List<String> newlyEnrolled(OfferingSnapshot before, OfferingSnapshot after) {
        return after.learnerStatuses().entrySet().stream()
                .filter(entry -> entry.getValue() == EnrollmentStatus.ENROLLED)
                .filter(entry -> before.learnerStatuses().get(entry.getKey()) != EnrollmentStatus.ENROLLED)
                .map(entry -> entry.getKey())
                .sorted()
                .toList();
    }

    private static void printLearnerStatus(CourseOfferingService service, String learnerId) {
        OfferingSnapshot snapshot = service.snapshot();
        EnrollmentStatus status = snapshot.learnerStatuses().get(learnerId);

        System.out.println("\nLEARNER STATUS");
        System.out.println("Learner ID : " + learnerId);
        if (status == null) {
            System.out.println("Status     : NOT ENROLLED");
            System.out.println("The learner is not currently enrolled or waitlisted for this offering.");
        } else {
            System.out.println("Status     : " + status);
            if (status == EnrollmentStatus.WAITLISTED) {
                System.out.println("Waitlist position : " + (snapshot.waitlistOrder().indexOf(learnerId) + 1));
            }
        }
    }

    private static void printCourseSummary(CourseOfferingService service) {
        OfferingSnapshot snapshot = service.snapshot();
        System.out.println("\n-----------------------------------------------");
        System.out.println("Course: " + COURSE_ID + " | Capacity: " + snapshot.enrolledCount()
                + "/" + snapshot.capacity() + " | Available seats: " + snapshot.availableSeats()
                + " | Waitlist: " + snapshot.waitlistOrder().size());
        System.out.println("-----------------------------------------------");
    }

    private static void printDetailedCourseStatus(CourseOfferingService service) {
        OfferingSnapshot snapshot = service.snapshot();
        System.out.println("\n============== COURSE DETAILS ==============");
        System.out.println("Course ID          : " + COURSE_ID);
        System.out.println("Required prerequisite: " + PREREQUISITE_ID);
        printCapacitySummary(snapshot);

        List<String> enrolledLearners = snapshot.learnerStatuses().entrySet().stream()
                .filter(entry -> entry.getValue() == EnrollmentStatus.ENROLLED)
                .map(entry -> entry.getKey())
                .sorted(Comparator.naturalOrder())
                .toList();

        System.out.println("\nEnrolled learners:");
        if (enrolledLearners.isEmpty()) System.out.println("  None");
        else enrolledLearners.forEach(id -> System.out.println("  - " + id));

        System.out.println("\nWaitlist (FIFO order):");
        if (snapshot.waitlistOrder().isEmpty()) System.out.println("  Empty");
        else for (int i = 0; i < snapshot.waitlistOrder().size(); i++) {
            System.out.println("  " + (i + 1) + ". " + snapshot.waitlistOrder().get(i));
        }
        System.out.println("============================================");
    }

    private static void printCapacitySummary(OfferingSnapshot snapshot) {
        System.out.println("\nUpdated course capacity");
        System.out.println("Enrolled        : " + snapshot.enrolledCount() + " / " + snapshot.capacity());
        System.out.println("Available seats : " + snapshot.availableSeats());
        System.out.println("Waitlist size   : " + snapshot.waitlistOrder().size());
    }

    private static void printOperationResult(OperationResult result) {
        System.out.println("\nRESULT: " + result.code());
        System.out.println(result.message());
    }

    private static String readLine(Scanner scanner) {
        return scanner.hasNextLine() ? scanner.nextLine() : null;
    }
}
