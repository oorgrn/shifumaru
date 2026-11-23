package com.shifumaru.dao;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

@WebListener
public class DatabaseInitializer implements ServletContextListener {

    @Override
    public void contextInitialized(ServletContextEvent event) {
        try {
            Database.initialize();
            UserDao.createDemoUsers();
        } catch (Exception e) {
            Throwable cause = e;

            while (cause.getCause() != null) {
                cause = cause.getCause();
            }

            event.getServletContext().log(
                    "初期化エラー詳細: "
                    + cause.getClass().getName()
                    + ": "
                    + cause.getMessage());

            throw new IllegalStateException(
                    "データベースの準備に失敗しました。", e);
        }
    }
}