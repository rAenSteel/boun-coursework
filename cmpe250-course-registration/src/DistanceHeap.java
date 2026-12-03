// min heap of (distance, node) pairs for dijkstra
// same insert / deletemin with percolate up and down as the lecture heap, 1-indexed
// a node can be inside more then once, the old copies are skipped by dijkstra
public class DistanceHeap {

    private int[] dist = new int[64];
    private int[] node = new int[64];
    private int currentSize = 0;

    boolean isEmpty() {
        return currentSize == 0;
    }

    void makeEmpty() {
        currentSize = 0;
    }

    int minDistance() {
        return dist[1];
    }

    int minNode() {
        return node[1];
    }

    // percolate up, smaller distance goes up
    void insert(int d, int v) {
        if (currentSize == dist.length - 1) {
            enlargeArrays(dist.length * 2);
        }
        int hole = ++currentSize;
        while (hole > 1 && d < dist[hole / 2]) {
            dist[hole] = dist[hole / 2];
            node[hole] = node[hole / 2];
            hole /= 2;
        }
        dist[hole] = d;
        node[hole] = v;
    }

    // removes the root (smallest distance), the last pair fills the hole
    void deleteMin() {
        int lastDist = dist[currentSize];
        int lastNode = node[currentSize];
        currentSize--;
        if (currentSize == 0) {
            return;
        }
        // percolate down the hole at the root
        int hole = 1;
        int child;
        for (; hole * 2 <= currentSize; hole = child) {
            child = hole * 2;
            if (child != currentSize && dist[child + 1] < dist[child]) {
                child++;
            }
            if (dist[child] < lastDist) {
                dist[hole] = dist[child];
                node[hole] = node[child];
            } else {
                break;
            }
        }
        dist[hole] = lastDist;
        node[hole] = lastNode;
    }

    private void enlargeArrays(int newLength) {
        int[] oldDist = dist;
        int[] oldNode = node;
        dist = new int[newLength];
        node = new int[newLength];
        for (int i = 0; i < oldDist.length; i++) {
            dist[i] = oldDist[i];
            node[i] = oldNode[i];
        }
    }
}
