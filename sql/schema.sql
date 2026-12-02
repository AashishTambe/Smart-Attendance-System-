CREATE DATABASE IF NOT EXISTS smart_attendance
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;
USE smart_attendance;

CREATE TABLE IF NOT EXISTS users (
  user_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  full_name VARCHAR(100) NOT NULL,
  email VARCHAR(150) NOT NULL,
  password_hash VARCHAR(255) NOT NULL,
  role ENUM('ADMIN','FACULTY','CLASS_TEACHER','STUDENT') NOT NULL,
  assigned_class VARCHAR(100) NULL,
  google_id VARCHAR(255) NULL,
  auth_provider ENUM('LOCAL','GOOGLE','BOTH') NOT NULL DEFAULT 'LOCAL',
  status ENUM('ACTIVE','INACTIVE') NOT NULL DEFAULT 'ACTIVE',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (user_id),
  UNIQUE KEY uq_users_email (email),
  UNIQUE KEY uq_users_google_id (google_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS students (
  student_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  roll_number VARCHAR(50) NOT NULL,
  full_name VARCHAR(100) NOT NULL,
  class_name VARCHAR(100) NOT NULL,
  department VARCHAR(100) NOT NULL,
  email VARCHAR(150) NULL,
  user_id BIGINT UNSIGNED NULL,
  status ENUM('ACTIVE','INACTIVE') NOT NULL DEFAULT 'ACTIVE',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (student_id),
  UNIQUE KEY uq_students_roll_number (roll_number),
  UNIQUE KEY uq_students_email (email),
  UNIQUE KEY uq_students_user_id (user_id),
  CONSTRAINT fk_student_user FOREIGN KEY (user_id) REFERENCES users(user_id)
) ENGINE=InnoDB;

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

CREATE TABLE IF NOT EXISTS attendance_sessions (
  session_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  session_name VARCHAR(150) NOT NULL,
  subject_name VARCHAR(100) NOT NULL,
  class_name VARCHAR(100) NOT NULL,
  session_date DATE NOT NULL,
  created_by BIGINT UNSIGNED NOT NULL,
  classroom_id BIGINT UNSIGNED NULL,
  status ENUM('OPEN','CLOSED') NOT NULL DEFAULT 'OPEN',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (session_id),
  CONSTRAINT fk_session_creator FOREIGN KEY (created_by) REFERENCES users(user_id),
  CONSTRAINT fk_session_classroom FOREIGN KEY (classroom_id) REFERENCES classrooms(classroom_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS attendance_records (
  attendance_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  session_id BIGINT UNSIGNED NOT NULL,
  student_id BIGINT UNSIGNED NOT NULL,
  roll_number VARCHAR(50) NOT NULL,
  attendance_date DATE NOT NULL,
  attendance_time TIME NOT NULL,
  recorded_by BIGINT UNSIGNED NOT NULL,
  scan_method ENUM('USB_SCANNER','WEBCAM') NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (attendance_id),
  UNIQUE KEY unique_session_student (session_id, student_id),
  CONSTRAINT fk_attendance_session FOREIGN KEY (session_id) REFERENCES attendance_sessions(session_id),
  CONSTRAINT fk_attendance_student FOREIGN KEY (student_id) REFERENCES students(student_id),
  CONSTRAINT fk_attendance_recorder FOREIGN KEY (recorded_by) REFERENCES users(user_id)
) ENGINE=InnoDB;

INSERT INTO users (full_name, email, password_hash, role, status)
SELECT 'System Administrator', 'admin@school.example',
 '10000:YfXrAy6Nj6b8eweFKdhDkQ:gHXC5XX2KcmVhBpiVyFCY20H9tHvZ2M9MeN4r16RJJ4',
 'ADMIN', 'ACTIVE'
WHERE NOT EXISTS (SELECT 1 FROM users WHERE email='admin@school.example');

INSERT INTO users (full_name, email, password_hash, role, status)
SELECT 'Faculty Member', 'faculty@school.example',
 '10000:a1rVisz8RUZLS6OiNh_Tww:ZdBS1MkiNIV3-lz5x9Y-Uw7qeW0MIHf99WmwGD28bZw',
 'FACULTY', 'ACTIVE'
WHERE NOT EXISTS (SELECT 1 FROM users WHERE email='faculty@school.example');

INSERT INTO users (full_name, email, password_hash, role, assigned_class, status)
SELECT 'Class Teacher', 'teacher@school.example',
 '10000:5zm2FMCYSBoRuFdGVGghyg:ikyMA0VZ8J6A-E3Own13wfYlZhqd4x0YXpOf2tw3mkc',
 'CLASS_TEACHER', 'TY-CS-A', 'ACTIVE'
WHERE NOT EXISTS (SELECT 1 FROM users WHERE email='teacher@school.example');

INSERT INTO students (roll_number, full_name, class_name, department, email, status)
SELECT 'CS2026001', 'Aarav Sharma', 'TY-CS-A', 'Computer Science', 'aarav@school.example', 'ACTIVE'
WHERE NOT EXISTS (SELECT 1 FROM students WHERE roll_number='CS2026001');
INSERT INTO students (roll_number, full_name, class_name, department, email, status)
SELECT 'CS2026002', 'Meera Patel', 'TY-CS-A', 'Computer Science', 'meera@school.example', 'ACTIVE'
WHERE NOT EXISTS (SELECT 1 FROM students WHERE roll_number='CS2026002');
INSERT INTO students (roll_number, full_name, class_name, department, email, status)
SELECT 'CS2026003', 'Rohan Verma', 'TY-CS-A', 'Computer Science', 'rohan@school.example', 'ACTIVE'
WHERE NOT EXISTS (SELECT 1 FROM students WHERE roll_number='CS2026003');
INSERT INTO students (roll_number, full_name, class_name, department, email, status)
SELECT 'EC2026001', 'Ananya Singh', 'TY-EC-A', 'Electronics', 'ananya@school.example', 'ACTIVE'
WHERE NOT EXISTS (SELECT 1 FROM students WHERE roll_number='EC2026001');
INSERT INTO students (roll_number, full_name, class_name, department, email, status)
SELECT 'ME2026001', 'Kabir Khan', 'TY-ME-A', 'Mechanical', 'kabir@school.example', 'ACTIVE'
WHERE NOT EXISTS (SELECT 1 FROM students WHERE roll_number='ME2026001');

INSERT INTO users (full_name, email, password_hash, role, status)
SELECT 'Aarav Sharma', 'aarav@school.example',
 '10000:4xq7WgKJtGik6P25IFwW7w:_cVPoLy5eKgD3Rzzlc9CLGb034C2iK8tlzkrGv0PXMs',
 'STUDENT', 'ACTIVE'
WHERE NOT EXISTS (SELECT 1 FROM users WHERE email='aarav@school.example');

UPDATE students st JOIN users u ON u.email=st.email AND u.role='STUDENT'
SET st.user_id=u.user_id WHERE st.user_id IS NULL;

INSERT INTO classrooms (classroom_name, subject_name, class_name, join_code, faculty_id, status)
SELECT 'Database Systems - Semester 1', 'Database Systems', 'TY-CS-A', 'A7K9P2', u.user_id, 'ACTIVE'
FROM users u
WHERE u.email='faculty@school.example'
  AND NOT EXISTS (SELECT 1 FROM classrooms WHERE join_code='A7K9P2');

INSERT INTO classroom_enrollments (classroom_id, student_id)
SELECT c.classroom_id, st.student_id FROM classrooms c JOIN students st
  ON st.roll_number='CS2026001'
WHERE c.join_code='A7K9P2'
  AND NOT EXISTS (SELECT 1 FROM classroom_enrollments e
    WHERE e.classroom_id=c.classroom_id AND e.student_id=st.student_id);
