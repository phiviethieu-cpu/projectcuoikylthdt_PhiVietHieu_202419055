package vn.edu.hust.timemanager.model;

import java.time.LocalDateTime;
import java.util.Optional;

import vn.edu.hust.timemanager.exception.ValidationException;

/**
 * Việc lặp lại theo chu kỳ, mỗi lần có một hạn chót riêng.
 */
public class RecurringTask extends DeadlineTask {

    private final RecurrenceRule rule;

    public RecurringTask(String id, String title, Priority priority,
                         LocalDateTime dueDate, RecurrenceRule rule, LocalDateTime now) {
        super(id, title, priority, dueDate, now);
        if (rule == null) {
            throw new ValidationException("Chưa chọn chu kỳ lặp");
        }
        this.rule = rule;
    }

    // xong thì sinh lần tiếp theo
    @Override
    public Optional<TaskItem> complete(LocalDateTime now) {
        super.complete(now);
        // tính từ hạn cũ để lịch không bị trôi,
        // nhưng hạn mới phải ở tương lai (R8)
        LocalDateTime next = rule.next(getDueDate().orElseThrow());
        while (!next.isAfter(now)) {
            next = rule.next(next);
        }
        return Optional.of(new RecurringTask(generateId(),
                getTitle(), getPriority(), next, rule, now));
    }

    public RecurrenceRule getRule() {
        return rule;
    }

    @Override
    public TaskType getType() {
        return TaskType.RECURRING;
    }

    @Override
    public String describeSchedule() {
        return "Lặp " + rule.getLabel() + ", hạn " + getDueDate().orElseThrow().format(FMT);
    }
}
