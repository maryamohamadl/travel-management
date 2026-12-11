public class Edge {
    final String  src, dest;
    final double  weight;      //  time/cost
    final int     time, cost;

    int     capacity;
    int     reserved   = 0;
    boolean inMST      = false;
    int     usageCount = 0;

    Edge(String src, String dest, double weight, int time, int cost, int capacity) {
        this.src      = src;
        this.dest     = dest;
        this.weight   = weight;
        this.time     = time;
        this.cost     = cost;
        this.capacity = capacity;
    }

    boolean hasCapacity() { return reserved < capacity; }
    boolean isFull()      { return reserved >= capacity; }

    boolean reserve() {
        if (hasCapacity()) {
            reserved++;
            System.out.printf("✅ Reserve %s -> %s (%d/%d)%n", src, dest, reserved, capacity);
            return true;
        }
        System.out.printf("❌ Reserve FAILED %s -> %s (%d/%d)%n", src, dest, reserved, capacity);
        return false;
    }

    void release() {
        if (reserved > 0) {
            reserved--;
            System.out.printf("🔄 Release %s -> %s (%d/%d)%n", src, dest, reserved, capacity);
        }
    }

    boolean connects(String u, String v) {
        return (src.equals(u) && dest.equals(v)) || (src.equals(v) && dest.equals(u));
    }
    String getOtherNode(String node) { return node.equals(src) ? dest : src; }
}
