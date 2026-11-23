package com.shifumaru.web;

import java.io.IOException;
import java.sql.SQLException;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import com.shifumaru.dao.ShiftScheduleDao;

@WebServlet("/admin/schedules/confirm")
public class AdminScheduleConfirmServlet extends HttpServlet {

    @Override
    protected void doPost(
            HttpServletRequest request,
            HttpServletResponse response) throws IOException {

        HttpSession session = request.getSession(false);

        if (session == null
                || !"ADMIN".equals(session.getAttribute("role"))) {
            response.sendRedirect(request.getContextPath() + "/");
            return;
        }

        try {
            long scheduleId =
                    Long.parseLong(request.getParameter("scheduleId"));

            ShiftScheduleDao.confirmSchedule(scheduleId);

            response.sendRedirect(
                    request.getContextPath()
                    + "/admin/schedules?scheduleId=" + scheduleId);

        } catch (NumberFormatException e) {
            response.sendError(
                    HttpServletResponse.SC_BAD_REQUEST,
                    "シフト案の番号を確認してください。");
        } catch (SQLException e) {
            response.sendError(
                    HttpServletResponse.SC_BAD_REQUEST,
                    "シフト案を確定できませんでした。");
        }
    }
}