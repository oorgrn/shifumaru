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

import com.shifumaru.dao.ShiftTemplateDao;

@WebServlet("/admin/templates")
public class AdminTemplateServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);

        if (session == null || !"ADMIN".equals(session.getAttribute("role"))) {
            response.sendRedirect(request.getContextPath() + "/");
            return;
        }
        try {
            List<String> templates = ShiftTemplateDao.findAll();

            if (templates.isEmpty()) {
                request.setAttribute("templateList", "勤務時間はまだ登録されていません。");
            } else {
                request.setAttribute("templateList", String.join("\n", templates));
            }
        } catch (SQLException e) {
            throw new ServletException("登録済みの勤務時間を読み込めませんでした。", e);
        }
        
        request.getRequestDispatcher("/WEB-INF/views/admin-template-form.jsp")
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

        String templateType = request.getParameter("templateType");
        String startTime = request.getParameter("startTime");
        String endTime = request.getParameter("endTime");

        if (templateType == null || startTime == null || endTime == null
                || startTime.isBlank() || endTime.isBlank()) {
            response.sendError(
                    HttpServletResponse.SC_BAD_REQUEST,
                    "勤務区分・開始時刻・終了時刻を入力してください。");
            return;
        }

        try {
            ShiftTemplateDao.save(templateType, startTime, endTime);
        } catch (java.time.format.DateTimeParseException e) {
            response.sendError(
                    HttpServletResponse.SC_BAD_REQUEST,
                    "開始時刻と終了時刻を正しく入力してください。");
            return;
        } catch (SQLException e) {
            response.sendError(
                    HttpServletResponse.SC_BAD_REQUEST,
                    "勤務時間を保存できませんでした。終了時刻が開始時刻より後か確認してください。");
            return;
        }

        response.setContentType("text/plain; charset=UTF-8");
        response.getWriter().write("勤務時間を保存しました。");
    }
}
