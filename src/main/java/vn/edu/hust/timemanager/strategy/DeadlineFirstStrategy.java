package vn.edu.hust.timemanager.strategy;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;

import vn.edu.hust.timemanager.model.TaskItem;

/**
 * Việc nào sắp đến hạn hơn thì làm trước, việc đã quá hạn đứng đầu.
 */
public class DeadlineFirstStrategy implements PriorityStrategy {

    // đủ nhỏ để việc không có hạn luôn đứng sau mọi việc có hạn
    private static final double NO_DUE_SCORE = -1_000_000_000;

    @Override
    public String name() {
        return "Theo hạn chót";
    }

    @Override
    public double score(TaskItem t, LocalDateTime now) {
        Optional<LocalDateTime> due = t.getDueDate();
        if (due.isEmpty()) {
            // các việc không có hạn thì xếp với nhau theo mức ưu tiên
            return NO_DUE_SCORE + t.getPriority().getWeight();
        }
        return -Duration.between(now, due.get()).toMinutes();
    }
}
