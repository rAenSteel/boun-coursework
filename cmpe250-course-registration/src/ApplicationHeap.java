// binary heap of applications, array based and 1-indexed like in the lecture slides
// first flag true  -> weakest application on top (enrolled list)
// first flag false -> strongest application on top (waiting list)
//
// a drop can remove an application from the middle of the heap but the heap from
// the lecture only has insert and deletemin. so we use lazy deletion: the dropped
// application stays in the array with state dropped and is thrown away when it
// comes to the top. if too many dead entries pile up we rebuild the heap from teh
// live ones with buildheap, which is linear time
public class ApplicationHeap {

    private Application[] array = new Application[8];
    private int currentSize = 0;   // entries in the array, dead ones included
    private int liveCount = 0;     // entries that are really in this list
    private final boolean weakTop;
    private final int liveState;   // the state an entry must have to be alive here

    ApplicationHeap(boolean weakTop, int liveState) {
        this.weakTop = weakTop;
        this.liveState = liveState;
    }

    // number of applications that are really in the list
    int size() {
        return liveCount;
    }

    // true if a must stay above b in the heap
    private boolean higher(Application a, Application b) {
        if (weakTop) {
            return b.isStrongerThan(a);
        }
        return a.isStrongerThan(b);
    }

    // insert with percolate up
    void insert(Application x) {
        if (currentSize == array.length - 1) {
            enlargeArray(array.length * 2);
        }
        int hole = ++currentSize;
        while (hole > 1 && higher(x, array[hole / 2])) {
            array[hole] = array[hole / 2];
            hole /= 2;
        }
        array[hole] = x;
        liveCount++;
    }

    // top live entry without removing it, null if the list is empty
    Application peek() {
        removeDeadTop();
        if (currentSize == 0) {
            return null;
        }
        return array[1];
    }

    // removes the top live entry and returns it
    Application poll() {
        removeDeadTop();
        if (currentSize == 0) {
            return null;
        }
        Application top = array[1];
        deleteTop();
        liveCount--;
        return top;
    }

    // called after an application inside this heap is dropped
    // (the caller already changed it's state so it is dead now)
    void markRemoved() {
        liveCount--;
        if (currentSize > 2 * liveCount + 16) {
            rebuild();
        }
    }

    // copy of the live entries, in heap order (not sorted!)
    Application[] liveEntries() {
        Application[] result = new Application[liveCount];
        int k = 0;
        for (int i = 1; i <= currentSize; i++) {
            if (array[i].state == liveState) {
                result[k++] = array[i];
            }
        }
        return result;
    }

    // pops the dead ones from the top untill a live one is there
    private void removeDeadTop() {
        while (currentSize > 0 && array[1].state != liveState) {
            deleteTop();
        }
    }

    // deletemin from the slides: last element goes to the root then percolate down
    private void deleteTop() {
        array[1] = array[currentSize];
        array[currentSize] = null;
        currentSize--;
        if (currentSize > 0) {
            percolateDown(1);
        }
    }

    // same as the slides, the hole goes down while a child should be above tmp
    private void percolateDown(int hole) {
        Application tmp = array[hole];
        int child;
        for (; hole * 2 <= currentSize; hole = child) {
            child = hole * 2;
            if (child != currentSize && higher(array[child + 1], array[child])) {
                child++;
            }
            if (higher(array[child], tmp)) {
                array[hole] = array[child];
            } else {
                break;
            }
        }
        array[hole] = tmp;
    }

    // keeps only the live entries and builds the heap again (buildheap, o(n))
    private void rebuild() {
        int k = 0;
        for (int i = 1; i <= currentSize; i++) {
            if (array[i].state == liveState) {
                array[++k] = array[i];
            }
        }
        for (int i = k + 1; i <= currentSize; i++) {
            array[i] = null;
        }
        currentSize = k;
        for (int i = currentSize / 2; i > 0; i--) {
            percolateDown(i);
        }
    }

    // doubles the array when its full
    private void enlargeArray(int newLength) {
        Application[] old = array;
        array = new Application[newLength];
        for (int i = 0; i < old.length; i++) {
            array[i] = old[i];
        }
    }
}
