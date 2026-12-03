# Real estate agency

CMPE 250 Data Structures and Algorithms, Project 1 (Fall 2026). A command-driven listing system for a real estate agency: houses are added, updated, removed and sold, and buyers run searches that rank every active house into four priority pools. All data structures are written by hand; the only library classes used are `ArrayList` and the file readers and writers.

## Commands

The program reads one command per line from the input file and writes one or more lines per command to the output file. A command that fails, or a line that does not match any command, prints `ERROR`.

| Command | Effect |
| --- | --- |
| `Add <id> <price> <size>` | Lists a new house. An ID can be used only once, even after the house is gone |
| `Remove <id>` | Takes an active house off the market |
| `Update <id> <newPrice>` | Changes the price of an active house. The same price is an error |
| `Search <searchId> <maxPrice> <minSize> <count>` | Prints up to `count` houses in priority order and saves the result under `searchId` |
| `Buy <searchId> <index>` | Buys the house at position `index` of a saved search, if that listing is still unchanged |
| `Close <searchId>` | Deletes a saved search |
| `Count` | Number of active houses |
| `TotalPrice <maxPrice> <minSize>` | Sum of the prices of active houses with price ≤ `maxPrice` and size ≥ `minSize` |

## Search order

Every active house falls into one of four pools:

| Pool | Price | Size |
| --- | --- | --- |
| P1 | ≤ maxPrice | ≥ minSize |
| P2 | ≤ maxPrice | < minSize |
| P3 | > maxPrice | ≥ minSize |
| P4 | > maxPrice | < minSize |

Results are taken from P1 first, then P2, P3 and P4. Inside a pool, houses are ordered by lower price, then larger size, then the older listing. Each result line ends with its pool, for example `h2 300 120 P1`.

A search keeps the exact listings it returned. If one of them is sold, removed or updated afterwards, `Buy` on it fails.

## Usage

```
javac -d out src/*.java
java -cp out Main examples/input.txt output.txt
diff output.txt examples/expected_output.txt
```

## How it works

- **House tree.** `HouseTree` is an AVL tree ordered by the search order above. Every node also stores the smallest size, the largest size and the price sum of its subtree. A search walks the tree in order once per pool and skips any subtree whose size range cannot contain a house of that pool. Because the tree is sorted by price, the walk for P1 and P2 stops at the first house above `maxPrice`.
- **Updates.** An update creates a new `House` object with a new timestamp and marks the old one inactive. Saved search results still point to the old object, so they can tell that the listing changed.
- **TotalPrice.** Before running any command, `Main` reads the whole input and collects the size of every `Add`. `SizeGroups` sorts these sizes and splits them into groups of at most max(256, 4√n) houses (houses of equal size always share a group), each with its own AVL tree. For a query, every group that ends below `minSize` is skipped. In a group where every house is large enough, the sum of prices up to `maxPrice` is found by following one root-to-leaf path and adding the stored subtree sums.
- **Lookups.** `HashTable` is a separate-chaining hash table with Horner's string hash. It maps house IDs and search IDs to their objects. House IDs are never deleted, so a used ID stays reserved.
- **Output.** `OutputBuffer` collects characters in a 64 KB array and passes them to the file writer in large blocks.

## Files

| File | Role |
| --- | --- |
| `Main.java` | Reads the input, splits lines into words and dispatches the commands |
| `Agency.java` | The command logic and error checks |
| `House.java` | One listing: ID, price, size, timestamp, size group, active flag |
| `HouseTree.java` | AVL tree with subtree size range and price sum |
| `SizeGroups.java` | Size buckets for `TotalPrice` |
| `HashTable.java` | Generic hash table with string keys |
| `OutputBuffer.java` | Buffered output |
