import java.io.Serializable;

/**
 * Tin nhắn truyền qua Socket giữa các tiến trình.
 * Serializable để dùng ObjectOutputStream/ObjectInputStream.
 */
public class RAMessage implements Serializable {
    private static final long serialVersionUID = 1L;

    public enum Type {
        REQUEST,   // Xin vào CS
        REPLY,     // Đồng ý cho vào
        RELEASE    // Thông báo rời CS (optional, để log đẹp hơn)
    }

    public final Type   type;
    public final int    fromId;     // ID tiến trình gửi
    public final int    timestamp;  // Lamport timestamp của yêu cầu

    public RAMessage(Type type, int fromId, int timestamp) {
        this.type      = type;
        this.fromId    = fromId;
        this.timestamp = timestamp;
    }

    @Override
    public String toString() {
        return type + "(from=P" + (fromId+1) + ", ts=" + timestamp + ")";
    }
}
