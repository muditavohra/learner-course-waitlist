package com.example.waitlist;

public record OperationResult(Code code, String message, String learnerId) {
    public enum Code {
        ENROLLED, WAITLISTED, ALREADY_ENROLLED, ALREADY_WAITLISTED,
        DROPPED, NOT_ENROLLED, UNKNOWN_LEARNER, INELIGIBLE, INVALID_REQUEST
    }
    public boolean successful() {
        return code == Code.ENROLLED || code == Code.WAITLISTED || code == Code.DROPPED;
    }
}
