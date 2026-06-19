/**
 * Thông tin về một tiến trình trong mạng phân tán.
 */
public class NodeInfo {
    public final int id;       // ID tiến trình (0-based)
    public final String host;  // Địa chỉ IP / hostname
    public final int port;     // Port lắng nghe

    public NodeInfo(int id, String host, int port) {
        this.id   = id;
        this.host = host;
        this.port = port;
    }

    public String getName() {
        return "P" + (id + 1);
    }

    @Override
    public String toString() {
        return getName() + "@" + host + ":" + port;
    }
}
