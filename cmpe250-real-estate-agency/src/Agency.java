import java.io.IOException;
import java.util.ArrayList;

// keeps all data of the real estate system and runs the commands
public class Agency {

    private final HashTable<House> houses;               // id to house it also keeps the retired ids
    private final HashTable<ArrayList<House>> searches;  // search id to saved result null means closed
    private final HouseTree market;                      // every active house in search order
    private final SizeGroups groups;                     // active houses grouped by size for totalprice
    private final OutputBuffer out;
    private int activeCount;
    private int clock;                                   // goes up at every add and update

    public Agency(SizeGroups groups, int expectedHouses, OutputBuffer out) {
        this.houses = new HashTable<>(2 * expectedHouses);
        this.searches = new HashTable<>(1024);
        this.market = new HouseTree();
        this.groups = groups;
        this.out = out;
        this.activeCount = 0;
        this.clock = 0;
    }

    public void add(String id, long price, long size) throws IOException {
        if (houses.get(id) != null) {
            error();    // id is active now or it was used before
            return;
        }
        clock++;
        House house = new House(id, price, size, clock);
        house.group = groups.findGroup(size);
        houses.put(id, house);
        putOnMarket(house);
        writeLine("House ", id, " Added Successfully");
    }

    public void remove(String id) throws IOException {
        House house = houses.get(id);
        if (house == null || !house.active) {
            error();
            return;
        }
        takeFromMarket(house);
        writeLine("House ", id, " Removed Successfully");
    }

    // an updated house is added again as a new object with a new time
    // the old object stays not active so old search results know it is changed
    public void update(String id, long newPrice) throws IOException {
        House old = houses.get(id);
        if (old == null || !old.active || old.price == newPrice) {
            error();
            return;
        }
        takeFromMarket(old);
        clock++;
        House house = new House(id, newPrice, old.size, clock);
        house.group = old.group;
        houses.put(id, house);
        putOnMarket(house);
        writeLine("House ", id, " Updated Successfully");
    }

    // finds the best houses saves them under the search id and prints them
    public void search(String searchId, long maxPrice, long minSize, long count) throws IOException {
        if (searches.get(searchId) != null || activeCount == 0) {
            error();
            return;
        }
        int limit = (int) Math.min(count, activeCount);
        ArrayList<House> result = market.search(maxPrice, minSize, limit);
        searches.put(searchId, result);
        for (int i = 0; i < result.size(); i++) {
            House house = result.get(i);
            out.write(house.id);
            out.write(' ');
            out.write(Long.toString(house.price));
            out.write(' ');
            out.write(Long.toString(house.size));
            out.write(" P");
            out.write((char) ('0' + pool(house, maxPrice, minSize)));
            out.write('\n');
        }
    }

    // finds which priority pool the house belongs to
    private static int pool(House house, long maxPrice, long minSize) {
        if (house.price <= maxPrice) {
            return house.size >= minSize ? 1 : 2;
        }
        return house.size >= minSize ? 3 : 4;
    }

    // buys the house at this index of a saved search if it is still the same listing
    public void buy(String searchId, long index) throws IOException {
        ArrayList<House> result = searches.get(searchId);
        if (result == null || index < 0 || index >= result.size()) {
            error();
            return;
        }
        House house = result.get((int) index);
        if (!house.active) {
            error();    // it is sold or removed or updated after the search
            return;
        }
        takeFromMarket(house);
        writeLine("House ", house.id, " Sold");
    }

    public void close(String searchId) throws IOException {
        if (searches.get(searchId) == null) {
            error();
            return;
        }
        searches.put(searchId, null);
        writeLine("Search ", searchId, " Closed");
    }

    public void count() throws IOException {
        writeLine("Count : ", Integer.toString(activeCount), "");
    }

    public void totalPrice(long maxPrice, long minSize) throws IOException {
        writeLine("TotalPrice is ", Long.toString(groups.totalPrice(maxPrice, minSize)), "");
    }

    public void error() throws IOException {
        out.write("ERROR\n");
    }

    // writes the three parts one by one and a new line so we dont need string concat
    private void writeLine(String first, String middle, String last) throws IOException {
        out.write(first);
        out.write(middle);
        out.write(last);
        out.write('\n');
    }

    private void putOnMarket(House house) {
        market.insert(house);
        groups.insert(house);
        activeCount++;
    }

    private void takeFromMarket(House house) {
        market.remove(house);
        groups.remove(house);
        house.active = false;
        activeCount--;
    }
}
