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

import com.shifumaru.dao.ShiftRequestDao;

@WebServlet("/admin/requests")
public class AdminRequestServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);

        if (session == null || !"ADMIN".equals(session.getAttribute("role"))) {
            response.sendRedirect(request.getContextPath() + "/");
            return;
        }

        try {
            List<String> entries = ShiftRequestDao.findAllEntries();

            if (entries.isEmpty()) {
                request.setAttribute("allEntries", "まだ希望は登録されていません。");
            } else {
                request.setAttribute("allEntries", String.join("\n", entries));
            }
        } catch (SQLException e) {
            throw new ServletException("希望一覧を読み込めませんでした。", e);
        }

        request.getRequestDispatcher("/WEB-INF/views/admin-requests.jsp")
                .forward(request, response);
    }
}
