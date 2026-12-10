package hotelhub.domain;

import java.util.Optional;

public record Guest(String name, Email email, Optional<String> phone, Membership membership) {
    public Guest {
        if (name == null || name.isBlank() || email == null || phone == null || membership == null) {
            throw new HotelException("Guest name, email and membership are required.");
        }
        name = name.strip();
        phone = phone.map(String::strip).filter(value -> !value.isEmpty());
    }
}
