package vn.edu.hust.timemanager.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.edu.hust.timemanager.exception.ValidationException;

class ReminderNotificationTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 8, 8, 0);
    private static final LocalDateTime DUE = NOW.plusHours(12);

    private final DeadlineTask task = new DeadlineTask("t1", "Nộp BTL", Priority.HIGH, DUE, NOW);

    @Test
    @DisplayName("T8: nhắc đúng lúc hạn chót hoặc sau hạn bị từ chối")
    void remindMustBeBeforeDue() {
        assertThrows(ValidationException.class, () -> new ReminderNotification("r1", task, DUE, "x", NOW));
        assertThrows(ValidationException.class,
                () -> new ReminderNotification("r1", task, DUE.plusHours(1), "x", NOW));
        new ReminderNotification("r1", task, DUE.minusMinutes(1), "x", NOW);
    }

    @Test
    @DisplayName("Nhắc ở quá khứ bị từ chối")
    void remindMustBeInFuture() {
        assertThrows(ValidationException.class,
                () -> new ReminderNotification("r1", task, NOW.minusMinutes(5), "x", NOW));
    }

    @Test
    @DisplayName("Đến giờ mới nhắc, gửi rồi thì không nhắc lại")
    void dueOnlyOnce() {
        ReminderNotification r = new ReminderNotification("r1", task, NOW.plusHours(1), "Nộp bài", NOW);
        assertFalse(r.isDue(NOW.plusMinutes(59)));
        assertTrue(r.isDue(NOW.plusHours(1)));
        r.markSent();
        assertFalse(r.isDue(NOW.plusHours(2)));
    }

    @Test
    @DisplayName("Việc đã xong thì không nhắc nữa, nội dung trống thì dùng câu mặc định")
    void finishedTaskAndDefaultMessage() {
        ReminderNotification r = new ReminderNotification("r1", task, NOW.plusHours(1), " ", NOW);
        assertEquals("Sắp đến hạn: Nộp BTL", r.getMessage());
        task.complete(NOW);
        assertFalse(r.isDue(NOW.plusHours(2)));
    }
}
