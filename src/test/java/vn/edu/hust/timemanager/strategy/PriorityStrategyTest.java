package vn.edu.hust.timemanager.strategy;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.edu.hust.timemanager.model.DeadlineTask;
import vn.edu.hust.timemanager.model.Priority;
import vn.edu.hust.timemanager.model.SimpleTask;
import vn.edu.hust.timemanager.model.TaskItem;

class PriorityStrategyTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 8, 8, 0);

    private static List<String> ids(List<TaskItem> tasks) {
        return tasks.stream().map(TaskItem::getId).toList();
    }

    @Test
    @DisplayName("T10: sắp theo mức ưu tiên, việc đã xong xuống cuối")
    void byPriorityLevel() {
        SimpleTask low = new SimpleTask("low", "A", Priority.LOW, NOW);
        SimpleTask urgent = new SimpleTask("urgent", "B", Priority.URGENT, NOW);
        SimpleTask high = new SimpleTask("high", "C", Priority.HIGH, NOW);
        SimpleTask urgentDone = new SimpleTask("done", "D", Priority.URGENT, NOW);
        urgentDone.complete(NOW);
        List<TaskItem> sorted = new PriorityLevelStrategy().sort(List.of(low, urgentDone, high, urgent), NOW);
        assertEquals(List.of("urgent", "high", "low", "done"), ids(sorted));
    }

    @Test
    @DisplayName("T10: sắp theo hạn chót, quá hạn đứng đầu, không có hạn đứng sau")
    void byDeadline() {
        DeadlineTask soon = new DeadlineTask("soon", "A", Priority.LOW, NOW.plusHours(2), NOW.minusDays(5));
        DeadlineTask later = new DeadlineTask("later", "B", Priority.URGENT, NOW.plusDays(3), NOW.minusDays(5));
        DeadlineTask overdue = new DeadlineTask("overdue", "C", Priority.LOW, NOW.minusDays(1), NOW.minusDays(5));
        SimpleTask noDueHigh = new SimpleTask("nodue-high", "D", Priority.HIGH, NOW);
        SimpleTask noDueLow = new SimpleTask("nodue-low", "E", Priority.LOW, NOW);
        List<TaskItem> sorted = new DeadlineFirstStrategy()
                .sort(List.of(noDueLow, later, noDueHigh, soon, overdue), NOW);
        assertEquals(List.of("overdue", "soon", "later", "nodue-high", "nodue-low"), ids(sorted));
    }

    @Test
    @DisplayName("Cùng điểm thì việc tạo trước đứng trước")
    void tieBreakByCreatedAt() {
        SimpleTask newer = new SimpleTask("newer", "A", Priority.MEDIUM, NOW);
        SimpleTask older = new SimpleTask("older", "B", Priority.MEDIUM, NOW.minusHours(1));
        assertEquals(List.of("older", "newer"), ids(new PriorityLevelStrategy().sort(List.of(newer, older), NOW)));
    }
}
