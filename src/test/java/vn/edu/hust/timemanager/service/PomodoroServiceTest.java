package vn.edu.hust.timemanager.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.edu.hust.timemanager.exception.BusinessRuleException;
import vn.edu.hust.timemanager.model.PomodoroSession;
import vn.edu.hust.timemanager.model.Priority;
import vn.edu.hust.timemanager.model.ProjectBoard;
import vn.edu.hust.timemanager.model.SessionState;
import vn.edu.hust.timemanager.model.TaskItem;
import vn.edu.hust.timemanager.model.TaskStatus;
import vn.edu.hust.timemanager.model.TaskType;

class PomodoroServiceTest {

    private final ServiceFixture f = new ServiceFixture();

    private TaskItem task(String title) {
        return f.tasks.createTask(TaskType.SIMPLE, title, Priority.MEDIUM, null, null);
    }

    @Test
    @DisplayName("T6: đang có phiên chạy thì không mở phiên thứ hai")
    void onlyOneRunningSession() {
        TaskItem a = task("A");
        TaskItem b = task("B");
        f.pomodoros.start(a.getId(), 25);
        assertThrows(BusinessRuleException.class, () -> f.pomodoros.start(b.getId(), 25));
        assertEquals(1, f.pomodoros.history().size());
    }

    @Test
    @DisplayName("Bắt đầu phiên thì việc Chưa làm chuyển sang Đang làm, đủ giờ thì được cộng")
    void fullSession() {
        TaskItem a = task("A");
        f.pomodoros.start(a.getId(), 25);
        assertEquals(TaskStatus.IN_PROGRESS, f.tasks.findById(a.getId()).getStatus());
        f.clock.advance(Duration.ofMinutes(25));
        PomodoroSession s = f.pomodoros.finishCurrent();
        assertEquals(SessionState.COMPLETED, s.getState());
        assertEquals(1, f.tasks.totalPomodoros());
        assertTrue(f.pomodoros.current().isEmpty());
    }

    @Test
    @DisplayName("Kết thúc sớm hoặc hủy thì không cộng, xong rồi mở được phiên mới")
    void earlyAndAbort() {
        TaskItem a = task("A");
        f.pomodoros.start(a.getId(), 25);
        f.clock.advance(Duration.ofMinutes(10));
        assertEquals(SessionState.INTERRUPTED, f.pomodoros.finishCurrent().getState());
        f.pomodoros.start(a.getId(), 25);
        f.pomodoros.abortCurrent();
        assertEquals(0, f.tasks.totalPomodoros());
        assertThrows(BusinessRuleException.class, f.pomodoros::finishCurrent);
    }

    @Test
    @DisplayName("Bảng đã đủ việc đang làm thì không bắt đầu Pomodoro, không tạo phiên")
    void wipLimitBlocksPomodoro() {
        TaskItem a = task("A");
        TaskItem b = task("B");
        ProjectBoard board = f.boards.createBoard("BTL", 5, 1);
        f.boards.addTask(board.getId(), a.getId());
        f.boards.addTask(board.getId(), b.getId());
        f.tasks.changeStatus(a.getId(), TaskStatus.IN_PROGRESS);
        assertThrows(BusinessRuleException.class, () -> f.pomodoros.start(b.getId(), 25));
        assertTrue(f.pomodoros.current().isEmpty());
        assertEquals(TaskStatus.TODO, f.tasks.findById(b.getId()).getStatus());
    }

    @Test
    @DisplayName("Việc bị đánh dấu xong trong lúc chạy thì phiên bị ngắt, không cộng")
    void taskFinishedDuringSession() {
        TaskItem a = task("A");
        f.pomodoros.start(a.getId(), 25);
        f.tasks.complete(a.getId());
        f.clock.advance(Duration.ofMinutes(30));
        assertEquals(SessionState.INTERRUPTED, f.pomodoros.finishCurrent().getState());
        assertEquals(0, a.getCompletedPomodoros());
    }

    @Test
    @DisplayName("Việc bị xóa trong lúc chạy thì phiên bị ngắt và việc không quay lại danh sách")
    void taskDeletedDuringSession() {
        TaskItem a = task("A");
        f.pomodoros.start(a.getId(), 25);
        f.tasks.delete(a.getId());
        f.clock.advance(Duration.ofMinutes(25));
        assertEquals(SessionState.INTERRUPTED, f.pomodoros.finishCurrent().getState());
        assertFalse(f.tasks.exists(a.getId()));
        assertEquals(0, a.getCompletedPomodoros());
    }
}
