package hotelhub.repository;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public final class InMemoryRepository<T> implements Repository<T> {
    private final Map<Integer, T> entries = new LinkedHashMap<>();

    @Override public Optional<T> find(int id) { return Optional.ofNullable(entries.get(id)); }
    @Override public List<T> all() { return List.copyOf(entries.values()); }
    @Override public void save(int id, T value) { entries.put(id, Objects.requireNonNull(value)); }
    @Override public void remove(int id) { entries.remove(id); }
}
