package careconnect;

import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.HashMap;
import java.util.Map;
import java.math.BigDecimal;

public class CareConnectServer {

    // DATABASE DETAILS
	private static final String DB_URL =
	        System.getenv("DB_URL");



private static final String DB_USERNAME =
        System.getenv("DB_USERNAME");

    // Replace this placeholder with your existing MySQL password.
private static final String DB_PASSWORD =
System.getenv("DB_PASSWORD");

    // WEBSITE FOLDER
    private static final Path WEBSITE_FOLDER = Path.of(
        "C:/Users/yasha/OneDrive/Documents/OldAgeHomePortal"
    ).toAbsolutePath().normalize();

    public static void main(String[] args) throws IOException {

        testDatabaseConnection();

        HttpServer server = HttpServer.create(
            new InetSocketAddress(8080), 0
        );

        server.createContext("/", exchange -> {

            // CORS CONFIGURATION
           String origin = exchange.getRequestHeaders().getFirst("Origin");

if ("https://tejaswinij2006.github.io".equals(origin)
        || "https://careconnect-donation.pages.dev".equals(origin)) {
    exchange.getResponseHeaders().set(
        "Access-Control-Allow-Origin", origin
    );
}

exchange.getResponseHeaders().set("Vary", "Origin");
            exchange.getResponseHeaders().set(
                "Access-Control-Allow-Methods",
                "GET, POST, OPTIONS"
            );

            exchange.getResponseHeaders().set(
                "Access-Control-Allow-Headers",
                "Content-Type"
            );

            exchange.getResponseHeaders().set(
                "Vary", "Origin"
            );

            // Handle browser preflight requests
            if (exchange.getRequestMethod().equals("OPTIONS")) {
                exchange.sendResponseHeaders(204, -1);
                exchange.close();
                return;
            }

            String requestPath =
                exchange.getRequestURI().getPath();

            String method = exchange.getRequestMethod();

            System.out.println(
                "REQUEST: " + method + " " + requestPath
            );

            try {

                // REGISTER VOLUNTEER ACCOUNT
                if (requestPath.equals("/register")
                        && method.equals("POST")) {

                    Map<String, String> data =
                        readFormData(exchange);

                    String name = data.getOrDefault("name", "").trim();
                    String email = data.getOrDefault("email", "").trim();
                    String phone = data.getOrDefault("phone", "").trim();
                    String password =
                        data.getOrDefault("password", "");

                    if (name.isBlank() || email.isBlank()
                            || phone.isBlank() || password.isBlank()) {

                        sendResponse(exchange, 400,
                            "Please fill all required fields.");
                        return;
                    }

                    String sql =
                        "INSERT INTO users " +
                        "(full_name, email, password, phone, role) " +
                        "VALUES (?, ?, ?, ?, 'VOLUNTEER')";

                    try (Connection connection = getConnection();
                         PreparedStatement statement =
                            connection.prepareStatement(sql)) {

                        statement.setString(1, name);
                        statement.setString(2, email);
                        statement.setString(3, password);
                        statement.setString(4, phone);

                        statement.executeUpdate();
                    }

                    sendResponse(exchange, 200,
                        "Volunteer account created successfully!");
                    return;
                }

                // LOGIN
                if (requestPath.equals("/login")
                        && method.equals("POST")) {

                    Map<String, String> data =
                        readFormData(exchange);

                    String email =
                        data.getOrDefault("email", "").trim();

                    String password =
                        data.getOrDefault("password", "");

                    String role =
                        data.getOrDefault("role", "").trim()
                            .toUpperCase();

                    if (email.isBlank() || password.isBlank()
                            || role.isBlank()) {

                        sendResponse(exchange, 400,
                            "Please enter all login details.");
                        return;
                    }

                    String sql =
                        "SELECT user_id, full_name, email, role " +
                        "FROM users WHERE email=? AND password=? AND role=?";

                    try (Connection connection = getConnection();
                         PreparedStatement statement =
                            connection.prepareStatement(sql)) {

                        statement.setString(1, email);
                        statement.setString(2, password);
                        statement.setString(3, role);

                        try (ResultSet result =
                                statement.executeQuery()) {

                            if (result.next()) {

                                String json = "{"
                                    + "\"success\":true,"
                                    + "\"user_id\":"
                                    + result.getInt("user_id") + ","
                                    + "\"full_name\":\""
                                    + jsonEscape(result.getString("full_name"))
                                    + "\","
                                    + "\"email\":\""
                                    + jsonEscape(result.getString("email"))
                                    + "\","
                                    + "\"role\":\""
                                    + jsonEscape(result.getString("role"))
                                    + "\""
                                    + "}";

                                sendJson(exchange, 200, json);

                            } else {

                                sendJson(exchange, 401,
                                    "{\"success\":false,"
                                    + "\"message\":\"Invalid email, "
                                    + "password or role.\"}");
                            }
                        }
                    }

                    return;
                }

                // ACTIVITY PARTICIPATION REGISTRATION
                if (requestPath.equals("/activity-register")
                        && method.equals("POST")) {

                    Map<String, String> data =
                        readFormData(exchange);

                    String idValue =
                        data.getOrDefault("activity_id", "");

                    if (idValue.isBlank()) {
                        sendResponse(exchange, 400,
                            "Activity ID is missing.");
                        return;
                    }

                    int activityId = Integer.parseInt(idValue);

                    String role =
                        data.getOrDefault("role", "Resident");

                    if (!role.equalsIgnoreCase("Resident")
                            && !role.equalsIgnoreCase("Volunteer")) {

                        sendResponse(exchange, 400,
                            "Invalid registration role.");
                        return;
                    }

                    String message =
                        data.getOrDefault("message", "");

                    String userIdValue =
                        data.getOrDefault("user_id", "");

                    try (Connection connection = getConnection()) {

                        // Check whether the activity exists.
                        try (PreparedStatement check =
                                connection.prepareStatement(
                                    "SELECT activity_id FROM activities "
                                    + "WHERE activity_id=?")) {

                            check.setInt(1, activityId);

                            try (ResultSet result =
                                    check.executeQuery()) {

                                if (!result.next()) {
                                    sendResponse(exchange, 404,
                                        "Activity not found.");
                                    return;
                                }
                            }
                        }

                        String sql =
                            "INSERT INTO registrations "
                            + "(activity_id, user_id, status, role, message) "
                            + "VALUES (?, ?, ?, ?, ?)";

                        try (PreparedStatement statement =
                                connection.prepareStatement(sql)) {

                            statement.setInt(1, activityId);

                            if (userIdValue.isBlank()) {
                                statement.setNull(2,
                                    java.sql.Types.INTEGER);
                            } else {
                                statement.setInt(2,
                                    Integer.parseInt(userIdValue));
                            }

                            statement.setString(3, "REGISTERED");
                            statement.setString(4, role);
                            statement.setString(5, message);

                            statement.executeUpdate();
                        }
                    }

                    sendResponse(exchange, 200,
                        "Activity registration submitted successfully!");
                    return;
                }

                // VOLUNTEER ACTIVITY REGISTRATION
                if (requestPath.equals("/volunteer-register")
                        && method.equals("POST")) {

                    Map<String, String> data =
                        readFormData(exchange);

                    String name =
                        data.getOrDefault("name", "").trim();

                    String email =
                        data.getOrDefault("email", "").trim();

                    String activity =
                        data.getOrDefault("activity", "").trim();

                    if (activity.isBlank()) {
                        sendResponse(exchange, 400,
                            "Please select an activity.");
                        return;
                    }

                    try (Connection connection = getConnection()) {

                        int activityId;

                        try (PreparedStatement find =
                                connection.prepareStatement(
                                    "SELECT activity_id FROM activities "
                                    + "WHERE title=?")) {

                            find.setString(1, activity);

                            try (ResultSet result =
                                    find.executeQuery()) {

                                if (!result.next()) {
                                    sendResponse(exchange, 404,
                                        "Selected activity not found.");
                                    return;
                                }

                                activityId =
                                    result.getInt("activity_id");
                            }
                        }

                        Integer userId = null;

                        if (!email.isBlank()) {
                            try (PreparedStatement findUser =
                                    connection.prepareStatement(
                                        "SELECT user_id FROM users "
                                        + "WHERE email=?")) {

                                findUser.setString(1, email);

                                try (ResultSet result =
                                        findUser.executeQuery()) {

                                    if (result.next()) {
                                        userId =
                                            result.getInt("user_id");
                                    }
                                }
                            }
                        }

                        String message =
                            "Volunteer Name: " + name
                            + " | Email: " + email;

                        String sql =
                            "INSERT INTO registrations "
                            + "(activity_id, user_id, status, role, message) "
                            + "VALUES (?, ?, ?, ?, ?)";

                        try (PreparedStatement statement =
                                connection.prepareStatement(sql)) {

                            statement.setInt(1, activityId);

                            if (userId == null) {
                                statement.setNull(2,
                                    java.sql.Types.INTEGER);
                            } else {
                                statement.setInt(2, userId);
                            }

                            statement.setString(3, "REGISTERED");
                            statement.setString(4, "Volunteer");
                            statement.setString(5, message);

                            statement.executeUpdate();
                        }
                    }

                    sendResponse(exchange, 200,
                        "Volunteer registration submitted successfully!");
                    return;
                }

                // ADD ACTIVITY TO MYSQL
                if (requestPath.equals("/add-activity")
                        && method.equals("POST")) {

                    Map<String, String> data =
                        readFormData(exchange);

                    String sql =
                        "INSERT INTO activities "
                        + "(title, category, activity_date, activity_time, "
                        + "location, description) "
                        + "VALUES (?, ?, ?, ?, ?, ?)";

                    try (Connection connection = getConnection();
                         PreparedStatement statement =
                            connection.prepareStatement(sql)) {

                        statement.setString(1,
                            data.getOrDefault("activityName", ""));
                        statement.setString(2,
                            data.getOrDefault("category", ""));
                        statement.setString(3,
                            data.getOrDefault("date", ""));
                        statement.setString(4,
                            data.getOrDefault("time", ""));
                        statement.setString(5,
                            data.getOrDefault("location", ""));
                        statement.setString(6,
                            data.getOrDefault("description", ""));

                        statement.executeUpdate();
                    }

                    sendResponse(exchange, 200,
                        "Activity added successfully!");
                    return;
                }

                // UPDATE ACTIVITY
                if (requestPath.equals("/update-activity")
                        && method.equals("POST")) {

                    Map<String, String> data =
                        readFormData(exchange);

                    String sql =
                        "UPDATE activities SET title=?, category=?, "
                        + "activity_date=?, activity_time=?, location=?, "
                        + "description=? WHERE activity_id=?";

                    try (Connection connection = getConnection();
                         PreparedStatement statement =
                            connection.prepareStatement(sql)) {

                        statement.setString(1,
                            data.getOrDefault("activityName", ""));
                        statement.setString(2,
                            data.getOrDefault("category", ""));
                        statement.setString(3,
                            data.getOrDefault("date", ""));
                        statement.setString(4,
                            data.getOrDefault("time", ""));
                        statement.setString(5,
                            data.getOrDefault("location", ""));
                        statement.setString(6,
                            data.getOrDefault("description", ""));
                        statement.setInt(7,
                            Integer.parseInt(
                                data.getOrDefault("id", "0")));

                        int updated = statement.executeUpdate();

                        if (updated > 0) {
                            sendResponse(exchange, 200,
                                "Activity updated successfully!");
                        } else {
                            sendResponse(exchange, 404,
                                "Activity not found!");
                        }
                    }

                    return;
                }

                // DELETE ACTIVITY
                if (requestPath.equals("/delete-activity")
                        && method.equals("POST")) {

                    Map<String, String> data =
                        readFormData(exchange);

                    int activityId = Integer.parseInt(
                        data.getOrDefault("id", "0")
                    );

                    try (Connection connection = getConnection()) {

                        try (PreparedStatement check =
                                connection.prepareStatement(
                                    "SELECT COUNT(*) FROM registrations "
                                    + "WHERE activity_id=?")) {

                            check.setInt(1, activityId);

                            try (ResultSet result =
                                    check.executeQuery()) {

                                if (result.next()
                                        && result.getInt(1) > 0) {

                                    sendResponse(exchange, 409,
                                        "This activity has registrations. "
                                        + "It cannot be deleted.");
                                    return;
                                }
                            }
                        }

                        try (PreparedStatement statement =
                                connection.prepareStatement(
                                    "DELETE FROM activities "
                                    + "WHERE activity_id=?")) {

                            statement.setInt(1, activityId);

                            int deleted = statement.executeUpdate();

                            if (deleted > 0) {
                                sendResponse(exchange, 200,
                                    "Activity deleted successfully!");
                            } else {
                                sendResponse(exchange, 404,
                                    "Activity not found!");
                            }
                        }
                    }

                    return;
                }

             // FETCH ACTIVITIES FROM MYSQL
                if (requestPath.equals("/activities")
                        && method.equals("GET")) {

                    StringBuilder json = new StringBuilder("[");
                    boolean first = true;

                    String sql =
                        "SELECT activity_id, title, category, "
                        + "activity_date, activity_time, location, "
                        + "description, image_path "
                        + "FROM activities ORDER BY activity_id DESC";

                    try (Connection connection = getConnection();
                         PreparedStatement statement =
                            connection.prepareStatement(sql);
                         ResultSet result = statement.executeQuery()) {

                        while (result.next()) {

                            if (!first) {
                                json.append(",");
                            }

                            json.append("{");

                            json.append("\"activity_id\":")
                                .append(result.getInt("activity_id"))
                                .append(",");

                            appendJsonField(json, "title",
                                result.getString("title"));
                            json.append(",");

                            appendJsonField(json, "category",
                                result.getString("category"));
                            json.append(",");

                            appendJsonField(json, "activity_date",
                                result.getString("activity_date"));
                            json.append(",");

                            appendJsonField(json, "activity_time",
                                result.getString("activity_time"));
                            json.append(",");

                            appendJsonField(json, "location",
                                result.getString("location"));
                            json.append(",");

                            appendJsonField(json, "description",
                                result.getString("description"));
                            json.append(",");

                            appendJsonField(json, "image_path",
                                result.getString("image_path"));

                            json.append("}");

                            first = false;
                        }
                    }

                    json.append("]");

                    sendJson(exchange, 200, json.toString());
                    return;
                }

             // ADD ANNOUNCEMENT TO DATABASE
             if (requestPath.equals("/add-announcement")
                     && method.equals("POST")) {

                 Map<String, String> data = readFormData(exchange);

                 String title = data.getOrDefault("title", "").trim();
                 String date = data.getOrDefault("date", "").trim();
                 String description =
                     data.getOrDefault("description", "").trim();

                 if (title.isEmpty() || date.isEmpty()
                         || description.isEmpty()) {
                     sendResponse(exchange, 400,
                         "Please fill all announcement fields.");
                     return;
                 }

                 String sql = "INSERT INTO announcements "
                     + "(title, announcement_date, description) "
                     + "VALUES (?, ?, ?)";

                 try (Connection connection = getConnection();
                      PreparedStatement statement =
                          connection.prepareStatement(sql)) {

                     statement.setString(1, title);
                     statement.setString(2, date);
                     statement.setString(3, description);

                     statement.executeUpdate();

                     sendResponse(exchange, 200,
                         "Announcement published successfully!");
                 }

                 return;
             }

             // FETCH ANNOUNCEMENTS FROM DATABASE
             if (requestPath.equals("/announcements")
                     && method.equals("GET")) {

                 StringBuilder json = new StringBuilder("[");
                 boolean first = true;

                 String sql =
                     "SELECT announcement_id, title, "
                     + "announcement_date, description "
                     + "FROM announcements "
                     + "ORDER BY announcement_id DESC";

                 try (Connection connection = getConnection();
                      PreparedStatement statement =
                          connection.prepareStatement(sql);
                      ResultSet result = statement.executeQuery()) {

                     while (result.next()) {

                         if (!first) {
                             json.append(",");
                         }

                         json.append("{");

                         json.append("\"announcement_id\":")
                             .append(result.getInt("announcement_id"))
                             .append(",");

                         appendJsonField(json, "title",
                             result.getString("title"));
                         json.append(",");

                         appendJsonField(json, "announcement_date",
                             result.getString("announcement_date"));
                         json.append(",");

                         appendJsonField(json, "description",
                             result.getString("description"));

                         json.append("}");

                         first = false;
                     }
                 }

                 json.append("]");

                 sendJson(exchange, 200, json.toString());
                 return;
             }


                // FETCH REGISTRATIONS FROM MYSQL
                if (requestPath.equals("/registrations")
                        && method.equals("GET")) {

                    StringBuilder json = new StringBuilder("[");
                    boolean first = true;

                    String sql =
                        "SELECT r.registration_id, r.activity_id, "
                        + "r.user_id, r.role, r.status, r.message, "
                        + "r.registered_at, a.title AS activity_title, "
                        + "a.activity_date, a.activity_time, a.location, "
                        + "u.full_name, u.email "
                        + "FROM registrations r "
                        + "LEFT JOIN activities a "
                        + "ON r.activity_id = a.activity_id "
                        + "LEFT JOIN users u "
                        + "ON r.user_id = u.user_id "
                        + "ORDER BY r.registration_id DESC";

                    try (Connection connection = getConnection();
                         PreparedStatement statement =
                            connection.prepareStatement(sql);
                         ResultSet result = statement.executeQuery()) {

                        while (result.next()) {

                            if (!first) {
                                json.append(",");
                            }

                            json.append("{");

                            json.append("\"registration_id\":")
                                .append(result.getInt("registration_id"))
                                .append(",");

                            json.append("\"activity_id\":")
                                .append(result.getInt("activity_id"))
                                .append(",");

                            int userId = result.getInt("user_id");

                            if (result.wasNull()) {
                                json.append("\"user_id\":null,");
                            } else {
                                json.append("\"user_id\":")
                                    .append(userId).append(",");
                            }

                            appendJsonField(json, "activity_title",
                                result.getString("activity_title"));
                            json.append(",");

                            appendJsonField(json, "activity_date",
                                result.getString("activity_date"));
                            json.append(",");

                            appendJsonField(json, "activity_time",
                                result.getString("activity_time"));
                            json.append(",");

                            appendJsonField(json, "location",
                                result.getString("location"));
                            json.append(",");

                            appendJsonField(json, "role",
                                result.getString("role"));
                            json.append(",");

                            appendJsonField(json, "status",
                                result.getString("status"));
                            json.append(",");

                            appendJsonField(json, "message",
                                result.getString("message"));
                            json.append(",");

                            appendJsonField(json, "registered_at",
                                result.getString("registered_at"));
                            json.append(",");

                            appendJsonField(json, "full_name",
                                result.getString("full_name"));
                            json.append(",");

                            appendJsonField(json, "email",
                                result.getString("email"));

                            json.append("}");

                            first = false;
                        }
                    }

                    json.append("]");

                    sendJson(exchange, 200, json.toString());
                    return;
                }
             // SAVE DEMO DONATION TO MYSQL
                if (requestPath.equals("/save-demo-donation")
                        && method.equals("POST")) {

                    Map<String, String> data = readFormData(exchange);

                    String amountValue = data.getOrDefault("amount", "").trim();
                    String paymentMethod =
                        data.getOrDefault("payment_method", "").trim();
                    String transactionId =
                        data.getOrDefault("transaction_id", "").trim();

                    if (amountValue.isBlank()
                            || paymentMethod.isBlank()
                            || transactionId.isBlank()) {

                        sendJson(exchange, 400,
                            "{\"success\":false,\"message\":\"Missing donation details.\"}");
                        return;
                    }

                    if (!paymentMethod.equals("UPI")
                            && !paymentMethod.equals("Net Banking")) {

                        sendJson(exchange, 400,
                            "{\"success\":false,\"message\":\"Invalid payment method.\"}");
                        return;
                    }

                    if (!transactionId.startsWith("CC-DEMO-")
                            || transactionId.length() > 100) {

                        sendJson(exchange, 400,
                            "{\"success\":false,\"message\":\"Invalid demo transaction ID.\"}");
                        return;
                    }

                    BigDecimal amount;

                    try {
                        amount = new BigDecimal(amountValue);

                        if (amount.compareTo(BigDecimal.ZERO) <= 0
                                || amount.compareTo(new BigDecimal("99999999.99")) > 0
                                || amount.scale() > 2) {

                            sendJson(exchange, 400,
                                "{\"success\":false,\"message\":\"Invalid amount.\"}");
                            return;
                        }

                    } catch (NumberFormatException e) {

                        sendJson(exchange, 400,
                            "{\"success\":false,\"message\":\"Invalid amount.\"}");
                        return;
                    }

                    String sql =
                        "INSERT INTO donations "
                        + "(organization, amount, payment_method, "
                        + "transaction_id, payment_status) "
                        + "VALUES (?, ?, ?, ?, ?)";

                    try (Connection connection = getConnection();
                         PreparedStatement statement =
                             connection.prepareStatement(sql)) {

                        statement.setString(1,
                            "Saanidhya Senior Living Old Age Home");

                        statement.setBigDecimal(2, amount);
                        statement.setString(3, paymentMethod);
                        statement.setString(4, transactionId);
                        statement.setString(5, "DEMO_SUCCESS");

                        statement.executeUpdate();
                    }

                    sendJson(exchange, 200,
                        "{\"success\":true,"
                        + "\"message\":\"Demo donation saved successfully.\"}");

                    return;
                }
            // SERVE WEBSITE PAGES, CSS AND JAVASCRIPT
            String fileName = requestPath;

            if (fileName.equals("/")) {
                fileName = "/index.html";
            }

            Path filePath = WEBSITE_FOLDER
                .resolve(fileName.substring(1))
                .normalize();

            if (filePath.startsWith(WEBSITE_FOLDER)
                    && Files.exists(filePath)
                    && !Files.isDirectory(filePath)) {

                byte[] response = Files.readAllBytes(filePath);

                String contentType = "text/plain";

                if (fileName.endsWith(".html")) {
                    contentType = "text/html";
                } else if (fileName.endsWith(".css")) {
                    contentType = "text/css";
                } else if (fileName.endsWith(".js")) {
                    contentType = "application/javascript";
                } else if (fileName.endsWith(".png")) {
                    contentType = "image/png";
                } else if (fileName.endsWith(".jpg")
                        || fileName.endsWith(".jpeg")) {
                    contentType = "image/jpeg";
                } else if (fileName.endsWith(".webp")) {
                    contentType = "image/webp";
                } else if (fileName.endsWith(".svg")) {
                    contentType = "image/svg+xml";
                } else if (fileName.endsWith(".ico")) {
                    contentType = "image/x-icon";
                }

                exchange.getResponseHeaders().set(
                    "Content-Type", contentType
                );

                exchange.sendResponseHeaders(200, response.length);
                exchange.getResponseBody().write(response);
                exchange.close();

            } else {
                sendResponse(exchange, 404, "Page not found.");
            }

        } 
        catch (Exception e){
            e.printStackTrace();

            try {
                sendResponse(exchange, 500,
                    "Server error: " + e.getMessage());
            } catch (IOException ignored) {
                exchange.close();
            }
        }
    });

    server.start();

    System.out.println(
        "Care Connect server running at http://localhost:8080"
    );
}
//DATABASE CONNECTION
public static Connection getConnection() throws Exception {

    Class.forName("com.mysql.cj.jdbc.Driver");

    return DriverManager.getConnection(
        DB_URL, DB_USERNAME, DB_PASSWORD
    );
}

// TEST DATABASE CONNECTION
public static void testDatabaseConnection() {

    try (Connection connection = getConnection()) {

        System.out.println(
            "MySQL database connected successfully!"
        );

    } catch (Exception e) {

        System.out.println(
            "Database connection failed: " + e.getMessage()
        );
    }
}

// READ FORM DATA
private static Map<String, String> readFormData(
        HttpExchange exchange) throws IOException {

    String body = new String(
        exchange.getRequestBody().readAllBytes(),
        StandardCharsets.UTF_8
    );

    Map<String, String> data = new HashMap<>();

    if (!body.isBlank()) {

        String[] pairs = body.split("&");

        for (String pair : pairs) {

            String[] parts = pair.split("=", 2);

            String key = URLDecoder.decode(
                parts[0], StandardCharsets.UTF_8
            );

            String value = "";

            if (parts.length > 1) {
                value = URLDecoder.decode(
                    parts[1], StandardCharsets.UTF_8
                );
            }

            data.put(key, value);
        }
    }

    return data;
}

// APPEND JSON FIELD
private static void appendJsonField(
        StringBuilder json, String key, String value) {

    json.append("\"")
        .append(jsonEscape(key))
        .append("\":");

    if (value == null) {
        json.append("null");
    } else {
        json.append("\"")
            .append(jsonEscape(value))
            .append("\"");
    }
}

// ESCAPE JSON TEXT
private static String jsonEscape(String value) {

    if (value == null) {
        return "";
    }

    return value
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")
        .replace("\b", "\\b")
        .replace("\f", "\\f")
        .replace("\n", "\\n")
        .replace("\r", "\\r")
        .replace("\t", "\\t");
}

// SEND JSON RESPONSE
private static void sendJson(
        HttpExchange exchange,
        int statusCode,
        String json) throws IOException {

    byte[] response = json.getBytes(StandardCharsets.UTF_8);

    exchange.getResponseHeaders().set(
        "Content-Type", "application/json; charset=UTF-8"
    );

    exchange.sendResponseHeaders(statusCode, response.length);

    exchange.getResponseBody().write(response);
    exchange.close();
}

// SEND TEXT RESPONSE
private static void sendResponse(
        HttpExchange exchange,
        int statusCode,
        String message) throws IOException {

    byte[] response = message.getBytes(StandardCharsets.UTF_8);

    exchange.getResponseHeaders().set(
        "Content-Type", "text/plain; charset=UTF-8"
    );

    exchange.sendResponseHeaders(statusCode, response.length);

    exchange.getResponseBody().write(response);
    exchange.close();
}
}
