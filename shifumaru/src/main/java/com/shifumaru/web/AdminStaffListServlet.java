package com.shifumaru.web;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import com.shifumaru.dao.UserDao;
import com.shifumaru.model.StaffEntry;

@WebServlet("/admin/staff-list")
public class AdminStaffListServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);

        if (session == null || !"ADMIN".equals(session.getAttribute("role"))) {
            response.sendRedirect(request.getContextPath() + "/");
            return;
        }

        try {
        	List<StaffEntry> staffList = UserDao.findAllStaff();
        	request.setAttribute("staffList", staffList);

        } catch (SQLException e) {
            throw new ServletException("スタッフ一覧を読み込めませんでした。", e);
        }

        request.getRequestDispatcher("/WEB-INF/views/admin-staff-list.jsp")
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
        if (loginId == null || loginId.isBlank()) {
            response.sendError(
                    HttpServletResponse.SC_BAD_REQUEST,
                    "スタッフを指定してください。");
            return;
        }

        try {
            UserDao.deactivateStaff(loginId);
            response.sendRedirect(request.getContextPath() + "/admin/staff-list");
        } catch (SQLException e) {
            throw new ServletException("スタッフを削除できませんでした。", e);
        }
    }
}