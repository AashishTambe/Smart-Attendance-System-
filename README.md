# Smart Attendance System

Java 21, Jakarta Servlet/JSP, JDBC, MySQL 8+, and Apache Tomcat 10.1+ dynamic web project.

## Database setup

1. Start MySQL 8 or later.
2. Run `sql/schema.sql` in MySQL Workbench or the MySQL CLI.
3. Configure database access with environment variables or edit `DBConnection.java`:
   - `DB_URL` (default `jdbc:mysql://localhost:3306/smart_attendance`)
   - `DB_USER` (default `root`)
   - `DB_PASSWORD` (default empty)

Sample login accounts created by `sql/schema.sql`:

| Role | Email | Demo password |
|---|---|---|
| Admin | `admin@school.example` | `Admin!Attend2026` |
| Faculty | `faculty@school.example` | `Faculty!Attend2026` |
| Class Teacher | `teacher@school.example` | `Teacher!Attend2026` |
| Student | `aarav@school.example` | `Student!Attend2026` |

These are development-only credentials; change them before using a non-demo deployment.

## Upgrade an existing database

1. Back up `smart_attendance`.
2. Run `sql/migration_v2.sql` once against the existing database.
3. Existing username accounts are assigned temporary addresses in the form `username@legacy.invalid`. Sign in with that email and the account's existing password, then use **Admin → Users** to replace each temporary address with the correct institutional email. The migration preserves existing password hashes and attendance data.
4. Ensure existing student emails are unique before the migration; MySQL will reject duplicate non-null student email values when adding the unique index.
5. Deploy the updated application after the migration completes.

## Google Sign-In

Set `GOOGLE_CLIENT_ID` in the Tomcat process environment, or set `google.client.id` in `src/main/resources/config.properties`. The Google OAuth client must be a Web application client configured for the application's origin. Google Identity Services is loaded from Google's CDN on the login page; tokens are verified by the server before creating a session.

## Eclipse and Tomcat

1. Open Eclipse IDE for Enterprise Java and Web Developers.
2. Import as **Existing Projects into Workspace**; choose this directory.
3. Confirm the project facets include **Dynamic Web Module 6.0** and **Java 21**.
4. Ensure `mysql-connector-j-8.4.0.jar` is present in `src/main/webapp/WEB-INF/lib`.
5. Add Apache Tomcat 10.1 under Eclipse **Servers** and add this project to the server.
6. Add JSTL only if tags are used; this project uses standard JSP and JavaScript and has no JSTL dependency.
7. Start Tomcat, publish the project to the server, and open `http://localhost:8080/Smart_Attendance_System/`.

## Required JAR

- `mysql-connector-j-8.4.0.jar` (MySQL JDBC driver)
- Optional: JSTL 3.0 API/implementation (`jakarta.servlet.jsp.jstl-api` and `jakarta.servlet.jsp.jstl`) if JSTL tags are added later.

No barcode-generation library is used. Students' existing barcodes contain their `roll_number` values.
