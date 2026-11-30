package com.attendance.servlet;

import com.attendance.dao.StudentDAO;
import com.attendance.model.Student;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;

@WebServlet("/admin/students")
public class StudentServlet extends HttpServlet {
    private final StudentDAO dao = new StudentDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        try {
            req.setAttribute("students", dao.findBySearch(req.getParameter("search")));
            req.getRequestDispatcher("/jsp/students.jsp").forward(req, res);
        } catch (Exception exception) {
            throw new ServletException(exception);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        String action = req.getParameter("action");
        try {
            if ("toggle".equals(action)) {
                Student student = dao.findByRollNumber(req.getParameter("rollNumber"));
                if (student != null) {
                    String status = "ACTIVE".equals(student.getStatus()) ? "INACTIVE" : "ACTIVE";
                    dao.setStatus(student.getStudentId(), status);
                }
            } else {
                Student student = new Student();
                long id = parseLong(req.getParameter("studentId"));
                student.setStudentId(id);
                student.setRollNumber(req.getParameter("rollNumber"));
                student.setFullName(req.getParameter("fullName"));
                student.setClassName(req.getParameter("className"));
                student.setDepartment(req.getParameter("department"));
                student.setEmail(req.getParameter("email"));
                student.setStatus(req.getParameter("status"));
                if (student.getRollNumber() == null || student.getRollNumber().trim().isEmpty()
                        || student.getFullName() == null || student.getFullName().trim().isEmpty()) {
                    req.getSession().setAttribute("flashError", "Roll number and full name are required");
                } else if (dao.rollNumberExists(student.getRollNumber().trim(), id)) {
                    req.getSession().setAttribute("flashError", "Duplicate roll number");
                } else if ("edit".equals(action)) {
                    dao.update(student);
                } else {
                    dao.create(student);
                }
            }
            res.sendRedirect(req.getContextPath() + "/admin/students");
        } catch (Exception exception) {
            throw new ServletException(exception);
        }
    }

    private long parseLong(String value) {
        try { return Long.parseLong(value); } catch (Exception exception) { return 0; }
    }
}
