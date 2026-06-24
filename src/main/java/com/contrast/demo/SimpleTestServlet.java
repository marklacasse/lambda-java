package com.contrast.demo;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

public class SimpleTestServlet extends HttpServlet {
    @Override
    protected void service(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        System.out.println("[TEST] " + req.getMethod() + " " + req.getRequestURI());
        System.out.flush();
        
        resp.setContentType("text/plain");
        resp.setStatus(200);
        resp.getWriter().print("OK:" + req.getRequestURI());
        resp.getWriter().flush();
        
        System.out.println("[TEST] Response sent");
        System.out.flush();
    }
}
