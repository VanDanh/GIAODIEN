import javax.swing.*;
import java.util.List;
import java.util.stream.Collectors;

public class Main {
    public static void main(String[] args) {
        // Bật antialiasing đẹp hơn
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");

        SwingUtilities.invokeLater(() -> {
            // Hiện dialog cấu hình
            SetupDialog setup = new SetupDialog(null);
            setup.setVisible(true);

            if (!setup.isConfirmed()) {
                System.exit(0);
            }

            int            myId     = setup.myId;
            List<NodeInfo> allNodes = setup.allNodes;

            // Tách peers (không bao gồm bản thân)
            List<NodeInfo> peers = allNodes.stream()
                    .filter(n -> n.id != myId)
                    .collect(Collectors.toList());

            // Tạo cửa sổ chính trước (để có callback)
            // Dùng mảng để truyền reference vào lambda
            MainFrame[] frameRef = new MainFrame[1];

            RAEngine engine = new RAEngine(
                allNodes.stream().filter(n -> n.id == myId).findFirst().get(),
                peers,
                msg  -> {
                    if (frameRef[0] != null) {
                        frameRef[0].getLogPanel().addEntry(msg);
                        frameRef[0].getCanvas().handleLogMessage(msg);
                    }
                },
                step -> { if (frameRef[0] != null) frameRef[0].setStep(step); },
                b    -> { if (frameRef[0] != null) frameRef[0].setBadge(b); },
                ()   -> { if (frameRef[0] != null) frameRef[0].refresh(); }
            );

            MainFrame frame = new MainFrame(engine, allNodes, myId);
            frameRef[0] = frame;
            frame.setVisible(true);

            // Khởi động server socket
            try {
                engine.start();
                frame.getLogPanel().addEntry("INFO|🚀 Server khởi động thành công. Sẵn sàng nhận kết nối.");
            } catch (Exception e) {
                JOptionPane.showMessageDialog(frame,
                    "Không thể mở port:\n" + e.getMessage() +
                    "\n\nKiểm tra port có đang bị chiếm không.",
                    "Lỗi khởi động", JOptionPane.ERROR_MESSAGE);
                System.exit(1);
            }
        });
    }
}
