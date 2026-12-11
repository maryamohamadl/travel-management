import java.util.*;
import java.util.stream.Collectors;

class Graph {

    private final Map<String, List<Edge>> adj      = new HashMap<>();
    private final List<Edge>              allEdges = new ArrayList<>();
    final   Map<String, String>           regionMap = new HashMap<>();   // منطقهٔ هر دانشگاه

    void addNode(String name) { adj.putIfAbsent(name, new ArrayList<>()); }

    void removeNode(String node) {
        List<Edge> connected = new ArrayList<>(adj.getOrDefault(node, Collections.emptyList()));
        for (Edge e : connected) {
            String other = e.getOtherNode(node);
            adj.get(other).remove(e);
            allEdges.remove(e);
        }
        adj.remove(node);
        regionMap.remove(node);
    }

    Edge getEdgeBetween(String u, String v) {
        for (Edge e : adj.getOrDefault(u, Collections.emptyList()))
            if (e.connects(u, v)) return e;
        return null;
    }

    void addEdge(String u, String v, int time, int cost, int capacity) {
        if (cost == 0) cost = 1; // stops divide by 0
        double weight = (double) time / cost;
        Edge e = new Edge(u, v, weight, time, cost, capacity);
        adj.get(u).add(e);
        adj.get(v).add(e);
        allEdges.add(e);
    }

    // mst
    void computeMST() {
        for (Edge e : allEdges) e.inMST = false;
        if (adj.isEmpty()) return;

        Set<String> visited = new HashSet<>();
        PriorityQueue<Edge> pq = new PriorityQueue<>(Comparator.comparingDouble(ed -> ed.weight));

        String start = adj.keySet().iterator().next();
        visited.add(start);
        pq.addAll(adj.get(start));

        while (!pq.isEmpty()) {
            Edge e = pq.poll();
            String u = e.src, v = e.dest;
            if (visited.contains(u) && visited.contains(v)) continue;

            e.inMST = true;
            String next = visited.contains(u) ? v : u;
            visited.add(next);

            for (Edge ne : adj.get(next)) {
                String other = ne.getOtherNode(next);
                if (!visited.contains(other)) pq.offer(ne);
            }
        }
    }

    // mst region
    void computeMSTForRegion(String region) {
        for (Edge e : allEdges) e.inMST = false;

        Set<String> regionNodes = regionMap.entrySet()
                .stream()
                .filter(e -> e.getValue().equals(region))
                .map(Map.Entry::getKey)
                .collect(Collectors.toSet());

        if (regionNodes.isEmpty()) return;

        Set<String> visited = new HashSet<>();
        PriorityQueue<Edge> pq = new PriorityQueue<>(Comparator.comparingDouble(ed -> ed.weight));

        String start = regionNodes.iterator().next();
        visited.add(start);

        // فقط یال‌هایی را در صف قرار بده که هر دو سرشان در همین منطقه باشد
        adj.get(start).stream()
                .filter(e -> regionNodes.contains(e.src) && regionNodes.contains(e.dest))
                .forEach(pq::offer);

        while (!pq.isEmpty()) {
            Edge e = pq.poll();
            String u = e.src, v = e.dest;

            if (!(regionNodes.contains(u) && regionNodes.contains(v))) continue;  // یال بین دو منطقه مختلف
            if (visited.contains(u) && visited.contains(v)) continue;

            e.inMST = true;

            String next = visited.contains(u) ? v : u;
            visited.add(next);

            for (Edge ne : adj.get(next)) {
                if (regionNodes.contains(ne.src) && regionNodes.contains(ne.dest)) {
                    String other = ne.getOtherNode(next);
                    if (!visited.contains(other)) pq.offer(ne);
                }
            }
        }
    }

    Set<String> getNodes()                { return adj.keySet(); }
    List<Edge>  getEdgesFrom(String node) { return adj.getOrDefault(node, Collections.emptyList()); }
    List<Edge>  getAllEdges()             { return allEdges; }

    //Dijkstra
    List<Edge> findShortestPath(String s, String t) { return dijkstra(s, t, "weight", true); }
    List<Edge> findShortestPathIgnoreCapacity(String s, String t) { return dijkstra(s, t, "weight", false); }
    List<Edge> findOptimalPath(String s, String t, String c) { return dijkstra(s, t, c, true); }

    private List<Edge> dijkstra(String start, String end, String criteria, boolean checkCapacity) {
        Map<String, Double> dist = new HashMap<>();
        Map<String, Edge>   prev = new HashMap<>();
        Set<String>         done = new HashSet<>();
        PriorityQueue<Pair> pq   = new PriorityQueue<>(Comparator.comparingDouble(p -> p.distance));

        adj.keySet().forEach(n -> dist.put(n, Double.MAX_VALUE));
        dist.put(start, 0.0);
        pq.offer(new Pair(start, 0));

        while (!pq.isEmpty()) {
            Pair cur = pq.poll();
            if (done.contains(cur.node)) continue;
            done.add(cur.node);

            if (cur.node.equals(end)) break;

            for (Edge e : adj.get(cur.node)) {
                if (checkCapacity && !e.hasCapacity()) continue;
                String nb = e.getOtherNode(cur.node);
                if (done.contains(nb)) continue;

                double w = switch (criteria) {
                    case "time" -> e.time;
                    case "cost" -> e.cost;
                    default     -> e.weight;
                };

                double nd = dist.get(cur.node) + w;
                if (nd < dist.get(nb)) {
                    dist.put(nb, nd);
                    prev.put(nb, e);
                    pq.offer(new Pair(nb, nd));
                }
            }
        }

        if (!prev.containsKey(end)) return null;

        LinkedList<Edge> path = new LinkedList<>();
        for (String cur = end; !cur.equals(start); ) {
            Edge e = prev.get(cur);
            path.addFirst(e);
            cur = e.getOtherNode(cur);
        }
        return path;
    }

    // reserve
    boolean reservePath(List<Edge> path) {
        System.out.println("Reserving Path");
        for (Edge e : path) {
            if (!e.hasCapacity()) {
                System.out.println("❌ Cannot reserve full edge: " + e.src + " -> " + e.dest);
                return false;
            }
        }
        for (Edge e : path) {
            e.reserve();
            e.usageCount++;
        }
        return true;
    }

    void executePath(List<Edge> path) {
        System.out.println("Executing Path"); // for debug
        for (Edge e : path) {
            e.release();
        }
    }
    Set<String> getNodesWithinTwoHops(String start) {
        Set<String> result = new HashSet<>();
        Map<String, Integer> dist = new HashMap<>();
        Queue<String> q = new LinkedList<>();
        dist.put(start, 0);
        q.offer(start);

        while (!q.isEmpty()) {
            String u = q.poll();
            int d = dist.get(u);
            if (d >= 2) continue;

            for (Edge e : adj.get(u)) {
                String v = e.getOtherNode(u);
                if (!dist.containsKey(v)) {
                    dist.put(v, d + 1);
                    result.add(v);
                    q.offer(v);
                }
            }
        }
        return result;
    }

    private static class Pair {
        final String node;
        final double distance;
        Pair(String n, double d) { node = n; distance = d; }
    }
}
