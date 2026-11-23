package com.shifumaru.web;

import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import com.shifumaru.dao.RequestPeriodDao;
import com.shifumaru.dao.StaffingCoverageDao;
import com.shifumaru.dao.StaffingRequirementDao;
import com.shifumaru.model.StaffingCoverageEntry;
import com.shifumaru.model.StaffingRequirementEntry;

@WebServlet("/admin/staffing")
public class AdminStaffingServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);

        if (session == null || !"ADMIN".equals(session.getAttribute("role"))) {
            response.sendRedirect(request.getContextPath() + "/");
            return;
        }
        try {
        	String[] period = RequestPeriodDao.findLatestPeriodRange();

        	if (period == null) {
        	    request.setAttribute("periodError", "先に受付期間を設定してください。");
        	    request.setAttribute("workDates", List.of());
        	    request.setAttribute(
        	            "savedRequirements",
        	            Map.<String, StaffingRequirementEntry>of());
        	} else {
        	    LocalDate start = LocalDate.parse(period[0]);
        	    LocalDate end = LocalDate.parse(period[1]);

        	    List<LocalDate> workDates = new ArrayList<>();

        	    for (LocalDate date = start;
        	            !date.isAfter(end);
        	            date = date.plusDays(1)) {
        	        workDates.add(date);
        	    }

        	    Map<String, StaffingRequirementEntry> savedRequirements =
        	            StaffingRequirementDao.findForPeriod(start, end);
        	    Map<LocalDate, StaffingCoverageEntry> savedCoverage =
        	            StaffingCoverageDao.findForPeriod(start, end);
        	    List<StaffingCoverageEntry> coverageIntervals =
        	            StaffingCoverageDao.findIntervalsForPeriod(start, end);

        	    Map<LocalDate, String> dayNotes =
        	            StaffingCoverageDao.findNotesForPeriod(start, end);
        	    Set<LocalDate> customShiftDates =
        	            StaffingCoverageDao.findCustomShiftDates(start, end);

        	    request.setAttribute("customShiftDates", customShiftDates);
        	    request.setAttribute("coverageIntervals", coverageIntervals);
        	    request.setAttribute("dayNotes", dayNotes);

        	    request.setAttribute("periodStart", start);
        	    request.setAttribute("periodEnd", end);
        	    request.setAttribute("workDates", workDates);
        	    request.setAttribute("savedRequirements", savedRequirements);
        	    request.setAttribute("savedCoverage", savedCoverage);
        	}
        } catch (SQLException e) {
            throw new ServletException("必要人数を読み込めませんでした。", e);
        }

        request.getRequestDispatcher("/WEB-INF/views/admin-staffing-form.jsp")
                .forward(request, response);
    }
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        request.setCharacterEncoding("UTF-8");

        HttpSession session = request.getSession(false);
        if (session == null || !"ADMIN".equals(session.getAttribute("role"))) {
            response.sendRedirect(request.getContextPath() + "/");
            return;
        }

        String deleteId = request.getParameter("deleteCoverageId");
        if (deleteId != null && !deleteId.isBlank()) {
            try {
                StaffingCoverageDao.deleteInterval(Long.parseLong(deleteId));
                response.sendRedirect(request.getContextPath() + "/admin/staffing");
            } catch (NumberFormatException e) {
                response.sendError(
                        HttpServletResponse.SC_BAD_REQUEST,
                        "削除する時間帯を確認してください。");
            } catch (SQLException e) {
                throw new ServletException("時間帯を削除できませんでした。", e);
            }
            return;
        }

        String[] coverageIds = request.getParameterValues("coverageId");
        String[] workDates = request.getParameterValues("workDate");
        String[] startTimes = request.getParameterValues("startTime");
        String[] endTimes = request.getParameterValues("endTime");
        String[] requiredCounts = request.getParameterValues("requiredCount");
        String[] leaderCounts =
                request.getParameterValues("requiredLeaderCount");

        String[] noteDates = request.getParameterValues("noteDate");
        String[] dayNotes = request.getParameterValues("dayNote");
        String[] customShiftDateValues =
                request.getParameterValues("customShiftDate");

        Set<LocalDate> customShiftDates = new HashSet<>();

        if (customShiftDateValues != null) {
            for (String date : customShiftDateValues) {
                customShiftDates.add(LocalDate.parse(date));
            }
        }

        if (coverageIds == null || workDates == null || startTimes == null
                || endTimes == null || requiredCounts == null
                || leaderCounts == null || noteDates == null || dayNotes == null
                || workDates.length != coverageIds.length
                || workDates.length != startTimes.length
                || workDates.length != endTimes.length
                || workDates.length != requiredCounts.length
                || workDates.length != leaderCounts.length
                || noteDates.length != dayNotes.length) {
            response.sendError(
                    HttpServletResponse.SC_BAD_REQUEST,
                    "入力内容を確認してください。");
            return;
        }

        LocalDate[] dates = new LocalDate[workDates.length];
        LocalTime[] starts = new LocalTime[workDates.length];
        LocalTime[] ends = new LocalTime[workDates.length];
        long[] ids = new long[workDates.length];
        int[] counts = new int[workDates.length];
        int[] leaders = new int[workDates.length];

        try {
            for (int i = 0; i < workDates.length; i++) {
                ids[i] = coverageIds[i].isBlank()
                        ? 0 : Long.parseLong(coverageIds[i]);
                dates[i] = LocalDate.parse(workDates[i]);
                starts[i] = LocalTime.parse(startTimes[i]);
                ends[i] = LocalTime.parse(endTimes[i]);
                counts[i] = Integer.parseInt(requiredCounts[i]);
                leaders[i] = Integer.parseInt(leaderCounts[i]);

                if (!starts[i].isBefore(ends[i])
                        || counts[i] < 0
                        || leaders[i] < 0
                        || leaders[i] > counts[i]) {
                    response.sendError(
                            HttpServletResponse.SC_BAD_REQUEST,
                            "時間と人数を確認してください。");
                    return;
                }
            }

            for (int i = 0; i < workDates.length; i++) {
                StaffingCoverageDao.saveInterval(
                        ids[i], dates[i], starts[i], ends[i],
                        counts[i], leaders[i]);
            }

            for (int i = 0; i < noteDates.length; i++) {
                LocalDate date = LocalDate.parse(noteDates[i]);

                StaffingCoverageDao.saveNote(
                        date,
                        dayNotes[i],
                        customShiftDates.contains(date));
            }

            response.sendRedirect(request.getContextPath() + "/admin/staffing");

        } catch (DateTimeParseException | NumberFormatException e) {
            response.sendError(
                    HttpServletResponse.SC_BAD_REQUEST,
                    "日付・時間・人数を正しく入力してください。");
        } catch (SQLException e) {
            throw new ServletException("必要人数やメモを保存できませんでした。", e);
        }
    }
}
