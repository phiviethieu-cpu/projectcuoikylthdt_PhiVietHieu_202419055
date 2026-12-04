package vn.edu.hust.timemanager.model;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;

import vn.edu.hust.timemanager.exception.BusinessRuleException;
import vn.edu.hust.timemanager.exception.ValidationException;

/**
 * Một phiên tập trung làm một việc trong số phút cố định.
 */
public class PomodoroSession {

    public static final int MAX_FOCUS_MINUTES = 120;

    private final String id;
    private final TaskItem task;
    private final int focusMinutes;
    private final LocalDateTime startedAt;
    private LocalDateTime endedAt;
    private SessionState state = SessionState.RUNNING;

    public PomodoroSession(String id, TaskItem task, int focusMinutes, LocalDateTime now) {
        if (focusMinutes < 1 || focusMinutes > MAX_FOCUS_MINUTES) {
            throw new ValidationException("Thời gian một phiên phải từ 1 đến " + MAX_FOCUS_MINUTES + " phút");
        }
        if (task.isFinished()) {
            throw new BusinessRuleException("Công việc đã kết thúc, không chạy pomodoro được");
        }
        this.id = id;
        this.task = task;
        this.focusMinutes = focusMinutes;
        this.startedAt = now;
    }

    // R6: chỉ phiên đủ số phút mới được cộng vào task
    public void finish(LocalDateTime now) {
        end(now);
        if (actualMinutes() >= focusMinutes) {
            state = SessionState.COMPLETED;
            task.recordPomodoro();
        } else {
            state = SessionState.INTERRUPTED;
        }
    }

    public void abort(LocalDateTime now) {
        end(now);
        state = SessionState.INTERRUPTED;
    }

    private void end(LocalDateTime now) {
        if (!isRunning()) {
            throw new BusinessRuleException("Phiên này đã kết thúc rồi");
        }
        endedAt = now;
    }

    // phiên đang chạy chưa có giờ kết thúc nên tính là 0
    public long actualMinutes() {
        if (endedAt == null) {
            return 0;
        }
        return Duration.between(startedAt, endedAt).toMinutes();
    }

    public boolean isRunning() {
        return state == SessionState.RUNNING;
    }

    public String getId() {
        return id;
    }

    public TaskItem getTask() {
        return task;
    }

    public int getFocusMinutes() {
        return focusMinutes;
    }

    public LocalDateTime getStartedAt() {
        return startedAt;
    }

    public Optional<LocalDateTime> getEndedAt() {
        return Optional.ofNullable(endedAt);
    }

    public SessionState getState() {
        return state;
    }
}
