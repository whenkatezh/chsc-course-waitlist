# Single-offering enrollment design

## Scope and service boundary

This feature implements enrollment, dropping, and waitlist promotion for one existing course offering. `EnrollmentService` owns the workflow and transaction boundaries. `EnrollmentController` exposes the HTTP endpoints; repositories handle persistence. Offering creation, course catalog management, authentication, and transcript verification are outside this slice.

## Data model

- **CourseOffering** stores a course code, an optional prerequisite course code, `maxCapacity`, and `enrolledCount`. Course codes are normalized case-insensitively.
- **Learner** is identified by `learnerId` and stores completed course codes.
- **Enrollment** is the canonical per-offering state for a learner: `ENROLLED`, `WAITLISTED`, or `DROPPED`. A database unique constraint on `(offering_id, learner_id)` prevents duplicate state rows.
- **WaitlistEntry** tracks queue membership separately, with `WAITING`, `PROMOTED`, or `CANCELLED` status. Its generated database ID defines FIFO order. A unique constraint on `(offering_id, learner_id)` prevents duplicate queue rows; inactive rows are replaced when a learner rejoins so they receive a new queue position.

The service checks that an active `WAITLISTED` enrollment and a `WAITING` entry agree. It also checks that the offering's `enrolledCount` equals the number of `ENROLLED` rows and remains between zero and capacity.

## HTTP API

- `POST /api/offerings/{offeringId}/enrollments` accepts `learnerId` and `completedCourseCodes`. It returns `ENROLLED`, `WAITLISTED`, `ALREADY_ENROLLED`, or `ALREADY_WAITLISTED`.
- `DELETE /api/offerings/{offeringId}/enrollments/{learnerId}` drops an enrollment or cancels a waitlist entry.
- Missing prerequisites return `422` with `PREREQUISITE_NOT_MET`; missing offering/learner state returns `404`; repeated drops return `409`. Invalid request bodies or path values return `400`.

## Enrollment and promotion rules

An offering without a prerequisite accepts any learner. Otherwise, the learner must have completed the prerequisite; comparison is case-insensitive. An ineligible enrollment request is rejected before creating an enrollment or waitlist entry.

Eligible learners are enrolled while `enrolledCount < maxCapacity`. When full, they enter the waitlist once. Duplicate active requests return the existing state without changing the learner's state or capacity.

Dropping a waitlisted learner cancels their entry without changing capacity or triggering promotion. Dropping an enrolled learner marks that enrollment `DROPPED`, frees one seat, and scans `WAITING` entries by ID ascending. Each candidate's current completed courses are checked again. Ineligible candidates are skipped for that seat and remain waiting in their original position; the first eligible candidate is promoted. If no candidate is eligible, the seat remains open.

## Transactions and concurrency

Both service operations are `@Transactional`. Before changing capacity or queue state, they acquire a `PESSIMISTIC_WRITE` lock on the `CourseOffering` row. This serializes operations for that offering while the service checks the count, changes enrollment state, and processes FIFO promotion in one transaction. Database uniqueness constraints provide a second line of defense against duplicate rows.

Waitlist ordering uses generated IDs rather than timestamps. Rejoining after cancellation or promotion creates a fresh entry so the learner goes to the back of the queue.

## Assumptions and tradeoffs

- The caller supplies `completedCourseCodes`; they are not verified against an external transcript system. The stored learner record is used for eligibility checks during promotion. Updating an existing waitlisted learner's completion data is outside these two endpoints.
- The application has no endpoint for creating offerings. The sample offering and related records are seeded into H2 at startup by `src/main/resources/data.sql`; the in-memory database is reset and reseeded on restart.
- The implementation deliberately supports a single-offering workflow, not a complete registration system.
