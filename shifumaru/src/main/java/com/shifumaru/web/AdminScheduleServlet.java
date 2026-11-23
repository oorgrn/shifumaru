package com.shifumaru.web;

import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import com.shifumaru.dao.ShiftRequestDao;
import com.shifumaru.dao.ShiftScheduleDao;
import com.shifumaru.dao.ShiftTemplateDao;
import com.shifumaru.dao.StaffingCoverageDao;
import com.shifumaru.dao.UserDao;
import com.shifumaru.model.ShiftAssignmentEntry;
import com.shifumaru.model.ShiftRequestEntry;
import com.shifumaru.model.StaffingCoverageEntry;

@WebServlet("/admin/schedules")
public class AdminScheduleServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);

        if (session == null || !"ADMIN".equals(session.getAttribute("role"))) {
            response.sendRedirect(request.getContextPath() + "/");
            return;
        }
        String scheduleIdText = request.getParameter("scheduleId");

        if (scheduleIdText != null && !scheduleIdText.isBlank()) {
            try {
                long scheduleId = Long.parseLong(scheduleIdText);
                LocalDate[] schedulePeriod =
                        ShiftScheduleDao.findSchedulePeriod(scheduleId);
                request.setAttribute("periodStart", schedulePeriod[0].toString());
                request.setAttribute("periodEnd", schedulePeriod[1].toString());

                List<ShiftAssignmentEntry> assignments =
                        ShiftScheduleDao.findAssignmentData(scheduleId);

                request.setAttribute("scheduleId", scheduleId);
                request.setAttribute(
                        "scheduleStatus",
                        ShiftScheduleDao.findScheduleStatus(scheduleId));
                request.setAttribute("assignmentData", assignments);
                request.setAttribute("assignedCount", assignments.size());

            } catch (NumberFormatException e) {
                response.sendError(
                        HttpServletResponse.SC_BAD_REQUEST,
                        "シフト案の番号を確認してください。");
                return;
            } catch (SQLException e) {
                response.sendError(
                        HttpServletResponse.SC_BAD_REQUEST,
                        "シフト案を読み込めませんでした。");
                return;
            }
        }
        
        request.getRequestDispatcher("/WEB-INF/views/admin-schedule-form.jsp")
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

        String periodStart = request.getParameter("periodStart");
        String periodEnd = request.getParameter("periodEnd");

        if (periodStart == null || periodStart.isBlank()
                || periodEnd == null || periodEnd.isBlank()) {
            response.sendError(
                    HttpServletResponse.SC_BAD_REQUEST,
                    "開始日と終了日を入力してください。");
            return;
        }

        try {
            String loginId = (String) session.getAttribute("loginId");
            long adminUserId = UserDao.findActiveUserId(loginId);

            long scheduleId = ShiftScheduleDao.createDraft(
                    periodStart, periodEnd, adminUserId);
            request.setAttribute("periodStart", periodStart);
            request.setAttribute("periodEnd", periodEnd);
            List<ShiftRequestEntry> requestData =
                    ShiftRequestDao.findRequestDataForPeriod(
                            LocalDate.parse(periodStart),
                            LocalDate.parse(periodEnd));
            LocalDate startDate = LocalDate.parse(periodStart);
            LocalDate endDate = LocalDate.parse(periodEnd);

            List<StaffingCoverageEntry> coverageIntervals =
                    StaffingCoverageDao.findIntervalsForPeriod(startDate, endDate);

            Set<LocalDate> customShiftDates =
                    StaffingCoverageDao.findCustomShiftDates(startDate, endDate);
            System.out.println("設定時間を使う日: " + customShiftDates);
            int assignedCount = 0;

            for (LocalDate date = startDate;
                    !date.isAfter(endDate);
                    date = date.plusDays(1)) {

            	List<AssignmentCandidate> candidates =
            	        buildAssignmentCandidates(
            	                date,
            	                requestData,
            	                coverageIntervals,
            	                customShiftDates.contains(date));

            	if (customShiftDates.contains(date)) {
            	    assignedCount += createCustomDateAssignments(
            	            scheduleId,
            	            date,
            	            candidates,
            	            coverageIntervals);
            	} else {
            	    List<CoverageSegment> originalSegments =
            	            buildCoverageSegments(date, coverageIntervals);

            	    List<CoverageSegment> segments =
            	            splitSegmentsAtCandidateTimes(originalSegments, candidates);

            	    List<AssignmentCandidate> selected =
            	            selectAssignments(candidates, segments);

            	    for (AssignmentCandidate candidate : selected) {
            	        ShiftScheduleDao.saveAssignment(
            	                scheduleId,
            	                candidate.request().userId(),
            	                date,
            	                candidate.shiftType(),
            	                candidate.startTime(),
            	                candidate.endTime(),
            	                candidate.request().requestEntryId());

            	        assignedCount++;
            	    }
            	}
            }
            List<String> warnings =
                             StaffingCoverageDao.findShortageWarnings(
                             scheduleId,
                    LocalDate.parse(periodStart),
                    LocalDate.parse(periodEnd));
            List<String> entries = ShiftRequestDao.findEntriesForPeriod(
                    LocalDate.parse(periodStart),
                    LocalDate.parse(periodEnd));

            request.setAttribute("scheduleId", scheduleId);
            request.setAttribute(
                    "scheduleStatus",
                    ShiftScheduleDao.findScheduleStatus(scheduleId));
            request.setAttribute("assignedCount", assignedCount);
            request.setAttribute("warningsText",
                    				warnings.isEmpty()
                    				? "必要人数の不足はありません。"
                    						: String.join("\n", warnings));
            request.setAttribute("entriesText", String.join("\n", entries));
            List<ShiftAssignmentEntry> assignmentData =
                    ShiftScheduleDao.findAssignmentData(scheduleId);

            request.setAttribute("assignmentData", assignmentData);

            request.getRequestDispatcher("/WEB-INF/views/admin-schedule-form.jsp")
                    .forward(request, response);

        } catch (DateTimeParseException e) {
            response.sendError(
                    HttpServletResponse.SC_BAD_REQUEST,
                    "日付を正しく入力してください。");
        } catch (SQLException e) {
         	e.printStackTrace(); 
        	    response.sendError(
                    HttpServletResponse.SC_BAD_REQUEST,
                    "シフト案を作成できませんでした。日付の順番を確認してください。");
        }
    }
    private LocalTime[] limitToAdminHours(
            LocalDate workDate,
            LocalTime requestedStart,
            LocalTime requestedEnd,
            List<StaffingCoverageEntry> coverageIntervals) {

        // その日に時間帯設定がない場合の初期値
        LocalTime adminStart = LocalTime.of(9, 30);
        LocalTime adminEnd = LocalTime.of(20, 30);
        boolean found = false;

        // 管理者が設定した時間帯全体の開始・終了を調べる
        for (StaffingCoverageEntry coverage : coverageIntervals) {
            if (!coverage.workDate().equals(workDate)) {
                continue;
            }

            if (!found) {
                adminStart = coverage.startTime();
                adminEnd = coverage.endTime();
                found = true;
            } else {
                if (coverage.startTime().isBefore(adminStart)) {
                    adminStart = coverage.startTime();
                }
                if (coverage.endTime().isAfter(adminEnd)) {
                    adminEnd = coverage.endTime();
                }
            }
        }

        // 希望時間を管理者の設定時間内に収める
        LocalTime start = requestedStart.isBefore(adminStart)
                ? adminStart : requestedStart;
        LocalTime end = requestedEnd.isAfter(adminEnd)
                ? adminEnd : requestedEnd;

        // 重なる時間がなければ割り当てない
        if (!start.isBefore(end)) {
            return null;
        }

        return new LocalTime[] { start, end };
    }
    private record CoverageSegment(
            LocalTime startTime,
            LocalTime endTime,
            int requiredCount,
            int requiredLeaderCount) {
    }

    private List<CoverageSegment> buildCoverageSegments(
            LocalDate date,
            List<StaffingCoverageEntry> allIntervals) {

        List<StaffingCoverageEntry> dayIntervals = new ArrayList<>();

        for (StaffingCoverageEntry interval : allIntervals) {
            if (interval.workDate().equals(date)) {
                dayIntervals.add(interval);
            }
        }

        // まだ保存済みの設定がない日は、画面に表示している初期値を使う
        if (dayIntervals.isEmpty()) {
            boolean weekend = date.getDayOfWeek().getValue() >= 6;
            int defaultCount = weekend ? 4 : 2;

            dayIntervals.add(new StaffingCoverageEntry(
                    0,
                    date,
                    LocalTime.of(9, 30),
                    LocalTime.of(20, 30),
                    defaultCount,
                    1));
        }

        TreeSet<LocalTime> boundaries = new TreeSet<>();

        for (StaffingCoverageEntry interval : dayIntervals) {
            boundaries.add(interval.startTime());
            boundaries.add(interval.endTime());
        }

        List<LocalTime> times = new ArrayList<>(boundaries);
        List<CoverageSegment> segments = new ArrayList<>();

        for (int i = 0; i < times.size() - 1; i++) {
            LocalTime start = times.get(i);
            LocalTime end = times.get(i + 1);

            int requiredCount = 0;
            int requiredLeaderCount = 0;

            for (StaffingCoverageEntry interval : dayIntervals) {
                boolean coversSegment =
                        !interval.startTime().isAfter(start)
                        && !interval.endTime().isBefore(end);

                if (coversSegment) {
                    requiredCount += interval.requiredCount();
                    requiredLeaderCount += interval.requiredLeaderCount();
                }
            }

            if (requiredCount > 0 || requiredLeaderCount > 0) {
                segments.add(new CoverageSegment(
                        start, end, requiredCount, requiredLeaderCount));
            }
        }

        return segments;
    }
    private record AssignmentCandidate(
            ShiftRequestEntry request,
            LocalTime startTime,
            LocalTime endTime,
            String shiftType) {
    }

    private List<AssignmentCandidate> buildAssignmentCandidates(
            LocalDate date,
            List<ShiftRequestEntry> requests,
            List<StaffingCoverageEntry> allIntervals,
            boolean useCustomShifts) throws SQLException {

        List<CoverageSegment> segments =
                buildCoverageSegments(date, allIntervals);

        if (segments.isEmpty()) {
            return List.of();
        }

        LocalTime adminStart = segments.get(0).startTime();
        LocalTime adminEnd =
                segments.get(segments.size() - 1).endTime();

        List<AssignmentCandidate> candidates = new ArrayList<>();
        Set<Long> seenUsers = new HashSet<>();

        for (ShiftRequestEntry entry : requests) {
            if (!entry.workDate().equals(date)
                    || "OFF".equals(entry.preferenceType())
                    || !seenUsers.add(entry.userId())) {
                continue;
            }

            LocalTime start;
            LocalTime end;
            String shiftType;

            if ("CUSTOM".equals(entry.preferenceType())) {
                if (entry.startTime() == null || entry.endTime() == null) {
                    throw new SQLException(
                            "時間指定の開始・終了時刻がありません。");
                }

                LocalTime[] limited = limitToAdminHours(
                        date,
                        entry.startTime(),
                        entry.endTime(),
                        allIntervals);

                if (limited == null) {
                    continue;
                }

                start = limited[0];
                end = limited[1];
                shiftType = useCustomShifts
                        ? "CUSTOM" : entry.preferenceType();

            } else if (useCustomShifts) {
                start = adminStart;
                end = adminEnd;
                shiftType = "CUSTOM";

            } else {
                LocalTime[] templateTimes =
                        ShiftTemplateDao.findTimes(entry.preferenceType());

                if (templateTimes == null) {
                    throw new SQLException("勤務時間が登録されていません。");
                }

                LocalTime[] limited = limitToAdminHours(
                        date,
                        templateTimes[0],
                        templateTimes[1],
                        allIntervals);

                if (limited == null) {
                    continue;
                }

                start = limited[0];
                end = limited[1];
                shiftType = entry.preferenceType();
            }

            candidates.add(new AssignmentCandidate(
                    entry, start, end, shiftType));
        }

        return candidates;
    }
    private List<AssignmentCandidate> selectAssignments(
            List<AssignmentCandidate> candidates,
            List<CoverageSegment> segments) {

        List<AssignmentCandidate> selected = new ArrayList<>();
        Set<Long> selectedUserIds = new HashSet<>();

        for (CoverageSegment segment : segments) {
            while (countCovering(selected, segment, true)
                    < segment.requiredLeaderCount()) {

                AssignmentCandidate candidate = chooseCandidate(
                        candidates, selectedUserIds, segment, true, false);

                if (candidate == null) {
                    break;
                }

                selected.add(candidate);
                selectedUserIds.add(candidate.request().userId());
            }

            while (countCovering(selected, segment, false)
                    < segment.requiredCount()) {

                AssignmentCandidate candidate = chooseCandidate(
                        candidates, selectedUserIds, segment, false, true);

                if (candidate == null) {
                    break;
                }

                selected.add(candidate);
                selectedUserIds.add(candidate.request().userId());
            }
        }

        return selected;
    }

    private int countCovering(
            List<AssignmentCandidate> selected,
            CoverageSegment segment,
            boolean leadersOnly) {

        int count = 0;

        for (AssignmentCandidate candidate : selected) {
            if (coversSegment(candidate, segment)
                    && (!leadersOnly || candidate.request().leaderFlag())) {
                count++;
            }
        }

        return count;
    }

    private boolean coversSegment(
            AssignmentCandidate candidate,
            CoverageSegment segment) {

        return !candidate.startTime().isAfter(segment.startTime())
                && !candidate.endTime().isBefore(segment.endTime());
    }

    private AssignmentCandidate chooseCandidate(
            List<AssignmentCandidate> candidates,
            Set<Long> selectedUserIds,
            CoverageSegment segment,
            boolean leadersOnly,
            boolean preferNonLeader) {

        AssignmentCandidate best = null;
        int longestSeconds = -1;

        for (AssignmentCandidate candidate : candidates) {
            if (selectedUserIds.contains(candidate.request().userId())) {
                continue;
            }
            if (leadersOnly && !candidate.request().leaderFlag()) {
                continue;
            }
            if (preferNonLeader && candidate.request().leaderFlag()) {
                continue;
            }
            if (!coversSegment(candidate, segment)) {
                continue;
            }

            int seconds =
                    candidate.endTime().toSecondOfDay()
                    - candidate.startTime().toSecondOfDay();

            if (seconds > longestSeconds) {
                best = candidate;
                longestSeconds = seconds;
            }
        }

        if (best == null && preferNonLeader) {
            return chooseCandidate(
                    candidates, selectedUserIds, segment, false, false);
        }

        return best;
    }

    private List<CoverageSegment> splitSegmentsAtCandidateTimes(
            List<CoverageSegment> originalSegments,
            List<AssignmentCandidate> candidates) {

        TreeSet<LocalTime> boundaries = new TreeSet<>();

        for (CoverageSegment segment : originalSegments) {
            boundaries.add(segment.startTime());
            boundaries.add(segment.endTime());
        }

        for (AssignmentCandidate candidate : candidates) {
            boundaries.add(candidate.startTime());
            boundaries.add(candidate.endTime());
        }

        List<LocalTime> times = new ArrayList<>(boundaries);
        List<CoverageSegment> splitSegments = new ArrayList<>();

        for (int i = 0; i < times.size() - 1; i++) {
            LocalTime start = times.get(i);
            LocalTime end = times.get(i + 1);

            for (CoverageSegment original : originalSegments) {
                boolean insideOriginal =
                        !original.startTime().isAfter(start)
                        && !original.endTime().isBefore(end);

                if (insideOriginal) {
                    splitSegments.add(new CoverageSegment(
                            start,
                            end,
                            original.requiredCount(),
                            original.requiredLeaderCount()));
                    break;
                }
            }
        }

        return splitSegments;
    }
    private int createCustomDateAssignments(
            long scheduleId,
            LocalDate date,
            List<AssignmentCandidate> candidates,
            List<StaffingCoverageEntry> allIntervals) throws SQLException {

        List<StaffingCoverageEntry> dayIntervals = new ArrayList<>();

        for (StaffingCoverageEntry interval : allIntervals) {
            if (interval.workDate().equals(date)) {
                dayIntervals.add(interval);
            }
        }

        if (dayIntervals.isEmpty()) {
            boolean weekend = date.getDayOfWeek().getValue() >= 6;

            dayIntervals.add(new StaffingCoverageEntry(
                    0,
                    date,
                    LocalTime.of(9, 30),
                    LocalTime.of(20, 30),
                    weekend ? 4 : 2,
                    1));
        }
        System.out.println(
                date + " 設定行数=" + dayIntervals.size()
                + " 候補人数=" + candidates.size());

        for (StaffingCoverageEntry interval : dayIntervals) {
            System.out.println(
                    "設定時間=" + interval.startTime() + "～" + interval.endTime()
                    + " 必要人数=" + interval.requiredCount()
                    + " 必要リーダー=" + interval.requiredLeaderCount());
        }

        Set<Long> assignedUserIds = new HashSet<>();
        int assignedCount = 0;

        for (StaffingCoverageEntry interval : dayIntervals) {
            List<AssignmentCandidate> selected = new ArrayList<>();

            while (selected.stream()
                    .filter(candidate -> candidate.request().leaderFlag())
                    .count() < interval.requiredLeaderCount()) {

                AssignmentCandidate candidate = chooseCoverageCandidate(
                        candidates, assignedUserIds, selected,
                        interval, true, false);

                if (candidate == null) {
                    break;
                }

                selected.add(candidate);
            }

            while (selected.size() < interval.requiredCount()) {
                AssignmentCandidate candidate = chooseCoverageCandidate(
                        candidates, assignedUserIds, selected,
                        interval, false, true);

                if (candidate == null) {
                    break;
                }

                selected.add(candidate);
            }
            System.out.println(
                    "この行で選んだ人数=" + selected.size());

            for (AssignmentCandidate candidate : selected) {
                LocalTime start = candidate.startTime()
                        .isAfter(interval.startTime())
                        ? candidate.startTime() : interval.startTime();

                LocalTime end = candidate.endTime()
                        .isBefore(interval.endTime())
                        ? candidate.endTime() : interval.endTime();

                if (!start.isBefore(end)) {
                    continue;
                }

                ShiftScheduleDao.saveAssignment(
                        scheduleId,
                        candidate.request().userId(),
                        date,
                        "CUSTOM",
                        start,
                        end,
                        candidate.request().requestEntryId());

                assignedUserIds.add(candidate.request().userId());
                assignedCount++;
            }
        }

        return assignedCount;
    }

    private AssignmentCandidate chooseCoverageCandidate(
            List<AssignmentCandidate> candidates,
            Set<Long> assignedUserIds,
            List<AssignmentCandidate> selected,
            StaffingCoverageEntry interval,
            boolean leadersOnly,
            boolean preferNonLeader) {

        AssignmentCandidate best = null;
        int longestOverlapSeconds = -1;

        for (AssignmentCandidate candidate : candidates) {
            long userId = candidate.request().userId();

            if (assignedUserIds.contains(userId)
                    || selected.stream().anyMatch(
                            current -> current.request().userId() == userId)) {
                continue;
            }

            if (leadersOnly && !candidate.request().leaderFlag()) {
                continue;
            }

            if (preferNonLeader && candidate.request().leaderFlag()) {
                continue;
            }

            LocalTime overlapStart = candidate.startTime()
                    .isAfter(interval.startTime())
                    ? candidate.startTime() : interval.startTime();

            LocalTime overlapEnd = candidate.endTime()
                    .isBefore(interval.endTime())
                    ? candidate.endTime() : interval.endTime();

            if (!overlapStart.isBefore(overlapEnd)) {
                continue;
            }

            int overlapSeconds =
                    overlapEnd.toSecondOfDay() - overlapStart.toSecondOfDay();

            if (overlapSeconds > longestOverlapSeconds) {
                best = candidate;
                longestOverlapSeconds = overlapSeconds;
            }
        }

        if (best == null && preferNonLeader) {
            return chooseCoverageCandidate(
                    candidates, assignedUserIds, selected,
                    interval, false, false);
        }

        return best;
    }
}