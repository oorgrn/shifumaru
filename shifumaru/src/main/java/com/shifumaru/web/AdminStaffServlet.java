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

@WebServlet("/admin/staff")
public class AdminStaffServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);

        if (session == null || !"ADMIN".equals(session.getAttribute("role"))) {
            response.sendRedirect(request.getContextPath() + "/");
            return;
        }

        request.getRequestDispatcher("/WEB-INF/views/admin-staff-form.jsp")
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

        String loginId = request.getParameter("loginId");
        String displayName = request.getParameter("displayName");
        String password = request.getParameter("password");

        if (loginId == null || loginId.isBlank()
                || displayName == null || displayName.isBlank()
                || password == null || password.length() < 8) {
            response.sendError(
                    HttpServletResponse.SC_BAD_REQUEST,
                    "ログインID・スタッフ名を入力し、パスワードは8文字以上にしてください。");
            return;
        }

        try {
            UserDao.createStaff(loginId.trim(), password, displayName.trim());
        } catch (SQLException e) {
            if ("23505".equals(e.getSQLState())) {
                response.setContentType("text/plain; charset=UTF-8");
                response.getWriter().write("そのログインIDはすでに使われています。");
                return;
            }
            throw new ServletException("スタッフを登録できませんでした。", e);
        }

        response.sendRedirect(request.getContextPath() + "/admin/staff-list");
    }
}