package vn.edu.hust.timemanager.model;

public enum Priority {
    LOW(1, "Thấp"),
    MEDIUM(2, "Trung bình"),
    HIGH(3, "Cao"),
    URGENT(4, "Khẩn cấp");

    // weight dùng khi chấm điểm sắp xếp, không dùng ordinal() để lỡ đổi thứ tự khai báo cũng không ảnh hưởng
    private final int weight;
    private final String label;

    Priority(int weight, String label) {
        this.weight = weight;
        this.label = label;
    }

    public int getWeight() {
        return weight;
    }

    public String getLabel() {
        return label;
    }
}
