package vn.edu.hust.timemanager.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static vn.edu.hust.timemanager.service.ServiceFixture.NOW;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.edu.hust.timemanager.exception.StorageException;
import vn.edu.hust.timemanager.exception.ValidationException;
import vn.edu.hust.timemanager.model.Priority;
import vn.edu.hust.timemanager.model.ReminderNotification;
import vn.edu.hust.timemanager.model.TaskItem;
import vn.edu.hust.timemanager.model.TaskType;
import vn.edu.hust.timemanager.notification.NotificationListener;

class ReminderServiceTest {

    private final ServiceFixture f = new ServiceFixture();

    // người nghe giả, chỉ ghi lại những lời nhắc nhận được
    private static class Recorder implements NotificationListener {
        final List<ReminderNotification> received = new ArrayList<>();

        @Override
        public void onReminder(ReminderNotification r) {
            received.add(r);
        }
    }

    private TaskItem deadlineTask() {
        return f.tasks.createTask(TaskType.DEADLINE, "Nộp BTL", Priority.HIGH, NOW.plusHours(12), null);
    }

    @Test
    @DisplayName("T11: đến giờ thì mọi người nghe nhận đúng 1 lần")
    void everyListenerOnce() {
        Recorder screen = new Recorder();
        Recorder log = new Recorder();
        f.reminders.addListener(screen);
        f.reminders.addListener(log);
        TaskItem t = deadlineTask();
        f.reminders.schedule(t.getId(), NOW.plusHours(1), "Nộp bài");

        assertEquals(0, f.reminders.checkDue());
        f.clock.advance(Duration.ofHours(1));
        assertEquals(1, f.reminders.checkDue());
        assertEquals(0, f.reminders.checkDue());
        assertEquals(1, screen.received.size());
        assertEquals(1, log.received.size());
        assertEquals("Nộp bài", screen.received.get(0).getMessage());
    }

    @Test
    @DisplayName("Bỏ đăng ký thì người nghe đó không nhận nữa")
    void removeListener() {
        Recorder r = new Recorder();
        f.reminders.addListener(r);
        f.reminders.removeListener(r);
        f.reminders.schedule(deadlineTask().getId(), NOW.plusMinutes(5), "");
        f.clock.advance(Duration.ofMinutes(5));
        assertEquals(1, f.reminders.checkDue());
        assertTrue(r.received.isEmpty());
    }

    @Test
    @DisplayName("Đặt nhắc sau hạn chót qua service cũng bị chặn (R7)")
    void scheduleAfterDue() {
        TaskItem t = deadlineTask();
        assertThrows(ValidationException.class, () -> f.reminders.schedule(t.getId(), NOW.plusHours(13), ""));
        assertTrue(f.reminders.listPending().isEmpty());
    }

    @Test
    @DisplayName("Việc bị xóa thì lời nhắc của nó cũng bị bỏ")
    void deletedTaskReminderDropped() {
        Recorder r = new Recorder();
        f.reminders.addListener(r);
        TaskItem t = deadlineTask();
        f.reminders.schedule(t.getId(), NOW.plusHours(1), "");
        f.tasks.delete(t.getId());
        assertTrue(f.reminders.listPending().isEmpty());
        f.clock.advance(Duration.ofHours(2));
        assertEquals(0, f.reminders.checkDue());
        assertTrue(f.reminderRepo.findAll().isEmpty());
    }

    @Test
    @DisplayName("Một kênh lỗi thì lần sau không gửi lặp lại lời nhắc")
    void failingListenerNoResend() {
        Recorder r = new Recorder();
        f.reminders.addListener(r);
        f.reminders.addListener(x -> {
            throw new StorageException("hỏng đĩa", null);
        });
        f.reminders.schedule(deadlineTask().getId(), NOW.plusMinutes(1), "");
        f.clock.advance(Duration.ofMinutes(1));
        assertThrows(StorageException.class, f.reminders::checkDue);
        assertEquals(0, f.reminders.checkDue());
        assertEquals(1, r.received.size());
    }

    @Test
    @DisplayName("Danh sách chờ xếp lời nhắc sớm nhất lên đầu")
    void pendingSorted() {
        TaskItem t = deadlineTask();
        f.reminders.schedule(t.getId(), NOW.plusHours(3), "sau");
        f.reminders.schedule(t.getId(), NOW.plusHours(1), "trước");
        assertEquals(List.of("trước", "sau"),
                f.reminders.listPending().stream().map(ReminderNotification::getMessage).toList());
    }
}
