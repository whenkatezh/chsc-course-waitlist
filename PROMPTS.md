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

## AI use, decisions, and verification

AI was used to inspect the starter, implement the bounded service, draft tests and documentation, and run verification. The user supplied and clarified the business rules. The entries below summarize the assistant's relevant contributions and how they were treated.

| Activity and response summary | Treatment and decision | Files and verification |
|---|---|---|
| **Service implementation:** proposed the JPA entities, repositories, REST API, exception mapping, and transactional enrollment/drop flow using a pessimistic lock on the offering. It added count checks, idempotent responses, prerequisite checks, and ID-ordered waitlist promotion. | Accepted and iterated against the stated requirements. The persisted learner course-code model and caller-supplied request list were used; no transcript integration or offering-creation API was added, consistent with scope. | `src/main/java/com/schwab/courses/` domain, repository, API, and service packages. Covered by the integration tests below. |
| **Waitlist-policy ambiguity:** the initial form value said to remove an ineligible waiter, while the detailed rule said skip and retain. The assistant identified the conflict and asked for clarification. | The user clarified “skip and retain.” That explicit clarification was followed; removing the waiter was rejected. | `EnrollmentService` keeps ineligible entries in `WAITING`; `EnrollmentServiceIntegrationTests` covers skipping, retaining, and leaving a seat open when no candidate qualifies. |
| **Focused tests:** proposed Spring integration tests for available/full capacity, duplicate enrollment, prerequisite rejection, FIFO promotion, drops, API error mapping, and concurrent enrollment. | Accepted and expanded to check rejoining at the back of the queue and seeded startup data. | `src/test/java/com/schwab/courses/EnrollmentServiceIntegrationTests.java` and `CoursesApplicationTests.java`. The last full `./mvnw test` run reported 12 tests, 0 failures, and 0 errors, including the concurrency case. |
| **Sample startup data:** proposed H2 `data.sql` seed rows and deferred SQL initialization so Hibernate creates tables before the inserts. | Accepted for the development/test in-memory H2 database. The sample offering uses ID `1`; the seed keeps enrollment count consistent with active enrollments. | `src/main/resources/data.sql` and `src/main/resources/application.properties`. Startup tests check sample states and that the next generated offering ID is `2`. |
| **Design and run documentation:** drafted the service/data/API/invariant/concurrency assumptions, setup commands, and scoped limitations. | Accepted and linked from the project help file. | `design.md` and `HELP.md`. Documentation-only edits were not separately test-run. |
| **Implementation corrections during verification:** compiler/test feedback exposed lambda capture errors, the Spring Boot 4 `AutoConfigureMockMvc` package change, an unavailable repository `deleteAndFlush` method, and a missing test import. | The first drafts were edited rather than treated as correct: the service uses a saved learner local, the Boot 4 package, repository `delete` followed by `flush`, and the required import. | The affected service, API exception handler, and integration test sources. The full test run passed after these corrections. |

### Review and verification notes

- Verification evidence is the automated `./mvnw test` run above; it is not evidence that the implementation was tested against a production database or external transcript system.
- The user provided the requirements and resolved the waitlist-policy conflict. A separate human code-review result is not recorded in this conversation, so this log does not claim one.
- The prompt log records this conversation only. No prompts or verification from other sessions are represented here.
