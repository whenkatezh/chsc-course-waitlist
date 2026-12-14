# Project prompt log

This log records the user-authored project requests and clarifications from this conversation, in order. It excludes system reminders, tool messages, and assistant responses. It covers this conversation only; prompts from other sessions or tools are not included.

## 1. Initial feature request

> **Problem Statement**
>
> Implement enrollment, dropping, and FIFO waitlist promotion for one course offering in the provided starter project. A learner may enroll only once. When the course is full, eligible learners join the waitlist. If a seat opens, promote the earliest eligible learner.
>
> **Acceptance Criteria**
>
> 1. Enrollment succeeds when capacity remains and the learner satisfies the stated prerequisite rule.
> 2. When full, an eligible learner joins the waitlist once; duplicate enrollment requests do not create duplicate records.
> 3. Dropping an enrolled learner opens a seat and promotes the earliest eligible waitlisted learner according to the documented eligibility policy.
> 4. An ineligible learner is not enrolled or promoted. The documented policy for skipping or retaining that learner is applied consistently.
> 5. Invalid requests and duplicate drops return clear results without corrupting enrollment, capacity, or waitlist state.
> 6. Tests cover available capacity, full capacity, duplicate requests, FIFO promotion, prerequisite failure, and invalid or repeated drops. If the starter uses concurrent requests, preserve its transaction or locking pattern and add a focused concurrency test where practical.
>
> **Scope Boundaries**
>
> Implement only one offering's enrollment, drop, and waitlist-promotion slice; do not build the full registration product.
>
> Do not add a frontend, course catalog, payments, identity integrations, multi-term registration, deployment, or a new database unless the starter project requires it.
>
> Do not implement separate greenfield, brownfield, and ambiguous scenarios. Work in the supplied starter; otherwise use the minimal service or CLI fallback described above.
>
> I will give prerequisite and assumptions rule. Proceed with above requirements and the relevant APIs, controller, service, JPA, etc. with `@Transactional` annotations.

## 2. Detailed implementation requirements

> You are assisting me in building a bounded backend service in Java (Spring Boot, Spring Data JPA, H2 Database, Bean Validation) for a single course offering's enrollment, drop, and FIFO waitlist promotion workflow.
>
> ### Scope & Constraints
>
> - Focus strictly on one course offering slice: enrolling a learner, dropping a learner, and promoting from the waitlist when a seat opens.
> - Do NOT add Spring Security, authentication, a course catalog, payments, a frontend, or a configurable policy engine.
> - Use pessimistic locking (`LockModeType.PESSIMISTIC_WRITE`) on the `CourseOffering` row inside `@Transactional` service methods to guarantee thread-safe capacity and FIFO ordering under concurrent requests.
>
> ### Domain & Business Rules (Enforce Strictly)
>
> 1. **Prerequisite Policy:**
>    - Each `CourseOffering` has an optional single `prerequisiteCourseCode` (nullable string, case-insensitive).
>    - A learner provides their `learnerId` and a set/list of `completedCourseCodes` (or references a persisted `Learner` record whose completed courses can be updated in tests).
>    - A learner is eligible if `prerequisiteCourseCode` is null/blank OR matches an entry in their `completedCourseCodes`.
>
> 2. **Entry Gate (Ineligible Learners):**
>    - If a learner does not meet the prerequisite at enrollment time, reject the request immediately (`422 Unprocessable Entity` / `PREREQUISITE_NOT_MET`). They must NOT be enrolled and must NOT be added to the waitlist.
>
> 3. **Capacity & FIFO Waitlist Placement:**
>    - If eligible and `enrolledCount < maxCapacity`, enroll the learner immediately (`ENROLLED`) and increment `enrolledCount`.
>    - If eligible and `enrolledCount == maxCapacity`, place the learner at the back of the waitlist (`WAITLISTED`).
>    - Order the waitlist by an auto-incrementing database primary key (`id ASC`) rather than timestamps so FIFO order is deterministic even under concurrent requests.
>
> 4. **Idempotency & Duplicate Requests:**
>    - A learner may hold at most one active state (`ENROLLED` or `WAITLISTED`) per offering, enforced by a unique database constraint on `(offering_id, learner_id)` for active records.
>    - Duplicate enrollment requests from an already `ENROLLED` or `WAITLISTED` learner must not create duplicate records or double-count capacity; return a clear, non-corrupting status response.
>
> 5. **Drop & FIFO Promotion (Skip-and-Retain Policy):**
>    - **Dropping an `ENROLLED` learner:** Mark them dropped/inactive, free 1 seat, and within the same transaction scan the waitlist in strict FIFO order (`id ASC`).
>    - **Re-verification on Promotion:** Re-check each candidate's prerequisite eligibility at promotion time. If the earliest waitlisted learner is currently ineligible, **skip them for this seat while retaining their position in the waitlist**, and evaluate the next learner in line. Promote the first eligible learner to `ENROLLED` (keeping `enrolledCount` at `maxCapacity`). If no waitlisted learner is eligible, decrement `enrolledCount` so the seat remains open.
>    - **Dropping a `WAITLISTED` learner:** Remove/cancel their waitlist entry without altering `enrolledCount` or triggering promotion.
>    - **Invalid / Duplicate Drops:** Dropping an already-dropped or unknown learner must return a clear error response (`404` or `409`) without mutating capacity or queue state.
>
> ### Task
>
> Design and generate:
>
> 1. The JPA entities (`CourseOffering`, `Learner`, `Enrollment`, `WaitlistEntry`) with proper constraints and repository locking methods.
> 2. A clean `@Service` layer implementing `enroll` and `drop` with explicit invariant checks.
> 3. A thin `@RestController` with request/response DTOs and a `@RestControllerAdvice` exception handler mapping domain errors to clear HTTP statuses and error codes.

## 3. Waitlist policy clarification

> ineligibleWaitlistPolicy=remove from waitlist
>
> skip and retain

The first selection conflicted with the detailed skip-and-retain rule. The later clarification resolved the conflict in favor of skip-and-retain.

## 4. Offering seed-data question

> what course_offerings shuold we pass? or where already it sohuld be added?

## 5. Test request

> Add Tests that cover available capacity, full capacity, duplicate requests, FIFO promotion, prerequisite failure, and invalid or repeated drops. If the starter uses concurrent requests, preserve its transaction or locking pattern and add a focused concurrency test where practical.

## 6. Eligibility question

> how are checking if a ineligible learner is either promoted nor enrolled ?

## 7. Design specification request

> A design specification describing the service boundary, relevant data/API design, enrollment and capacity invariants, waitlist-promotion rule, concurrency or persistence approach, and key assumptions or tradeoffs. Keep it proportionate to this bounded feature.

## 8. Design document request (first occurrence)

> add all this data as design.md file and add its link to help or readme

## 9. Prompt-log request

> can we record all the prompts i have used it in building this project?

## 10. Design document request (repeated)

> add all this data as design.md file and add its link to help or readme

## 11. Prompt-log implementation request

> now do it
