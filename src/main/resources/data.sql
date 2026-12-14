INSERT INTO course_offerings (id, course_code, prerequisite_course_code, max_capacity, enrolled_count)
VALUES (1, 'CS-201', 'CS-101', 3, 3);

ALTER TABLE course_offerings ALTER COLUMN id RESTART WITH 2;

INSERT INTO learners (learner_id) VALUES
	('learner-1001'),
	('learner-1002'),
	('learner-1003'),
	('learner-1004'),
	('learner-1005'),
	('learner-1006');

INSERT INTO learner_completed_courses (learner_id, course_code) VALUES
	('learner-1001', 'CS-101'),
	('learner-1002', 'CS-101'),
	('learner-1003', 'CS-101'),
	('learner-1004', 'CS-101'),
	('learner-1005', 'CS-101'),
	('learner-1006', 'CS-101');

INSERT INTO enrollments (offering_id, learner_id, status)
SELECT id, 'learner-1001', 'ENROLLED' FROM course_offerings WHERE course_code = 'CS-201';

INSERT INTO enrollments (offering_id, learner_id, status)
SELECT id, 'learner-1002', 'ENROLLED' FROM course_offerings WHERE course_code = 'CS-201';

INSERT INTO enrollments (offering_id, learner_id, status)
SELECT id, 'learner-1003', 'WAITLISTED' FROM course_offerings WHERE course_code = 'CS-201';

INSERT INTO enrollments (offering_id, learner_id, status)
SELECT id, 'learner-1004', 'WAITLISTED' FROM course_offerings WHERE course_code = 'CS-201';

INSERT INTO enrollments (offering_id, learner_id, status)
SELECT id, 'learner-1005', 'DROPPED' FROM course_offerings WHERE course_code = 'CS-201';

INSERT INTO enrollments (offering_id, learner_id, status)
SELECT id, 'learner-1006', 'ENROLLED' FROM course_offerings WHERE course_code = 'CS-201';

INSERT INTO waitlist_entries (offering_id, learner_id, status)
SELECT id, 'learner-1003', 'WAITING' FROM course_offerings WHERE course_code = 'CS-201';

INSERT INTO waitlist_entries (offering_id, learner_id, status)
SELECT id, 'learner-1004', 'WAITING' FROM course_offerings WHERE course_code = 'CS-201';

INSERT INTO waitlist_entries (offering_id, learner_id, status)
SELECT id, 'learner-1006', 'PROMOTED' FROM course_offerings WHERE course_code = 'CS-201';

INSERT INTO waitlist_entries (offering_id, learner_id, status)
SELECT id, 'learner-1005', 'CANCELLED' FROM course_offerings WHERE course_code = 'CS-201';
