package com.Filter;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;

import java.io.IOException;

@WebFilter("/*")
public class RequestLoggingFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request,
                         ServletResponse response,
                         FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest req = (HttpServletRequest) request;

        long startTime = System.currentTimeMillis();

        System.out.println("Request URL: " + req.getRequestURI());

        chain.doFilter(request, response);

        long endTime = System.currentTimeMillis();

        System.out.println("Processing Time: "
                + (endTime - startTime) + " ms");
    }
}