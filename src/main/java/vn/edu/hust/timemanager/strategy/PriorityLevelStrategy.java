package vn.edu.hust.timemanager.strategy;

import java.time.LocalDateTime;

import vn.edu.hust.timemanager.model.TaskItem;

/**
 * Xếp theo mức ưu tiên người dùng tự chọn: Khẩn cấp, Cao, Trung bình, Thấp.
 */
public class PriorityLevelStrategy implements PriorityStrategy {

    @Override
    public String name() {
        return "Theo mức ưu tiên";
    }

    @Override
    public double score(TaskItem t, LocalDateTime now) {
        return t.getPriority().getWeight();
    }
}
