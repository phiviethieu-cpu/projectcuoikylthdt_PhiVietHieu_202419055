package vn.edu.hust.timemanager.model;

public enum TaskStatus {
    TODO("Chưa làm"),
    IN_PROGRESS("Đang làm"),
    DONE("Đã xong"),
    CANCELLED("Đã hủy");

    private final String label;

    TaskStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /**
     * Luật chuyển trạng thái, khớp với sơ đồ vòng đời task.
     * DONE không đi đâu được nữa: mở lại sẽ làm sai số pomodoro và thống kê đã tính.
     */
    public boolean canTransitionTo(TaskStatus next) {
        return switch (this) {
            case TODO -> next == IN_PROGRESS || next == DONE || next == CANCELLED;
            case IN_PROGRESS -> next == TODO || next == DONE || next == CANCELLED;
            case CANCELLED -> next == TODO;
            case DONE -> false;
        };
    }
}
