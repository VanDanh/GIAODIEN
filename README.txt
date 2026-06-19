============================================================
  RICART & AGRAWALA — SOCKET VERSION
  Đồ án môn Các Hệ Thống Phân Tán
============================================================

YÊU CẦU:
  Java JDK 17+  →  https://adoptium.net

CÁCH CHẠY (Mô phỏng trên 1 máy - 3 cửa sổ):
  1. Mở 3 terminal riêng biệt
  2. Trong mỗi terminal chạy: java -cp out Main
     (Compile trước: javac -encoding UTF-8 -d out src/*.java)
  3. Cửa sổ 1: chọn ID=0, Port=5000
  4. Cửa sổ 2: chọn ID=1, Port=5001
  5. Cửa sổ 3: chọn ID=2, Port=5002
  6. Danh sách tiến trình giống nhau ở cả 3 cửa sổ:
       0,localhost,5000
       1,localhost,5001
       2,localhost,5002

CÁCH CHẠY (Nhiều máy thật - LAN):
  Mỗi máy chạy 1 tiến trình, thay localhost bằng IP thật:
    0,192.168.1.10,5000
    1,192.168.1.11,5000
    2,192.168.1.12,5000

HƯỚNG DẪN SỬ DỤNG:
  - Nhấn "▶ Yêu cầu CS" → gửi REQUEST qua Socket TCP
  - Quan sát nhật ký: REQUEST bay đi, REPLY trả về
  - Khi đủ N-1 REPLY → vào CS tự động
  - Nhấn "■ Rời CS" → gửi REPLY cho hàng đợi

CẤU TRÚC CODE:
  Main.java         Entry point + dialog cấu hình
  SetupDialog.java  Dialog nhập ID, port, danh sách peer
  RAEngine.java     Thuật toán RA + Socket TCP (ServerSocket)
  MainFrame.java    Cửa sổ chính Swing
  StatePanel.java   Bảng trạng thái
  LogPanel.java     Nhật ký có màu sắc
  NodeInfo.java     Model thông tin tiến trình
  RAMessage.java    Tin nhắn serializable qua Socket
  ProcessState.java Enum trạng thái

THUẬT TOÁN (tóm tắt):
  REQUEST(ts_i, i) → broadcast đến tất cả peers
  Khi nhận REQUEST từ j:
    - IDLE           → REPLY ngay
    - CS             → xếp vào queue
    - WANT (ts_j < ts_i) → REPLY ngay
    - WANT (ts_j ≥ ts_i) → xếp vào queue
  Khi nhận đủ N-1 REPLY → vào CS
  Khi rời CS → REPLY cho tất cả trong queue
============================================================
