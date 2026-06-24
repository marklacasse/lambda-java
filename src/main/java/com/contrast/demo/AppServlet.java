package com.contrast.demo;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * HTTP Servlet that handles application requests.
 * This allows the Contrast agent to instrument HTTP traffic.
 */
public class AppServlet extends HttpServlet {

    private static final int HTTP_OK = 200;
    private static final int HTTP_NOT_FOUND = 404;
    private static final int HTTP_INTERNAL_ERROR = 500;

    @Override
    protected void service(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String path = req.getRequestURI();
        String method = req.getMethod();

        System.out.println("AppServlet: " + method + " " + path);

        try {
            // Route requests to handlers
            if ("/health".equals(path) && "GET".equals(method)) {
                handleHealth(resp);
            } else if ("/users".equals(path) && "GET".equals(method)) {
                handleListUsers(resp);
            } else if ("/users".equals(path) && "POST".equals(method)) {
                handleCreateUser(req, resp);
            } else if (path.matches("/users/\\d+") && "GET".equals(method)) {
                handleGetUser(path, resp);
            } else if ("/search".equals(path) && "GET".equals(method)) {
                handleSearch(req, resp);
            } else {
                notFound(resp);
            }
        } catch (Exception e) {
            System.out.println("Servlet error: " + e.getMessage());
            e.printStackTrace();
            error(resp, HTTP_INTERNAL_ERROR, "Internal server error: " + e.getMessage());
        }
    }

    private void handleHealth(HttpServletResponse resp) throws IOException {
        System.out.println("Health check");
        resp.setContentType("text/html; charset=UTF-8");
        resp.setStatus(HTTP_OK);
        resp.getWriter().println("<html><body><h1>OK</h1></body></html>");
        resp.getWriter().flush();
    }

    private void handleListUsers(HttpServletResponse resp) throws IOException {
        System.out.println("Listing users");
        resp.setContentType("text/html; charset=UTF-8");
        resp.setStatus(HTTP_OK);
        resp.getWriter().println("<html><body><h1>Users</h1><ul><li>User 1</li><li>User 2</li></ul></body></html>");
        resp.getWriter().flush();
    }

    private void handleCreateUser(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        System.out.println("Creating user");
        String name = req.getParameter("name");
        String email = req.getParameter("email");
        resp.setContentType("text/html; charset=UTF-8");
        resp.setStatus(HTTP_OK);
        resp.getWriter().println("<html><body><h1>User Created</h1><p>Name: " + name + "</p></body></html>");
        resp.getWriter().flush();
    }

    private void handleGetUser(String path, HttpServletResponse resp) throws IOException {
        System.out.println("Getting user: " + path);
        resp.setContentType("text/html; charset=UTF-8");
        resp.setStatus(HTTP_OK);
        resp.getWriter().println("<html><body><h1>User</h1><p>ID: 123</p></body></html>");
        resp.getWriter().flush();
    }

    private void handleSearch(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        System.out.println("Search");
        String query = req.getParameter("q");
        resp.setContentType("text/html; charset=UTF-8");
        resp.setStatus(HTTP_OK);
        resp.getWriter().println("<html><body><h1>Results</h1><p>Query: " + query + "</p></body></html>");
        resp.getWriter().flush();
    }

    private void notFound(HttpServletResponse resp) throws IOException {
        error(resp, HTTP_NOT_FOUND, "Not found");
    }

    private void error(HttpServletResponse resp, int status, String message) throws IOException {
        resp.setContentType("text/html; charset=UTF-8");
        resp.setStatus(status);
        resp.getWriter().println("<html><body><h1>Error</h1><p>" + message + "</p></body></html>");
        resp.getWriter().flush();
    }
}
