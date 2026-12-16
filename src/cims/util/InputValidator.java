package cims.util;

/** Shared checks for required values. Every method throws IllegalArgumentException for bad data. */
public final class InputValidator {

    private InputValidator() {
        // Only static methods, so no object is ever needed.
    }

    /** Returns the text without surrounding spaces, or throws if it is missing or blank. */
    public static String requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be empty");
        }
        return value.trim();
    }

    /** Throws if a required object is missing. */
    public static void requirePresent(Object value, String fieldName) {
        if (value == null) {
            throw new IllegalArgumentException(fieldName + " must not be empty");
        }
    }

    /** Returns the trimmed email, or throws if it does not look like name@domain.ending. */
    public static String requireEmail(String value) {
        String email = requireText(value, "Email");
        if (!email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            throw new IllegalArgumentException("Email is not valid: " + email);
        }
        return email;
    }

    /** Returns the trimmed address, or throws if it is not four numbers from 0 to 255 (IPv4). */
    public static String requireIpAddress(String value) {
        String address = requireText(value, "IP address");
        String[] parts = address.split("\\.", -1);
        boolean valid = parts.length == 4;
        for (String part : parts) {
            valid = valid && part.matches("[0-9]{1,3}") && Integer.parseInt(part) <= 255;
        }
        if (!valid) {
            throw new IllegalArgumentException("IP address is not valid: " + address);
        }
        return address;
    }
}
