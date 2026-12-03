// hash table from a name to a number (string key -> int value)
// used for student ids, course codes and the node names of the campus map
// closed hashing with linear probing. table size is prime and we rehash when
// the load factor would pass 0.5, linear probing gets slow after that
public class NameTable {

    private String[] keys;
    private int[] values;
    private int size = 0;

    NameTable(int expectedSize) {
        int tableSize = nextPrime(2 * expectedSize + 1);
        keys = new String[tableSize];
        values = new int[tableSize];
    }

    // horner's method with base 31 (same as the string hash in the slides)
    private static int hash(String key, int tableSize) {
        int h = 0;
        for (int i = 0; i < key.length(); i++) {
            h = 31 * h + key.charAt(i);
        }
        h %= tableSize;
        if (h < 0) {
            h += tableSize;
        }
        return h;
    }

    // value of the key or -1 if the key is not in the tabel
    int get(String key) {
        int pos = hash(key, keys.length);
        while (keys[pos] != null) {
            if (keys[pos].equals(key)) {
                return values[pos];
            }
            pos++;
            if (pos == keys.length) {
                pos = 0;
            }
        }
        return -1;
    }

    // adds the key, if it is already there only the value changes
    void put(String key, int value) {
        int pos = hash(key, keys.length);
        while (keys[pos] != null) {
            if (keys[pos].equals(key)) {
                values[pos] = value;
                return;
            }
            pos++;
            if (pos == keys.length) {
                pos = 0;
            }
        }
        keys[pos] = key;
        values[pos] = value;
        size++;
        if (2 * size > keys.length) {
            rehash();
        }
    }

    int size() {
        return size;
    }

    // new table about two times bigger, every old key is placed again
    private void rehash() {
        String[] oldKeys = keys;
        int[] oldValues = values;
        int newLength = nextPrime(2 * oldKeys.length);
        keys = new String[newLength];
        values = new int[newLength];
        for (int i = 0; i < oldKeys.length; i++) {
            if (oldKeys[i] != null) {
                int pos = hash(oldKeys[i], newLength);
                while (keys[pos] != null) {
                    pos++;
                    if (pos == newLength) {
                        pos = 0;
                    }
                }
                keys[pos] = oldKeys[i];
                values[pos] = oldValues[i];
            }
        }
    }

    // smallest odd prime that is not smaller than n
    private static int nextPrime(int n) {
        if (n % 2 == 0) {
            n++;
        }
        while (!isPrime(n)) {
            n += 2;
        }
        return n;
    }

    // simple trial division, table sizes are not that big
    private static boolean isPrime(int n) {
        if (n == 2 || n == 3) {
            return true;
        }
        if (n == 1 || n % 2 == 0) {
            return false;
        }
        for (int i = 3; i * i <= n; i += 2) {
            if (n % i == 0) {
                return false;
            }
        }
        return true;
    }
}
