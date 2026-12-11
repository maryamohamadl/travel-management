import java.util.*;

public class TSPOptimizer {

    static List<String> findOptimalVisitOrder(Graph graph, String start,
                                              List<String> destinations, String criteria) {

        List<String> nodes = new ArrayList<>();
        nodes.add(start);
        nodes.addAll(destinations);
        int n = nodes.size();

        // matrix
        double[][] dist = new double[n][n];
        List<Edge>[][] paths = new List[n][n];

        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                if (i == j) continue;
                List<Edge> path = graph.findOptimalPath(nodes.get(i), nodes.get(j), criteria);
                if (path == null) return null;
                paths[i][j] = path;
                dist[i][j] = path.stream().mapToDouble(e ->
                        criteria.equals("time") ? e.time :
                                criteria.equals("cost") ? e.cost :
                                        e.weight).sum();
            }
        }

        // DP or Bitmask
        double[][] dp = new double[1 << n][n];
        int[][] parent = new int[1 << n][n];
        for (double[] row : dp) Arrays.fill(row, Double.MAX_VALUE);
        dp[1][0] = 0;  // فقط گره مبدأ بازدید شده

        for (int mask = 1; mask < (1 << n); mask++) {
            for (int u = 0; u < n; u++) {
                if ((mask & (1 << u)) == 0) continue;
                for (int v = 0; v < n; v++) {
                    if ((mask & (1 << v)) != 0) continue;
                    int nextMask = mask | (1 << v);
                    double newDist = dp[mask][u] + dist[u][v];
                    if (newDist < dp[nextMask][v]) {
                        dp[nextMask][v] = newDist;
                        parent[nextMask][v] = u;
                    }
                }
            }
        }

        //  بازسازی مسیر
        double minCost = Double.MAX_VALUE;
        int last = -1;
        int fullMask = (1 << n) - 1;
        for (int i = 1; i < n; i++) {
            if (dp[fullMask][i] < minCost) {
                minCost = dp[fullMask][i];
                last = i;
            }
        }

        LinkedList<String> order = new LinkedList<>();
        int mask = fullMask;
        while (mask != 0) {
            order.addFirst(nodes.get(last));
            int prev = parent[mask][last];
            mask ^= (1 << last);
            last = prev;
        }
        return order;
    }
}
