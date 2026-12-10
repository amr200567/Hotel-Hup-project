package hotelhub.domain;

import java.util.regex.Pattern;

public record Email(String value) {
    private static final Pattern ADDRESS =
            Pattern.compile("[A-Za-z0-9_+%-]+(?:\\.[A-Za-z0-9_+%-]+)*@[A-Za-z0-9-]+(?:\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}");

    public Email {
        if (value == null || !ADDRESS.matcher(value.strip()).matches()) {
            throw new HotelException("Invalid email address.");
        }
        value = value.strip();
    }

    @Override public String toString() { return value; }
}
