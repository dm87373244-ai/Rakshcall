package com.Servlet;

import com.Config.ThymeleafConfig;
import com.Entity.Student;
import com.Service.AuthService;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.thymeleaf.context.WebContext;

import java.io.IOException;

@WebServlet("/auth/login")
public class LoginServlet extends HttpServlet {

    private AuthService authService = new AuthService();

    @Override
    protected void doGet(HttpServletRequest req,
                         HttpServletResponse resp)
            throws ServletException, IOException {

        resp.setContentType("text/html;charset=UTF-8");

        WebContext context = ThymeleafConfig.createContext(req, resp, getServletContext());

        ThymeleafConfig.getTemplateEngine(getServletContext()).process(
                "login",
                context,
                resp.getWriter()
        );
    }

    @Override
    protected void doPost(HttpServletRequest req,
                          HttpServletResponse resp)
            throws ServletException, IOException {

        req.setCharacterEncoding("UTF-8");

        String email = req.getParameter("email");
        String password = req.getParameter("password");

        Student student = authService.login(email, password);

        if (student != null) {

            HttpSession session = req.getSession(true);

            session.setAttribute("studentId", student.getStudentId());
            session.setAttribute("studentName", student.getStudentName());

            resp.sendRedirect(
                    req.getContextPath() + "/student/dashboard"
            );

        } else {

            resp.setContentType("text/html;charset=UTF-8");

            WebContext context = ThymeleafConfig.createContext(req, resp, getServletContext());
            context.setVariable("error", "Invalid email or password!");

            ThymeleafConfig.getTemplateEngine(getServletContext()).process(
                    "login",
                    context,
                    resp.getWriter()
            );
        }
    }
}