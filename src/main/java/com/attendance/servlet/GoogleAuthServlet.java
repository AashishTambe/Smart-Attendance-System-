package com.attendance.servlet;

import com.attendance.dao.UserDAO;
import com.attendance.model.User;
import com.attendance.util.ConfigUtil;
import com.attendance.util.PasswordUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@WebServlet("/auth/google")
public class GoogleAuthServlet extends HttpServlet {
    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5)).build();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        String clientId = ConfigUtil.getGoogleClientId();
        String credential = req.getParameter("credential");
        if (clientId.isBlank() || credential == null || credential.isBlank()) {
            res.sendRedirect(req.getContextPath() + "/login?error=google");
            return;
        }
        try {
            String tokenInfo = verifyToken(credential);
            if (tokenInfo == null || !clientId.equals(jsonString(tokenInfo, "aud"))
                    || !"true".equalsIgnoreCase(jsonValue(tokenInfo, "email_verified"))) {
                res.sendRedirect(req.getContextPath() + "/login?error=google");
                return;
            }
            String email = jsonString(tokenInfo, "email");
            String googleId = jsonString(tokenInfo, "sub");
            if (email == null || googleId == null) {
                res.sendRedirect(req.getContextPath() + "/login?error=google");
                return;
            }
            UserDAO dao = new UserDAO();
            User user = dao.findByEmail(email.toLowerCase());
            if (user != null) {
                if (!"ACTIVE".equals(user.getStatus())) {
                    res.sendRedirect(req.getContextPath() + "/login?error=google");
                    return;
                }
                user = dao.setGoogleIdentity(user, googleId);
            } else {
                user = dao.createGoogleStudentAccount(email.toLowerCase(), googleId, randomPasswordHash());
            }
            if (user == null) {
                res.sendRedirect(req.getContextPath() + "/login?error=google");
                return;
            }
            HttpSession session = req.getSession();
            req.changeSessionId();
            session.setAttribute("loggedUser", user);
            session.setAttribute("role", user.getRole());
            session.setMaxInactiveInterval(30 * 60);
            res.sendRedirect(req.getContextPath() + dashboardFor(user));
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new ServletException("Google token verification was interrupted", exception);
        } catch (Exception exception) {
            throw new ServletException("Google authentication failed", exception);
        }
    }

    private String verifyToken(String credential) throws IOException, InterruptedException {
        String uri = "https://oauth2.googleapis.com/tokeninfo?id_token="
                + URLEncoder.encode(credential, StandardCharsets.UTF_8);
        HttpRequest request = HttpRequest.newBuilder(URI.create(uri))
                .timeout(Duration.ofSeconds(10)).GET().build();
        HttpResponse<String> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
        return response.statusCode() == 200 ? response.body() : null;
    }

    private String jsonString(String json, String key) {
        String value = jsonValue(json, key);
        return value == null ? null : value;
    }

    private String jsonValue(String json, String key) {
        Pattern field = Pattern.compile("\"" + Pattern.quote(key)
                + "\"\\s*:\\s*(?:\"((?:\\\\.|[^\"\\\\])*)\"|(true|false|null))");
        Matcher matcher = field.matcher(json);
        if (!matcher.find()) return null;
        if (matcher.group(1) == null) return matcher.group(2);
        return matcher.group(1).replace("\\\"", "\"").replace("\\\\", "\\")
                .replace("\\n", "\n").replace("\\r", "\r").replace("\\t", "\t");
    }

    private String randomPasswordHash() {
        byte[] random = new byte[32];
        new SecureRandom().nextBytes(random);
        return PasswordUtil.hashPassword(Base64.getUrlEncoder().withoutPadding().encodeToString(random));
    }

    private String dashboardFor(User user) {
        switch (user.getRole()) {
            case "ADMIN": return "/admin/dashboard";
            case "FACULTY": return "/faculty/dashboard";
            case "CLASS_TEACHER": return "/class-teacher/dashboard";
            case "STUDENT": return "/student/dashboard";
            default: throw new IllegalStateException("Unsupported user role: " + user.getRole());
        }
    }
}
