
package com.Servlet;

import com.Config.ThymeleafConfig;
import com.Entity.Student;
import com.Service.StudentService;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.thymeleaf.context.WebContext;

import java.io.IOException;
import java.util.List;

@WebServlet(urlPatterns = {
        "/student/register",
        "/student/list",
        "/student/edit",
        "/student/update",
        "/student/delete"
})
public class StudentServlet extends HttpServlet {

    private StudentService studentService = new StudentService();

    @Override
    protected void doGet(HttpServletRequest req,
                         HttpServletResponse resp)
            throws ServletException, IOException {

        String path = req.getServletPath();

        resp.setContentType("text/html;charset=UTF-8");

        if (path.equals("/student/register")) {

            WebContext context = ThymeleafConfig.createContext(req, resp, getServletContext());

            ThymeleafConfig.getTemplateEngine(getServletContext()).process(
                    "register-student",
                    context,
                    resp.getWriter()
            );

        } else if (path.equals("/student/list")) {

            List<Student> students = studentService.getAllStudents();

            WebContext context = ThymeleafConfig.createContext(req, resp, getServletContext());
            context.setVariable("students", students);

            ThymeleafConfig.getTemplateEngine(getServletContext()).process(
                    "student-list",
                    context,
                    resp.getWriter()
            );

        } else if (path.equals("/student/edit")) {

            int id;
            try {
                id = Integer.parseInt(req.getParameter("id"));
            } catch (NumberFormatException e) {
                resp.sendRedirect(req.getContextPath() + "/student/list");
                return;
            }

            Student student = studentService.getStudentById(id);

            if (student == null) {
                resp.sendRedirect(req.getContextPath() + "/student/list");
                return;
            }

            WebContext context = ThymeleafConfig.createContext(req, resp, getServletContext());
            context.setVariable("student", student);

            ThymeleafConfig.getTemplateEngine(getServletContext()).process(
                    "student-form",
                    context,
                    resp.getWriter()
            );

        } else if (path.equals("/student/delete")) {

            int id;
            try {
                id = Integer.parseInt(req.getParameter("id"));
            } catch (NumberFormatException e) {
                resp.sendRedirect(req.getContextPath() + "/student/list");
                return;
            }

            studentService.deleteStudent(id);

            jakarta.servlet.http.HttpSession session = req.getSession(false);
            if (session != null && session.getAttribute("studentId") != null) {
                int loggedInId = (Integer) session.getAttribute("studentId");
                if (loggedInId == id) {
                    session.invalidate();
                    resp.sendRedirect(req.getContextPath() + "/auth/login");
                    return;
                }
            }

            resp.sendRedirect(req.getContextPath() + "/student/list");
        }
    }

    @Override
    protected void doPost(HttpServletRequest req,
                          HttpServletResponse resp)
            throws ServletException, IOException {

        req.setCharacterEncoding("UTF-8");

        String path = req.getServletPath();

        Student student = new Student();

        student.setStudentName(req.getParameter("studentName"));
        student.setEmail(req.getParameter("email"));
        student.setPassword(req.getParameter("password"));
        student.setCourse(req.getParameter("course"));

        try {
            student.setYearOfStudy(
                    Integer.parseInt(req.getParameter("yearOfStudy"))
            );
        } catch (NumberFormatException e) {
            resp.sendError(
                    HttpServletResponse.SC_BAD_REQUEST,
                    "Invalid year of study"
            );
            return;
        }

        if (path.equals("/student/update")) {

            int id;

            try {
                id = Integer.parseInt(req.getParameter("studentId"));
            } catch (NumberFormatException e) {
                resp.sendError(
                        HttpServletResponse.SC_BAD_REQUEST,
                        "Invalid student ID"
                );
                return;
            }

            Student existingStudent = studentService.getStudentById(id);

            if (existingStudent == null) {
                resp.sendRedirect(req.getContextPath() + "/student/list");
                return;
            }

            // Check if email belongs to another student
            Student studentWithEmail = studentService.getStudentByEmail(student.getEmail());
            if (studentWithEmail != null && studentWithEmail.getStudentId() != id) {
                resp.setContentType("text/html;charset=UTF-8");
                student.setStudentId(id);
                WebContext context = ThymeleafConfig.createContext(req, resp, getServletContext());
                context.setVariable("student", student);
                context.setVariable("error", "Email is already registered by another student!");

                ThymeleafConfig.getTemplateEngine(getServletContext()).process(
                        "student-form",
                        context,
                        resp.getWriter()
                );
                return;
            }

            student.setStudentId(id);


            if (student.getPassword() == null ||
                    student.getPassword().trim().isEmpty()) {
                student.setPassword(existingStudent.getPassword());
            }

            studentService.updateStudent(student);

            resp.sendRedirect(req.getContextPath() + "/student/list");

        } else if (path.equals("/student/register")) {

            Student existingStudent =
                    studentService.getStudentByEmail(student.getEmail());

            if (existingStudent != null) {
                resp.setContentType("text/html;charset=UTF-8");

                WebContext context = ThymeleafConfig.createContext(req, resp, getServletContext());
                context.setVariable("error", "Email already registered!");

                ThymeleafConfig.getTemplateEngine(getServletContext()).process(
                        "register-student",
                        context,
                        resp.getWriter()
                );
                return;
            }

            studentService.registerStudent(student);

            resp.sendRedirect(req.getContextPath() + "/auth/login");
        }
    }
}
