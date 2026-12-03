import java.util.ArrayList;

// avl tree that keeps houses sorted by price then by bigger size then by older time
// every node also keeps the smallest size the biggest size and the price sum of its subtree
public class HouseTree {

    // node of the tree leaf height is 1 like in the problem session code
    // price size and time are copied from the house so we dont go to the house object every time
    private static class Node {
        House house;
        long price;
        long size;
        int time;
        Node left;
        Node right;
        int height;
        long minSize;
        long maxSize;
        long sum;

        Node(House house) {
            setHouse(house);
            this.left = null;
            this.right = null;
            this.height = 1;
            this.minSize = size;
            this.maxSize = size;
            this.sum = price;
        }

        void setHouse(House house) {
            this.house = house;
            this.price = house.price;
            this.size = house.size;
            this.time = house.time;
        }
    }

    private Node root;

    // these fields hold the current search so we dont pass them in every call
    private long maxPrice;
    private long minSize;
    private int count;
    private ArrayList<House> result;

    public void insert(House house) {
        root = insert(root, house);
    }

    public void remove(House house) {
        root = remove(root, house);
    }

    // negative means the house comes before the node
    private static int compare(House a, Node b) {
        if (a.price != b.price) {
            return a.price < b.price ? -1 : 1;
        }
        if (a.size != b.size) {
            return a.size > b.size ? -1 : 1;
        }
        return a.time - b.time;
    }

    private static int h(Node n) {
        if (n == null) {
            return 0;
        }
        return n.height;
    }

    // update height and the extra values from the children after any change
    private static void upd(Node n) {
        int leftHeight = h(n.left);
        int rightHeight = h(n.right);
        n.height = 1 + Math.max(leftHeight, rightHeight);
        n.minSize = n.size;
        n.maxSize = n.size;
        n.sum = n.price;
        if (n.left != null) {
            n.minSize = Math.min(n.minSize, n.left.minSize);
            n.maxSize = Math.max(n.maxSize, n.left.maxSize);
            n.sum += n.left.sum;
        }
        if (n.right != null) {
            n.minSize = Math.min(n.minSize, n.right.minSize);
            n.maxSize = Math.max(n.maxSize, n.right.maxSize);
            n.sum += n.right.sum;
        }
    }

    // balance factor is left height minus right height
    private static int bf(Node n) {
        return h(n.left) - h(n.right);
    }

    private static Node rightRotate(Node y) {
        Node x = y.left;
        Node r = x.right;
        x.right = y;
        y.left = r;
        upd(y);
        upd(x);
        return x;
    }

    private static Node leftRotate(Node x) {
        Node y = x.right;
        Node r = y.left;
        y.left = x;
        x.right = r;
        upd(x);
        upd(y);
        return y;
    }

    // fix the node with the case table from the slides
    private static Node balance(Node root) {
        upd(root);
        int balance = bf(root);
        if (balance > 1) {
            int childBF = bf(root.left);
            if (childBF >= 0) {
                return rightRotate(root);           // ll case
            }
            root.left = leftRotate(root.left);      // lr case
            return rightRotate(root);
        }
        if (balance < -1) {
            int childBF = bf(root.right);
            if (childBF <= 0) {
                return leftRotate(root);            // rr case
            }
            root.right = rightRotate(root.right);   // rl case
            return leftRotate(root);
        }
        return root;
    }

    private static Node insert(Node root, House house) {
        if (root == null) {
            return new Node(house);
        }
        if (compare(house, root) < 0) {
            root.left = insert(root.left, house);
        } else {
            root.right = insert(root.right, house);
        }
        return balance(root);
    }

    // normal bst remove then we balance on the way back
    private static Node remove(Node root, House house) {
        if (root == null) {
            return null;
        }
        int c = compare(house, root);
        if (c < 0) {
            root.left = remove(root.left, house);
        } else if (c > 0) {
            root.right = remove(root.right, house);
        } else if (root.left != null && root.right != null) {
            // two children so we take the smallest house of the right side
            Node min = findMin(root.right);
            root.setHouse(min.house);
            root.right = remove(root.right, min.house);
        } else {
            return (root.left != null) ? root.left : root.right;
        }
        return balance(root);
    }

    private static Node findMin(Node t) {
        while (t.left != null) {
            t = t.left;
        }
        return t;
    }

    // finds the best houses for a search first p1 then p2 then p3 then p4
    public ArrayList<House> search(long maxPrice, long minSize, int count) {
        this.maxPrice = maxPrice;
        this.minSize = minSize;
        this.count = count;
        this.result = new ArrayList<>();
        if (result.size() < count) {
            collect(root, true, true);     // p1 cheap and big
        }
        if (result.size() < count) {
            collect(root, true, false);    // p2 cheap and small
        }
        if (result.size() < count) {
            collect(root, false, true);    // p3 expensive and big
        }
        if (result.size() < count) {
            collect(root, false, false);   // p4 expensive and small
        }
        ArrayList<House> found = result;
        result = null;
        return found;
    }

    // inorder walk that adds the houses of one pool it return true when we must stop
    // subtrees that has no house with the needed size are skipped by using min and max size
    private boolean collect(Node t, boolean cheapPool, boolean bigPool) {
        if (t == null) {
            return false;
        }
        if (bigPool && t.maxSize < minSize) {
            return false;   // no big house in this subtree
        }
        if (!bigPool && t.minSize >= minSize) {
            return false;   // no small house in this subtree
        }
        boolean cheap = t.price <= maxPrice;
        if (cheapPool || !cheap) {
            if (collect(t.left, cheapPool, bigPool)) {
                return true;
            }
        }
        if (cheapPool && !cheap) {
            return true;    // the rest of the houses are expensive too
        }
        boolean big = t.size >= minSize;
        if (cheap == cheapPool && big == bigPool) {
            result.add(t.house);
            if (result.size() == count) {
                return true;
            }
        }
        return collect(t.right, cheapPool, bigPool);
    }

    // sum of prices of houses with price at most max price and size at least min size
    public long totalPrice(long maxPrice, long minSize) {
        return sum(root, maxPrice, minSize);
    }

    private static long sum(Node t, long maxPrice, long minSize) {
        if (t == null || t.maxSize < minSize) {
            return 0;                              // no house is big enough here
        }
        if (t.minSize >= minSize) {
            return sumCheap(t, maxPrice);          // every house here is big enough
        }
        long total = sum(t.left, maxPrice, minSize);
        if (t.price <= maxPrice) {
            if (t.size >= minSize) {
                total += t.price;
            }
            total += sum(t.right, maxPrice, minSize);
        }
        return total;
    }

    // sum of prices at most max price in this subtree we only go down one path
    private static long sumCheap(Node t, long maxPrice) {
        long total = 0;
        while (t != null) {
            if (t.price <= maxPrice) {
                total += t.price;
                if (t.left != null) {
                    total += t.left.sum;           // all left houses are cheaper
                }
                t = t.right;
            } else {
                t = t.left;
            }
        }
        return total;
    }
}
