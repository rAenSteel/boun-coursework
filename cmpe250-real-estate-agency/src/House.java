// one house listing in the system
public class House {
    String id;
    long price;
    long size;
    int time;        // bigger time means the house is added or updated later
    int group;       // index of the size group used for totalprice
    boolean active;  // becomes false when the house is removed sold or updated

    House(String id, long price, long size, int time) {
        this.id = id;
        this.price = price;
        this.size = size;
        this.time = time;
        this.active = true;
    }
}
