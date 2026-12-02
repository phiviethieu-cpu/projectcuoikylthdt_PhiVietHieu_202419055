package vn.edu.hust.timemanager.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import vn.edu.hust.timemanager.exception.BusinessRuleException;
import vn.edu.hust.timemanager.exception.ValidationException;

/**
 * Bảng dự án gom các việc cùng mục tiêu, ví dụ "BTL OOP".
 * Bảng chỉ giữ tham chiếu tới task, xóa bảng thì task vẫn còn.
 */
public class ProjectBoard {

    public static final int MAX_NAME_LENGTH = 50;

    private final String id;
    private String name;
    private String description = "";
    private final int maxTasks;
    private final int wipLimit;
    private final List<TaskItem> tasks = new ArrayList<>();

    public ProjectBoard(String id, String name, int maxTasks, int wipLimit) {
        if (wipLimit < 1) {
            throw new ValidationException("Giới hạn việc đang làm phải từ 1 trở lên");
        }
        if (maxTasks < wipLimit) {
            throw new ValidationException("Số việc tối đa không được nhỏ hơn giới hạn đang làm");
        }
        this.id = id;
        this.maxTasks = maxTasks;
        this.wipLimit = wipLimit;
        setName(name);
    }

    public void setName(String name) {
        if (name == null || name.isBlank()) {
            throw new ValidationException("Tên bảng không được để trống");
        }
        if (name.length() > MAX_NAME_LENGTH) {
            throw new ValidationException("Tên bảng tối đa " + MAX_NAME_LENGTH + " ký tự");
        }
        this.name = name.trim();
    }

    public void setDescription(String description) {
        this.description = description == null ? "" : description.trim();
    }

    public void addTask(TaskItem task) {
        if (contains(task)) {
            throw new BusinessRuleException("Việc này đã có trong bảng " + name);
        }
        if (tasks.size() >= maxTasks) {
            throw new BusinessRuleException("Bảng " + name + " đã đủ " + maxTasks + " việc");
        }
        tasks.add(task);
    }

    public boolean removeTask(TaskItem task) {
        return tasks.remove(task);
    }

    public boolean contains(TaskItem task) {
        return tasks.contains(task);
    }

    // R4: gọi trước khi chuyển một việc trong bảng sang Đang làm
    public void ensureCanStart(TaskItem task) {
        if (task.getStatus() == TaskStatus.IN_PROGRESS) {
            return;
        }
        if (countByStatus(TaskStatus.IN_PROGRESS) >= wipLimit) {
            throw new BusinessRuleException("Bảng " + name + " đang làm " + wipLimit
                    + " việc rồi, xong bớt một việc trước đã");
        }
    }

    public int countByStatus(TaskStatus status) {
        return (int) tasks.stream().filter(t -> t.getStatus() == status).count();
    }

    // việc đã hủy không tính vào tiến độ
    public int progressPercent() {
        int total = tasks.size() - countByStatus(TaskStatus.CANCELLED);
        if (total == 0) {
            return 0;
        }
        return countByStatus(TaskStatus.DONE) * 100 / total;
    }

    public List<TaskItem> getTasks() {
        return Collections.unmodifiableList(tasks);
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public int getMaxTasks() {
        return maxTasks;
    }

    public int getWipLimit() {
        return wipLimit;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof ProjectBoard other && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return name + " (" + id + ")";
    }
}
