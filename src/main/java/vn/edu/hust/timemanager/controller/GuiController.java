package vn.edu.hust.timemanager.controller;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;

import vn.edu.hust.timemanager.exception.AppException;
import vn.edu.hust.timemanager.model.PomodoroSession;
import vn.edu.hust.timemanager.model.Priority;
import vn.edu.hust.timemanager.model.ProjectBoard;
import vn.edu.hust.timemanager.model.RecurrenceRule;
import vn.edu.hust.timemanager.model.ReminderNotification;
import vn.edu.hust.timemanager.model.SessionState;
import vn.edu.hust.timemanager.model.Tag;
import vn.edu.hust.timemanager.model.TaskItem;
import vn.edu.hust.timemanager.model.TaskStatus;
import vn.edu.hust.timemanager.model.TaskType;
import vn.edu.hust.timemanager.notification.NotificationListener;
import vn.edu.hust.timemanager.service.BoardService;
import vn.edu.hust.timemanager.service.PomodoroService;
import vn.edu.hust.timemanager.service.ReminderService;
import vn.edu.hust.timemanager.service.TaskService;
import vn.edu.hust.timemanager.strategy.PriorityStrategy;
import vn.edu.hust.timemanager.view.ConsoleIO;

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

    // cửa sổ chỉ cần tên để hiện ô chọn, không cần biết tới gói strategy
    public List<String> strategyNames() {
        return strategies.stream().map(PriorityStrategy::name).toList();
    }

    public int currentStrategy() {
        return strategies.indexOf(taskService.getStrategy());
    }

    public String useStrategy(int index) {
        PriorityStrategy s = strategies.get(index);
        taskService.setStrategy(s);
        return "Đang sắp xếp theo " + s.name().toLowerCase();
    }

    public int defaultFocusMinutes() {
        return PomodoroService.DEFAULT_FOCUS_MINUTES;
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

    public List<ProjectBoard> boards() {
        return boardService.listBoards();
    }

    public Optional<String> createBoard(String name, int maxTasks, int wipLimit) {
        return guard(() -> "Đã tạo bảng \"" + boardService.createBoard(name, maxTasks, wipLimit).getName() + "\"");
    }

    public Optional<String> addToBoard(ProjectBoard board, TaskItem task) {
        return guard(() -> {
            boardService.addTask(board.getId(), task.getId());
            return "Đã đưa \"" + task.getTitle() + "\" vào bảng " + board.getName();
        });
    }

    public Optional<String> removeFromBoard(ProjectBoard board, TaskItem task) {
        return guard(() -> {
            boardService.removeTask(board.getId(), task.getId());
            return "Đã bỏ \"" + task.getTitle() + "\" khỏi bảng " + board.getName();
        });
    }

    public Optional<String> deleteBoard(ProjectBoard board) {
        return guard(() -> {
            boardService.deleteBoard(board.getId());
            return "Đã xóa bảng " + board.getName() + ", các việc trong bảng vẫn giữ nguyên";
        });
    }

    public Optional<PomodoroSession> currentSession() {
        return pomodoroService.current();
    }

    public List<PomodoroSession> sessions() {
        return pomodoroService.history();
    }

    public Optional<String> startFocus(TaskItem task, int minutes) {
        return guard(() -> {
            pomodoroService.start(task.getId(), minutes);
            return "Bắt đầu " + minutes + " phút cho \"" + task.getTitle() + "\"";
        });
    }

    public Optional<String> finishFocus() {
        return guard(() -> {
            PomodoroSession s = pomodoroService.finishCurrent();
            TaskItem task = s.getTask();
            if (s.getState() == SessionState.COMPLETED) {
                return "Xong 1 pomodoro cho \"" + task.getTitle() + "\" (" + task.getCompletedPomodoros()
                        + "/" + task.getEstimatedPomodoros() + ")";
            }
            if (task.isFinished() || s.actualMinutes() >= s.getFocusMinutes()) {
                // đủ giờ mà vẫn bị ngắt thì chỉ có thể là việc đã xong hoặc bị xóa giữa chừng
                return "\"" + task.getTitle() + "\" đã kết thúc hoặc bị xóa trong lúc chạy nên phiên không được tính";
            }
            return "Phiên bị ngắt sau " + s.actualMinutes() + "/" + s.getFocusMinutes()
                    + " phút, chưa đủ nên không tính";
        });
    }

    public Optional<String> abortFocus() {
        return guard(() -> {
            pomodoroService.abortCurrent();
            return "Đã hủy phiên, không tính pomodoro";
        });
    }

    public List<ReminderNotification> pendingReminders() {
        return reminderService.listPending();
    }

    public Optional<String> scheduleReminder(TaskItem task, LocalDateTime at, String message) {
        return guard(() -> {
            ReminderNotification r = reminderService.schedule(task.getId(), at, message);
            return "Sẽ nhắc \"" + r.getMessage() + "\" lúc " + r.getRemindAt().format(ConsoleIO.DATE_TIME);
        });
    }

    // cửa sổ đăng ký kênh hiện lời nhắc của nó, giống ConsoleNotifier bên console
    public void addReminderListener(NotificationListener listener) {
        reminderService.addListener(listener);
    }

    public void checkReminders() {
        guard(() -> "Đã gửi " + reminderService.checkDue() + " lời nhắc");
    }

    public Map<TaskStatus, Long> countByStatus() {
        return taskService.countByStatus();
    }

    public int totalPomodoros() {
        return taskService.totalPomodoros();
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
