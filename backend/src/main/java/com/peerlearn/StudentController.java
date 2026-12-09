package com.peerlearn;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

import org.mindrot.jbcrypt.BCrypt;

public class StudentController {

    // STUDENT REGISTRATION
    public String registerStudent(
            String fullName,
            String studentId,
            String email,
            String password,
            String teachSkills,
            String learnSkills) {

        Connection con = null;

        try {
            con = DatabaseConnection.getConnection();

            if (con == null) {
                return "Database connection failed!";
            }

            con.setAutoCommit(false);

            String hashedPassword = BCrypt.hashpw(
                password, BCrypt.gensalt()
            );

            String studentQuery =
                "INSERT INTO students (full_name, student_id, email, password) VALUES (?, ?, ?, ?)";

            int generatedId;

            try (PreparedStatement ps = con.prepareStatement(
                    studentQuery, PreparedStatement.RETURN_GENERATED_KEYS)) {

                ps.setString(1, fullName);
                ps.setString(2, studentId);
                ps.setString(3, email);
                ps.setString(4, hashedPassword);

                ps.executeUpdate();

                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        generatedId = rs.getInt(1);
                    } else {
                        throw new Exception("Student ID generation failed.");
                    }
                }
            }

            String skillQuery =
                "INSERT INTO skills (student_id, teach_skills, learn_skills) VALUES (?, ?, ?)";

            try (PreparedStatement ps = con.prepareStatement(skillQuery)) {

                ps.setInt(1, generatedId);
                ps.setString(2, teachSkills);
                ps.setString(3, learnSkills);

                ps.executeUpdate();
            }

            con.commit();

