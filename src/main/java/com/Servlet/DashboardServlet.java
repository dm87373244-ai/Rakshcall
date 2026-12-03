
package com.Servlet;

import com.Config.ThymeleafConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.thymeleaf.context.WebContext;

import java.io.IOException;

@WebServlet("/student/dashboard")
public class DashboardServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req,
                         HttpServletResponse resp)
            throws ServletException, IOException {

        HttpSession session = req.getSession(false);

        if (session == null ||
                session.getAttribute("studentId") == null) {

            resp.sendRedirect(
                    req.getContextPath() + "/auth/login");
            return;
        }

        String studentName =
                (String) session.getAttribute("studentName");

        WebContext context = ThymeleafConfig.createContext(req, resp, getServletContext());
        context.setVariable("studentName", studentName);

        resp.setContentType("text/html;charset=UTF-8");

        ThymeleafConfig
                .getTemplateEngine(getServletContext())
                .process(
                        "dashboard",
                        context,
                        resp.getWriter()
                );
    }
}
