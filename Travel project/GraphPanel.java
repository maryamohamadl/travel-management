import javax.swing.*;
import javax.swing.Timer;
import java.awt.*;
import java.awt.geom.QuadCurve2D;
import java.util.*;
import java.util.List;

class GraphPanel extends JPanel {

    private final Graph graph;
    private final Map<String, Point> positions = new HashMap<>();
    private List<Edge> highlightedPath = new ArrayList<>();
    public String displayMetric = "time";        // time, cost, weight

    private List<Point> animationPoints = new ArrayList<>();
    private int animationIndex = 0;
    private Timer animationTimer;

    GraphPanel(Graph graph) {
        this.graph = graph;
        setBackground(Color.WHITE);
    }

    // highlight and animation
    void highlightPath(List<Edge> path) {
        highlightedPath = (path != null) ? path : new ArrayList<>();
        repaint();
    }

    void animateStudent(List<Edge> path, String startNode) {
        if (path == null || path.isEmpty()) return;

        animationPoints = new ArrayList<>();
        String cur = startNode;

        for (Edge e : path) {
            Point pStart = positions.get(e.src.equals(cur) ? e.src : e.dest);
            Point pEnd   = positions.get(e.src.equals(cur) ? e.dest : e.src);
            cur = e.getOtherNode(cur);

            if (pStart != null && pEnd != null) {
                for (int i = 0; i <= 50; i++) {
                    int x = pStart.x + (pEnd.x - pStart.x) * i / 50;
                    int y = pStart.y + (pEnd.y - pStart.y) * i / 50;
                    animationPoints.add(new Point(x, y));
                }
            }
        }

        animationIndex = 0;
        if (animationTimer != null && animationTimer.isRunning()) animationTimer.stop();
        animationTimer = new Timer(30, e -> {
            animationIndex++;
            if (animationIndex >= animationPoints.size()) animationTimer.stop();
            repaint();
        });
        animationTimer.start();
    }

    private boolean isInHighlightedPath(Edge e) { return highlightedPath.contains(e); }

    private boolean isPointOnLineSegment(Point p1, Point p2, Point m) {
        final double eps = 1e-6;
        double cross = (m.y - p1.y) * (p2.x - p1.x) - (m.x - p1.x) * (p2.y - p1.y);
        if (Math.abs(cross) > eps) return false;

        double dot = (m.x - p1.x) * (p2.x - p1.x) + (m.y - p1.y) * (p2.y - p1.y);
        if (dot < 0) return false;

        double len2 = Math.pow(p2.x - p1.x, 2) + Math.pow(p2.y - p1.y, 2);
        return dot <= len2;
    }
    private void generatePositions() {
        int w = getWidth(), h = getHeight();
        if (graph.getNodes().isEmpty()) return;

        // گروه‌بندی گره‌ها بر حسب region
        Map<String, List<String>> groups = new HashMap<>();
        for (String n : graph.getNodes()) {
            String reg = graph.regionMap.getOrDefault(n, "مرکز");
            groups.computeIfAbsent(reg, k -> new ArrayList<>()).add(n);
        }

        Map<String, Integer> regY = Map.of(
                "شمال",  h / 5,
                "مرکز",  h / 2,
                "جنوب", (4 * h) / 5
        );

        int pad = 100; // حاشیه چپ/راست
        for (Map.Entry<String, List<String>> entry : groups.entrySet()) {
            List<String> nodes = entry.getValue();
            // مرتب‌سازی: گره‌هایی که یال MST بیشتری دارند جلوتر
            nodes.sort(Comparator.comparingInt(a ->
                    - (int) graph.getEdgesFrom(a).stream().filter(ed -> ed.inMST).count()));

            int tot = nodes.size();
            int step = tot > 1 ? (w - 2 * pad) / (tot - 1) : 0;

            for (int i = 0; i < tot; i++) {
                int x = pad + i * step;
                int y = regY.getOrDefault(entry.getKey(), h / 2);
                positions.put(nodes.get(i), new Point(x, y));
            }
        }
    }

// paint
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        generatePositions();

        // yal
        Set<String> drawn = new HashSet<>();
        for (Edge e : graph.getAllEdges()) {
            // جلوگیری از دوبار کشیدن یک یال بدون جهت
            String key = (e.src.compareTo(e.dest) < 0) ? e.src + "-" + e.dest : e.dest + "-" + e.src;
            if (drawn.contains(key)) continue;
            drawn.add(key);

            Point p1 = positions.get(e.src), p2 = positions.get(e.dest);
            if (p1 == null || p2 == null) continue;

            Color lineColor;
            BasicStroke stroke;

            if (isInHighlightedPath(e)) {
                lineColor = Color.GREEN;
                stroke = new BasicStroke(4);
            } else if (e.inMST) {               // یال MST
                lineColor = Color.BLUE;
                stroke = new BasicStroke(3);
            } else {                            // یال عادی
                if (e.reserved == 0) {
                    lineColor = new Color(0, 200, 0);
                } else {
                    float ratio = (float) e.reserved / e.capacity;
                    int green = Math.max(100, 200 - (int) (ratio * 100));
                    lineColor = new Color(0, green, 0);
                }
                stroke = new BasicStroke(2);
            }
            g2.setColor(lineColor);
            g2.setStroke(stroke);

            boolean hasMid = graph.getNodes().stream()
                    .filter(n -> !n.equals(e.src) && !n.equals(e.dest))
                    .map(positions::get)
                    .anyMatch(mid -> mid != null && isPointOnLineSegment(p1, p2, mid));

            if (!hasMid) {
                g2.drawLine(p1.x, p1.y, p2.x, p2.y);
            } else {
                int ctrlX = (p1.x + p2.x) / 2 + 30;
                int ctrlY = (p1.y + p2.y) / 2 - 30;
                QuadCurve2D curve = new QuadCurve2D.Float(p1.x, p1.y, ctrlX, ctrlY, p2.x, p2.y);
                g2.draw(curve);
            }

            // red x
            if (e.isFull()) {
                g2.setColor(Color.RED);
                g2.setStroke(new BasicStroke(2));
                int mx = (p1.x + p2.x) / 2;
                int my = (p1.y + p2.y) / 2;
                int r  = 6;
                g2.drawLine(mx - r, my - r, mx + r, my + r);
                g2.drawLine(mx - r, my + r, mx + r, my - r);
            }

            g2.setColor(Color.BLACK);
            int mx = (p1.x + p2.x) / 2, my = (p1.y + p2.y) / 2;
            String wLabel = switch (displayMetric) {
                case "time"  -> e.time + " دقیقه";
                case "cost"  -> e.cost + " تومان";
                default      -> String.format("%.2f", e.weight);
            };
            String capLabel = String.format(" (%d/%d)", e.reserved, e.capacity);
            g2.drawString(wLabel + capLabel, mx, my - 5);
        }

        // drawing nodes
        for (String node : graph.getNodes()) {
            Point p = positions.get(node);
            if (p == null) continue;
            g2.setColor(new Color(0, 102, 204));
            g2.fillOval(p.x - 15, p.y - 15, 30, 30);
            g2.setColor(Color.WHITE);
            g2.drawString(node, p.x - 10, p.y + 5);
        }

        // student animation
        if (!animationPoints.isEmpty() && animationIndex < animationPoints.size()) {
            Point s = animationPoints.get(animationIndex);
            g2.setColor(Color.MAGENTA);
            g2.fillOval(s.x - 5, s.y - 5, 10, 10);
        }
    }
}
