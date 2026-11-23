package com.shifumaru.web;

import java.io.IOException;
import java.sql.SQLException;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import com.shifumaru.dao.ShiftScheduleDao;

@WebServlet("/dashboard")
public class DashboardServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);

        if (session == null || session.getAttribute("loginId") == null) {
            response.sendRedirect(request.getContextPath() + "/");
            return;
        }

        String role = (String) session.getAttribute("role");

        if ("ADMIN".equals(role)) {
            try {
                request.setAttribute(
                        "draftSchedules",
                        ShiftScheduleDao.findDrafts());
            } catch (SQLException e) {
                throw new ServletException(
                        "シフト案一覧を読み込めませんでした。", e);
            }

            request.getRequestDispatcher("/WEB-INF/views/admin-dashboard.jsp")
                    .forward(request, response);
        } else if ("STAFF".equals(role)) {
            request.getRequestDispatcher("/WEB-INF/views/staff-dashboard.jsp")
            .forward(request, response);
     }
   }
 }
    