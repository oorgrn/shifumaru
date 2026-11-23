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

@WebServlet("/admin/request-history")
public class AdminRequestHistoryServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);

        if (session == null || !"ADMIN".equals(session.getAttribute("role"))) {
            response.sendRedirect(request.getContextPath() + "/");
            return;
        }

        try {
            List<String> historyList = ShiftRequestDao.findAllHistory();

            if (historyList.isEmpty()) {
                request.setAttribute("historyList", "変更履歴はまだありません。");
            } else {
                request.setAttribute("historyList", String.join("\n", historyList));
            }
        } catch (SQLException e) {
            throw new ServletException("希望の変更履歴を読み込めませんでした。", e);
        }

        request.getRequestDispatcher("/WEB-INF/views/admin-request-history.jsp")
                .forward(request, response);
    }
}
