import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

public class ElevatorFrame extends JFrame {
    static final Color NAVY = new Color(18, 32, 58), ACCENT = new Color(0, 140, 200),
            GREEN = new Color(30, 160, 95), ORANGE = new Color(240, 140, 30),
            RED = new Color(205, 65, 65), BG = new Color(238, 242, 248),
            TEXT = new Color(40, 50, 70), MUTED = new Color(120, 132, 154),
            KEY = new Color(52, 73, 110);
    private static final int H = 44, FLOORS = Scheduler.FLOORS;

    /** Rounded, flat button used everywhere. */
    static class Btn extends JButton {
        private Color base;
        private boolean hover;

        Btn(String text, Color base) {
            super(text);
            this.base = base;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setForeground(Color.WHITE);
            setFont(new Font("Segoe UI", Font.BOLD, 13));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                public void mouseExited(MouseEvent e) { hover = false; repaint(); }
            });
        }

        Btn size(int w, int h) { setPreferredSize(new Dimension(w, h)); return this; }

        void setBase(Color c) { if (!c.equals(base)) { base = c; repaint(); } }

        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setColor(getModel().isPressed() ? base.darker() : hover ? base.brighter() : base);
            g.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
            g.setColor(getForeground());
            g.setFont(getFont());
            FontMetrics fm = g.getFontMetrics();
            g.drawString(getText(), (getWidth() - fm.stringWidth(getText())) / 2,
                    (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
            g.dispose();
        }
    }

    private final DoublyLinkedList pending = new DoublyLinkedList();
    private final RequestStack history = new RequestStack();
    private final Scheduler scheduler = new Scheduler();
    private final boolean[] requested = new boolean[FLOORS + 1];
    private final Btn[] keys = new Btn[FLOORS + 1];
    private final Btn[] upBtn = new Btn[FLOORS + 1];
    private final Btn[] dnBtn = new Btn[FLOORS + 1];

    private int pos = 0, step = 0, wait = 0, distance = 0;

    private final JComboBox<String> algorithm = new JComboBox<>(new String[]{"FCFS", "SCAN"});
    private final Btn start = new Btn("Start", GREEN).size(90, 32);
    private JLabel floorValue, dirValue, distValue;
    private final JLabel queue = new JLabel("empty");
    private final JTextArea log = new JTextArea();
    private final CompareBars bars = new CompareBars();
    private final Building building = new Building();
    private final Timer timer = new Timer(35, e -> tick());

    public ElevatorFrame(String user) {
        super("Elevator Scheduling System");
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(BG);

        // ---------- header ----------
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(NAVY);
        header.setBorder(BorderFactory.createEmptyBorder(12, 18, 12, 18));
        JLabel title = new JLabel("ELEVATOR SCHEDULING SYSTEM");
        title.setForeground(Color.WHITE);
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        JPanel userBox = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        userBox.setOpaque(false);
        JLabel who = new JLabel("Logged in: " + user);
        who.setForeground(new Color(170, 190, 220));
        who.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        Btn logout = new Btn("Logout", RED).size(80, 30);
        logout.addActionListener(e -> { timer.stop(); dispose(); new LoginFrame().setVisible(true); });
        userBox.add(who);
        userBox.add(logout);
        header.add(title, BorderLayout.WEST);
        header.add(userBox, BorderLayout.EAST);

        // ---------- right side cards ----------
        JPanel right = new JPanel() {
            public Dimension getPreferredSize() { return new Dimension(560, super.getPreferredSize().height); }
        };
        right.setLayout(new BoxLayout(right, BoxLayout.Y_AXIS));
        right.setOpaque(false);

        JPanel c1 = card("Control panel");
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        row.setOpaque(false);
        JLabel al = new JLabel("Algorithm");
        al.setFont(new Font("Segoe UI", Font.BOLD, 13));
        al.setForeground(TEXT);
        algorithm.setPreferredSize(new Dimension(80, 32));
        algorithm.setFont(new Font("Segoe UI", Font.BOLD, 13));
        Btn cancel = new Btn("Cancel Last", ORANGE).size(110, 32);
        Btn reset = new Btn("Reset", RED).size(80, 32);
        start.addActionListener(e -> toggle());
        cancel.addActionListener(e -> cancelLast());
        reset.addActionListener(e -> reset());
        algorithm.addActionListener(e -> refresh());
        row.add(al); row.add(algorithm); row.add(start); row.add(cancel); row.add(reset);
        c1.add(row, BorderLayout.CENTER);

        JPanel c2 = card("Inside elevator - choose destination");
        JPanel grid = new JPanel(new GridLayout(2, 5, 8, 8));
        grid.setOpaque(false);
        grid.setPreferredSize(new Dimension(100, 62));
        for (int f = FLOORS; f >= 1; f--) {
            final int fl = f;
            keys[f] = new Btn(String.valueOf(f), KEY);
            keys[f].setFont(new Font("Segoe UI", Font.BOLD, 15));
            keys[f].addActionListener(e -> addRequest(fl));
            grid.add(keys[f]);
        }
        c2.add(grid, BorderLayout.CENTER);

        JPanel c3 = card("Status");
        JPanel tiles = new JPanel(new GridLayout(1, 3, 10, 0));
        tiles.setOpaque(false);
        floorValue = tile(tiles, "CURRENT FLOOR");
        dirValue = tile(tiles, "STATE");
        distValue = tile(tiles, "DISTANCE TRAVELLED");
        c3.add(tiles, BorderLayout.CENTER);

        JPanel c4 = card("Request queue (doubly linked list)");
        queue.setFont(new Font(Font.MONOSPACED, Font.BOLD, 14));
        queue.setForeground(ACCENT);
        c4.add(queue, BorderLayout.CENTER);

        JPanel c5 = card("Estimated distance for pending requests: FCFS vs SCAN");
        c5.add(bars, BorderLayout.CENTER);

        JPanel[] cards = {c1, c2, c3, c4, c5};
        for (JPanel c : cards) { right.add(c); right.add(Box.createVerticalStrut(8)); }
        right.add(Box.createVerticalGlue());

        // ---------- log ----------
        log.setEditable(false);
        log.setBackground(new Color(18, 26, 44));
        log.setForeground(new Color(120, 230, 160));
        log.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        log.setMargin(new Insets(4, 8, 4, 8));
        JScrollPane sp = new JScrollPane(log);
        sp.setPreferredSize(new Dimension(100, 80));
        sp.setBorder(BorderFactory.createLineBorder(new Color(30, 45, 75)));
        JPanel logWrap = new JPanel(new BorderLayout());
        logWrap.setOpaque(false);
        logWrap.setBorder(BorderFactory.createEmptyBorder(0, 14, 12, 14));
        logWrap.add(sp);

        JPanel left = new JPanel(new BorderLayout());
        left.setBorder(BorderFactory.createLineBorder(new Color(215, 222, 235)));
        left.add(building);
        JPanel center = new JPanel(new BorderLayout(14, 0));
        center.setOpaque(false);
        center.setBorder(BorderFactory.createEmptyBorder(12, 14, 10, 14));
        center.add(left, BorderLayout.WEST);
        center.add(right, BorderLayout.CENTER);

        root.add(header, BorderLayout.NORTH);
        root.add(center, BorderLayout.CENTER);
        root.add(logWrap, BorderLayout.SOUTH);
        setContentPane(root);

        log("Welcome " + user + ". Add requests, then press Start.");
        refresh();
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setResizable(false);
        pack();
        setLocationRelativeTo(null);
    }

    private JPanel card(String title) {
        JPanel p = new JPanel(new BorderLayout(0, 6)) {
            public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
        };
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(215, 222, 235)),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)));
        JLabel t = new JLabel(title.toUpperCase());
        t.setFont(new Font("Segoe UI", Font.BOLD, 11));
        t.setForeground(MUTED);
        p.add(t, BorderLayout.NORTH);
        return p;
    }

    private JLabel tile(JPanel row, String caption) {
        JPanel t = new JPanel(new BorderLayout());
        t.setBackground(NAVY);
        t.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        JLabel value = new JLabel("-", SwingConstants.CENTER);
        value.setForeground(Color.WHITE);
        value.setFont(new Font("Segoe UI", Font.BOLD, 20));
        JLabel cap = new JLabel(caption, SwingConstants.CENTER);
        cap.setForeground(new Color(150, 170, 200));
        cap.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        t.add(value, BorderLayout.CENTER);
        t.add(cap, BorderLayout.SOUTH);
        row.add(t);
        return value;
    }

    private void log(String s) {
        log.append(s + "\n");
        log.setCaretPosition(log.getDocument().getLength());
    }

    private void toggle() {
        if (timer.isRunning()) timer.stop(); else timer.start();
        start.setText(timer.isRunning() ? "Pause" : "Start");
        start.setBase(timer.isRunning() ? KEY : GREEN);
        refresh();
    }

    private void reset() {
        timer.stop();
        start.setText("Start");
        start.setBase(GREEN);
        while (!pending.isEmpty()) pending.removeLast();
        while (!history.isEmpty()) history.pop();
        java.util.Arrays.fill(requested, false);
        pos = 0; step = 0; wait = 0; distance = 0;
        scheduler.up = true;
        log("System reset");
        refresh();
    }

    private void addRequest(int floor) {
        if (pending.contains(floor)) { log("Floor " + floor + " is already requested"); return; }
        if (pos == (floor - 1) * H) { log("Lift is already at floor " + floor); return; }
        pending.addLast(floor);
        history.push(floor);
        requested[floor] = true;
        log("Request added: floor " + floor);
        refresh();
    }

    private void cancelLast() {
        while (!history.isEmpty()) {
            int floor = history.pop();
            if (pending.remove(floor)) { // skip requests that were already served
                requested[floor] = false;
                log("Cancelled: floor " + floor);
                refresh();
                return;
            }
        }
        log("Nothing to cancel");
    }

    private boolean fcfs() { return algorithm.getSelectedIndex() == 0; }

    private void tick() {
        if (wait > 0) { wait--; refresh(); return; } // doors open
        if (pos % H == 0) {
            int floor = pos / H + 1;
            // FCFS serves only the first request, SCAN serves every requested floor it reaches
            boolean serve = fcfs() ? !pending.isEmpty() && pending.head.floor == floor
                                   : pending.contains(floor);
            if (serve) {
                pending.remove(floor);
                requested[floor] = false;
                wait = 25;
                log("Served: floor " + floor);
                refresh();
                return;
            }
            int target = scheduler.next(pending, floor, fcfs());
            if (target == 0) return;
            step = Integer.signum(target - floor);
        }
        pos += step * 4;
        if (pos % H == 0) distance++;
        refresh();
    }

    private String direction() {
        if (wait > 0) return "Doors open";
        if (!timer.isRunning()) return "Paused";
        if (pos % H == 0 && pending.isEmpty()) return "Idle";
        return step > 0 ? "Moving up" : step < 0 ? "Moving down" : "Idle";
    }

    private void refresh() {
        int floor = pos / H + 1;
        floorValue.setText(String.valueOf(floor));
        dirValue.setText(direction());
        distValue.setText(String.valueOf(distance));
        queue.setText(fcfs() ? pending.toString() : pending.sortedCopy().toString());
        bars.fcfs = scheduler.fcfsDistance(pending.head, floor);
        bars.scan = scheduler.scanDistance(pending, floor);
        bars.repaint();
        for (int f = 1; f <= FLOORS; f++) {
            keys[f].setBase(requested[f] ? ORANGE : KEY);
            if (upBtn[f] != null) upBtn[f].setBase(requested[f] ? ORANGE : ACCENT);
            if (dnBtn[f] != null) dnBtn[f].setBase(requested[f] ? ORANGE : ACCENT);
        }
        building.repaint();
    }

    /** Two horizontal bars comparing the estimated distances. */
    private class CompareBars extends JPanel {
        int fcfs, scan;

        CompareBars() {
            setBackground(Color.WHITE);
            setPreferredSize(new Dimension(100, 50));
        }

        protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int max = Math.max(1, Math.max(fcfs, scan));
            int barMax = getWidth() - 140;
            bar(g, "FCFS", fcfs, max, barMax, 2, ACCENT);
            bar(g, "SCAN", scan, max, barMax, 28, GREEN);
            g.dispose();
        }

        private void bar(Graphics2D g, String name, int val, int max, int barMax, int y, Color c) {
            g.setFont(new Font("Segoe UI", Font.BOLD, 12));
            g.setColor(TEXT);
            g.drawString(name, 0, y + 14);
            g.setColor(new Color(232, 236, 244));
            g.fillRoundRect(48, y, barMax, 18, 10, 10);
            g.setColor(c);
            if (val > 0) g.fillRoundRect(48, y, Math.max(10, val * barMax / max), 18, 10, 10);
            g.setColor(TEXT);
            g.drawString(val + " floors", 48 + barMax + 10, y + 14);
        }
    }

    /** Shaft, lift car with doors, floor badges, and the Up/Down hall buttons. */
    private class Building extends JPanel {
        Building() {
            setLayout(null);
            setBackground(Color.WHITE);
            setPreferredSize(new Dimension(300, FLOORS * H));
            for (int f = 1; f <= FLOORS; f++) {
                int y = (FLOORS - f) * H + 8;
                if (f < FLOORS) upBtn[f] = hall("\u25B2", f, 188, y);
                if (f > 1) dnBtn[f] = hall("\u25BC", f, 242, y);
            }
        }

        private Btn hall(String text, int floor, int x, int y) {
            Btn b = new Btn(text, ACCENT);
            b.addActionListener(e -> addRequest(floor));
            b.setBounds(x, y, 48, H - 16);
            add(b);
            return b;
        }

        protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int h = FLOORS * H;
            g.setColor(new Color(30, 42, 66));
            g.fillRect(92, 0, 80, h);
            for (int f = 1; f <= FLOORS; f++) {
                int y = (FLOORS - f) * H;
                if (f % 2 == 0) { g.setColor(new Color(246, 248, 252)); g.fillRect(0, y, 92, H); g.fillRect(172, y, 128, H); }
                g.setColor(new Color(220, 226, 236));
                g.drawLine(0, y, 92, y);
                g.drawLine(172, y, 300, y);
                g.setColor(new Color(50, 64, 94));
                g.drawLine(92, y, 172, y);
                boolean lit = requested[f];
                g.setColor(lit ? ORANGE : new Color(225, 230, 240));
                g.fillOval(12, y + H / 2 - 13, 26, 26);
                g.setColor(lit ? Color.WHITE : TEXT);
                g.setFont(new Font("Segoe UI", Font.BOLD, 12));
                FontMetrics fm = g.getFontMetrics();
                String s = String.valueOf(f);
                g.drawString(s, 25 - fm.stringWidth(s) / 2, y + H / 2 + fm.getAscent() / 2 - 1);
                g.setColor(MUTED);
                g.setFont(new Font("Segoe UI", Font.PLAIN, 11));
                g.drawString("Floor", 46, y + H / 2 + 4);
            }
            // lift car
            int cx = 98, cw = 68, cy = (FLOORS - 1) * H - pos + 3, ch = H - 6;
            g.setPaint(new GradientPaint(0, cy, new Color(205, 211, 224), 0, cy + ch, new Color(150, 158, 178)));
            g.fillRoundRect(cx, cy, cw, ch, 8, 8);
            int dw = cw - 12;
            if (wait > 0) {
                g.setColor(new Color(255, 226, 150));
                g.fillRect(cx + 6, cy + 5, dw, ch - 10);
                g.setColor(new Color(120, 128, 148));
                g.fillRect(cx + 6, cy + 5, (dw - 18) / 2, ch - 10);
                g.fillRect(cx + 6 + dw - (dw - 18) / 2, cy + 5, (dw - 18) / 2, ch - 10);
            } else {
                g.setColor(new Color(120, 128, 148));
                g.fillRect(cx + 6, cy + 5, dw, ch - 10);
                g.setColor(new Color(80, 88, 108));
                g.drawLine(cx + cw / 2, cy + 5, cx + cw / 2, cy + ch - 5);
            }
            g.dispose();
        }
    }
}
