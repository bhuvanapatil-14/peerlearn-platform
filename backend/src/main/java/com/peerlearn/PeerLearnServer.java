package com.peerlearn;

import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public class PeerLearnServer {
    public static void main(String[] args) throws IOException {
        StudentController controller = new StudentController();

        HttpServer server = HttpServer.create(
            new InetSocketAddress(8080), 0
        );

        // REGISTRATION API
        server.createContext("/api/register", exchange -> {

            setCors(exchange);

            if (exchange.getRequestMethod().equalsIgnoreCase("OPTIONS")) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }

            if (!exchange.getRequestMethod().equalsIgnoreCase("POST")) {
                sendResponse(exchange, 405, "Method not allowed");
                return;
            }

            try {
                String body = new String(
                    exchange.getRequestBody().readAllBytes(),
                    StandardCharsets.UTF_8
                );

                Map<String, String> data = parseData(body);

                String fullName = data.get("full_name");
                String studentId = data.get("student_id");
                String email = data.get("email");
                String password = data.get("password");
                String confirmPassword = data.get("confirm_password");
                String teachSkills = data.get("teach_skills");
                String learnSkills = data.get("learn_skills");

                if (fullName == null || studentId == null ||
                    email == null || password == null ||
                    confirmPassword == null ||
                    !password.equals(confirmPassword)) {

                    sendResponse(exchange, 400,
                        "Please check your details and passwords.");
                    return;
                }

                String result = controller.registerStudent(
                    fullName, studentId, email,
                    password, teachSkills, learnSkills
                );

                if (result.equals("Registration Successful!")) {
                    sendResponse(exchange, 200, result);
                } else {
                    sendResponse(exchange, 400, result);
                }

            } catch (Exception e) {
                e.printStackTrace();
                sendResponse(exchange, 500, "Server error!");
            }
        });


        // PROFILE API
        server.createContext("/api/profile", exchange -> {

            setCors(exchange);

            if (exchange.getRequestMethod().equalsIgnoreCase("OPTIONS")) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }

            if (!exchange.getRequestMethod().equalsIgnoreCase("GET")) {
                sendResponse(exchange, 405, "Method not allowed");
                return;
            }

            try {
                String query = exchange.getRequestURI().getRawQuery();

                Map<String, String> data = parseData(
                    query == null ? "" : query
                );

                String email = data.get("email");

                if (email == null || email.trim().isEmpty()) {
                    sendResponse(exchange, 400, "Email is required.");
                    return;
                }

                String profile = controller.getStudentProfile(email);

                if (profile != null) {
                    sendJsonResponse(exchange, 200, profile);
                } else {
                    sendResponse(exchange, 404, "Student profile not found.");
                }

            } catch (Exception e) {
                e.printStackTrace();
                sendResponse(exchange, 500, "Server error!");
            }
        });
        // STUDENT LOGIN API
server.createContext("/api/login", exchange -> {

    setCors(exchange);

    if (exchange.getRequestMethod().equalsIgnoreCase("OPTIONS")) {
        exchange.sendResponseHeaders(204, -1);
        return;
    }

    if (!exchange.getRequestMethod().equalsIgnoreCase("POST")) {
        sendResponse(exchange, 405, "Method not allowed");
        return;
    }

    try {

        String body = new String(
            exchange.getRequestBody().readAllBytes(),
            StandardCharsets.UTF_8
        );

        Map<String, String> data = parseData(body);

        String email = data.get("email");
        String password = data.get("password");

        if (email == null || password == null) {
            sendResponse(exchange, 400, "Enter email and password.");
            return;
        }

        boolean valid = controller.loginStudent(email, password);

        if (valid) {
            sendResponse(exchange, 200, "Login Successful!");
        } else {
            sendResponse(exchange, 401, "Invalid email or password!");
        }

    } catch (Exception e) {
        e.printStackTrace();
        sendResponse(exchange, 500, "Server error!");
    }
});
// ======================================
// SEND LEARNING REQUEST
// ======================================

