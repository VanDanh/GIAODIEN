import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.util.*;
import java.util.List;

/**
 * Dialog cấu hình khi khởi động:
 *  - Chọn ID tiến trình này
 *  - Nhập danh sách các peer (host:port)
 */
public class SetupDialog extends JDialog {

    private JSpinner   myIdSpinner;
    private JSpinner   myPortSpinner;
    private JTextArea  peersArea;
    private boolean    confirmed = false;

    // Kết quả
    public int         myId;
    public int         myPort;
    public List<NodeInfo> allNodes; // bao gồm cả bản thân

    public SetupDialog(Frame parent) {
        super(parent, "Cấu hình tiến trình", true);
        buildUI();
        pack();
        setLocationRelativeTo(parent);
    }

    private void buildUI() {
        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(new EmptyBorder(16, 20, 16, 20));
        root.setBackground(Color.WHITE);

        // ── Tiêu đề ──
        JLabel title = new JLabel("Ricart & Agrawala — Cấu hình mạng");
        title.setFont(new Font("SansSerif", Font.BOLD, 14));
        title.setBorder(new EmptyBorder(0, 0, 8, 0));
        root.add(title, BorderLayout.NORTH);

        // ── Form ──
        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 4, 4, 4);
        c.anchor = GridBagConstraints.WEST;

        // My ID
        c.gridx=0; c.gridy=0; form.add(new JLabel("ID của tiến trình này (0-based):"), c);
        myIdSpinner = new JSpinner(new SpinnerNumberModel(0, 0, 20, 1));
        myIdSpinner.setPreferredSize(new Dimension(70, 26));
        c.gridx=1; form.add(myIdSpinner, c);

        // My Port
        c.gridx=0; c.gridy=1; form.add(new JLabel("Port lắng nghe:"), c);
        myPortSpinner = new JSpinner(new SpinnerNumberModel(5000, 1024, 65535, 1));
        myPortSpinner.setPreferredSize(new Dimension(90, 26));
        c.gridx=1; form.add(myPortSpinner, c);

        // Peers
        c.gridx=0; c.gridy=2; c.anchor=GridBagConstraints.NORTHWEST;
        form.add(new JLabel("<html>Danh sách TẤT CẢ tiến trình<br>(kể cả bản thân, mỗi dòng:<br><b>id,host,port</b>):</html>"), c);

        peersArea = new JTextArea(6, 22);
        peersArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        peersArea.setText(
            "0,localhost,5000\n" +
            "1,localhost,5001\n" +
            "2,localhost,5002"
        );
        peersArea.setBorder(BorderFactory.createLineBorder(new Color(0xCCCCCC)));
        c.gridx=1; c.gridy=2; form.add(new JScrollPane(peersArea), c);

        // Gợi ý
        c.gridx=0; c.gridy=3; c.gridwidth=2; c.anchor=GridBagConstraints.WEST;
        JLabel hint = new JLabel("<html><font color='#888888'>💡 Mỗi máy chạy 1 tiến trình với ID và port riêng.<br>" +
                "Các máy trong cùng mạng LAN dùng IP thật thay vì localhost.</font></html>");
        hint.setFont(new Font("SansSerif", Font.PLAIN, 11));
        form.add(hint, c);

        root.add(form, BorderLayout.CENTER);

        // ── Buttons ──
        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        btns.setBackground(Color.WHITE);
        JButton cancel = new JButton("Hủy");
        JButton ok     = new JButton("Khởi động");
        ok.setBackground(new Color(0x3B82F6));
        ok.setForeground(Color.WHITE);
        ok.setFocusPainted(false);
        ok.setFont(new Font("SansSerif", Font.BOLD, 12));
        cancel.addActionListener(e -> dispose());
        ok.addActionListener(e -> onOk());
        btns.add(cancel);
        btns.add(ok);
        root.add(btns, BorderLayout.SOUTH);

        setContentPane(root);
    }

    private void onOk() {
        try {
            myId   = (int) myIdSpinner.getValue();
            myPort = (int) myPortSpinner.getValue();
            allNodes = new ArrayList<>();

            String[] lines = peersArea.getText().trim().split("\n");
            for (String line : lines) {
                line = line.trim();
                if (line.isEmpty()) continue;
                String[] parts = line.split(",");
                if (parts.length != 3) throw new IllegalArgumentException("Sai định dạng: " + line);
                int    id   = Integer.parseInt(parts[0].trim());
                String host = parts[1].trim();
                int    port = Integer.parseInt(parts[2].trim());
                allNodes.add(new NodeInfo(id, host, port));
            }

            // Kiểm tra myId tồn tại trong danh sách
            boolean found = allNodes.stream().anyMatch(n -> n.id == myId);
            if (!found) throw new IllegalArgumentException("ID " + myId + " không có trong danh sách tiến trình.");

            confirmed = true;
            dispose();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                "Lỗi cấu hình:\n" + ex.getMessage(),
                "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    public boolean isConfirmed() { return confirmed; }
}
