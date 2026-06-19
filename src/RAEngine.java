import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Consumer;

/**
 * Engine thuật toán Ricart & Agrawala dùng Socket TCP thật.
 *
 * Mỗi tiến trình:
 *   - Có 1 ServerSocket để nhận tin nhắn đến
 *   - Gửi RAMessage qua Socket TCP đến các peer
 *   - Chạy thuật toán RA để đảm bảo mutual exclusion
 */
public class RAEngine {

    // ── Thông tin bản thân ──────────────────────────────────────────
    private final NodeInfo self;
    private final List<NodeInfo> peers;   // tất cả ngoại trừ bản thân

    // ── Trạng thái thuật toán ───────────────────────────────────────
    private volatile ProcessState state = ProcessState.IDLE;
    private volatile int  logicalClock  = 0;
    private volatile int  myRequestTs   = 0;         // timestamp của REQUEST hiện tại
    private final    Queue<Integer> deferredQueue = new ConcurrentLinkedQueue<>();
    private volatile int  replyCount    = 0;

    // ── Network ─────────────────────────────────────────────────────
    private ServerSocket serverSocket;
    private final ExecutorService pool = Executors.newCachedThreadPool();

    // ── UI Callbacks ────────────────────────────────────────────────
    private final Consumer<String>  onLog;
    private final Consumer<String>  onStep;
    private final Consumer<String>  onBadge;
    private final Runnable          onRefreshUI;

    // ── CS callback (do UI gọi sau khi hoàn thành công việc trong CS)
    private volatile Runnable onCSGranted;   // gọi khi được vào CS

    public RAEngine(NodeInfo self, List<NodeInfo> peers,
                    Consumer<String> onLog, Consumer<String> onStep,
                    Consumer<String> onBadge, Runnable onRefreshUI) {
        this.self        = self;
        this.peers       = peers;
        this.onLog       = onLog;
        this.onStep      = onStep;
        this.onBadge     = onBadge;
        this.onRefreshUI = onRefreshUI;
    }

    // ── Khởi động server lắng nghe ──────────────────────────────────
    public void start() throws IOException {
        serverSocket = new ServerSocket(self.port);
        log("INFO|🟢 " + self.getName() + " lắng nghe tại port " + self.port);
        pool.submit(this::acceptLoop);
    }

    public void stop() {
        try { if (serverSocket != null) serverSocket.close(); } catch (IOException ignored) {}
        pool.shutdownNow();
    }

    // ── Vòng lặp chấp nhận kết nối đến ─────────────────────────────
    private void acceptLoop() {
        while (!serverSocket.isClosed()) {
            try {
                Socket client = serverSocket.accept();
                pool.submit(() -> handleIncoming(client));
            } catch (IOException e) {
                if (!serverSocket.isClosed())
                    log("INFO|Lỗi accept: " + e.getMessage());
            }
        }
    }

    private void handleIncoming(Socket client) {
        try (ObjectInputStream ois = new ObjectInputStream(client.getInputStream())) {
            RAMessage msg = (RAMessage) ois.readObject();
            onReceive(msg);
        } catch (Exception e) {
            log("INFO|Lỗi đọc tin nhắn: " + e.getMessage());
        }
    }

    // ── Gửi tin nhắn đến một peer ───────────────────────────────────
    private void sendTo(NodeInfo target, RAMessage msg) {
        pool.submit(() -> {
            int retries = 3;
            while (retries-- > 0) {
                try (Socket s = new Socket()) {
                    s.connect(new InetSocketAddress(target.host, target.port), 2000);
                    ObjectOutputStream oos = new ObjectOutputStream(s.getOutputStream());
                    oos.writeObject(msg);
                    oos.flush();
                    log("SEND|→ " + target.getName() + " : " + msg);
                    return;
                } catch (IOException e) {
                    if (retries == 0)
                        log("INFO|❌ Không gửi được đến " + target.getName() + ": " + e.getMessage());
                    else {
                        try { Thread.sleep(300); } catch (InterruptedException ignored) {}
                    }
                }
            }
        });
    }

    // ── [THUẬT TOÁN] Yêu cầu vào CS ────────────────────────────────
    public synchronized void requestCS(Runnable onGranted) {
        if (state != ProcessState.IDLE) {
            log("INFO|" + self.getName() + " đang bận, không thể yêu cầu CS.");
            return;
        }
        this.onCSGranted = onGranted;

        // Bước 1: tăng clock, ghi timestamp yêu cầu
        logicalClock++;
        myRequestTs = logicalClock;
        state       = ProcessState.WANT;
        replyCount  = 0;
        deferredQueue.clear();

        log("REQUEST|" + self.getName() + " muốn vào CS (ts=" + myRequestTs + ")");
        step("<b>" + self.getName() + "</b> muốn vào CS với timestamp <b>" + myRequestTs
                + "</b>. Gửi REQUEST đến " + peers.size() + " tiến trình.");
        badge("WANT");
        refreshUI();

        // Bước 2: gửi REQUEST đến tất cả peer
        RAMessage req = new RAMessage(RAMessage.Type.REQUEST, self.id, myRequestTs);
        for (NodeInfo peer : peers) {
            sendTo(peer, req);
        }

        // Nếu không có peer nào (chạy một mình) → vào CS ngay
        if (peers.isEmpty()) {
            enterCS();
        }
    }

