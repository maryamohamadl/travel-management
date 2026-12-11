import javax.swing.*;
import java.awt.*;
import java.util.*;
import java.util.List;

public class Main extends JFrame {

    Graph graph;
    GraphPanel graphPanel;

    private final List<String> reservationRequests = new ArrayList<>();
    private final DefaultListModel<String> requestListModel = new DefaultListModel<>();

    public Main() {
        graph = new Graph();
        graphPanel = new GraphPanel(graph);

        setTitle("سیستم حمل‌ونقل دانشگاهی - MST و مسیرهای بهینه");
        setSize(1000, 750);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        //buttons
        JPanel topRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));

        JButton addNodeBtn        = new JButton("افزودن دانشگاه جدید");
        JButton deleteNodeBtn     = new JButton("حذف دانشگاه");
        JButton addCapacityBtn    = new JButton("افزودن ظرفیت به مسیر");
        JButton mstBtn            = new JButton("محاسبه MST");
        JButton resetMstBtn       = new JButton("بازگردانی MST");
        JButton reserveRouteBtn   = new JButton("رزرو مسیر");
        JButton suggestRouteBtn   = new JButton("پیشنهاد مسیر");
        JButton executeBtn        = new JButton("اجرای سفر");

        String[] metrics = {"زمان", "هزینه", "وزن ترکیبی"};
        JComboBox<String> metricBox = new JComboBox<>(metrics);

        topRight.add(addNodeBtn);
        topRight.add(deleteNodeBtn);
        topRight.add(addCapacityBtn);
        topRight.add(mstBtn);
        topRight.add(resetMstBtn);
        topRight.add(reserveRouteBtn);
        topRight.add(suggestRouteBtn);
        topRight.add(executeBtn);
        topRight.add(new JLabel("نمایش بر اساس:"));
        topRight.add(metricBox);

        // reserve names
        JList<String> requestList = new JList<>(requestListModel);
        requestList.setBorder(BorderFactory.createTitledBorder("درخواست‌های رزرو شده"));
        JScrollPane reqScroll = new JScrollPane(requestList);
        reqScroll.setPreferredSize(new Dimension(250, 120));

        JPanel topLeft = new JPanel(new BorderLayout());
        topLeft.add(reqScroll, BorderLayout.CENTER);

        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.add(topLeft, BorderLayout.WEST);
        topPanel.add(topRight, BorderLayout.CENTER);

        add(topPanel, BorderLayout.NORTH);
        add(graphPanel, BorderLayout.CENTER);

        //buttons action
        metricBox.addActionListener(e -> {
            String sel = (String) metricBox.getSelectedItem();
            graphPanel.displayMetric = switch (sel) {
                case "زمان"  -> "time";
                case "هزینه" -> "cost";
                default      -> "weight";
            };
            graphPanel.repaint();
        });

        addNodeBtn.addActionListener(e -> {
            String name = JOptionPane.showInputDialog("نام دانشگاه:");
            if (name == null || name.isEmpty()) return;
            graph.addNode(name);
            connectNewNodeWithInput(name);
            graphPanel.repaint();
        });

        deleteNodeBtn.addActionListener(e -> {
            String node = JOptionPane.showInputDialog(this, "نام دانشگاه برای حذف:");
            if (node == null || node.isEmpty()) return;
            if (!graph.getNodes().contains(node)) {
                JOptionPane.showMessageDialog(this, "دانشگاه یافت نشد.");
                return;
            }
            int conf = JOptionPane.showConfirmDialog(this,
                    "آیا مطمئن هستید که «" + node + "» حذف شود؟",
                    "تأیید حذف", JOptionPane.YES_NO_OPTION);
            if (conf == JOptionPane.YES_OPTION) {
                graph.removeNode(node);
                graphPanel.repaint();
                JOptionPane.showMessageDialog(this, "دانشگاه «" + node + "» حذف شد.");
            }
        });

        addCapacityBtn.addActionListener(e -> {
            String u = JOptionPane.showInputDialog(this, "نام دانشگاه مبدأ:");
            String v = JOptionPane.showInputDialog(this, "نام دانشگاه مقصد:");
            if (u == null || v == null || u.isEmpty() || v.isEmpty()) {
                JOptionPane.showMessageDialog(this, "نام دانشگاه‌ها نباید خالی باشد.");
                return;
            }
            Edge edge = graph.getEdgeBetween(u, v);
            if (edge == null) {
                JOptionPane.showMessageDialog(this, "مسیر یافت نشد.");
                return;
            }
            try {
                int addCap = Integer.parseInt(JOptionPane.showInputDialog("ظرفیت اضافه:"));
                if (addCap <= 0) {
                    JOptionPane.showMessageDialog(this, "عدد مثبت وارد کنید.");
                    return;
                }
                edge.capacity += addCap;
                JOptionPane.showMessageDialog(this, "ظرفیت جدید مسیر: " + edge.capacity);
                graphPanel.repaint();
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "ورودی نامعتبر.");
            }
        });

        // mst
        mstBtn.addActionListener(e -> {
            Object[] options = {"کل کشور", "شمال", "مرکز", "جنوب"};
            String sel = (String) JOptionPane.showInputDialog(
                    this,
                    "محاسبه MST برای:",
                    "انتخاب منطقه",
                    JOptionPane.PLAIN_MESSAGE,
                    null,
                    options,
                    options[0]);
            if (sel == null) return;

            switch (sel) {
                case "کل کشور" -> graph.computeMST();
                case "شمال", "مرکز", "جنوب" -> graph.computeMSTForRegion(sel);
            }
            graphPanel.highlightPath(null);   // ⚡ پاک‌کردن هایلایت‌ قبلی
            graphPanel.repaint();
        });

        resetMstBtn.addActionListener(e -> {
            graph.getAllEdges().forEach(ed -> ed.inMST = false);
            graphPanel.repaint();
        });

        reserveRouteBtn.addActionListener(e -> reserveShortestPath());
        suggestRouteBtn.addActionListener(e -> {
            JCheckBox multi = new JCheckBox("چند مقصد");
            JPanel p = new JPanel(new GridLayout(0, 1));
            p.add(new JLabel("نوع مسیر:"));
            p.add(multi);
            int res = JOptionPane.showConfirmDialog(this, p, "انتخاب مسیر",
                    JOptionPane.OK_CANCEL_OPTION);
            if (res != JOptionPane.OK_OPTION) return;
            if (multi.isSelected()) suggestMultiDestinationPath();
            else suggestOptimalPath();
        });

        executeBtn.addActionListener(e -> executeAllReservations());
    }

    private void connectNewNodeWithInput(String newNode) {
        Set<String> nodes = graph.getNodes();
        if (nodes.isEmpty()) return;

        String[] regions = {"شمال", "مرکز", "جنوب"};
        String region = (String) JOptionPane.showInputDialog(
                this, "منطقه دانشگاه:", "انتخاب منطقه",
                JOptionPane.QUESTION_MESSAGE, null, regions, regions[0]);
        if (region != null) graph.regionMap.put(newNode, region);

        JPanel p = new JPanel(new GridLayout(0, 1));
        Map<String, JCheckBox> cbs = new HashMap<>();
        for (String n : nodes) {
            if (n.equals(newNode)) continue;
            JCheckBox cb = new JCheckBox("اتصال به " + n);
            cbs.put(n, cb);
            p.add(cb);
        }

        int res = JOptionPane.showConfirmDialog(this, p,
                "انتخاب دانشگاه‌های متصل", JOptionPane.OK_CANCEL_OPTION);
        if (res != JOptionPane.OK_OPTION) return;

        for (String other : cbs.keySet()) {
            if (!cbs.get(other).isSelected()) continue;
            try {
                int t = Integer.parseInt(JOptionPane.showInputDialog(
                        "⏱ زمان سفر از " + newNode + " به " + other + " (دقیقه):"));
                int c = Integer.parseInt(JOptionPane.showInputDialog(
                        "💰 هزینه سفر از " + newNode + " به " + other + " (تومان):"));
                int cap = Integer.parseInt(JOptionPane.showInputDialog(
                        "👥 ظرفیت مسیر از " + newNode + " به " + other + ":"));
                graph.addEdge(newNode, other, t, c, cap);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this,
                        "⚠️ ورودی نامعتبر. اتصال به " + other + " ایجاد نشد.");
            }
        }
    }

    private void reserveShortestPath() {
        String student = JOptionPane.showInputDialog("نام دانشجو:");
        if (student == null || student.isEmpty()) return;

        String src = JOptionPane.showInputDialog("دانشگاه مبدأ:");
        if (src == null || src.isEmpty() || !graph.getNodes().contains(src)) {
            JOptionPane.showMessageDialog(this, "دانشگاه مبدأ نامعتبر است."); return;
        }
        String dst = JOptionPane.showInputDialog("دانشگاه مقصد:");
        if (dst == null || dst.isEmpty() || !graph.getNodes().contains(dst)) {
            JOptionPane.showMessageDialog(this, "دانشگاه مقصد نامعتبر است."); return;
        }
        if (src.equals(dst)) {
            JOptionPane.showMessageDialog(this, "مبدأ و مقصد نمی‌تواند یکسان باشد."); return;
        }

        List<Edge> path = graph.findShortestPath(src, dst);
        if (path == null) {
            JOptionPane.showMessageDialog(this, "مسیر قابل دستیابی نیست."); return;
        }
        if (!graph.reservePath(path)) {
            JOptionPane.showMessageDialog(this, "ظرفیت مسیر پر است."); return;
        }

        String entry = student + " " + src + " " + dst;
        reservationRequests.add(entry);
        requestListModel.addElement(entry);

        graphPanel.highlightPath(path);
        graphPanel.repaint();
        JOptionPane.showMessageDialog(this, "رزرو ثبت شد. برای اجرای سفر دکمه «اجرای سفر» را بزنید.");
    }

    private void executeAllReservations() {
        if (reservationRequests.isEmpty()) {
            JOptionPane.showMessageDialog(this, "درخواستی برای اجرا وجود ندارد."); return;
        }
        for (String line : reservationRequests) {
            String[] p = line.split(" ");
            if (p.length != 3) continue;
            String student = p[0], src = p[1], dst = p[2];

            List<Edge> path = graph.findShortestPathIgnoreCapacity(src, dst);
            if (path == null) {
                JOptionPane.showMessageDialog(this, "مسیر برای " + line + " پیدا نشد."); continue;
            }
            graph.executePath(path);
            graphPanel.highlightPath(path);
            graphPanel.animateStudent(path, src);
            JOptionPane.showMessageDialog(this, "سفر برای «" + line + "» انجام شد.");
        }
        reservationRequests.clear();
        requestListModel.clear();
        graphPanel.repaint();
    }

    private void suggestOptimalPath() {
        String student = JOptionPane.showInputDialog("نام دانشجو:");
        if (student == null || student.isEmpty()) return;

        String src = JOptionPane.showInputDialog("دانشگاه مبدأ:");
        if (src == null || src.isEmpty() || !graph.getNodes().contains(src)) {
            JOptionPane.showMessageDialog(this, "دانشگاه مبدأ نامعتبر است."); return;
        }
        String dst = JOptionPane.showInputDialog("دانشگاه مقصد:");
        if (dst == null || dst.isEmpty() || !graph.getNodes().contains(dst)) {
            JOptionPane.showMessageDialog(this, "دانشگاه مقصد نامعتبر است."); return;
        }

        Object[] opts = {"زمان", "هزینه", "زمان/هزینه"};
        int ch = JOptionPane.showOptionDialog(this, "مبنای پیشنهاد مسیر چیست؟",
                "ملاک مسیر", JOptionPane.YES_NO_CANCEL_OPTION,
                JOptionPane.QUESTION_MESSAGE, null, opts, opts[0]);

        String crit = switch (ch) { case 0 -> "time"; case 1 -> "cost"; default -> "weight"; };

        List<Edge> path = graph.findOptimalPath(src, dst, crit);
        if (path == null) {
            JOptionPane.showMessageDialog(this, "مسیر یافت نشد یا ظرفیت وجود ندارد."); return;
        }
        int total = path.stream().mapToInt(e ->
                crit.equals("time") ? e.time :
                        crit.equals("cost") ? e.cost : (int) e.weight).sum();

        int conf = JOptionPane.showConfirmDialog(this,
                "مجموع " + (crit.equals("time") ? "زمان" : crit.equals("cost") ? "هزینه" : "زمان/هزینه")
                        + ": " + total + "\nآیا مایل به رزرو این مسیر هستید؟",
                "تأیید رزرو", JOptionPane.YES_NO_OPTION);

        if (conf == JOptionPane.YES_OPTION) {
            boolean ok = graph.reservePath(path);
            JOptionPane.showMessageDialog(this, ok ? "رزرو با موفقیت انجام شد."
                    : "ظرفیت مسیر پر است. دانشجو در صف انتظار قرار گرفت.");
            graphPanel.highlightPath(path);
            graphPanel.repaint();
        }
        graphPanel.animateStudent(path, src);
    }

    private void suggestMultiDestinationPath() {
        String student = JOptionPane.showInputDialog("نام دانشجو:");
        if (student == null || student.isEmpty()) return;

        String src = JOptionPane.showInputDialog("دانشگاه مبدأ:");
        if (src == null || src.isEmpty() || !graph.getNodes().contains(src)) {
            JOptionPane.showMessageDialog(this, "دانشگاه مبدأ نامعتبر است."); return;
        }

        List<String> all = new ArrayList<>(graph.getNodes()); all.remove(src);
        Map<String, JCheckBox> cbs = new HashMap<>();
        JPanel p = new JPanel(new GridLayout(0, 1));
        for (String n : all) { JCheckBox cb = new JCheckBox(n); cbs.put(n, cb); p.add(cb); }
        int res = JOptionPane.showConfirmDialog(this, p, "دانشگاه‌های مقصد:", JOptionPane.OK_CANCEL_OPTION);
        if (res != JOptionPane.OK_OPTION) return;

        List<String> dests = new ArrayList<>();
        cbs.forEach((k, cb) -> { if (cb.isSelected()) dests.add(k); });
        if (dests.isEmpty()) { JOptionPane.showMessageDialog(this, "هیچ مقصدی انتخاب نشده."); return; }

        Object[] opts = {"زمان", "هزینه", "زمان/هزینه"};
        int ch = JOptionPane.showOptionDialog(this, "مبنای پیشنهاد مسیر چیست؟",
                "ملاک مسیر", JOptionPane.YES_NO_CANCEL_OPTION,
                JOptionPane.QUESTION_MESSAGE, null, opts, opts[0]);
        String crit = switch (ch) { case 0 -> "time"; case 1 -> "cost"; default -> "weight"; };

        List<String> full = TSPOptimizer.findOptimalVisitOrder(graph, src, dests, crit);
        if (full == null || full.size() < 2) {
            JOptionPane.showMessageDialog(this, "مسیر مناسب پیدا نشد."); return;
        }

        List<Edge> edges = new ArrayList<>();
        for (int i = 0; i < full.size() - 1; i++) {
            List<Edge> sub = graph.findOptimalPath(full.get(i), full.get(i + 1), crit);
            if (sub == null) { JOptionPane.showMessageDialog(this,
                    "مسیر بین " + full.get(i) + " و " + full.get(i + 1) + " یافت نشد."); return; }
            edges.addAll(sub);
        }
        int total = edges.stream().mapToInt(e ->
                crit.equals("time") ? e.time :
                        crit.equals("cost") ? e.cost : (int) e.weight).sum();

        int conf = JOptionPane.showConfirmDialog(this,
                "مسیر پیشنهادی:\n" + String.join(" → ", full) +
                        "\nمجموع " + (crit.equals("time") ? "زمان" : crit.equals("cost") ? "هزینه" : "زمان/هزینه")
                        + ": " + total +
                        "\nآیا مایل به رزرو این مسیر هستید؟",
                "تأیید رزرو", JOptionPane.YES_NO_OPTION);

        if (conf == JOptionPane.YES_OPTION) {
            boolean ok = graph.reservePath(edges);
            JOptionPane.showMessageDialog(this, ok ? "رزرو با موفقیت انجام شد."
                    : "ظرفیت مسیر پر است. دانشجو در صف انتظار قرار گرفت.");
            graphPanel.highlightPath(edges);
            graphPanel.repaint();
            graphPanel.animateStudent(edges, src);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new Main().setVisible(true));
    }
}
