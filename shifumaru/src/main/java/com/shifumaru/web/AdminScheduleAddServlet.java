package com.shifumaru.web;

import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import com.shifumaru.dao.ShiftScheduleDao;
import com.shifumaru.dao.UserDao;

@WebServlet("/admin/schedules/add")
public class AdminScheduleAddServlet extends HttpServlet {

    @Override
    protected void doPost(
            HttpServletRequest request,
            HttpServletResponse response) throws IOException {

        request.setCharacterEncoding("UTF-8");

        HttpSession session = request.getSession(false);
        if (session == null
                || !"ADMIN".equals(session.getAttribute("role"))) {
            response.sendRedirect(request.getContextPath() + "/");
            return;
        }

        try {
            long scheduleId =
                    Long.parseLong(request.getParameter("scheduleId"));
            long userId = UserDao.findActiveStaffUserId(
                    request.getParameter("loginId"));
            LocalDate workDate =
                    LocalDate.parse(request.getParameter("workDate"));
            String shiftType = request.getParameter("shiftType");
            LocalTime startTime =
                    LocalTime.parse(request.getParameter("startTime"));
            LocalTime endTime =
                    LocalTime.parse(request.getParameter("endTime"));

            ShiftScheduleDao.saveAssignment(
                    scheduleId, userId, workDate, shiftType,
                    startTime, endTime, null);

            response.sendRedirect(
                    request.getContextPath()
                    + "/admin/schedules?scheduleId=" + scheduleId);

        } catch (NumberFormatException
                | java.time.format.DateTimeParseException e) {
            response.sendError(
                    HttpServletResponse.SC_BAD_REQUEST,
                    "入力内容を確認してください。");
        } catch (SQLException e) {
            response.sendError(
                    HttpServletResponse.SC_BAD_REQUEST,
                    "勤務を追加できませんでした。スタッフIDや勤務時間を確認してください。");
        }
    }
}
