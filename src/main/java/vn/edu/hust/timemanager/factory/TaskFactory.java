package vn.edu.hust.timemanager.factory;

import java.time.LocalDateTime;
import java.util.function.Supplier;

import vn.edu.hust.timemanager.exception.ValidationException;
import vn.edu.hust.timemanager.model.DeadlineTask;
import vn.edu.hust.timemanager.model.Priority;
import vn.edu.hust.timemanager.model.RecurrenceRule;
import vn.edu.hust.timemanager.model.RecurringTask;
import vn.edu.hust.timemanager.model.SimpleTask;
import vn.edu.hust.timemanager.model.TaskItem;
import vn.edu.hust.timemanager.model.TaskType;

/**
 * Nơi duy nhất tạo task mới. Các lớp khác chỉ làm việc với TaskItem.
 */
public class TaskFactory {

    private final Supplier<String> idGenerator;

    public TaskFactory() {
        this(TaskItem::generateId);
    }

    // cho phép truyền id cố định khi viết test
    public TaskFactory(Supplier<String> idGenerator) {
        this.idGenerator = idGenerator;
    }

    // due và rule chỉ dùng khi loại task cần tới
    public TaskItem create(TaskType type, String title, Priority priority,
                           LocalDateTime due, RecurrenceRule rule, LocalDateTime now) {
        if (type == null) {
            throw new ValidationException("Chưa chọn loại công việc");
        }
        String id = idGenerator.get();
        return switch (type) {
            case SIMPLE -> new SimpleTask(id, title, priority, now);
            case DEADLINE -> new DeadlineTask(id, title, priority, due, now);
            case RECURRING -> new RecurringTask(id, title, priority, due, rule, now);
        };
    }
}
