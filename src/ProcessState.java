public enum ProcessState {
    IDLE,   // Rảnh
    WANT,   // Muốn vào CS (đã gửi REQUEST, đang chờ)
    CS      // Đang trong Critical Section
}
