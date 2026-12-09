package pharmacy.model;

/** Every object saved by {@link pharmacy.data.FileStore} has a unique id. */
public interface Identifiable<K> {
    K getId();
}
