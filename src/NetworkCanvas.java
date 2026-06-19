import javax.swing.*;
import java.awt.*;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Supplier;

public class NetworkCanvas extends JPanel {

    public static class Packet {
        int fromId;
        int toId;
        double progress; // 0.0 to 1.0
        Color color;

        public Packet(int fromId, int toId, Color color) {
            this.fromId = fromId;
            this.toId = toId;
            this.progress = 0.0;
            this.color = color;
        }
    }

    private final List<NodeInfo> allNodes;
    private final int selfId;
    private final RAEngine engine;
    private final Supplier<Integer> speedSupplier;

    private final List<Packet> packets = new CopyOnWriteArrayList<>();
    private final Map<Integer, Point> nodeCoords = new ConcurrentHashMap<>();

    // Colors matching the design
    private static final Color BG_COLOR = new Color(0x18181b); // dark zinc background
    private static final Color C_IDLE = new Color(0x52525b); // Gray
    private static final Color C_WANT = new Color(0xef9f27); // Yellow/Orange
    private static final Color C_WAIT = new Color(0xe24b4a); // Red (Waiting for Reply)
    private static final Color C_CS = new Color(0x1d9e75); // Green (In CS)

    public NetworkCanvas(List<NodeInfo> allNodes, int selfId, RAEngine engine, Supplier<Integer> speedSupplier) {
        this.allNodes = allNodes;
        this.selfId = selfId;
        this.engine = engine;
        this.speedSupplier = speedSupplier;

        setBackground(BG_COLOR);
        setBorder(BorderFactory.createLineBorder(new Color(0x27272a), 1));

        // Animation Timer (50 FPS)
        Timer timer = new Timer(20, e -> {
            int speed = speedSupplier.get();
            double step = 0.015 * speed; // speed multiplier
            boolean needsRepaint = !packets.isEmpty();
            for (Packet p : packets) {
                p.progress += step;
                if (p.progress >= 1.0) {
                    packets.remove(p);
                }
            }
            // Always repaint to keep UI synchronized with other state changes
            repaint();
        });
        timer.start();
    }

    public void animateMessage(int fromId, int toId, Color color) {
        packets.add(new Packet(fromId, toId, color));
        repaint();
    }

