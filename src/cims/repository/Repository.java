package cims.repository;

import cims.model.Identifiable;

import java.util.List;
import java.util.Optional;

/** Stores objects of one type and finds them by id, without saying how they are stored. */
public interface Repository<T extends Identifiable> {

    /** Stores the item. Throws if a different item with the same id is already stored. */
    void save(T item);

    /** Returns the item with this id, or an empty Optional if there is none. */
    Optional<T> findById(String id);

    /** Returns a read-only copy of all items, in the order they were first saved. */
    List<T> findAll();

    /** Removes the item with this id. Returns true if something was removed. */
    boolean deleteById(String id);
}
