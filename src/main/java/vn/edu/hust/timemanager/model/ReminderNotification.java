package vn.edu.hust.timemanager.model;

import java.time.LocalDateTime;

import vn.edu.hust.timemanager.exception.ValidationException;

/**
 * Lời nhắc gắn với một việc, đến giờ thì được gửi một lần.
 */
public class ReminderNotification {

    private final String id;
    private final TaskItem task;
    private final LocalDateTime remindAt;
    private final String message;
    private boolean sent;

    public ReminderNotification(String id, TaskItem task, LocalDateTime remindAt,
                                String message, LocalDateTime now) {
        if (remindAt == null || !remindAt.isAfter(now)) {
            throw new ValidationException("Thời điểm nhắc phải sau thời điểm hiện tại");
        }
        // R7: nhắc sau hạn chót thì không còn tác dụng
        task.getDueDate().ifPresent(due -> {
            if (!remindAt.isBefore(due)) {
                throw new ValidationException("Thời điểm nhắc phải trước hạn chót");
            }
        });
        this.id = id;
        this.task = task;
        this.remindAt = remindAt;
        this.message = message == null || message.isBlank()
                ? "Sắp đến hạn: " + task.getTitle()
                : message.trim();
    }

    // việc đã xong hoặc đã hủy thì thôi không nhắc
    public boolean isDue(LocalDateTime now) {
        return !sent && !task.isFinished() && !now.isBefore(remindAt);
    }

    public void markSent() {
        sent = true;
    }

    public String getId() {
        return id;
    }

    public TaskItem getTask() {
        return task;
    }

    public LocalDateTime getRemindAt() {
        return remindAt;
    }

    public String getMessage() {
        return message;
    }

    public boolean isSent() {
        return sent;
    }
}
