package vn.edu.hust.timemanager.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.edu.hust.timemanager.exception.BusinessRuleException;
import vn.edu.hust.timemanager.exception.ValidationException;

class PomodoroSessionTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 8, 8, 0);

    private SimpleTask task;

    @BeforeEach
    void setUp() {
        task = new SimpleTask("t1", "Học Java", Priority.MEDIUM, NOW);
    }

    @Test
    @DisplayName("T7: kết thúc sớm 1 phút thì phiên bị ngắt, không cộng")
    void earlyFinishIsInterrupted() {
        PomodoroSession s = new PomodoroSession("s1", task, 25, NOW);
        s.finish(NOW.plusMinutes(24));
        assertEquals(SessionState.INTERRUPTED, s.getState());
        assertEquals(0, task.getCompletedPomodoros());
    }

    @Test
    @DisplayName("T7: đủ đúng số phút thì phiên hoàn thành, cộng 1 pomodoro")
    void fullFinishIsCounted() {
        PomodoroSession s = new PomodoroSession("s1", task, 25, NOW);
        s.finish(NOW.plusMinutes(25));
        assertEquals(SessionState.COMPLETED, s.getState());
        assertEquals(1, task.getCompletedPomodoros());
        assertEquals(25, s.actualMinutes());
    }

    @Test
    @DisplayName("Hủy phiên thì không cộng, và không kết thúc phiên hai lần được")
    void abortAndFinishTwice() {
        PomodoroSession s = new PomodoroSession("s1", task, 25, NOW);
        s.abort(NOW.plusMinutes(30));
        assertFalse(s.isRunning());
        assertEquals(0, task.getCompletedPomodoros());
        assertThrows(BusinessRuleException.class, () -> s.finish(NOW.plusMinutes(31)));
    }

    @Test
    @DisplayName("Số phút chỉ từ 1 đến 120, việc đã xong không chạy phiên được")
    void invalidSession() {
        assertThrows(ValidationException.class, () -> new PomodoroSession("s1", task, 0, NOW));
        assertThrows(ValidationException.class, () -> new PomodoroSession("s1", task, 121, NOW));
        task.complete(NOW);
        assertThrows(BusinessRuleException.class, () -> new PomodoroSession("s1", task, 25, NOW));
    }
}
