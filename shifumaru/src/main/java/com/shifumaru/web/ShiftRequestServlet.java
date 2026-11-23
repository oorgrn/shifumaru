package com.shifumaru.web;

import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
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
import com.shifumaru.dao.ShiftRequestDao;
import com.shifumaru.dao.UserDao;
import com.shifumaru.model.ShiftRequestEntry;

@WebServlet("/requests")
public class ShiftRequestServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);

        if (session == null || !"STAFF".equals(session.getAttribute("role"))) {
            response.sendRedirect(request.getContextPath() + "/");
            return;
        }
        try {
            String loginId = (String) session.getAttribute("loginId");
            long userId = UserDao.findActiveUserId(loginId);

            List<String> entries = ShiftRequestDao.findEntriesForUser(userId);
            request.setAttribute(
                    "openPeriodInfo", RequestPeriodDao.findOpenPeriodInfo());

            if (entries.isEmpty()) {
                request.setAttribute("savedEntries", "まだ希望は登録されていません。");
            } else {
                request.setAttribute("savedEntries", String.join("\n", entries));
            }

            String[] periodRange = RequestPeriodDao.findOpenPeriodRange();

            if (periodRange != null) {
                LocalDate start = LocalDate.parse(periodRange[0]);
                LocalDate end = LocalDate.parse(periodRange[1]);

                request.setAttribute("periodStart", periodRange[0]);
                request.setAttribute("periodEnd", periodRange[1]);

                List<LocalDate> workDates = new ArrayList<>();
                for (LocalDate date = start;
                        !date.isAfter(end);
                        date = date.plusDays(1)) {
                    workDates.add(date);
                }
                request.setAttribute("workDates", workDates);

                Map<LocalDate, ShiftRequestEntry> savedRequests =
                        ShiftRequestDao.findEntriesForUserPeriod(userId, start, end);
                request.setAttribute("savedRequests", savedRequests);
            } else {
                request.setAttribute("workDates", List.of());
                request.setAttribute("savedRequests", Map.of());
            }
        } catch (SQLException e) {
            throw new ServletException("登録済みの希望を読み込めませんでした。", e);
        }
        request.getRequestDispatcher("/WEB-INF/views/request-form.jsp")
        .forward(request, response);
    }
    
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        request.setCharacterEncoding("UTF-8");
        HttpSession session = request.getSession(false);

        if (session == null || !"STAFF".equals(session.getAttribute("role"))) {
            response.sendRedirect(request.getContextPath() + "/");
            return;
        }

        String[] dates = request.getParameterValues("date");
        String[] preferences = request.getParameterValues("preference");
        String[] customStarts = request.getParameterValues("customStart");
        String[] customEnds = request.getParameterValues("customEnd");

        if (dates == null || preferences == null
                || dates.length == 0 || dates.length != preferences.length) {
            response.sendError(
                    HttpServletResponse.SC_BAD_REQUEST,
                    "希望日と希望内容を入力してください。");
            return;
        }

        if (customStarts == null) {
            customStarts = new String[dates.length];
        }
        if (customEnds == null) {
            customEnds = new String[dates.length];
        }

        LocalDate[] workDates = new LocalDate[dates.length];
        Set<LocalDate> uniqueDates = new HashSet<>();

        try {
            for (int i = 0; i < dates.length; i++) {
                workDates[i] = LocalDate.parse(dates[i]);
                if (!uniqueDates.add(workDates[i])) {
                    response.sendError(
                            HttpServletResponse.SC_BAD_REQUEST,
                            "同じ日付が複数入力されています。日付を確認してください。");
                    return;
                }

                if (!RequestPeriodDao.isAcceptingRequests(workDates[i])) {
                    response.sendError(
                            HttpServletResponse.SC_BAD_REQUEST,
                            "受付期間外または締切後の日付があります。");
                    return;
                }
            }
        } catch (DateTimeParseException e) {
            response.sendError(
                    HttpServletResponse.SC_BAD_REQUEST,
                    "日付を正しく選んでください。");
            return;
        } catch (SQLException e) {
            throw new ServletException("受付期間を確認できませんでした。", e);
        }

        try {
            String loginId = (String) session.getAttribute("loginId");
            long userId = UserDao.findActiveUserId(loginId);

            for (int i = 0; i < dates.length; i++) {
                long requestId =
                        ShiftRequestDao.findOrCreateRequest(userId, workDates[i]);

                ShiftRequestDao.saveEntry(
                        requestId,
                        workDates[i],
                        preferences[i],
                        customStarts[i],
                        customEnds[i]);
            }
        } catch (DateTimeParseException e) {
            response.sendError(
                    HttpServletResponse.SC_BAD_REQUEST,
                    "時間を正しく入力してください。");
            return;
        } catch (SQLException e) {
            throw new ServletException("希望をデータベースに保存できませんでした。", e);
        }

        response.setContentType("text/plain; charset=UTF-8");
        response.getWriter().write(dates.length + "日分の希望を保存しました。");
    }
}