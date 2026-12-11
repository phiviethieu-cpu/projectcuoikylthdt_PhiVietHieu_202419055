package vn.edu.hust.timemanager.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.edu.hust.timemanager.exception.BusinessRuleException;
import vn.edu.hust.timemanager.exception.ValidationException;

class DeadlineTaskTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 8, 8, 0);

    @Test
    @DisplayName("T2: hạn chót ở quá khứ hoặc đúng bây giờ bị từ chối")
    void dueMustBeInFuture() {
        assertThrows(ValidationException.class,
                () -> new DeadlineTask("t1", "Nộp BTL", Priority.HIGH, NOW.minusDays(1), NOW));
        assertThrows(ValidationException.class,
                () -> new DeadlineTask("t1", "Nộp BTL", Priority.HIGH, NOW, NOW));
        assertThrows(ValidationException.class,
                () -> new DeadlineTask("t1", "Nộp BTL", Priority.HIGH, null, NOW));
    }

    @Test
    @DisplayName("Dời hạn được khi chưa xong, xong rồi thì không")
    void reschedule() {
        DeadlineTask d = new DeadlineTask("t1", "Nộp BTL", Priority.HIGH, NOW.plusDays(1), NOW);
        d.reschedule(NOW.plusDays(3), NOW);
        assertEquals(Optional.of(NOW.plusDays(3)), d.getDueDate());
        d.complete(NOW);
        assertThrows(BusinessRuleException.class, () -> d.reschedule(NOW.plusDays(5), NOW));
    }

    @Test
    @DisplayName("T9: việc định kỳ xong trễ 2 tuần thì hạn mới vẫn ở tương lai")
    void recurringLateStillInFuture() {
        RecurringTask r = new RecurringTask("t1", "Họp nhóm", Priority.MEDIUM, NOW.plusDays(1),
                RecurrenceRule.WEEKLY, NOW);
        LocalDateTime late = NOW.plusDays(15);
        TaskItem next = r.complete(late).orElseThrow();
        LocalDateTime due = next.getDueDate().orElseThrow();
        assertTrue(due.isAfter(late));
        // vẫn giữ đúng thứ trong tuần của lịch cũ
        assertEquals(NOW.plusDays(1).getDayOfWeek(), due.getDayOfWeek());
        assertEquals(NOW.plusDays(22), due);
    }

    @Test
    @DisplayName("R8: việc định kỳ xong đúng hạn thì lần sau cách đúng một chu kỳ")
    void recurringOnTime() {
        RecurringTask r = new RecurringTask("t1", "Họp nhóm", Priority.MEDIUM, NOW.plusDays(1),
                RecurrenceRule.WEEKLY, NOW);
        TaskItem next = r.complete(NOW).orElseThrow();
        assertEquals(NOW.plusDays(8), next.getDueDate().orElseThrow());
        assertEquals(TaskStatus.TODO, next.getStatus());
        assertEquals(TaskStatus.DONE, r.getStatus());
        assertTrue(!next.getId().equals(r.getId()));
    }

    @Test
    @DisplayName("Lặp hằng tháng từ 31/01 thì sang 28/02")
    void monthlyEndOfMonth() {
        assertEquals(LocalDateTime.of(2027, 2, 28, 9, 0),
                RecurrenceRule.MONTHLY.next(LocalDateTime.of(2027, 1, 31, 9, 0)));
    }
}
