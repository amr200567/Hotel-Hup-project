package hotelhub.repository;

import java.util.List;
import java.util.Optional;

public interface Repository<T> {
    Optional<T> find(int id);
    List<T> all();
    void save(int id, T value);
    void remove(int id);
}
