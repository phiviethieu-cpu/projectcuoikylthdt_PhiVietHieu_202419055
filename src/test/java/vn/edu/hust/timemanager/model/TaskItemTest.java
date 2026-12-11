package vn.edu.hust.timemanager.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.edu.hust.timemanager.exception.BusinessRuleException;
import vn.edu.hust.timemanager.exception.ValidationException;

class TaskItemTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 8, 8, 0);

    private static SimpleTask task(String title) {
        return new SimpleTask("t1", title, Priority.MEDIUM, NOW);
    }

    @Test
    @DisplayName("T1: tiêu đề đúng 100 ký tự vẫn hợp lệ")
    void titleAtLimitIsAccepted() {
        assertEquals(100, task("a".repeat(100)).getTitle().length());
    }

    @Test
    @DisplayName("T1: tiêu đề 101 ký tự hoặc rỗng bị từ chối")
    void titleTooLongOrBlankIsRejected() {
        assertThrows(ValidationException.class, () -> task("a".repeat(101)));
        assertThrows(ValidationException.class, () -> task("   "));
        assertThrows(ValidationException.class, () -> task(null));
    }

    @Test
    @DisplayName("T3: việc đã xong không chuyển về Chưa làm được")
    void doneCannotGoBackToTodo() {
        SimpleTask t = task("Viết báo cáo");
        t.complete(NOW);
        assertThrows(BusinessRuleException.class, () -> t.changeStatus(TaskStatus.TODO, NOW));
        assertEquals(TaskStatus.DONE, t.getStatus());
    }

    @Test
    @DisplayName("T4: hoàn thành thì có trạng thái Đã xong và thời điểm xong")
    void completeSetsDoneAndTime() {
        SimpleTask t = task("Viết báo cáo");
        t.changeStatus(TaskStatus.IN_PROGRESS, NOW);
        assertTrue(t.complete(NOW.plusHours(2)).isEmpty());
        assertEquals(TaskStatus.DONE, t.getStatus());
        assertEquals(NOW.plusHours(2), t.getCompletedAt().orElseThrow());
    }

    @Test
    @DisplayName("Hủy rồi mở lại thì xóa thời điểm xong")
    void reopenCancelledTask() {
        SimpleTask t = task("Đọc sách");
        t.changeStatus(TaskStatus.CANCELLED, NOW);
        t.changeStatus(TaskStatus.TODO, NOW);
        assertEquals(TaskStatus.TODO, t.getStatus());
        assertTrue(t.getCompletedAt().isEmpty());
    }

    @Test
    @DisplayName("Việc đã kết thúc không ghi thêm pomodoro")
    void noPomodoroAfterFinished() {
        SimpleTask t = task("Đọc sách");
        t.recordPomodoro();
        t.changeStatus(TaskStatus.CANCELLED, NOW);
        assertThrows(BusinessRuleException.class, t::recordPomodoro);
        assertEquals(1, t.getCompletedPomodoros());
    }

    @Test
    @DisplayName("Số pomodoro dự kiến chỉ từ 0 đến 20")
    void estimatedPomodoroBounds() {
        SimpleTask t = task("Đọc sách");
        t.setEstimatedPomodoros(20);
        assertThrows(ValidationException.class, () -> t.setEstimatedPomodoros(21));
        assertThrows(ValidationException.class, () -> t.setEstimatedPomodoros(-1));
        assertEquals(20, t.getEstimatedPomodoros());
    }

    @Test
    @DisplayName("Tag được chuẩn hóa nên #Hoc và hoc là một")
    void tagsAreNormalized() {
        SimpleTask t = task("Đọc sách");
        t.addTag("#Học");
        t.addTag("học");
        assertEquals(1, t.getTags().size());
        assertTrue(t.removeTag("#HỌC"));
        assertThrows(ValidationException.class, () -> t.addTag("hai từ"));
    }

    @Test
    @DisplayName("Chỉ việc có hạn, chưa xong và đã qua hạn mới là quá hạn")
    void overdue() {
        DeadlineTask d = new DeadlineTask("t2", "Nộp BTL", Priority.HIGH, NOW.plusDays(1), NOW);
        assertFalse(d.isOverdue(NOW));
        assertTrue(d.isOverdue(NOW.plusDays(2)));
        d.complete(NOW.plusDays(2));
        assertFalse(d.isOverdue(NOW.plusDays(3)));
        assertFalse(task("Không hạn").isOverdue(NOW.plusYears(1)));
    }
}
