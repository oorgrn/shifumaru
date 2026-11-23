package com.shifumaru.web;

import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import com.shifumaru.dao.ShiftScheduleDao;
import com.shifumaru.dao.ShiftTemplateDao;
import com.shifumaru.dao.StaffingCoverageDao;
import com.shifumaru.model.ScheduleSlotEntry;
import com.shifumaru.model.ShiftAssignmentEntry;

@WebServlet("/schedule")
public class PublishedScheduleServlet extends HttpServlet {

    @Override
    protected void doGet(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);

        if (session == null) {
            response.sendRedirect(request.getContextPath() + "/");
            return;
        }

        String role = (String) session.getAttribute("role");
        if (!"STAFF".equals(role) && !"ADMIN".equals(role)) {
            response.sendRedirect(request.getContextPath() + "/");
            return;
        }
        Long requestedScheduleId = null;
        String scheduleIdText = request.getParameter("scheduleId");

        if ("ADMIN".equals(role)
                && scheduleIdText != null
                && !scheduleIdText.isBlank()) {
            try {
                requestedScheduleId = Long.parseLong(scheduleIdText);
            } catch (NumberFormatException e) {
                response.sendError(
                        HttpServletResponse.SC_BAD_REQUEST,
                        "シフト案の番号を確認してください。");
                return;
            }
        }
        try {
        	List<ShiftAssignmentEntry> assignments;
        	LocalDate[] period;

        	if (requestedScheduleId != null) {
        	    assignments =
        	            ShiftScheduleDao.findAssignmentData(requestedScheduleId);
        	    period = ShiftScheduleDao.findSchedulePeriod(requestedScheduleId);
        	} else {
        	    assignments =
        	            ShiftScheduleDao.findLatestConfirmedAssignmentData();
        	    period = ShiftScheduleDao.findLatestConfirmedPeriod();
        	}
        	String scheduleStatus = requestedScheduleId == null
        	        ? "CONFIRMED"
        	        : ShiftScheduleDao.findScheduleStatus(requestedScheduleId);

        	request.setAttribute("scheduleStatus", scheduleStatus);
        	if (requestedScheduleId != null) {
        	    request.setAttribute("scheduleId", requestedScheduleId);
        	} else if (period != null) {
        	    request.setAttribute(
        	            "scheduleId",
        	            ShiftScheduleDao.findLatestConfirmedScheduleId());
        	}
        	if (period != null) {
        	    request.setAttribute("periodStart", period[0]);
        	    request.setAttribute("periodEnd", period[1]);
        	}

        	request.setAttribute("assignmentData", assignments);
        	List<String> templates = ShiftTemplateDao.findAll();
        	request.setAttribute("templateText", String.join("\n", templates));
        	List<LocalDate> calendarDates = new ArrayList<>();
        	Map<Long, String> calendarStaff = new LinkedHashMap<>();
        	Map<String, ShiftAssignmentEntry> calendarAssignments = new HashMap<>();

        	if (period != null) {
        	    for (LocalDate date = period[0];
        	            !date.isAfter(period[1]);
        	            date = date.plusDays(1)) {
        	        calendarDates.add(date);
        	    }
        	}

        	for (ShiftAssignmentEntry item : assignments) {
        	    calendarStaff.put(item.userId(), item.displayName());

        	    String key = item.userId() + ":" + item.workDate();
        	    calendarAssignments.put(key, item);
        	}
        	Map<LocalDate, List<ScheduleSlotEntry>> scheduleSlots =
        	        new LinkedHashMap<>();

        	for (ShiftAssignmentEntry item : assignments) {
        	    ScheduleSlotEntry slot = new ScheduleSlotEntry(
        	            item.shiftType(),
        	            item.displayName(),
        	            item.startTime(),
        	            item.endTime(),
        	            false);

        	    scheduleSlots
        	            .computeIfAbsent(item.workDate(), date -> new ArrayList<>())
        	            .add(slot);
        	}

        	Map<LocalDate, String> dayNotes = new HashMap<>();
        	Map<LocalDate, List<String>> coverageShortages = new HashMap<>();

        	if (period != null) {
        	    dayNotes.putAll(
        	            StaffingCoverageDao.findNotesForPeriod(period[0], period[1]));

        	    List<String> warnings =
        	            StaffingCoverageDao.findShortageWarnings(
        	                    requestedScheduleId == null
        	                            ? ShiftScheduleDao.findLatestConfirmedScheduleId()
        	                            : requestedScheduleId,
        	                    period[0],
        	                    period[1]);

        	    for (String warning : warnings) {
        	        LocalDate warningDate = LocalDate.parse(warning.substring(0, 10));
        	        String detail = warning.length() > 11
        	                ? warning.substring(11) : warning;

        	        coverageShortages
        	                .computeIfAbsent(warningDate, date -> new ArrayList<>())
        	                .add(detail);
        	    }
        	}
        	
        	for (List<ScheduleSlotEntry> slots : scheduleSlots.values()) {
        	    slots.sort(Comparator.comparingInt(slot -> switch (slot.shiftType()) {
        	        case "FULL" -> 0;
        	        case "EARLY" -> 1;
        	        case "MIDDLE" -> 2;
        	        case "LATE" -> 3;
        	        default -> 4;
        	    }));
        	}
        	request.setAttribute("scheduleSlots", scheduleSlots);
        	request.setAttribute("dayNotes", dayNotes);
        	request.setAttribute("coverageShortages", coverageShortages);
        	request.setAttribute("calendarDates", calendarDates);
        	request.setAttribute("calendarStaff", calendarStaff);
        	request.setAttribute("calendarAssignments", calendarAssignments);

            request.getRequestDispatcher("/WEB-INF/views/schedule.jsp")
                    .forward(request, response);

        } catch (SQLException e) {
            response.sendError(
                    HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "シフトを読み込めませんでした。");
        }
    }
}
