package io.github.aelef93.licenses;

import java.time.LocalDate;

/** One client and their current license. Identifiers remain strings to preserve leading zeroes. */
public record ClientLicense(long id, String firstName, String lastName, String afm,
                            String phone, String licenseNumber, LocalDate issuedOn, LocalDate expiresOn) {
    public ClientLicense {
        firstName = required(firstName, "First name", 80);
        lastName = required(lastName, "Last name", 80);
        afm = required(afm, "AFM", 9);
        phone = required(phone, "Phone", 30);
        licenseNumber = required(licenseNumber, "License number", 80);
        if (!afm.matches("[0-9]{9}")) throw new IllegalArgumentException("AFM must contain exactly 9 digits.");
        if (!phone.matches("[+0-9() .-]{7,30}") || phone.replaceAll("[^0-9]", "").length() < 7)
            throw new IllegalArgumentException("Enter a valid phone number (at least 7 digits).");
        if (issuedOn == null || expiresOn == null) throw new IllegalArgumentException("Both dates are required.");
        if (!expiresOn.isAfter(issuedOn)) throw new IllegalArgumentException("Expiry date must be after the issue date.");
    }
    private static String required(String text, String field, int max) {
        if (text == null || text.isBlank()) throw new IllegalArgumentException(field + " is required.");
        text = text.strip();
        if (text.length() > max) throw new IllegalArgumentException(field + " must be at most " + max + " characters.");
        return text;
    }
    public String fullName() { return firstName + " " + lastName; }
}
