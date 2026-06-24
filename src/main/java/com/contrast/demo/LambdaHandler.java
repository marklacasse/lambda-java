package com.contrast.demo;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyRequestEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyResponseEvent;
import org.eclipse.jetty.server.Server;
import org.eclipse.jetty.servlet.ServletContextHandler;
import org.eclipse.jetty.servlet.ServletHolder;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;

/**
 * Lambda handler that uses an embedded Jetty HTTP server to serve requests.
 * This allows the Contrast agent to instrument HTTP traffic through a real servlet framework.
 */
public class LambdaHandler implements RequestHandler<APIGatewayProxyRequestEvent, APIGatewayProxyResponseEvent> {

    private static final int HTTP_OK = 200;
    private static final int HTTP_INTERNAL_ERROR = 500;
    private static final int LOCAL_PORT = 8080;
    
    // Singleton Jetty server instance (shared across warm invocations)
    private static Server server;
    private static boolean serverStarted = false;
    private static boolean serverStarting = false;
    private static final Object LOCK = new Object();

    @Override
    public APIGatewayProxyResponseEvent handleRequest(APIGatewayProxyRequestEvent event, Context context) {
        System.out.println("Lambda handler invoked");
        System.out.println("Request path: " + event.getPath());
        System.out.println("Request method: " + event.getHttpMethod());
        System.out.flush();

        try {
            // Start server asynchronously if not already started
            if (!serverStarted && !serverStarting) {
                System.out.println("[DEBUG] Starting Jetty in background...");
                System.out.flush();
                startServerAsync();
            }
            
            // Wait with timeout for server to be ready (max 10 seconds)
            long deadline = System.currentTimeMillis() + 10000L;
            while (!serverStarted && System.currentTimeMillis() < deadline) {
                Thread.sleep(100);
            }
            
            if (!serverStarted) {
                return error(HTTP_INTERNAL_ERROR, "Server startup timeout");
            }
            
            System.out.println("[DEBUG] Server ready, forwarding request");
            System.out.flush();
            APIGatewayProxyResponseEvent response = forwardToJetty(event);
            System.out.println("[DEBUG] forwardToJetty() returned");
            System.out.flush();
            return response;
        } catch (Exception e) {
            System.out.println("Error handling request: " + e.getMessage());
            e.printStackTrace();
            System.out.flush();
            return error(HTTP_INTERNAL_ERROR, "Internal server error: " + e.getMessage());
        }
    }

    private static void startServerAsync() {
        synchronized (LOCK) {
            if (serverStarting || serverStarted) {
                return;
            }
            serverStarting = true;
        }
        
        // Start Jetty on background thread
        Thread serverThread = new Thread(() -> {
            try {
                initializeServer();
                synchronized (LOCK) {
                    serverStarted = true;
                    serverStarting = false;
                }
                System.out.println("[DEBUG] Jetty initialization complete");
                System.out.flush();
            } catch (Exception e) {
                System.err.println("[ERROR] Failed to start server: " + e.getMessage());
                e.printStackTrace();
                System.out.flush();
                synchronized (LOCK) {
                    serverStarting = false;
                }
            }
        });
        serverThread.setDaemon(true);
        serverThread.setName("JettyServerThread");
        serverThread.start();
    }

    private static void initializeServer() throws Exception {
        System.out.println("Initializing Jetty server on port " + LOCAL_PORT);
        System.out.flush();
        
        server = new Server(LOCAL_PORT);
        ServletContextHandler context = new ServletContextHandler(ServletContextHandler.SESSIONS);
        context.setContextPath("/");
        
        // Register the application servlet (with vulnerabilities for IAST testing)
        ServletHolder appServletHolder = new ServletHolder(new AppServlet());
        context.addServlet(appServletHolder, "/*");
        
        server.setHandler(context);
        
        System.out.println("Calling server.start()...");
        System.out.flush();
        server.start();
        System.out.println("Jetty server started successfully");
        System.out.flush();
    }

    private APIGatewayProxyResponseEvent forwardToJetty(APIGatewayProxyRequestEvent event) throws Exception {
        String path = event.getPath();
        String method = event.getHttpMethod();
        String body = event.getBody();
        String queryString = event.getQueryStringParameters() != null ? 
            buildQueryString(event.getQueryStringParameters()) : "";

        // Build URL to local Jetty server
        StringBuilder urlBuilder = new StringBuilder();
        urlBuilder.append("http://localhost:").append(LOCAL_PORT).append(path);
        if (queryString != null && !queryString.isEmpty()) {
            urlBuilder.append("?").append(queryString);
        }

        System.out.println("Forwarding request to: " + urlBuilder.toString());
        
        URL url = new URL(urlBuilder.toString());
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod(method);
        conn.setConnectTimeout(10000);
        conn.setReadTimeout(30000);

        // Add request headers
        if (event.getHeaders() != null) {
            for (Map.Entry<String, String> header : event.getHeaders().entrySet()) {
                conn.setRequestProperty(header.getKey(), header.getValue());
            }
        }

        // Send request body if present
        if (body != null && !body.isEmpty() && !method.equals("GET")) {
            conn.setDoOutput(true);
            conn.getOutputStream().write(body.getBytes());
            conn.getOutputStream().close();
        }

        // Read response
        int statusCode = conn.getResponseCode();
        String responseBody = readStream(
            statusCode < 400 ? conn.getInputStream() : conn.getErrorStream()
        );

        // Build response
        APIGatewayProxyResponseEvent response = new APIGatewayProxyResponseEvent();
        response.setStatusCode(statusCode);
        response.setBody(responseBody);

        // Add response headers
        Map<String, String> responseHeaders = new HashMap<>();
        String contentType = conn.getContentType();
        if (contentType != null) {
            responseHeaders.put("Content-Type", contentType);
        }
        response.setHeaders(responseHeaders);

        conn.disconnect();
        return response;
    }

    private String buildQueryString(Map<String, String> params) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> param : params.entrySet()) {
            if (sb.length() > 0) {
                sb.append("&");
            }
            sb.append(param.getKey()).append("=").append(java.net.URLEncoder.encode(param.getValue(), java.nio.charset.StandardCharsets.UTF_8));
        }
        return sb.toString();
    }

    private String readStream(java.io.InputStream stream) throws Exception {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream))) {
            StringBuilder response = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                response.append(line).append("\n");
            }
            return response.toString();
        }
    }

    private APIGatewayProxyResponseEvent error(int statusCode, String message) {
        APIGatewayProxyResponseEvent response = new APIGatewayProxyResponseEvent();
        response.setStatusCode(statusCode);
        String html = String.format(
            "<html><body><h1>Error</h1><p>%s</p></body></html>",
            message
        );
        response.setBody(html);
        Map<String, String> headers = new HashMap<>();
        headers.put("Content-Type", "text/html; charset=UTF-8");
        response.setHeaders(headers);
        return response;
    }
}