            return "Registration Successful!";

        } catch (Exception e) {

            try {
                if (con != null) con.rollback();
            } catch (Exception rollbackError) {
                rollbackError.printStackTrace();
            }

            e.printStackTrace();
            return "Registration Failed! Check your details.";

        } finally {

            try {
                if (con != null) {
                    con.setAutoCommit(true);
                    con.close();
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }
    // STUDENT LOGIN
public boolean loginStudent(String email, String password) {

    String query = "SELECT password FROM students WHERE email = ?";

    try (Connection con = DatabaseConnection.getConnection();
         PreparedStatement ps = con.prepareStatement(query)) {

        if (con == null) {
            return false;
        }

        ps.setString(1, email);

        try (ResultSet rs = ps.executeQuery()) {

            if (rs.next()) {

                String storedPassword = rs.getString("password");

                return BCrypt.checkpw(password, storedPassword);
            }
        }

    } catch (Exception e) {
        e.printStackTrace();
    }

    return false;
}


    // GET STUDENT PROFILE
    public String getStudentProfile(String email) {

        String query =
            "SELECT s.full_name, s.student_id, s.email, " +
            "sk.teach_skills, sk.learn_skills " +
            "FROM students s " +
            "LEFT JOIN skills sk ON s.id = sk.student_id " +
            "WHERE s.email = ?";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(query)) {

            ps.setString(1, email);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {

                    return "{"
                        + "\"name\":\"" + escape(rs.getString("full_name")) + "\","
                        + "\"studentId\":\"" + escape(rs.getString("student_id")) + "\","
                        + "\"email\":\"" + escape(rs.getString("email")) + "\","
                        + "\"teachSkills\":\"" + escape(rs.getString("teach_skills")) + "\","
                        + "\"learnSkills\":\"" + escape(rs.getString("learn_skills")) + "\""
                        + "}";
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return null;
    }


    // JSON TEXT ESCAPING
    private String escape(String value) {

        if (value == null) {
            return "";
        }

        return value.replace("\\", "\\\\")
                    .replace("\"", "\\\"")
                    .replace("\n", "\\n")
                    .replace("\r", "\\r");
    }

// ======================================
// CREATE LEARNING REQUEST
// ======================================

public String createLearningRequest(
        String senderEmail,
        String receiverEmail,
        String skill) {

    String findStudent =
        "SELECT id FROM students WHERE email = ?";

    String insertRequest =
        "INSERT INTO learning_requests " +
        "(sender_id, receiver_id, skill, status) " +
        "VALUES (?, ?, ?, 'PENDING')";

    try (Connection con = DatabaseConnection.getConnection()) {

        if (con == null) return "Database connection failed";

        int senderId;
        int receiverId;

        try (PreparedStatement ps = con.prepareStatement(findStudent)) {

            ps.setString(1, senderEmail);

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return "Sender not found";
                senderId = rs.getInt("id");
            }

            ps.setString(1, receiverEmail);

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return "Receiver not found";
                receiverId = rs.getInt("id");
            }
        }

        if (senderId == receiverId) {
            return "You cannot send a request to yourself";
        }

        try (PreparedStatement ps = con.prepareStatement(insertRequest)) {

            ps.setInt(1, senderId);
            ps.setInt(2, receiverId);
            ps.setString(3, skill);

            ps.executeUpdate();
        }

        return "Request sent successfully!";

    } catch (Exception e) {
        e.printStackTrace();
        return "Failed to send request";
    }
}


// ======================================
// GET SENT AND RECEIVED REQUESTS
// ======================================

public String getLearningRequests(String email, boolean received) {

    String query =
        "SELECT lr.id, lr.skill, lr.status, " +
        "s.full_name AS sender_name, " +
        "r.full_name AS receiver_name " +
        "FROM learning_requests lr " +
        "JOIN students s ON lr.sender_id = s.id " +
        "JOIN students r ON lr.receiver_id = r.id " +
        (received
            ? "WHERE r.email = ? "
            : "WHERE s.email = ?");

    try (Connection con = DatabaseConnection.getConnection();
         PreparedStatement ps = con.prepareStatement(query)) {

        if (con == null) return "[]";

        ps.setString(1, email);

        try (ResultSet rs = ps.executeQuery()) {

            StringBuilder json = new StringBuilder("[");
            boolean first = true;

            while (rs.next()) {

                if (!first) json.append(",");
                first = false;

                json.append("{")
                    .append("\"id\":").append(rs.getInt("id")).append(",")
                    .append("\"skill\":\"").append(escape(rs.getString("skill"))).append("\",")
                    .append("\"status\":\"").append(escape(rs.getString("status"))).append("\",")
                    .append("\"sender\":\"").append(escape(rs.getString("sender_name"))).append("\",")
                    .append("\"receiver\":\"").append(escape(rs.getString("receiver_name"))).append("\"")
                    .append("}");
            }

            json.append("]");
            return json.toString();
        }

    } catch (Exception e) {
        e.printStackTrace();
        return "[]";
    }
}


// ======================================
// ACCEPT OR REJECT REQUEST
// ======================================

public String updateLearningRequest(
        int requestId,
        String email,
        String status) {

    if (!status.equals("ACCEPTED") && !status.equals("REJECTED")) {
        return "Invalid request status";
    }

    String query =
        "UPDATE learning_requests lr " +
        "JOIN students s ON lr.receiver_id = s.id " +
        "SET lr.status = ? " +
        "WHERE lr.id = ? AND s.email = ? AND lr.status = 'PENDING'";

    try (Connection con = DatabaseConnection.getConnection();
         PreparedStatement ps = con.prepareStatement(query)) {

        if (con == null) return "Database connection failed";

        ps.setString(1, status);
        ps.setInt(2, requestId);
        ps.setString(3, email);

        int rows = ps.executeUpdate();

        if (rows > 0) {
            return "Request " + status.toLowerCase() + " successfully!";
        }

        return "Request not found or already updated";

    } catch (Exception e) {
        e.printStackTrace();
        return "Failed to update request";
    }
}
// ======================================
// SEARCH STUDENTS BY TEACHING SKILL
// ======================================

public String searchStudentsBySkill(String skill, String currentEmail) {

    String query =
        "SELECT s.full_name, s.email, sk.teach_skills " +
        "FROM students s " +
        "JOIN skills sk ON s.id = sk.student_id " +
        "WHERE LOWER(sk.teach_skills) LIKE LOWER(?) " +
        "AND s.email <> ?";

    try (Connection con = DatabaseConnection.getConnection()) {

        if (con == null) {
            return "[]";
        }

        try (PreparedStatement ps = con.prepareStatement(query)) {

            ps.setString(1, "%" + skill.trim() + "%");
            ps.setString(2, currentEmail);

            try (ResultSet rs = ps.executeQuery()) {

                StringBuilder json = new StringBuilder("[");
                boolean first = true;

                while (rs.next()) {

                    if (!first) {
                        json.append(",");
                    }

                    first = false;

                    json.append("{")
                        .append("\"name\":\"")
                        .append(escape(rs.getString("full_name")))
                        .append("\",")
                        .append("\"email\":\"")
                        .append(escape(rs.getString("email")))
                        .append("\",")
                        .append("\"teachSkills\":\"")
                        .append(escape(rs.getString("teach_skills")))
                        .append("\"")
                        .append("}");
                }

                json.append("]");

                return json.toString();
            }
        }

    } catch (Exception e) {
        e.printStackTrace();
    }

    return "[]";
}
}