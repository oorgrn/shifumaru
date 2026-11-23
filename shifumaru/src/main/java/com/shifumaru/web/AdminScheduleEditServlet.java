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

@WebServlet("/admin/schedules/edit")
public class AdminScheduleEditServlet extends HttpServlet {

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
        	long userId =
        	        Long.parseLong(request.getParameter("userId"));
        	LocalDate workDate =
        	        LocalDate.parse(request.getParameter("workDate"));

        	if ("delete".equals(request.getParameter("action"))) {
        	    ShiftScheduleDao.deleteAssignment(
        	            scheduleId, userId, workDate);

        	    response.sendRedirect(
        	            request.getContextPath()
        	            + "/admin/schedules?scheduleId=" + scheduleId);
        	    return;
        	}

        	String shiftType = request.getParameter("shiftType");
        	LocalTime startTime =
        	        LocalTime.parse(request.getParameter("startTime"));
        	LocalTime endTime =
        	        LocalTime.parse(request.getParameter("endTime"));

        	ShiftScheduleDao.updateAssignment(
        	        scheduleId, userId, workDate,
        	        shiftType, startTime, endTime);

            response.setContentType("text/plain; charset=UTF-8");
            response.getWriter().write(
                    "勤務を変更しました。前の画面に戻って確認してください。");

        } catch (NumberFormatException
                | java.time.format.DateTimeParseException e) {
            response.sendError(
                    HttpServletResponse.SC_BAD_REQUEST,
                    "入力内容を確認してください。");
        } catch (SQLException e) {
            response.sendError(
                    HttpServletResponse.SC_BAD_REQUEST,
                    "勤務を変更できませんでした。");
        }
    }
}
