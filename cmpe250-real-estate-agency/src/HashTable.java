// hash table with seperate chaining like in the hashing slides
// keys are strings and keys are never deleted we only change the value
public class HashTable<V> {

    private static class Entry<V> {
        String key;
        V value;
        Entry<V> next;

        Entry(String key, V value, Entry<V> next) {
            this.key = key;
            this.value = value;
            this.next = next;
        }
    }

    private Entry<V>[] table;
    private int size;

    public HashTable(int capacity) {
        table = newTable(Math.max(16, capacity));
        size = 0;
    }

    // java does not let us make a generic array directly so we cast it
    @SuppressWarnings("unchecked")
    private Entry<V>[] newTable(int capacity) {
        return (Entry<V>[]) new Entry<?>[capacity];
    }

    // same formula with the string hash in the slides it is horners method with 31
    private static int hash(String key, int tableSize) {
        int h = 0;
        for (int i = 0; i < key.length(); i++) {
            h = key.charAt(i) + (31 * h);
        }
        return Math.floorMod(h, tableSize);
    }

    // returns null if the key is not in the table
    public V get(String key) {
        Entry<V> e = table[hash(key, table.length)];
        while (e != null) {
            if (e.key.equals(key)) {
                return e.value;
            }
            e = e.next;
        }
        return null;
    }

    // adds the key or changes its value if the key is already here
    public void put(String key, V value) {
        int index = hash(key, table.length);
        Entry<V> e = table[index];
        while (e != null) {
            if (e.key.equals(key)) {
                e.value = value;
                return;
            }
            e = e.next;
        }
        table[index] = new Entry<>(key, value, table[index]);
        size++;
        if (size > table.length) {
            rehash();
        }
    }

    // when the lists get long we make the table two times bigger and put every entry again
    private void rehash() {
        Entry<V>[] old = table;
        table = newTable(2 * old.length + 1);
        for (int i = 0; i < old.length; i++) {
            Entry<V> e = old[i];
            while (e != null) {
                Entry<V> next = e.next;
                int index = hash(e.key, table.length);
                e.next = table[index];
                table[index] = e;
                e = next;
            }
        }
    }
}
