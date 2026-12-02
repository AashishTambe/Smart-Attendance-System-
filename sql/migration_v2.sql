USE smart_attendance;

-- Existing username-only accounts receive a reserved address until an administrator
-- replaces it with the user's institutional email in User Management.
ALTER TABLE users ADD COLUMN email VARCHAR(150) NULL AFTER full_name;
UPDATE users
SET email = CONCAT(LOWER(REPLACE(username, ' ', '_')), '@legacy.invalid')
WHERE email IS NULL OR TRIM(email) = '';
ALTER TABLE users
  MODIFY email VARCHAR(150) NOT NULL,
  ADD UNIQUE KEY uq_users_email (email),
  ADD COLUMN assigned_class VARCHAR(100) NULL AFTER role,
  ADD COLUMN google_id VARCHAR(255) NULL AFTER assigned_class,
  ADD UNIQUE KEY uq_users_google_id (google_id),
  ADD COLUMN auth_provider ENUM('LOCAL','GOOGLE','BOTH') NOT NULL DEFAULT 'LOCAL' AFTER google_id,
  MODIFY role ENUM('ADMIN','FACULTY','CLASS_TEACHER','STUDENT') NOT NULL;
ALTER TABLE users DROP INDEX uq_users_username, DROP COLUMN username;

ALTER TABLE students
  ADD COLUMN user_id BIGINT UNSIGNED NULL AFTER email,
  ADD UNIQUE KEY uq_students_email (email),
  ADD UNIQUE KEY uq_students_user_id (user_id),
  ADD CONSTRAINT fk_student_user FOREIGN KEY (user_id) REFERENCES users(user_id);

CREATE TABLE IF NOT EXISTS classrooms (
  classroom_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  classroom_name VARCHAR(150) NOT NULL,
  subject_name VARCHAR(100) NOT NULL,
  class_name VARCHAR(100) NOT NULL,
  join_code VARCHAR(10) NOT NULL,
  faculty_id BIGINT UNSIGNED NOT NULL,
  status ENUM('ACTIVE','ARCHIVED') NOT NULL DEFAULT 'ACTIVE',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (classroom_id),
  UNIQUE KEY uq_classrooms_join_code (join_code),
  CONSTRAINT fk_classroom_faculty FOREIGN KEY (faculty_id) REFERENCES users(user_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS classroom_enrollments (
  enrollment_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  classroom_id BIGINT UNSIGNED NOT NULL,
  student_id BIGINT UNSIGNED NOT NULL,
  joined_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (enrollment_id),
  UNIQUE KEY unique_classroom_student (classroom_id, student_id),
  CONSTRAINT fk_enrollment_classroom FOREIGN KEY (classroom_id) REFERENCES classrooms(classroom_id),
  CONSTRAINT fk_enrollment_student FOREIGN KEY (student_id) REFERENCES students(student_id)
) ENGINE=InnoDB;

ALTER TABLE attendance_sessions
  ADD COLUMN classroom_id BIGINT UNSIGNED NULL AFTER created_by,
  ADD CONSTRAINT fk_session_classroom FOREIGN KEY (classroom_id) REFERENCES classrooms(classroom_id);

-- Link pre-existing student accounts only when an account with the same email exists.
UPDATE students st JOIN users u ON u.email=st.email AND u.role='STUDENT'
SET st.user_id=u.user_id WHERE st.user_id IS NULL;
