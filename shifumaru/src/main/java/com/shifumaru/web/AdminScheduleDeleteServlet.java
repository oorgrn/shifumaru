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

@WebServlet("/admin/schedules/delete")
public class AdminScheduleDeleteServlet extends HttpServlet {

    @Override
    protected void doPost(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        request.setCharacterEncoding("UTF-8");

        HttpSession session = request.getSession(false);
        if (session == null
                || !"ADMIN".equals(session.getAttribute("role"))) {
            response.sendRedirect(request.getContextPath() + "/");
            return;
        }

        String scheduleIdText = request.getParameter("scheduleId");
        if (scheduleIdText == null || scheduleIdText.isBlank()) {
            response.sendError(
                    HttpServletResponse.SC_BAD_REQUEST,
                    "削除するシフト案を指定してください。");
            return;
        }

        try {
            long scheduleId = Long.parseLong(scheduleIdText);
            if ("true".equals(request.getParameter("deleteConfirmed"))) {
                ShiftScheduleDao.deleteConfirmedSchedule(scheduleId);
            } else {
                ShiftScheduleDao.deleteDraft(scheduleId);
            }

            response.sendRedirect(request.getContextPath() + "/dashboard");
        } catch (NumberFormatException e) {
            response.sendError(
                    HttpServletResponse.SC_BAD_REQUEST,
                    "シフト案の番号を確認してください。");
        } catch (SQLException e) {
        	 throw new ServletException("シフト案を削除できませんでした。", e);
        }
    }
}