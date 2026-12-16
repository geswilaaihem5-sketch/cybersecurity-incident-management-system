package cims.repository;

import cims.model.Identifiable;
import cims.util.InputValidator;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Keeps all items in memory. They are gone when the program ends. */
public class InMemoryRepository<T extends Identifiable> implements Repository<T> {
    private final Map<String, T> items = new LinkedHashMap<>();

    @Override
    public void save(T item) {
        InputValidator.requirePresent(item, "Item");
        T existing = items.get(item.getId());
        if (existing != null && existing != item) {
            throw new IllegalArgumentException("ID " + item.getId() + " is already in use");
        }
        items.put(item.getId(), item);
    }

    @Override
    public Optional<T> findById(String id) {
        return Optional.ofNullable(items.get(id));
    }

    @Override
    public List<T> findAll() {
        return List.copyOf(items.values());
    }

    @Override
    public boolean deleteById(String id) {
        return items.remove(id) != null;
    }
}
