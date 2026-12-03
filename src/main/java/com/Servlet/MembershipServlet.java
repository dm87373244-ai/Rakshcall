package com.Servlet;

import com.Config.ThymeleafConfig;
import com.Entity.Club;
import com.Service.ClubService;
import com.Service.MembershipService;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.thymeleaf.context.WebContext;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@WebServlet(urlPatterns = {
        "/membership/join",
        "/membership/my-clubs",
        "/membership/leave"
})
public class MembershipServlet extends HttpServlet {

    private MembershipService membershipService = new MembershipService();
    private ClubService clubService = new ClubService();

    @Override
    protected void doGet(HttpServletRequest req,
                         HttpServletResponse resp)
            throws ServletException, IOException {

        String path = req.getServletPath();

        HttpSession session = req.getSession(false);

        if (session == null || session.getAttribute("studentId") == null) {
            resp.sendRedirect(req.getContextPath() + "/auth/login");
            return;
        }

        int studentId = (Integer) session.getAttribute("studentId");

        resp.setContentType("text/html;charset=UTF-8");

        if (path.equals("/membership/join")) {

            List<Club> clubs = clubService.getAllClubs();
            Set<Club> joinedClubs = membershipService.getJoinedClubs(studentId);
            Set<Integer> joinedClubIds = joinedClubs.stream()
                    .map(Club::getClubId)
                    .collect(Collectors.toSet());

            WebContext context = ThymeleafConfig.createContext(req, resp, getServletContext());
            context.setVariable("clubs", clubs);
            context.setVariable("joinedClubIds", joinedClubIds);

            String error = req.getParameter("error");

            if ("empty".equals(error)) {
                context.setVariable("error", "Please select at least one club.");
            } else if ("failed".equals(error)) {
                context.setVariable("error",
                        "Could not join the selected clubs. A club may be full.");
            }

            ThymeleafConfig.getTemplateEngine(getServletContext()).process(
                    "join-clubs",
                    context,
                    resp.getWriter()
            );

        } else if (path.equals("/membership/my-clubs")) {

            Set<Club> clubs = membershipService.getJoinedClubs(studentId);

            WebContext context = ThymeleafConfig.createContext(req, resp, getServletContext());
            context.setVariable("clubs", clubs);

            ThymeleafConfig.getTemplateEngine(getServletContext()).process(
                    "my-clubs",
                    context,
                    resp.getWriter()
            );

        } else if (path.equals("/membership/leave")) {

            String clubIdStr = req.getParameter("clubId");
            if (clubIdStr != null) {
                try {
                    int clubId = Integer.parseInt(clubIdStr);
                    membershipService.leaveClub(studentId, clubId);
                } catch (NumberFormatException ignored) {
                }
            }

            resp.sendRedirect(req.getContextPath() + "/membership/my-clubs");
        }
    }

    @Override
    protected void doPost(HttpServletRequest req,
                          HttpServletResponse resp)
            throws ServletException, IOException {

        req.setCharacterEncoding("UTF-8");

        HttpSession session = req.getSession(false);

        if (session == null || session.getAttribute("studentId") == null) {
            resp.sendRedirect(req.getContextPath() + "/auth/login");
            return;
        }

        int studentId = (Integer) session.getAttribute("studentId");

        String path = req.getServletPath();

        if (path.equals("/membership/leave")) {

            String clubIdStr = req.getParameter("clubId");
            if (clubIdStr != null) {
                try {
                    int clubId = Integer.parseInt(clubIdStr);
                    membershipService.leaveClub(studentId, clubId);
                } catch (NumberFormatException ignored) {
                }
            }

            resp.sendRedirect(req.getContextPath() + "/membership/my-clubs");
            return;
        }

        String[] clubIdValues = req.getParameterValues("clubIds");

        if (clubIdValues == null || clubIdValues.length == 0) {
            resp.sendRedirect(
                    req.getContextPath() + "/membership/join?error=empty");
            return;
        }

        List<Integer> clubIds;

        try {
            clubIds = Arrays.stream(clubIdValues)
                    .map(Integer::parseInt)
                    .distinct()
                    .collect(Collectors.toList());
        } catch (NumberFormatException e) {
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid club ID");
            return;
        }

        boolean success = membershipService.joinClubs(studentId, clubIds);

        if (success) {
            resp.sendRedirect(req.getContextPath() + "/membership/my-clubs");
        } else {
            resp.sendRedirect(
                    req.getContextPath() + "/membership/join?error=failed");
        }
    }
}
