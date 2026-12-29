package com.cityvoice.app.utils;

import java.util.regex.Pattern;

/** Form rules shared by registration, login and profile editing. */
public final class ValidationUtils {
    public static final int MIN_PASSWORD_LENGTH = 8;

    private static final Pattern EMAIL =
            Pattern.compile("[A-Za-z0-9._%+\\-]+@[A-Za-z0-9\\-]+(\\.[A-Za-z0-9\\-]+)+");
    private static final Pattern PHONE = Pattern.compile("\\+?[0-9]{7,15}");

    private ValidationUtils() { }

    public static boolean isValidName(String name) {
        return name.trim().length() >= 2;
    }

    public static boolean isValidEmail(String email) {
        return EMAIL.matcher(email.trim()).matches();
    }

    public static boolean isValidPhone(String phone) {
        return PHONE.matcher(normalizePhone(phone)).matches();
    }

    public static boolean isValidPassword(String password) {
        return password.length() >= MIN_PASSWORD_LENGTH && !password.trim().isEmpty();
    }

    /** Removes spaces, dashes, dots and brackets so that one number is always stored one way. */
    public static String normalizePhone(String phone) {
        return phone.replaceAll("[\\s\\-().]", "");
    }
}
