
package com.Servlet;

import com.Entity.Club;
import com.Service.ClubService;
import com.Config.ThymeleafConfig;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.thymeleaf.context.WebContext;

import java.io.IOException;
import java.util.List;

@WebServlet(urlPatterns = {
        "/club/add",
        "/club/list",
        "/club/edit",
        "/club/update",
        "/club/delete"
})
public class ClubServlet extends HttpServlet {

    private ClubService clubService = new ClubService();

    // Show Add Form, Club List, Edit Form and Delete Club
    @Override
    protected void doGet(HttpServletRequest req,
                         HttpServletResponse resp)
            throws ServletException, IOException {

        String path = req.getServletPath();

        resp.setContentType("text/html;charset=UTF-8");

        if (path.equals("/club/add")) {

            WebContext context = ThymeleafConfig.createContext(req, resp, getServletContext());

            ThymeleafConfig.getTemplateEngine(getServletContext()).process(
                    "club-form",
                    context,
                    resp.getWriter()
            );

        } else if (path.equals("/club/list")) {

            List<Club> clubs = clubService.getAllClubs();

            WebContext context = ThymeleafConfig.createContext(req, resp, getServletContext());
            context.setVariable("clubs", clubs);

            ThymeleafConfig.getTemplateEngine(getServletContext()).process(
                    "club-list",
                    context,
                    resp.getWriter()
            );

        } else if (path.equals("/club/edit")) {

            int id;
            try {
                id = Integer.parseInt(req.getParameter("id"));
            } catch (NumberFormatException e) {
                resp.sendRedirect(req.getContextPath() + "/club/list");
                return;
            }

            Club club = clubService.getClubById(id);

            if (club == null) {
                resp.sendRedirect(req.getContextPath() + "/club/list");
                return;
            }

            WebContext context = ThymeleafConfig.createContext(req, resp, getServletContext());
            context.setVariable("club", club);

            ThymeleafConfig.getTemplateEngine(getServletContext()).process(
                    "club-form",
                    context,
                    resp.getWriter()
            );

        } else if (path.equals("/club/delete")) {

            int id;
            try {
                id = Integer.parseInt(req.getParameter("id"));
            } catch (NumberFormatException e) {
                resp.sendRedirect(req.getContextPath() + "/club/list");
                return;
            }

            clubService.deleteClub(id);

            resp.sendRedirect(req.getContextPath() + "/club/list");
        }
    }

    // Add and Update Club
    @Override
    protected void doPost(HttpServletRequest req,
                          HttpServletResponse resp)
            throws ServletException, IOException {

        req.setCharacterEncoding("UTF-8");

        String path = req.getServletPath();

        Club club = new Club();

        club.setClubName(req.getParameter("clubName"));
        club.setCategory(req.getParameter("category"));

        club.setFacultyCoordinator(
                req.getParameter("facultyCoordinator")
        );

        try {
            club.setMaximumMembers(
                    Integer.parseInt(req.getParameter("maximumMembers"))
            );
        } catch (NumberFormatException e) {
            resp.sendError(
                    HttpServletResponse.SC_BAD_REQUEST,
                    "Invalid maximum members value"
            );
            return;
        }

        club.setDescription(req.getParameter("description"));

        if (path.equals("/club/update")) {

            int id;

            try {
                id = Integer.parseInt(req.getParameter("clubId"));
            } catch (NumberFormatException e) {
                resp.sendError(
                        HttpServletResponse.SC_BAD_REQUEST,
                        "Invalid club ID"
                );
                return;
            }

            club.setClubId(id);
            clubService.updateClub(club);

        } else if (path.equals("/club/add")) {

            clubService.addClub(club);
        }

        resp.sendRedirect(req.getContextPath() + "/club/list");
    }
}
