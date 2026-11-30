CREATE DATABASE IF NOT EXISTS smart_attendance
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;
USE smart_attendance;

CREATE TABLE IF NOT EXISTS users (
  user_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  full_name VARCHAR(100) NOT NULL,
  username VARCHAR(50) NOT NULL,
  password_hash VARCHAR(255) NOT NULL,
  role ENUM('ADMIN','FACULTY') NOT NULL,
  status ENUM('ACTIVE','INACTIVE') NOT NULL DEFAULT 'ACTIVE',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (user_id),
  UNIQUE KEY uq_users_username (username)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS students (
  student_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  roll_number VARCHAR(50) NOT NULL,
  full_name VARCHAR(100) NOT NULL,
  class_name VARCHAR(50) NOT NULL,
  department VARCHAR(100) NOT NULL,
  email VARCHAR(150) NULL,
  status ENUM('ACTIVE','INACTIVE') NOT NULL DEFAULT 'ACTIVE',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (student_id),
  UNIQUE KEY uq_students_roll_number (roll_number)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS attendance_sessions (
  session_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  session_name VARCHAR(150) NOT NULL,
  subject_name VARCHAR(100) NOT NULL,
  class_name VARCHAR(50) NOT NULL,
  session_date DATE NOT NULL,
  created_by BIGINT UNSIGNED NOT NULL,
  status ENUM('OPEN','CLOSED') NOT NULL DEFAULT 'OPEN',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (session_id),
  CONSTRAINT fk_session_creator FOREIGN KEY (created_by)
    REFERENCES users(user_id)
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
  CONSTRAINT fk_attendance_session FOREIGN KEY (session_id)
    REFERENCES attendance_sessions(session_id),
  CONSTRAINT fk_attendance_student FOREIGN KEY (student_id)
    REFERENCES students(student_id),
  CONSTRAINT fk_attendance_recorder FOREIGN KEY (recorded_by)
    REFERENCES users(user_id)
) ENGINE=InnoDB;

INSERT INTO users (full_name, username, password_hash, role, status)
SELECT 'System Administrator', 'admin',
 '10000:YWRtaW4tc2FsdC0yMDI2:Ffkt3_tyHCmBGQGgb28gms1KU5vsypSLagBaOrgSYio',
 'ADMIN', 'ACTIVE'
WHERE NOT EXISTS (SELECT 1 FROM users WHERE username='admin');

INSERT INTO users (full_name, username, password_hash, role, status)
SELECT 'Faculty Member', 'faculty',
 '10000:ZmFjdWx0eS1zYWx0LTIwMjY:KbwuWU4ryqG_ate1vW7ewmpSFpea_3nSqwofQ0467UE',
 'FACULTY', 'ACTIVE'
WHERE NOT EXISTS (SELECT 1 FROM users WHERE username='faculty');

INSERT INTO students (roll_number, full_name, class_name, department, email, status)
SELECT 'CS2026001', 'Aarav Sharma', 'TY-CS-A', 'Computer Science', 'aarav@example.com', 'ACTIVE'
WHERE NOT EXISTS (SELECT 1 FROM students WHERE roll_number='CS2026001');
INSERT INTO students (roll_number, full_name, class_name, department, email, status)
SELECT 'CS2026002', 'Meera Patel', 'TY-CS-A', 'Computer Science', 'meera@example.com', 'ACTIVE'
WHERE NOT EXISTS (SELECT 1 FROM students WHERE roll_number='CS2026002');
INSERT INTO students (roll_number, full_name, class_name, department, email, status)
SELECT 'CS2026003', 'Rohan Verma', 'TY-CS-A', 'Computer Science', 'rohan@example.com', 'ACTIVE'
WHERE NOT EXISTS (SELECT 1 FROM students WHERE roll_number='CS2026003');
INSERT INTO students (roll_number, full_name, class_name, department, email, status)
SELECT 'EC2026001', 'Ananya Singh', 'TY-EC-A', 'Electronics', 'ananya@example.com', 'ACTIVE'
WHERE NOT EXISTS (SELECT 1 FROM students WHERE roll_number='EC2026001');
INSERT INTO students (roll_number, full_name, class_name, department, email, status)
SELECT 'ME2026001', 'Kabir Khan', 'TY-ME-A', 'Mechanical', 'kabir@example.com', 'ACTIVE'
WHERE NOT EXISTS (SELECT 1 FROM students WHERE roll_number='ME2026001');
