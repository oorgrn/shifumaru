package com.shifumaru.web;

import java.io.IOException;
import java.sql.SQLException;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import com.shifumaru.dao.UserDao;

@WebServlet("/admin/staff/leader")
public class AdminLeaderServlet extends HttpServlet {

    private boolean isAdmin(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        return session != null
                && "ADMIN".equals(session.getAttribute("role"));
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        if (!isAdmin(request)) {
            response.sendRedirect(request.getContextPath() + "/");
            return;
        }

        request.getRequestDispatcher("/WEB-INF/views/admin-leader-form.jsp")
                .forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        request.setCharacterEncoding("UTF-8");

        if (!isAdmin(request)) {
            response.sendRedirect(request.getContextPath() + "/");
            return;
        }

        String loginId = request.getParameter("loginId");
        String leaderValue = request.getParameter("leader");

        if (loginId == null || loginId.isBlank()
                || !("true".equals(leaderValue) || "false".equals(leaderValue))) {
            response.sendError(
                    HttpServletResponse.SC_BAD_REQUEST,
                    "ログインIDとリーダー資格の設定を確認してください。");
            return;
        }

        try {
            UserDao.setLeaderFlag(loginId.trim(), Boolean.parseBoolean(leaderValue));
        } catch (SQLException e) {
            throw new ServletException("リーダー資格を設定できませんでした。", e);
        }

        response.sendRedirect(request.getContextPath() + "/admin/staff-list");
    }
}