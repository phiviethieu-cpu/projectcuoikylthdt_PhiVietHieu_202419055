package vn.edu.hust.timemanager.strategy;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;

import vn.edu.hust.timemanager.exception.ValidationException;
import vn.edu.hust.timemanager.model.Priority;
import vn.edu.hust.timemanager.model.TaskItem;

/**
 * Chia việc theo ma trận Eisenhower: quan trọng hay không, gấp hay không.
 * Ô 1 làm ngay, ô 2 lên lịch, ô 3 làm nhanh cho xong, ô 4 để sau cùng.
 */
public class EisenhowerStrategy implements PriorityStrategy {

    public static final Duration DEFAULT_URGENT_WINDOW = Duration.ofHours(24);

    // hạn chót còn trong khoảng này (hoặc đã quá hạn) thì coi là gấp
    private final Duration urgentWindow;

    public EisenhowerStrategy() {
        this(DEFAULT_URGENT_WINDOW);
    }

    public EisenhowerStrategy(Duration urgentWindow) {
        if (urgentWindow == null || urgentWindow.isNegative() || urgentWindow.isZero()) {
            throw new ValidationException("Khoảng thời gian coi là gấp phải lớn hơn 0");
        }
        this.urgentWindow = urgentWindow;
    }

    @Override
    public String name() {
        return "Theo ma trận Eisenhower";
    }

    // ô quyết định thứ tự trước, trong cùng một ô thì việc ưu tiên cao hơn lên trước
    @Override
    public double score(TaskItem t, LocalDateTime now) {
        return (5 - quadrant(t, now)) * 10 + t.getPriority().getWeight();
    }

    public int quadrant(TaskItem t, LocalDateTime now) {
        boolean important = t.getPriority().getWeight() >= Priority.HIGH.getWeight();
        boolean urgent = isUrgent(t, now);
        if (important && urgent) {
            return 1;
        }
        if (important) {
            return 2;
        }
        return urgent ? 3 : 4;
    }

    // mức Khẩn cấp do người dùng chọn cũng tính là gấp dù không có hạn chót
    private boolean isUrgent(TaskItem t, LocalDateTime now) {
        if (t.getPriority() == Priority.URGENT) {
            return true;
        }
        Optional<LocalDateTime> due = t.getDueDate();
        return due.isPresent() && !due.get().isAfter(now.plus(urgentWindow));
    }
}