    // ── [THUẬT TOÁN] Nhận tin nhắn ─────────────────────────────────
    private synchronized void onReceive(RAMessage msg) {
        // Cập nhật đồng hồ Lamport
        logicalClock = Math.max(logicalClock, msg.timestamp) + 1;

        switch (msg.type) {
            case REQUEST:
                handleRequest(msg);
                break;
            case REPLY:
                handleReply(msg);
                break;
            case RELEASE:
                log("REL|Nhận RELEASE từ P" + (msg.fromId + 1));
                break;
        }
        refreshUI();
    }

    private void handleRequest(RAMessage msg) {
        log("REQUEST|← P" + (msg.fromId+1) + " gửi REQUEST (ts=" + msg.timestamp + ")");

        boolean replyNow;
        if (state == ProcessState.CS) {
            // Đang trong CS → hoãn reply
            deferredQueue.add(msg.fromId);
            log("INFO|Đang trong CS → xếp hàng P" + (msg.fromId+1));
            replyNow = false;
        } else if (state == ProcessState.WANT) {
            // So sánh timestamp: ai nhỏ hơn được ưu tiên
            boolean theyHavePriority = msg.timestamp < myRequestTs
                    || (msg.timestamp == myRequestTs && msg.fromId < self.id);
            if (theyHavePriority) {
                replyNow = true;
            } else {
                deferredQueue.add(msg.fromId);
                log("INFO|" + self.getName() + " ưu tiên hơn → xếp hàng P" + (msg.fromId+1));
                replyNow = false;
            }
        } else {
            // IDLE → reply ngay
            replyNow = true;
        }

        if (replyNow) {
            NodeInfo target = findPeer(msg.fromId);
            if (target != null) {
                sendTo(target, new RAMessage(RAMessage.Type.REPLY, self.id, logicalClock));
                log("REPLY|→ P" + (msg.fromId+1) + " gửi REPLY");
            }
        }
    }

    private void handleReply(RAMessage msg) {
        if (state != ProcessState.WANT) return;
        replyCount++;
        log("REPLY|← P" + (msg.fromId+1) + " gửi REPLY (" + replyCount + "/" + peers.size() + ")");

        if (replyCount >= peers.size()) {
            enterCS();
        }
    }

    // ── [THUẬT TOÁN] Vào CS ─────────────────────────────────────────
    private void enterCS() {
        state = ProcessState.CS;
        logicalClock++;
        log("CS|✅ " + self.getName() + " VÀO Critical Section!");
        step("<b>" + self.getName() + "</b> nhận đủ REPLY → đang thực thi CS...");
        badge("CS");
        refreshUI();

        if (onCSGranted != null) {
            onCSGranted.run();
        }
    }

    // ── [THUẬT TOÁN] Rời CS ─────────────────────────────────────────
    public synchronized void releaseCS() {
        if (state != ProcessState.CS) return;
        state = ProcessState.IDLE;
        logicalClock++;

        log("REL|" + self.getName() + " rời CS. Gửi REPLY cho " + deferredQueue.size() + " tiến trình đang chờ.");
        step("<b>" + self.getName() + "</b> rời CS. Phát REPLY cho hàng đợi.");
        badge("IDLE");

        List<Integer> toNotify = new ArrayList<>(deferredQueue);
        deferredQueue.clear();

        RAMessage reply = new RAMessage(RAMessage.Type.REPLY, self.id, logicalClock);
        for (int peerId : toNotify) {
            NodeInfo target = findPeer(peerId);
            if (target != null) sendTo(target, reply);
        }
        refreshUI();
    }

    // ── Helpers ─────────────────────────────────────────────────────
    private NodeInfo findPeer(int id) {
        return peers.stream().filter(p -> p.id == id).findFirst().orElse(null);
    }

    private void log(String msg)   { if (onLog    != null) onLog.accept(msg); }
    private void step(String msg)  { if (onStep   != null) onStep.accept(msg); }
    private void badge(String b)   { if (onBadge  != null) onBadge.accept(b); }
    private void refreshUI()       { if (onRefreshUI != null) onRefreshUI.run(); }

    // ── Getters cho UI ──────────────────────────────────────────────
    public ProcessState getState()        { return state; }
    public int          getClock()        { return logicalClock; }
    public int          getReplyCount()   { return replyCount; }
    public int          getPeerCount()    { return peers.size(); }
    public Queue<Integer> getDeferredQueue() { return deferredQueue; }
    public NodeInfo     getSelf()         { return self; }
}
