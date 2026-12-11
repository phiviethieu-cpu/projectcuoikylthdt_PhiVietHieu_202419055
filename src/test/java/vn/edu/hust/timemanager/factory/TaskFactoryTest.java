package vn.edu.hust.timemanager.factory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDateTime;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.edu.hust.timemanager.exception.ValidationException;
import vn.edu.hust.timemanager.model.DeadlineTask;
import vn.edu.hust.timemanager.model.Priority;
import vn.edu.hust.timemanager.model.RecurrenceRule;
import vn.edu.hust.timemanager.model.RecurringTask;
import vn.edu.hust.timemanager.model.SimpleTask;
import vn.edu.hust.timemanager.model.TaskItem;
import vn.edu.hust.timemanager.model.TaskType;

class TaskFactoryTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 8, 8, 0);

    private final TaskFactory factory = new TaskFactory(() -> "t1");

    @Test
    @DisplayName("Mỗi loại công việc tạo đúng lớp con")
    void createsRightSubclass() {
        assertInstanceOf(SimpleTask.class, factory.create(TaskType.SIMPLE, "A", Priority.LOW, null, null, NOW));
        TaskItem d = factory.create(TaskType.DEADLINE, "B", Priority.LOW, NOW.plusDays(1), null, NOW);
        assertInstanceOf(DeadlineTask.class, d);
        TaskItem r = factory.create(TaskType.RECURRING, "C", Priority.LOW, NOW.plusDays(1),
                RecurrenceRule.DAILY, NOW);
        assertInstanceOf(RecurringTask.class, r);
        assertEquals(TaskType.RECURRING, r.getType());
        assertEquals("t1", r.getId());
    }

    @Test
    @DisplayName("Thiếu loại, thiếu hạn hoặc thiếu chu kỳ thì báo lỗi")
    void missingData() {
        assertThrows(ValidationException.class, () -> factory.create(null, "A", Priority.LOW, null, null, NOW));
        assertThrows(ValidationException.class,
                () -> factory.create(TaskType.DEADLINE, "A", Priority.LOW, null, null, NOW));
        assertThrows(ValidationException.class,
                () -> factory.create(TaskType.RECURRING, "A", Priority.LOW, NOW.plusDays(1), null, NOW));
    }
}
