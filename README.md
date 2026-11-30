# Smart Attendance System

Java 21, Jakarta Servlet/JSP, JDBC, MySQL 8+, and Apache Tomcat 10.1+ dynamic web project.

## Database setup

1. Start MySQL 8 or later.
2. Run `sql/schema.sql` in MySQL Workbench or the MySQL CLI.
3. Configure database access with environment variables or edit `DBConnection.java`:
   - `DB_URL` (default `jdbc:mysql://localhost:3306/smart_attendance`)
   - `DB_USER` (default `root`)
   - `DB_PASSWORD` (default empty)

Seed login accounts:

| Role | Username | Password |
|---|---|---|
| Admin | `admin` | `admin123` |
| Faculty | `faculty` | `faculty123` |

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
