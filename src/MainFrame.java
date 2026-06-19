import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.util.List;
import java.util.stream.Collectors;
import java.util.function.Supplier;

public class MainFrame extends JFrame {

    private final RAEngine engine;
    private final List<NodeInfo> allNodes;
    private final int selfId;

    private NetworkCanvas canvas;
    private LogPanel logPanel;
    private StatePanel statePanel;
    private JLabel stepLabel;
    private JLabel badgeLabel;
    private JButton btnRequest, btnRelease, btnReset;
    private JLabel clockLabel;

    // Màu sắc theo ảnh mẫu (Premium Dark Slate Theme)
    private static final Color BG_TOP = new Color(0x18181b); // dark zinc background
    private static final Color BG_MAIN = new Color(0x09090b); // black background
    private static final Color CARD_BG = new Color(0x18181b); // lighter zinc card background
    private static final Color BORDER_C = new Color(0x27272a); // thin card border
    private static final Color TEXT_FG = new Color(0xf4f4f5); // off-white
    private static final Color TEXT_MUTED = new Color(0xa1a1aa); // gray

    public MainFrame(RAEngine engine, List<NodeInfo> allNodes, int selfId) {
        this.engine = engine;
        this.allNodes = allNodes;
        this.selfId = selfId;

        NodeInfo self = allNodes.stream().filter(n -> n.id == selfId).findFirst().get();
        setTitle("Ricart & Agrawala  —  " + self.getName() + "  (" + self.host + ":" + self.port + ")");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setPreferredSize(new Dimension(960, 680));
        getContentPane().setBackground(BG_MAIN);

        addWindowListener(new java.awt.event.WindowAdapter() {
            public void windowClosing(java.awt.event.WindowEvent e) {
                engine.stop();
            }
        });

        buildUI();
        pack();
        setLocationRelativeTo(null);
        refresh();
    }

