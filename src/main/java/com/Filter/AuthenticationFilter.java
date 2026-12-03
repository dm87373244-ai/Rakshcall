package com.Filter;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

@WebFilter(urlPatterns = {
        "/student/dashboard",
        "/student/list",
        "/student/edit",
        "/student/update",
        "/student/delete",
        "/club/add",
        "/club/list",
        "/club/edit",
        "/club/update",
        "/club/delete",
        "/membership/*"
})
public class AuthenticationFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request,
                         ServletResponse response,
                         FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;

        HttpSession session = req.getSession(false);

        if (session != null && session.getAttribute("studentId") != null) {
            // Student is logged in
            chain.doFilter(request, response);
        } else {
            // Student is not logged in
            res.sendRedirect(req.getContextPath() + "/auth/login");
        }
    }
}