    public void handleLogMessage(String raw) {
        if (raw == null) return;
        try {
            String[] parts = raw.split("\\|", 2);
            if (parts.length < 2) return;
            String category = parts[0];
            String content = parts[1];

            int from = -1;
            int to = -1;
            Color color = Color.GRAY;

            if (category.equals("SEND")) {
                // Example: "→ P2 : REQUEST..."
                from = selfId;
                int markerIdx = content.indexOf(" :");
                if (markerIdx > 2) {
                    String targetName = content.substring(2, markerIdx).trim(); // "P2"
                    to = Integer.parseInt(targetName.substring(1)) - 1;
                }
                if (content.contains("REQUEST")) {
                    color = C_WANT;
                } else if (content.contains("REPLY")) {
                    color = new Color(0x3b82f6); // blue line/packet for REPLY
                }
            } else if (category.equals("REQUEST") && content.startsWith("←")) {
                // Example: "← P2 gửi REQUEST (ts=..."
                to = selfId;
                int spaceIdx = content.indexOf(" gửi");
                if (spaceIdx > 2) {
                    String senderName = content.substring(2, spaceIdx).trim(); // "P2"
                    from = Integer.parseInt(senderName.substring(1)) - 1;
                }
                color = C_WANT;
            } else if (category.equals("REPLY") && content.startsWith("←")) {
                // Example: "← P2 gửi REPLY (..."
                to = selfId;
                int spaceIdx = content.indexOf(" gửi");
                if (spaceIdx > 2) {
                    String senderName = content.substring(2, spaceIdx).trim(); // "P2"
                    from = Integer.parseInt(senderName.substring(1)) - 1;
                }
                color = new Color(0x3b82f6);
            }

            if (from != -1 && to != -1 && from < allNodes.size() && to < allNodes.size()) {
                animateMessage(from, to, color);
            }
        } catch (Exception ignored) {}
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();
        int cx = w / 2;
        int cy = h / 2 - 10;
        int rNetwork = Math.min(w, h) / 2 - 60;
        if (rNetwork < 40) rNetwork = 60;

        int n = allNodes.size();

        // 1. Compute coordinates for each node
        nodeCoords.clear();
        for (int i = 0; i < n; i++) {
            double angle = i * (2.0 * Math.PI / n) - Math.PI / 2.0; // Start at top
            int nx = (int) (cx + rNetwork * Math.cos(angle));
            int ny = (int) (cy + rNetwork * Math.sin(angle));
            nodeCoords.put(allNodes.get(i).id, new Point(nx, ny));
        }

        // 2. Draw connections (dashed guide lines)
        g2.setColor(new Color(0x27272a));
        g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1.0f, new float[]{6.0f, 4.0f}, 0.0f));
        g2.drawOval(cx - rNetwork, cy - rNetwork, rNetwork * 2, rNetwork * 2);

        // 3. Draw packets
        g2.setStroke(new BasicStroke(2.0f));
        for (Packet p : packets) {
            Point pFrom = nodeCoords.get(p.fromId);
            Point pTo = nodeCoords.get(p.toId);
            if (pFrom != null && pTo != null) {
                // Draw connection line
                g2.setColor(new Color(p.color.getRed(), p.color.getGreen(), p.color.getBlue(), 60)); // faint line
                g2.drawLine(pFrom.x, pFrom.y, pTo.x, pTo.y);

                // Draw moving dot
                int px = (int) (pFrom.x + p.progress * (pTo.x - pFrom.x));
                int py = (int) (pFrom.y + p.progress * (pTo.y - pFrom.y));
                g2.setColor(p.color);
                g2.fillOval(px - 6, py - 6, 12, 12);
            }
        }

        // 4. Draw nodes
        int nodeRadius = 24;
        for (int i = 0; i < n; i++) {
            NodeInfo ni = allNodes.get(i);
            Point pt = nodeCoords.get(ni.id);
            if (pt == null) continue;

            // Determine state color
            Color nodeColor = C_IDLE;
            if (ni.id == selfId) {
                switch (engine.getState()) {
                    case IDLE:
                        nodeColor = C_IDLE;
                        break;
                    case WANT:
                        // If we are waiting for replies, draw as C_WAIT (Red), else C_WANT
                        nodeColor = (engine.getReplyCount() < engine.getPeerCount()) ? C_WAIT : C_WANT;
                        break;
                    case CS:
                        nodeColor = C_CS;
                        break;
                }
            } else {
                // Peer node
                // Check if in deferred queue
                if (engine.getDeferredQueue().contains(ni.id)) {
                    nodeColor = C_WANT; // Wants CS
                }
            }

            // Fill node circle
            g2.setColor(nodeColor);
            g2.fillOval(pt.x - nodeRadius, pt.y - nodeRadius, nodeRadius * 2, nodeRadius * 2);

            // Draw border
            if (ni.id == selfId) {
                g2.setColor(new Color(0x3b82f6)); // Blue highlight for self
                g2.setStroke(new BasicStroke(3.0f));
            } else {
                g2.setColor(new Color(0x27272a));
                g2.setStroke(new BasicStroke(1.5f));
            }
            g2.drawOval(pt.x - nodeRadius, pt.y - nodeRadius, nodeRadius * 2, nodeRadius * 2);

            // Draw label P1, P2...
            g2.setColor(Color.WHITE);
            g2.setFont(new Font("SansSerif", Font.BOLD, 12));
            String name = ni.getName();
            FontMetrics fm = g2.getFontMetrics();
            int tx = pt.x - fm.stringWidth(name) / 2;
            int ty = pt.y + fm.getAscent() / 2 - 2;
            g2.drawString(name, tx, ty);

            // Draw details (host:port) above/below the circle
            g2.setFont(new Font("SansSerif", Font.PLAIN, 10));
            g2.setColor(new Color(0xa1a1aa));
            String detail = ni.host + ":" + ni.port;
            FontMetrics fm2 = g2.getFontMetrics();
            int tdx = pt.x - fm2.stringWidth(detail) / 2;
            int tdy = pt.y + (pt.y < cy ? -nodeRadius - 5 : nodeRadius + 13);
            g2.drawString(detail, tdx, tdy);
        }

        // 5. Draw Legend at the bottom
        int ly = h - 28;
        g2.setFont(new Font("SansSerif", Font.BOLD, 11));
        g2.setColor(new Color(0xd4d4d8));
        String textLabel = "Chú thích:";
        int lx = 16;
        g2.drawString(textLabel, lx, ly);
        lx += g2.getFontMetrics().stringWidth(textLabel) + 12;

        g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
        lx = drawLegendItem(g2, lx, ly, "Idle", C_IDLE, false);
        lx = drawLegendItem(g2, lx, ly, "Muốn vào CS", C_WANT, false);
        lx = drawLegendItem(g2, lx, ly, "Chờ REPLY", C_WAIT, false);
        lx = drawLegendItem(g2, lx, ly, "Trong CS", C_CS, false);
        lx = drawLegendItem(g2, lx, ly, "REQUEST", C_WANT, true);
        lx = drawLegendItem(g2, lx, ly, "REPLY", new Color(0x3b82f6), true);
    }

    private int drawLegendItem(Graphics2D g2, int x, int y, String label, Color color, boolean isLine) {
        if (isLine) {
            g2.setColor(color);
            g2.setStroke(new BasicStroke(2.0f));
            g2.drawLine(x, y - 4, x + 16, y - 4);
            x += 22;
        } else {
            g2.setColor(color);
            g2.fillOval(x, y - 8, 8, 8);
            x += 14;
        }
        g2.setColor(new Color(0xa1a1aa));
        g2.drawString(label, x, y);
        return x + g2.getFontMetrics().stringWidth(label) + 16;
    }
}
