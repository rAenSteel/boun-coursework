import java.util.ArrayList;

// houses are split into groups by their size so totalprice does not look every house
// every group has its own avl tree sorted by price and the tree knows the price sums
// groups before the group of min size are all too small and groups after it are all big enough
// so only one group is checked house by house
public class SizeGroups {

    private long[] firstSize;    // smallest size of every group
    private HouseTree[] trees;   // avl tree of every group

    // sizes has the sizes of all add commands and n is how many of them there is
    public SizeGroups(long[] sizes, int n) {
        mergeSort(sizes, new long[n], 0, n - 1);
        // a group with more than one size can have at most this many houses
        int limit = Math.max(256, (int) (4 * Math.sqrt(n)));
        ArrayList<Long> starts = new ArrayList<>();
        int inGroup = 0;
        int i = 0;
        while (i < n) {
            int j = i;
            while (j < n && sizes[j] == sizes[i]) {
                j++;
            }
            // sizes from i to j minus 1 are the same so they always stay in one group
            if (starts.isEmpty() || inGroup + (j - i) > limit) {
                starts.add(sizes[i]);
                inGroup = 0;
            }
            inGroup += j - i;
            i = j;
        }
        if (starts.isEmpty()) {
            starts.add(0L);
        }
        firstSize = new long[starts.size()];
        trees = new HouseTree[starts.size()];
        for (int g = 0; g < firstSize.length; g++) {
            firstSize[g] = starts.get(g);
            trees[g] = new HouseTree();
        }
    }

    // binary search for the last group which starts at this size or smaller
    public int findGroup(long size) {
        int low = 0;
        int high = firstSize.length - 1;
        while (low < high) {
            int mid = (low + high + 1) / 2;
            if (firstSize[mid] <= size) {
                low = mid;
            } else {
                high = mid - 1;
            }
        }
        return low;
    }

    public void insert(House house) {
        trees[house.group].insert(house);
    }

    public void remove(House house) {
        trees[house.group].remove(house);
    }

    public long totalPrice(long maxPrice, long minSize) {
        long total = 0;
        for (int g = findGroup(minSize); g < trees.length; g++) {
            total += trees[g].totalPrice(maxPrice, minSize);
        }
        return total;
    }

    // simple merge sort from small to big
    private static void mergeSort(long[] a, long[] temp, int left, int right) {
        if (left >= right) {
            return;
        }
        int mid = (left + right) / 2;
        mergeSort(a, temp, left, mid);
        mergeSort(a, temp, mid + 1, right);
        int i = left;
        int j = mid + 1;
        int k = left;
        while (i <= mid && j <= right) {
            if (a[i] <= a[j]) {
                temp[k++] = a[i++];
            } else {
                temp[k++] = a[j++];
            }
        }
        while (i <= mid) {
            temp[k++] = a[i++];
        }
        while (j <= right) {
            temp[k++] = a[j++];
        }
        for (k = left; k <= right; k++) {
            a[k] = temp[k];
        }
    }
}
