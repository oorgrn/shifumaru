package com.shifumaru.web;

import java.io.IOException;
import java.sql.SQLException;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import com.shifumaru.dao.UserDao;

@WebServlet("/login")
public class LoginServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        request.setCharacterEncoding("UTF-8");

        String loginId = request.getParameter("loginId");
        String password = request.getParameter("password");

        response.setContentType("text/plain; charset=UTF-8");

        if (loginId == null || loginId.isBlank()
                || password == null || password.isBlank()) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().write("ログインIDとパスワードを入力してください。");
            return;
        }
        String role;

        try {
            role = UserDao.authenticate(loginId, password);
        } catch (SQLException e) {
            throw new ServletException("ログイン確認に失敗しました。", e);
        }

        if (role == null) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.getWriter().write("ログインIDまたはパスワードが違います。");
            return;
        }

        request.getSession().setAttribute("loginId", loginId);
        request.getSession().setAttribute("role", role);
        response.sendRedirect(request.getContextPath() + "/dashboard");
        
        }
    }
