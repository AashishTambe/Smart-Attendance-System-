package com.attendance.util;

import java.util.ArrayList;
import java.util.List;

public final class PasswordValidator {
    private PasswordValidator() {
    }

    public static List<String> validate(String password) {
        List<String> errors = new ArrayList<>();
        if (password == null || password.length() < 8) {
            errors.add("Password must be at least 8 characters long.");
            return errors;
        }
        if (!password.matches("(?s).*?[A-Z].*")) errors.add("Include at least one uppercase letter.");
        if (!password.matches("(?s).*?[a-z].*")) errors.add("Include at least one lowercase letter.");
        if (!password.matches("(?s).*?\\d.*")) errors.add("Include at least one digit.");
        if (!password.matches("(?s).*?[^A-Za-z0-9].*")) errors.add("Include at least one special character.");
        return errors;
    }

    public static boolean isValid(String password) {
        return validate(password).isEmpty();
    }
}
