import javax.swing.*;
import javax.swing.text.*;
import java.awt.*;

public class LogPanel extends JPanel {
    private final JTextPane pane;
    private final StyledDocument doc;

    private static final Color C_REQ = new Color(0xBA7517);
    private static final Color C_REP = new Color(0x185FA5);
    private static final Color C_CS = new Color(0x1D9E75);
    private static final Color C_REL = new Color(0x993556);
    private static final Color C_SEND = new Color(0x7C3AED);
    private static final Color C_INFO = new Color(0x64748B);

    public LogPanel() {
        setLayout(new BorderLayout());
        setBackground(new Color(0x18181b));

        pane = new JTextPane();
        pane.setEditable(false);
        pane.setBackground(new Color(0x18181b));
        pane.setForeground(new Color(0xf4f4f5));
        pane.setFont(new Font("Monospaced", Font.PLAIN, 11));
        doc = pane.getStyledDocument();

        JScrollPane scroll = new JScrollPane(pane);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(new Color(0x18181b));
        add(scroll, BorderLayout.CENTER);

        JButton clear = new JButton("Xóa");
        clear.setFont(new Font("SansSerif", Font.BOLD, 10));
        clear.setFocusPainted(false);
        clear.setBackground(new Color(0x27272a));
        clear.setForeground(new Color(0xa1a1aa));
        clear.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(0x3f3f46), 1, true),
            BorderFactory.createEmptyBorder(4, 10, 4, 10)
        ));
        clear.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        clear.addActionListener(e -> {
            try {
                doc.remove(0, doc.getLength());
                pane.setCaretPosition(0);
            } catch (Exception ignored) {
            }
        });
        JPanel bot = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 2));
        bot.setBackground(new Color(0x18181b));
        bot.add(clear);
        add(bot, BorderLayout.SOUTH);
    }

    public void clear() {
        SwingUtilities.invokeLater(() -> {
            try {
                doc.remove(0, doc.getLength());
                pane.setCaretPosition(0);
            } catch (Exception ignored) {}
        });
    }

    public void addEntry(String raw) {
        SwingUtilities.invokeLater(() -> {
            try {
                String[] parts = raw.split("\\|", 2);
                String type = parts[0];
                String text = parts.length > 1 ? parts[1] : raw;

                Color color;
                switch (type) {
                    case "REQUEST":
                        color = C_REQ;
                        break;
                    case "REPLY":
                        color = C_REP;
                        break;
                    case "CS":
                        color = C_CS;
                        break;
                    case "REL":
                        color = C_REL;
                        break;
                    case "SEND":
                        color = C_SEND;
                        break;
                    default:
                        color = C_INFO;
                        break;
                }

                String prefix;
                switch (type) {
                    case "REQUEST":
                        prefix = "▶ REQ   ";
                        break;
                    case "REPLY":
                        prefix = "◀ REPLY ";
                        break;
                    case "CS":
                        prefix = "★ CS    ";
                        break;
                    case "REL":
                        prefix = "◇ REL   ";
                        break;
                    case "SEND":
                        prefix = "➤ SEND  ";
                        break;
                    default:
                        prefix = "  INFO  ";
                        break;
                }

                SimpleAttributeSet attr = new SimpleAttributeSet();
                StyleConstants.setForeground(attr, color);
                StyleConstants.setFontSize(attr, 11);
                StyleConstants.setFontFamily(attr, "Monospaced");
                doc.insertString(doc.getLength(), prefix + text + "\n", attr);
                pane.setCaretPosition(doc.getLength());
            } catch (BadLocationException ignored) {
            }
        });
    }
}
