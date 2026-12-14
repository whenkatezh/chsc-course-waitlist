### Setup and run

Install Java 21 or newer. From the project root, start the application with the Maven wrapper:

```bash
./mvnw spring-boot:run
```

The API is available at `http://localhost:8080`. Startup initializes the in-memory H2 database and loads the sample offering and records from [data.sql](./src/main/resources/data.sql). The in-memory data is recreated when the application restarts.

Run the test suite, including integration and concurrency tests, with:

```bash
./mvnw test
```

### Single-offering enrollment API

On startup, [data.sql](./src/main/resources/data.sql) seeds offering `CS-201` (ID `1`, prerequisite `CS-101`, capacity `3`), learners, enrollments, and waitlist history. Enrollment and drop requests are serialized per offering using a pessimistic write lock.

See the [design specification](./design.md) for the service boundary, data model, invariants, promotion policy, and implementation assumptions.

See the [project prompt log](./PROMPTS.md) for the user requests and clarifications recorded from this conversation.

* `POST /api/offerings/{offeringId}/enrollments` with `{"learnerId":"learner-1","completedCourseCodes":["BASE-100"]}` enrolls an eligible learner or adds them to the FIFO waitlist. Course-code matching is case-insensitive. An omitted prerequisite allows all learners.
* `DELETE /api/offerings/{offeringId}/enrollments/{learnerId}` drops an enrollment, cancels a waitlist entry, or returns an error if no active record exists.
* Enrollment responses use `ENROLLED`, `WAITLISTED`, `ALREADY_ENROLLED`, or `ALREADY_WAITLISTED`. A missing prerequisite returns `422` with `PREREQUISITE_NOT_MET`.
* When a seat opens, waitlisted learners are checked by entry ID in ascending order. Ineligible learners are skipped for that promotion and remain on the waitlist; the first eligible learner is promoted. The seat stays open if nobody is eligible.

### Limitations and follow-up risks

* H2 is in-memory and reseeded on restart; it is for development/testing, not durable production storage.
* Completed-course codes are caller-provided, not verified against a transcript source. There is no learner-profile update endpoint, so changes for an already-waitlisted learner must be made through persistence or a future integration before promotion.
* The sample has no offering-management or authentication API. Do not expose these endpoints as a production registration service without adding the required controls.
* The pessimistic lock is tested with H2; verify locking semantics and transaction behavior if moving to another database.

### Maven Parent overrides

Due to Maven's design, elements are inherited from the parent POM to the project POM.
While most of the inheritance is fine, it also inherits unwanted elements like `<license>` and `<developers>` from the parent.
To prevent this, the project POM contains empty overrides for these elements.
If you manually switch to a different parent and actually want the inheritance, you need to remove those overrides.

