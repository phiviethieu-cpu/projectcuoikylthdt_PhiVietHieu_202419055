package vn.edu.hust.timemanager.controller;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;

import vn.edu.hust.timemanager.exception.AppException;
import vn.edu.hust.timemanager.model.Priority;
import vn.edu.hust.timemanager.model.RecurrenceRule;
import vn.edu.hust.timemanager.model.Tag;
import vn.edu.hust.timemanager.model.TaskItem;
import vn.edu.hust.timemanager.model.TaskStatus;
import vn.edu.hust.timemanager.model.TaskType;
import vn.edu.hust.timemanager.service.BoardService;
import vn.edu.hust.timemanager.service.PomodoroService;
import vn.edu.hust.timemanager.service.ReminderService;
import vn.edu.hust.timemanager.service.TaskService;
import vn.edu.hust.timemanager.strategy.PriorityStrategy;

/**
 * Nhận thao tác từ cửa sổ Swing rồi gọi service, cùng vai trò với TaskController và FocusController
 * nhưng dữ liệu đến từ form thay vì console. Thao tác thành công thì trả về câu báo, lỗi thì chuyển cho cửa sổ.
 */
public class GuiController {

    private final TaskService taskService;
    private final BoardService boardService;
    private final PomodoroService pomodoroService;
    private final ReminderService reminderService;
    private final List<PriorityStrategy> strategies;
    // cửa sổ cho biết hiện lỗi ở đâu, controller không cần biết gì về Swing
    private Consumer<String> errorSink = m -> { };

    public GuiController(TaskService taskService, BoardService boardService, PomodoroService pomodoroService,
                         ReminderService reminderService, List<PriorityStrategy> strategies) {
        this.taskService = taskService;
        this.boardService = boardService;
        this.pomodoroService = pomodoroService;
        this.reminderService = reminderService;
        this.strategies = strategies;
    }

    public void onError(Consumer<String> sink) {
        this.errorSink = sink;
    }

    public LocalDateTime now() {
        return pomodoroService.now();
    }

    public List<TaskItem> tasks() {
        return taskService.listSorted();
    }

    public Set<TaskItem> overdue() {
        return new HashSet<>(taskService.overdueTasks());
    }

    public List<PriorityStrategy> strategies() {
        return strategies;
    }

    public PriorityStrategy strategy() {
        return taskService.getStrategy();
    }

    public void useStrategy(PriorityStrategy strategy) {
        taskService.setStrategy(strategy);
    }

    public Optional<String> addTask(TaskType type, String title, Priority priority, LocalDateTime due,
                                    RecurrenceRule rule, int estimate, List<String> tags) {
        return guard(() -> {
            // kiểm tra tag trước khi tạo, để tag sai thì không sinh ra việc thiếu tag
            tags.forEach(Tag::new);
            TaskItem task = taskService.createTask(type, title, priority, due, rule);
            taskService.setEstimatedPomodoros(task.getId(), estimate);
            tags.forEach(tag -> taskService.addTag(task.getId(), tag));
            return "Đã thêm \"" + task.getTitle() + "\"";
        });
    }

    public Optional<String> editTask(String id, String title, Priority priority, int estimate,
                                     List<String> newTags) {
        return guard(() -> {
            newTags.forEach(Tag::new);
            taskService.rename(id, title);
            taskService.changePriority(id, priority);
            taskService.setEstimatedPomodoros(id, estimate);
            newTags.forEach(tag -> taskService.addTag(id, tag));
            return "Đã cập nhật \"" + title.trim() + "\"";
        });
    }

    public Optional<String> changeStatus(TaskItem task, TaskStatus next) {
        return guard(() -> {
            Optional<TaskItem> created = taskService.changeStatus(task.getId(), next);
            String msg = "Đã chuyển \"" + task.getTitle() + "\" sang " + next.getLabel();
            return created.map(t -> msg + ", lần tiếp theo " + t.describeSchedule()).orElse(msg);
        });
    }

    public Optional<String> deleteTask(TaskItem task) {
        return guard(() -> {
            taskService.delete(task.getId());
            return "Đã xóa \"" + task.getTitle() + "\"";
        });
    }

    // mọi thao tác đi qua đây để lỗi nghiệp vụ chỉ cần bắt một chỗ
    private Optional<String> guard(Supplier<String> action) {
        try {
            return Optional.of(action.get());
        } catch (AppException e) {
            errorSink.accept(e.getMessage());
            return Optional.empty();
        }
    }
}
