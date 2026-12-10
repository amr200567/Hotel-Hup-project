package hotelhub.room;

import hotelhub.domain.HotelException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class RoomLoader {
    private final Map<String, RoomFactory> factories;

    public RoomLoader(Map<String, RoomFactory> factories) {
        this.factories = Map.copyOf(factories);
    }

    public List<Room> load(List<String> lines) {
        Map<Integer, Room> rooms = new LinkedHashMap<>();
        for (int index = 0; index < lines.size(); index++) {
            String line = lines.get(index).strip();
            if (line.isEmpty() || line.startsWith("#")) continue;
            try {
                String[] fields = line.split(";", -1);
                if (fields.length < 2 || fields.length > 3) {
                    throw new HotelException("Expected TYPE;NUMBER[;STATUS].");
                }
                RoomFactory factory = factories.get(fields[0].strip().toUpperCase(Locale.ROOT));
                if (factory == null) throw new HotelException("Unknown room type " + fields[0]);
                int number = Integer.parseInt(fields[1].strip());
                RoomStatus status = fields.length == 2 ? RoomStatus.AVAILABLE
                        : RoomStatus.valueOf(fields[2].strip().toUpperCase(Locale.ROOT));
                Room room = factory.create(number, status);
                if (rooms.putIfAbsent(number, room) != null) {
                    throw new HotelException("Duplicate room number " + number);
                }
            } catch (RuntimeException error) {
                throw new HotelException("Invalid room configuration at line " + (index + 1)
                        + ". " + error.getMessage(), error);
            }
        }
        return List.copyOf(rooms.values());
    }
}
