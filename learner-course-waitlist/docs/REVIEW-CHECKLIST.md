# Reviewer checklist

- [x] Single-offering scope; no frontend, catalog, payments, identity, deployment, or database.
- [x] Explicit prerequisite rule and promotion-time revalidation.
- [x] Explicit policy: ineligible queued learners remain queued and are skipped.
- [x] Duplicate enrollment and waitlist requests return clear outcomes.
- [x] Drop rejects unknown, invalid, waitlisted, and already-dropped learners without changing state.
- [x] Capacity and queue mutations are protected by one lock.
- [x] Focused JUnit tests are supplied, including a concurrent enrollment test.
- [x] Design and AI-use records are supplied.
- [ ] Run `mvn clean test` in a Maven-enabled environment and record the actual result.
- [ ] If supplied later, compare against the starter project and `Course-Registration-Rubric-Score.md`; neither was available when this fallback was prepared.
