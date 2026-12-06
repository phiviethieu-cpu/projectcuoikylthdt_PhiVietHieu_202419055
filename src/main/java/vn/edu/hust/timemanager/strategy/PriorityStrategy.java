package vn.edu.hust.timemanager.strategy;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

import vn.edu.hust.timemanager.model.TaskItem;

/**
 * Một cách chọn việc nên làm trước. Điểm càng cao thì càng xếp lên đầu.
 */
public interface PriorityStrategy {

    String name();

    double score(TaskItem t, LocalDateTime now);

    // việc chưa xong lên trước, cùng điểm thì việc tạo sớm hơn lên trước
    default List<TaskItem> sort(Collection<TaskItem> tasks, LocalDateTime now) {
        return tasks.stream()
                .sorted(Comparator.comparing(TaskItem::isFinished)
                        .thenComparing(t -> score(t, now), Comparator.reverseOrder())
                        .thenComparing(TaskItem::getCreatedAt))
                .toList();
    }
}