    private void buildUI() {
        setLayout(new BorderLayout(6, 6));
        getRootPane().setBorder(new EmptyBorder(8, 8, 8, 8));

        // ── TOP BAR ──────────────────────────────────────────────────
        JPanel top = new JPanel(new BorderLayout(10, 0));
        top.setBackground(BG_TOP);
        top.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_C, 1, true),
                new EmptyBorder(10, 16, 10, 16)));

        JLabel title = new JLabel("Ricart & Agrawala — Mutual Exclusion");
        title.setFont(new Font("SansSerif", Font.BOLD, 14));
        title.setForeground(TEXT_FG);

        JPanel topRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        topRight.setOpaque(false);

        clockLabel = new JLabel("clock=0");
        clockLabel.setFont(new Font("Monospaced", Font.BOLD, 12));
        clockLabel.setForeground(TEXT_MUTED);

        badgeLabel = new JLabel("  Idle  ");
        badgeLabel.setFont(new Font("SansSerif", Font.BOLD, 11));
        badgeLabel.setOpaque(true);
        badgeLabel.setBackground(BORDER_C);
        badgeLabel.setForeground(TEXT_MUTED);
        badgeLabel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0x3f3f46), 1, true),
                new EmptyBorder(3, 10, 3, 10)));

        topRight.add(clockLabel);
        topRight.add(badgeLabel);
        top.add(title, BorderLayout.WEST);
        top.add(topRight, BorderLayout.EAST);
        add(top, BorderLayout.NORTH);

        // ── MAIN CONTENT ──────────────────────────────────────────────
        JPanel centerPanel = new JPanel(new BorderLayout(10, 0));
        centerPanel.setOpaque(false);

        // Left canvas panel
        JSlider speedSlider = new JSlider(1, 5, 3);
        canvas = new NetworkCanvas(allNodes, selfId, engine, new Supplier<Integer>() {
            @Override
            public Integer get() {
                return speedSlider.getValue();
            }
        });
        canvas.setPreferredSize(new Dimension(520, 520));
        centerPanel.add(canvas, BorderLayout.CENTER);

        // Right dashboard
        JPanel rightPanel = new JPanel(new GridBagLayout());
        rightPanel.setOpaque(false);
        rightPanel.setPreferredSize(new Dimension(380, 0));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.BOTH;
        gbc.insets = new Insets(0, 0, 8, 0);

        // Card 1: Controls
        JPanel ctrlContent = new JPanel(new GridBagLayout());
        ctrlContent.setOpaque(false);
        GridBagConstraints cc = new GridBagConstraints();
        cc.fill = GridBagConstraints.HORIZONTAL;
        cc.insets = new Insets(4, 4, 4, 4);

        // Slider 1: Tiến trình
        cc.gridx = 0;
        cc.gridy = 0;
        cc.weightx = 0.2;
        JLabel lblProc = new JLabel("Tiến trình");
        lblProc.setFont(new Font("SansSerif", Font.PLAIN, 12));
        lblProc.setForeground(TEXT_FG);
        ctrlContent.add(lblProc, cc);

        cc.gridx = 1;
        cc.weightx = 0.7;
        JSlider procSlider = new JSlider(1, 8, allNodes.size());
        procSlider.setOpaque(false);
        procSlider.setEnabled(false);
        ctrlContent.add(procSlider, cc);

        cc.gridx = 2;
        cc.weightx = 0.1;
        JLabel lblProcVal = new JLabel(String.valueOf(allNodes.size()));
        lblProcVal.setFont(new Font("SansSerif", Font.BOLD, 12));
        lblProcVal.setForeground(TEXT_FG);
        ctrlContent.add(lblProcVal, cc);

        // Slider 2: Tốc độ
        cc.gridx = 0;
        cc.gridy = 1;
        cc.weightx = 0.2;
        JLabel lblSpeed = new JLabel("Tốc độ");
        lblSpeed.setFont(new Font("SansSerif", Font.PLAIN, 12));
        lblSpeed.setForeground(TEXT_FG);
        ctrlContent.add(lblSpeed, cc);

        cc.gridx = 1;
        cc.weightx = 0.7;
        speedSlider.setOpaque(false);
        ctrlContent.add(speedSlider, cc);

        cc.gridx = 2;
        cc.weightx = 0.1;
        JLabel lblSpeedVal = new JLabel("3");
        lblSpeedVal.setFont(new Font("SansSerif", Font.BOLD, 12));
        lblSpeedVal.setForeground(TEXT_FG);
        ctrlContent.add(lblSpeedVal, cc);
        speedSlider.addChangeListener(new javax.swing.event.ChangeListener() {
            @Override
            public void stateChanged(javax.swing.event.ChangeEvent e) {
                lblSpeedVal.setText(String.valueOf(speedSlider.getValue()));
            }
        });

        // Buttons row
        cc.gridx = 0;
        cc.gridy = 2;
        cc.gridwidth = 3;
        cc.weightx = 1.0;
        cc.insets = new Insets(12, 4, 4, 4);
        JPanel rowBtns = new JPanel(new GridLayout(1, 3, 6, 0));
        rowBtns.setOpaque(false);

        btnRequest = makeStyledBtn("Yêu cầu CS ↗", new Color(0x3b82f6), BG_MAIN, TEXT_FG);
        btnRelease = makeStyledBtn("Rời CS ↘", BORDER_C, BG_MAIN, TEXT_FG);
        btnRelease.setEnabled(false);
        btnReset = makeStyledBtn("Reset", BORDER_C, BG_MAIN, TEXT_FG);

        btnRequest.addActionListener(e -> onRequest());
        btnRelease.addActionListener(e -> onRelease());
        btnReset.addActionListener(e -> {
            logPanel.clear();
            setStep("Nhấp một tiến trình trên sơ đồ để chọn, rồi nhấn Yêu cầu CS để bắt đầu mô phỏng.");
        });

        rowBtns.add(btnRequest);
        rowBtns.add(btnRelease);
        rowBtns.add(btnReset);
        ctrlContent.add(rowBtns, cc);

        // Hint Text
        cc.gridy = 3;
        cc.insets = new Insets(8, 4, 4, 4);
        JLabel hintLabel = new JLabel("Chọn tiến trình rồi nhấn Yêu cầu CS");
        hintLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));
        hintLabel.setForeground(TEXT_MUTED);
        ctrlContent.add(hintLabel, cc);

        gbc.weighty = 0.0;
        rightPanel.add(card("ĐIỀU KHIỂN", ctrlContent), gbc);

        // Card 2: State Table
        gbc.gridy = 1;
        statePanel = new StatePanel();
        JPanel stateCard = card("TRẠNG THÁI TIẾN TRÌNH", statePanel);
        stateCard.setPreferredSize(new Dimension(0, 160));
        rightPanel.add(stateCard, gbc);

        // Card 3: Current Step
        gbc.gridy = 2;
        stepLabel = new JLabel(
                "<html>Nhấp một tiến trình trên sơ đồ để chọn, rồi nhấn Yêu cầu CS để bắt đầu mô phỏng.</html>");
        stepLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        stepLabel.setForeground(TEXT_FG);
        JPanel stepInner = new JPanel(new BorderLayout());
        stepInner.setOpaque(false);
        stepInner.setBorder(new EmptyBorder(4, 4, 4, 4));
        stepInner.add(stepLabel, BorderLayout.CENTER);
        rightPanel.add(card("Bước hiện tại", stepInner), gbc);

        // Card 4: Event Log
        gbc.gridy = 3;
        gbc.weighty = 1.0;
        gbc.insets = new Insets(0, 0, 0, 0);
        logPanel = new LogPanel();
        JPanel logCard = card("NHẬT KÝ SỰ KIỆN", logPanel);
        rightPanel.add(logCard, gbc);

        centerPanel.add(rightPanel, BorderLayout.EAST);
        add(centerPanel, BorderLayout.CENTER);
    }

    // ── Handlers ─────────────────────────────────────────────────────

    private void onRequest() {
        btnRequest.setEnabled(false);
        engine.requestCS(() -> {
            // Callback khi được vào CS
            SwingUtilities.invokeLater(() -> {
                btnRelease.setEnabled(true);
                refresh();
            });
        });
        refresh();
    }

    private void onRelease() {
        engine.releaseCS();
        btnRelease.setEnabled(false);
        btnRequest.setEnabled(true);
        refresh();
    }

    // ── UI Update ────────────────────────────────────────────────────

    public void refresh() {
        SwingUtilities.invokeLater(() -> {
            statePanel.update(allNodes, engine, selfId);
            clockLabel.setText("clock=" + engine.getClock());
            if (canvas != null) {
                canvas.repaint();
            }
        });
    }

    public void setStep(String html) {
        SwingUtilities.invokeLater(() -> stepLabel.setText("<html>" + html + "</html>"));
    }

    public void setBadge(String b) {
        SwingUtilities.invokeLater(() -> {
            String text;
            Color bg;
            Color fg;
            switch (b) {
                case "WANT":
                    text = " Đang chờ ";
                    bg = new Color(0x1e3a8a);
                    fg = new Color(0x93c5fd);
                    break;
                case "CS":
                    text = " Trong CS ";
                    bg = new Color(0x064e3b);
                    fg = new Color(0x6ee7b7);
                    break;
                case "IDLE":
                default:
                    text = " Idle ";
                    bg = new Color(0x27272a);
                    fg = new Color(0xa1a1aa);
                    break;
            }
            badgeLabel.setText(text);
            badgeLabel.setBackground(bg);
            badgeLabel.setForeground(fg);
        });
    }

    public LogPanel getLogPanel() {
        return logPanel;
    }

    public NetworkCanvas getCanvas() {
        return canvas;
    }

    // ── Helpers ──────────────────────────────────────────────────────

    private JPanel card(String title, JComponent content) {
        JPanel card = new JPanel(new BorderLayout(0, 6)) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(CARD_BG);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                g2.setColor(BORDER_C);
                g2.setStroke(new BasicStroke(1.0f));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
            }
        };
        card.setOpaque(false);
        card.setBorder(new EmptyBorder(10, 12, 10, 12));

        if (title != null && !title.isEmpty()) {
            JLabel lbl = new JLabel(title.toUpperCase());
            lbl.setFont(new Font("SansSerif", Font.BOLD, 10));
            lbl.setForeground(TEXT_MUTED);
            card.add(lbl, BorderLayout.NORTH);
        }
        card.add(content, BorderLayout.CENTER);
        return card;
    }

    private JButton makeStyledBtn(String text, Color borderC, Color bg, Color fg) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("SansSerif", Font.BOLD, 11));
        btn.setBackground(bg);
        btn.setForeground(fg);
        btn.setFocusPainted(false);
        btn.setOpaque(true);
        btn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(borderC, 1, true),
                BorderFactory.createEmptyBorder(6, 12, 6, 12)));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        btn.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent e) {
                if (btn.isEnabled()) {
                    btn.setBackground(new Color(0x27272a));
                }
            }

            public void mouseExited(java.awt.event.MouseEvent e) {
                if (btn.isEnabled()) {
                    btn.setBackground(bg);
                }
            }
        });
        return btn;
    }
}
