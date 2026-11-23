package com.shifumaru.web;

import java.io.IOException;
import java.sql.SQLException;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import com.shifumaru.dao.RequestPeriodDao;

@WebServlet("/admin/periods")
public class AdminPeriodServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);

        if (session == null || !"ADMIN".equals(session.getAttribute("role"))) {
            response.sendRedirect(request.getContextPath() + "/");
            return;
        }

        request.getRequestDispatcher("/WEB-INF/views/admin-period-form.jsp")
                .forward(request, response);
    }
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);

        if (session == null || !"ADMIN".equals(session.getAttribute("role"))) {
            response.sendRedirect(request.getContextPath() + "/");
            return;
        }

        String periodStart = request.getParameter("periodStart");
        String periodEnd = request.getParameter("periodEnd");
        String deadlineAt = request.getParameter("deadlineAt");

        try {
            RequestPeriodDao.save(periodStart, periodEnd, deadlineAt);
        } catch (SQLException e) {
            throw new ServletException("受付期間を保存できませんでした。", e);
        }

        response.setContentType("text/plain; charset=UTF-8");
        response.getWriter().write("受付期間をデータベースに保存しました。"); 
    }  
}