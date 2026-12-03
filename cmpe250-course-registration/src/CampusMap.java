import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;

// campus map for phase 2
// node names are turned into numbers with the hash table (like the numbered graph in
// the graph representations slides). the map never changes so it is stored in
// compressed sparse row form: neighbours of v are at offset[v] .. offset[v+1]-1
//
// walking time = shortest path with different path lengths, so plain bfs is not enough.
// we use dijkstra, which is bfs with the fifo queue replaced by a min heap on distance.
// results are cached for every source node, since the map does not change
public class CampusMap {

    static final int INF = Integer.MAX_VALUE;
    // at most this many ints are kept in the cache, after that results are not saved
    private static final long CACHE_LIMIT = 16000000L;

    private NameTable nodeIndex = new NameTable(1024);
    private int nodeCount = 0;
    private int[] offset;
    private int[] target;
    private int[] minutes;

    private int[][] cache;      // cache[v] = walking times from v to every node, null if not computed
    private long cachedInts = 0;
    private boolean[] isBuilding;   // nodes that some course uses

    // reused between runs so we dont allocate them again and again
    private int[] workDist;
    private boolean[] known;
    private DistanceHeap heap = new DistanceHeap();

    // reads lines like "eta nh 4" (two node names and the minutes) and builds the map
    CampusMap(String fileName) throws IOException {
        int[] from = new int[1024];
        int[] to = new int[1024];
        int[] length = new int[1024];
        int edgeCount = 0;

        BufferedReader reader = new BufferedReader(new FileReader(fileName), 1 << 16);
        String[] words = new String[4];
        String line;
        while ((line = reader.readLine()) != null) {
            int count = Main.splitLine(line, words);
            if (count < 3) {
                continue;
            }
            if (edgeCount == from.length) {
                from = grow(from);
                to = grow(to);
                length = grow(length);
            }
            from[edgeCount] = getOrAddNode(words[0]);
            to[edgeCount] = getOrAddNode(words[1]);
            length[edgeCount] = Main.parseNumber(words[2]);
            edgeCount++;
        }
        reader.close();

        // count the degrees, every path is stored in both directions
        offset = new int[nodeCount + 1];
        for (int i = 0; i < edgeCount; i++) {
            offset[from[i] + 1]++;
            offset[to[i] + 1]++;
        }
        for (int v = 0; v < nodeCount; v++) {
            offset[v + 1] += offset[v];
        }
        target = new int[2 * edgeCount];
        minutes = new int[2 * edgeCount];
        int[] next = new int[nodeCount];
        for (int v = 0; v < nodeCount; v++) {
            next[v] = offset[v];
        }
        for (int i = 0; i < edgeCount; i++) {
            int a = from[i];
            int b = to[i];
            target[next[a]] = b;
            minutes[next[a]] = length[i];
            next[a]++;
            target[next[b]] = a;
            minutes[next[b]] = length[i];
            next[b]++;
        }

        cache = new int[nodeCount][];
        isBuilding = new boolean[nodeCount];
        workDist = new int[nodeCount];
        known = new boolean[nodeCount];
    }

    // number of the node, a new number is given when we see the name first time
    private int getOrAddNode(String name) {
        int number = nodeIndex.get(name);
        if (number == -1) {
            number = nodeCount++;
            nodeIndex.put(name, number);
        }
        return number;
    }

    // two times bigger array, used while reading the edges
    private static int[] grow(int[] old) {
        int[] bigger = new int[old.length * 2];
        for (int i = 0; i < old.length; i++) {
            bigger[i] = old[i];
        }
        return bigger;
    }

    // number of the node, -1 if the name is not in the map
    int nodeNumber(String name) {
        return nodeIndex.get(name);
    }

    // apply checks always start from a course building, so these sources are the
    // ones worth keeping in the cache
    void markBuilding(int node) {
        isBuilding[node] = true;
    }

    // walking time between nodes a and b, inf if there is no path or a node doesnt exist
    int distance(int a, int b) {
        if (a < 0 || b < 0) {
            return INF;
        }
        if (a == b) {
            return 0;
        }
        // the paths are undirected so d(a,b) = d(b,a), any of the two caches is fine
        if (cache[a] != null) {
            return cache[a][b];
        }
        if (cache[b] != null) {
            return cache[b][a];
        }
        // start from a building if we can, its result can be kept and used again
        if (!isBuilding[a] && isBuilding[b]) {
            return shortestPaths(b, a)[a];
        }
        return shortestPaths(a, b)[b];
    }

    // dijkstra from the source node, the result goes to the cache if there is room
    // (other nodes may use only half of the room, the rest is for buildings)
    // if it is not saved we only need the distance of goal, so we can stop erly
    private int[] shortestPaths(int source, int goal) {
        int[] dist;
        long limit = isBuilding[source] ? CACHE_LIMIT : CACHE_LIMIT / 2;
        boolean saved = cachedInts + nodeCount <= limit;
        if (saved) {
            dist = new int[nodeCount];
            cache[source] = dist;
            cachedInts += nodeCount;
        } else {
            dist = workDist;
        }
        for (int v = 0; v < nodeCount; v++) {
            dist[v] = INF;
            known[v] = false;
        }
        heap.makeEmpty();
        dist[source] = 0;
        heap.insert(0, source);

        while (!heap.isEmpty()) {
            int v = heap.minNode();
            int d = heap.minDistance();
            heap.deleteMin();
            if (known[v]) {
                continue;   // old copy, v was already taken out with a smaller distance
            }
            known[v] = true;
            if (!saved && v == goal) {
                break;      // its distance is final now, the rest is not needed
            }
            for (int i = offset[v]; i < offset[v + 1]; i++) {
                int w = target[i];
                int newDist = d + minutes[i];
                if (newDist < dist[w]) {
                    dist[w] = newDist;
                    heap.insert(newDist, w);
                }
            }
        }
        return dist;
    }
}
