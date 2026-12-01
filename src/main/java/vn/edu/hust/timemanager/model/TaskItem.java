package vn.edu.hust.timemanager.model;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import vn.edu.hust.timemanager.exception.BusinessRuleException;
import vn.edu.hust.timemanager.exception.ValidationException;

/**
 * Một việc cần làm. Lớp con quyết định việc có hạn chót không và hoàn thành ra sao.
 */
public abstract class TaskItem {

    public static final int MAX_TITLE_LENGTH = 100;
    public static final int MAX_POMODOROS = 20;

    private final String id;
    private String title;
    private String description = "";
    private Priority priority;
    private TaskStatus status = TaskStatus.TODO;
    private final LocalDateTime createdAt;
    private LocalDateTime completedAt;
    private int estimatedPomodoros;
    private int completedPomodoros;
    // giữ thứ tự tag theo lúc người dùng thêm
    private final Set<Tag> tags = new LinkedHashSet<>();

    protected TaskItem(String id, String title, Priority priority, LocalDateTime createdAt) {
        this.id = id;
        this.createdAt = createdAt;
        setTitle(title);
        setPriority(priority);
    }

    // id ngắn 8 ký tự để người dùng gõ lại được trên console
    public static String generateId() {
        return UUID.randomUUID().toString().substring(0, 8);
    }

    public void setTitle(String title) {
        if (title == null || title.isBlank()) {
            throw new ValidationException("Tiêu đề không được để trống");
        }
        if (title.length() > MAX_TITLE_LENGTH) {
            throw new ValidationException("Tiêu đề tối đa " + MAX_TITLE_LENGTH + " ký tự");
        }
        this.title = title.trim();
    }

    public void setDescription(String description) {
        this.description = description == null ? "" : description.trim();
    }

    public void setPriority(Priority priority) {
        if (priority == null) {
            throw new ValidationException("Chưa chọn mức ưu tiên");
        }
        this.priority = priority;
    }

    public void setEstimatedPomodoros(int n) {
        if (n < 0 || n > MAX_POMODOROS) {
            throw new ValidationException("Số pomodoro dự kiến phải từ 0 đến " + MAX_POMODOROS);
        }
        this.estimatedPomodoros = n;
    }

    public void changeStatus(TaskStatus next, LocalDateTime now) {
        if (!status.canTransitionTo(next)) {
            throw new BusinessRuleException("Không thể chuyển từ "
                    + status.getLabel() + " sang " + next.getLabel());
        }
        status = next;
        completedAt = next == TaskStatus.DONE ? now : null;
    }

    // trả về công việc mới nếu hoàn thành việc này sinh ra lần tiếp theo
    public Optional<TaskItem> complete(LocalDateTime now) {
        changeStatus(TaskStatus.DONE, now);
        return Optional.empty();
    }

    public void recordPomodoro() {
        if (isFinished()) {
            throw new BusinessRuleException("Công việc đã kết thúc, không ghi thêm pomodoro");
        }
        completedPomodoros++;
    }

    public void addTag(String name) {
        tags.add(new Tag(name));
    }

    public boolean removeTag(String name) {
        return tags.remove(new Tag(name));
    }

    public boolean isFinished() {
        return status == TaskStatus.DONE || status == TaskStatus.CANCELLED;
    }

    // việc đã xong hoặc đã hủy thì không tính là quá hạn
    public boolean isOverdue(LocalDateTime now) {
        return getDueDate()
                .map(due -> !isFinished() && now.isAfter(due))
                .orElse(false);
    }

    public abstract Optional<LocalDateTime> getDueDate();

    public abstract TaskType getType();

    public abstract String describeSchedule();

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public Priority getPriority() {
        return priority;
    }

    public TaskStatus getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public Optional<LocalDateTime> getCompletedAt() {
        return Optional.ofNullable(completedAt);
    }

    public int getEstimatedPomodoros() {
        return estimatedPomodoros;
    }

    public int getCompletedPomodoros() {
        return completedPomodoros;
    }

    public Set<Tag> getTags() {
        return Collections.unmodifiableSet(tags);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof TaskItem other && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return title + " (" + id + ")";
    }
}