server.createContext("/api/request", exchange -> {

    setCors(exchange);

    if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
        sendResponse(exchange, 200, "OK");
        return;
    }

    if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
        sendResponse(exchange, 405, "Method not allowed");
        return;
    }

    Map<String, String> data =
        parseData(new String(exchange.getRequestBody().readAllBytes()));

    String senderEmail = data.get("senderEmail");
    String receiverEmail = data.get("receiverEmail");
    String skill = data.get("skill");

    String result = controller.createLearningRequest(
        senderEmail, receiverEmail, skill
    );

    sendResponse(exchange, 200, result);
});


// ======================================
// GET LEARNING REQUESTS
// ======================================

server.createContext("/api/requests", exchange -> {

    setCors(exchange);

    if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
        sendResponse(exchange, 200, "OK");
        return;
    }

    String query = exchange.getRequestURI().getQuery();
    Map<String, String> data = parseData(query);

    String email = data.get("email");
    boolean received = "received".equals(data.get("type"));

    String result = controller.getLearningRequests(email, received);

    sendJsonResponse(exchange, 200, result);
});


// ======================================
// ACCEPT OR REJECT REQUEST
// ======================================

server.createContext("/api/request/update", exchange -> {

    setCors(exchange);

    if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
        sendResponse(exchange, 200, "OK");
        return;
    }

    if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
        sendResponse(exchange, 405, "Method not allowed");
        return;
    }

    Map<String, String> data =
        parseData(new String(exchange.getRequestBody().readAllBytes()));

    int requestId = Integer.parseInt(data.get("id"));
    String email = data.get("email");
    String status = data.get("status");

    String result = controller.updateLearningRequest(
        requestId, email, status
    );

    sendResponse(exchange, 200, result);
});

        // SEARCH STUDENTS API
server.createContext("/api/students", exchange -> {

    setCors(exchange);

    if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
        sendResponse(exchange, 200, "OK");
        return;
    }

    if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
        sendResponse(exchange, 405, "Method not allowed");
        return;
    }

    Map<String, String> data =
        parseData(exchange.getRequestURI().getRawQuery());

    String skill = data.get("skill");
    String email = data.get("email");

    if (skill == null || email == null) {
        sendJsonResponse(exchange, 400, "[]");
        return;
    }

    String result = controller.searchStudentsBySkill(skill, email);

    sendJsonResponse(exchange, 200, result);
});
        server.start();

        System.out.println("PeerLearn Server Started!");
        System.out.println("Server running at http://localhost:8080");
    }


    // PARSE FORM DATA
    private static Map<String, String> parseData(String body)
            throws IOException {

        Map<String, String> data = new HashMap<>();

        for (String pair : body.split("&")) {

            String[] parts = pair.split("=", 2);

            if (parts.length == 2) {
                data.put(
                    URLDecoder.decode(parts[0], "UTF-8"),
                    URLDecoder.decode(parts[1], "UTF-8")
                );
            }
        }

        return data;
    }


    // CORS SETTINGS
    private static void setCors(HttpExchange exchange) {

        exchange.getResponseHeaders().set(
            "Access-Control-Allow-Origin", "*"
        );

        exchange.getResponseHeaders().set(
            "Access-Control-Allow-Methods", "GET, POST, OPTIONS"
        );

        exchange.getResponseHeaders().set(
            "Access-Control-Allow-Headers", "Content-Type"
        );
    }


    // NORMAL RESPONSE
    private static void sendResponse(
            HttpExchange exchange, int status, String message)
            throws IOException {

        byte[] response = message.getBytes(StandardCharsets.UTF_8);

        exchange.getResponseHeaders().set(
            "Content-Type", "text/plain; charset=UTF-8"
        );

        exchange.sendResponseHeaders(status, response.length);

        try (OutputStream output = exchange.getResponseBody()) {
            output.write(response);
        }
    }


    // JSON RESPONSE
    private static void sendJsonResponse(
            HttpExchange exchange, int status, String json)
            throws IOException {

        byte[] response = json.getBytes(StandardCharsets.UTF_8);

        exchange.getResponseHeaders().set(
            "Content-Type", "application/json; charset=UTF-8"
        );

        exchange.sendResponseHeaders(status, response.length);

        try (OutputStream output = exchange.getResponseBody()) {
            output.write(response);
        }
    }
}