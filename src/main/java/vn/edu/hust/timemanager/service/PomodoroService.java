package vn.edu.hust.timemanager.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

import vn.edu.hust.timemanager.exception.BusinessRuleException;
import vn.edu.hust.timemanager.model.PomodoroSession;
import vn.edu.hust.timemanager.model.TaskItem;
import vn.edu.hust.timemanager.model.TaskStatus;
import vn.edu.hust.timemanager.repository.Repository;

/**
 * Điều phối phiên Pomodoro: bắt đầu, kết thúc, xem lịch sử.
 * Phiên có được tính hay không là do PomodoroSession tự quyết (R6).
 */
public class PomodoroService {

    public static final int DEFAULT_FOCUS_MINUTES = 25;

    private final Repository<PomodoroSession> sessionRepo;
    private final TaskService taskService;
    private final Supplier<String> idGenerator;
    private final Clock clock;

    public PomodoroService(Repository<PomodoroSession> sessionRepo, TaskService taskService,
                           Supplier<String> idGenerator, Clock clock) {
        this.sessionRepo = sessionRepo;
        this.taskService = taskService;
        this.idGenerator = idGenerator;
        this.clock = clock;
    }

    public PomodoroSession start(String taskId, int focusMinutes) {
        // R5: mỗi lúc chỉ một phiên chạy
        current().ifPresent(s -> {
            throw new BusinessRuleException("Đang có phiên cho \"" + s.getTask().getTitle()
                    + "\", kết thúc phiên đó trước đã");
        });
        TaskItem task = taskService.findById(taskId);
        PomodoroSession session = new PomodoroSession(idGenerator.get(), task, focusMinutes, now());
        // việc chưa làm thì chuyển sang đang làm, đi qua TaskService để bảng kiểm tra R4
        if (task.getStatus() == TaskStatus.TODO) {
            taskService.changeStatus(taskId, TaskStatus.IN_PROGRESS);
        }
        return sessionRepo.save(session);
    }

    public Optional<PomodoroSession> current() {
        return sessionRepo.findAll().stream()
                .filter(PomodoroSession::isRunning)
                .findFirst();
    }

    public PomodoroSession finishCurrent() {
        PomodoroSession session = requireCurrent();
        TaskItem task = session.getTask();
        // việc đã xong, hủy hoặc bị xóa trong lúc chạy thì không cộng được nữa, coi như ngắt
        // (không lưu việc đã xóa, kẻo nó quay lại danh sách)
        if (task.isFinished() || !taskService.exists(task.getId())) {
            session.abort(now());
        } else {
            session.finish(now());
            taskService.update(task);
        }
        return sessionRepo.save(session);
    }

    public PomodoroSession abortCurrent() {
        PomodoroSession session = requireCurrent();
        session.abort(now());
        return sessionRepo.save(session);
    }

    // phiên mới nhất lên đầu
    public List<PomodoroSession> history() {
        return sessionRepo.findAll().stream()
                .sorted(Comparator.comparing(PomodoroSession::getStartedAt).reversed())
                .toList();
    }

    public LocalDateTime now() {
        return LocalDateTime.now(clock);
    }

    private PomodoroSession requireCurrent() {
        return current().orElseThrow(() -> new BusinessRuleException("Không có phiên nào đang chạy"));
    }
}
