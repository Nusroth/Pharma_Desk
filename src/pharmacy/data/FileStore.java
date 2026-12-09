package pharmacy.data;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;

import pharmacy.model.Identifiable;

/**
 * Keeps a list of objects in memory and saves them to a text file, one object per line.
 * It is generic, so the same class stores medicines, users and sales.
 *
 * @param <T> the type stored (Medicine, User, Sale)
 * @param <K> the type of its id (Integer or String)
 */
public class FileStore<T extends Identifiable<K>, K> {

    private final File file;
    private final Function<String, T> fromLine;
    private final Function<T, String> toLine;
    private final List<T> items = new ArrayList<>();

    public FileStore(File file, Function<String, T> fromLine, Function<T, String> toLine) {
        this.file = file;
        this.fromLine = fromLine;
        this.toLine = toLine;
    }

    /** Reads the file. A missing file just means the list starts empty. */
    public synchronized void load() throws IOException {
        items.clear();
        if (!file.exists()) {
            return;
        }
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (!line.trim().isEmpty()) {
                    items.add(fromLine.apply(line));
                }
            }
        }
    }

    /** Writes every item back to the file. */
    public synchronized void save() throws IOException {
        file.getParentFile().mkdirs();
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file))) {
            for (T item : items) {
                writer.write(toLine.apply(item));
                writer.newLine();
            }
        }
    }

    public synchronized List<T> getAll() {
        return new ArrayList<>(items);
    }

    public synchronized T findById(K id) {
        for (T item : items) {
            if (item.getId().equals(id)) {
                return item;
            }
        }
        return null;
    }

    public synchronized List<T> find(Predicate<T> condition) {
        return filter(items, condition);
    }

    public synchronized void add(T item) {
        items.add(item);
    }

    public synchronized boolean remove(K id) {
        T item = findById(id);
        return item != null && items.remove(item);
    }

    public synchronized int size() {
        return items.size();
    }

    /** Generic method: keeps only the items that match the condition. Works for any list type. */
    public static <E> List<E> filter(List<E> list, Predicate<? super E> condition) {
        List<E> result = new ArrayList<>();
        for (E e : list) {
            if (condition.test(e)) {
                result.add(e);
            }
        }
        return result;
    }
}
