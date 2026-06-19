import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.util.List;

public class StatePanel extends JPanel {
    private final DefaultTableModel model;
    private final JTable table;

    public StatePanel() {
        setLayout(new BorderLayout());
        setBackground(new Color(0x18181b));

        String[] cols = {"P", "Host:Port", "Trạng thái", "Clock", "Reply", "Queue"};
        model = new DefaultTableModel(cols, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(model);
        table.setFont(new Font("SansSerif", Font.PLAIN, 12));
        table.setRowHeight(24);
        table.setBackground(new Color(0x18181b));
        table.setForeground(new Color(0xf4f4f5));
        table.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 11));
        table.getTableHeader().setBackground(new Color(0x27272a));
        table.getTableHeader().setForeground(new Color(0xa1a1aa));
        table.getTableHeader().setBorder(BorderFactory.createLineBorder(new Color(0x27272a)));
        table.setShowGrid(true);
        table.setGridColor(new Color(0x27272a));
        table.setFillsViewportHeight(true);

        // Custom renderer for standard cells
        DefaultTableCellRenderer cellRenderer = new DefaultTableCellRenderer() {
            public Component getTableCellRendererComponent(JTable t, Object v,
                    boolean sel, boolean foc, int row, int col) {
                Component c = super.getTableCellRendererComponent(t, v, sel, foc, row, col);
                c.setBackground(new Color(0x18181b));
                c.setForeground(new Color(0xf4f4f5));
                return c;
            }
        };
        for (int i = 0; i < cols.length; i++) {
            if (i != 2) {
                table.getColumnModel().getColumn(i).setCellRenderer(cellRenderer);
            }
        }

        // Custom renderer for state column (index 2)
        table.getColumnModel().getColumn(2).setCellRenderer(new DefaultTableCellRenderer() {
            public Component getTableCellRendererComponent(JTable t, Object v,
                    boolean sel, boolean foc, int row, int col) {
                super.getTableCellRendererComponent(t, v, sel, foc, row, col);
                setBackground(new Color(0x18181b));
                String s = String.valueOf(v);
                Color c;
                switch (s) {
                    case "IDLE":
                        c = new Color(0x888888);
                        break;
                    case "WANT":
                        c = new Color(0xEF9F27);
                        break;
                    case "CS ✓":
                        c = new Color(0x1D9E75);
                        break;
                    default:
                        c = Color.GRAY;
                        break;
                }
                setForeground(c);
                setFont(getFont().deriveFont(Font.BOLD));
                return this;
            }
        });

        // Column widths
        int[] widths = {45, 110, 80, 50, 55, 90};
        for (int i = 0; i < widths.length; i++)
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);

        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getViewport().setBackground(new Color(0x18181b));
        add(scrollPane, BorderLayout.CENTER);
    }

    /**
     * Cập nhật bảng. selfId là ID của tiến trình đang chạy trên máy này.
     */
    public void update(List<NodeInfo> allNodes, RAEngine engine, int selfId) {
        SwingUtilities.invokeLater(() -> {
            model.setRowCount(0);
            for (NodeInfo ni : allNodes) {
                String stateStr, clock, reply, queue;
                if (ni.id == selfId) {
                    switch (engine.getState()) {
                        case IDLE:
                            stateStr = "IDLE";
                            break;
                        case WANT:
                            stateStr = "WANT";
                            break;
                        case CS:
                            stateStr = "CS ✓";
                            break;
                        default:
                            stateStr = "—";
                            break;
                    }
                    clock  = String.valueOf(engine.getClock());
                    reply  = engine.getReplyCount() + "/" + engine.getPeerCount();
                    queue  = engine.getDeferredQueue().isEmpty() ? "—"
                             : engine.getDeferredQueue().stream()
                               .map(id -> "P"+(id+1)).reduce((a,b)->a+","+b).orElse("—");
                } else {
                    stateStr = "—";
                    clock    = "—";
                    reply    = "—";
                    queue    = "—";
                }
                boolean isSelf = ni.id == selfId;
                model.addRow(new Object[]{
                    (isSelf ? "▶ " : "  ") + ni.getName(),
                    ni.host + ":" + ni.port,
                    stateStr, clock, reply, queue
                });
            }
        });
    }
}
