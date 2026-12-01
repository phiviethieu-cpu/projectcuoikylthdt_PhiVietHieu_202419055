package vn.edu.hust.timemanager.model;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Việc không có hạn chót, làm lúc nào cũng được.
 */
public class SimpleTask extends TaskItem {

    public SimpleTask(String id, String title, Priority priority, LocalDateTime createdAt) {
        super(id, title, priority, createdAt);
    }

    @Override
    public Optional<LocalDateTime> getDueDate() {
        return Optional.empty();
    }

    @Override
    public TaskType getType() {
        return TaskType.SIMPLE;
    }

    @Override
    public String describeSchedule() {
        return "Không có hạn";
    }
}
