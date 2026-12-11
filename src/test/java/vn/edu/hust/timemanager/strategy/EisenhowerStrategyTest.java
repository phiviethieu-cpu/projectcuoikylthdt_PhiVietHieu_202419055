package vn.edu.hust.timemanager.strategy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.edu.hust.timemanager.exception.ValidationException;
import vn.edu.hust.timemanager.model.DeadlineTask;
import vn.edu.hust.timemanager.model.Priority;
import vn.edu.hust.timemanager.model.SimpleTask;
import vn.edu.hust.timemanager.model.TaskItem;

class EisenhowerStrategyTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 8, 8, 0);

    private final EisenhowerStrategy strategy = new EisenhowerStrategy();

    private static DeadlineTask due(String id, Priority p, LocalDateTime dueDate) {
        return new DeadlineTask(id, id, p, dueDate, NOW.minusDays(5));
    }

    @Test
    @DisplayName("Chia đúng 4 ô theo quan trọng và gấp")
    void quadrants() {
        assertEquals(1, strategy.quadrant(due("a", Priority.HIGH, NOW.plusHours(5)), NOW));
        assertEquals(2, strategy.quadrant(due("b", Priority.HIGH, NOW.plusDays(5)), NOW));
        assertEquals(3, strategy.quadrant(due("c", Priority.LOW, NOW.plusHours(5)), NOW));
        assertEquals(4, strategy.quadrant(new SimpleTask("d", "d", Priority.MEDIUM, NOW), NOW));
    }

    @Test
    @DisplayName("Mức Khẩn cấp luôn ở ô 1, việc quá hạn tính là gấp")
    void urgentPriorityAndOverdue() {
        assertEquals(1, strategy.quadrant(new SimpleTask("u", "u", Priority.URGENT, NOW), NOW));
        assertEquals(3, strategy.quadrant(due("late", Priority.MEDIUM, NOW.minusDays(1)), NOW));
    }

    @Test
    @DisplayName("Hạn đúng mốc 24 giờ vẫn gấp, quá mốc thì không")
    void urgentWindowBoundary() {
        assertEquals(1, strategy.quadrant(due("edge", Priority.HIGH, NOW.plusHours(24)), NOW));
        assertEquals(2, strategy.quadrant(due("over", Priority.HIGH, NOW.plusHours(24).plusMinutes(1)), NOW));
        EisenhowerStrategy wide = new EisenhowerStrategy(Duration.ofDays(3));
        assertEquals(1, wide.quadrant(due("over", Priority.HIGH, NOW.plusDays(2)), NOW));
    }

    @Test
    @DisplayName("Sắp theo thứ tự ô, cùng ô thì ưu tiên cao hơn đứng trước, việc xong xuống cuối")
    void sortByQuadrant() {
        TaskItem q4 = new SimpleTask("q4", "q4", Priority.LOW, NOW);
        TaskItem q3 = due("q3", Priority.MEDIUM, NOW.plusHours(3));
        TaskItem q2 = due("q2", Priority.HIGH, NOW.plusDays(7));
        TaskItem q1High = due("q1-high", Priority.HIGH, NOW.plusHours(1));
        TaskItem q1Urgent = new SimpleTask("q1-urgent", "x", Priority.URGENT, NOW);
        TaskItem done = due("done", Priority.HIGH, NOW.plusHours(1));
        done.complete(NOW);
        List<String> ids = strategy.sort(List.of(q4, done, q3, q2, q1High, q1Urgent), NOW)
                .stream().map(TaskItem::getId).toList();
        assertEquals(List.of("q1-urgent", "q1-high", "q2", "q3", "q4", "done"), ids);
    }

    @Test
    @DisplayName("Khoảng thời gian coi là gấp phải lớn hơn 0")
    void rejectBadWindow() {
        assertThrows(ValidationException.class, () -> new EisenhowerStrategy(Duration.ZERO));
        assertThrows(ValidationException.class, () -> new EisenhowerStrategy(null));
    }
}
