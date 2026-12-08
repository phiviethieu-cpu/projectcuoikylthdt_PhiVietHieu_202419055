package vn.edu.hust.timemanager.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import vn.edu.hust.timemanager.exception.ValidationException;
import vn.edu.hust.timemanager.factory.TaskFactory;
import vn.edu.hust.timemanager.model.Priority;
import vn.edu.hust.timemanager.model.ProjectBoard;
import vn.edu.hust.timemanager.model.RecurrenceRule;
import vn.edu.hust.timemanager.model.TaskItem;
import vn.edu.hust.timemanager.model.TaskStatus;
import vn.edu.hust.timemanager.model.TaskType;
import vn.edu.hust.timemanager.repository.Repository;
import vn.edu.hust.timemanager.strategy.PriorityStrategy;

/**
 * Điều phối các use case về công việc. Quy tắc nghiệp vụ nằm trong model,
 * service chỉ lấy task ra, gọi đúng hàm rồi lưu lại.
 * Đồng thời là Context của mẫu Strategy: giữ cách sắp xếp đang chọn.
 */
public class TaskService {

    private final Repository<TaskItem> taskRepo;
    // cần để kiểm tra giới hạn việc đang làm của các bảng chứa task (R4)
    private final Repository<ProjectBoard> boardRepo;
    private final TaskFactory factory;
    private final Clock clock;
    private PriorityStrategy strategy;

    // nhận Clock từ ngoài để test cố định được giờ
    public TaskService(Repository<TaskItem> taskRepo, Repository<ProjectBoard> boardRepo,
                       TaskFactory factory, PriorityStrategy strategy, Clock clock) {
        this.taskRepo = taskRepo;
        this.boardRepo = boardRepo;
        this.factory = factory;
        this.strategy = strategy;
        this.clock = clock;
    }

    public TaskItem createTask(TaskType type, String title, Priority priority,
                               LocalDateTime due, RecurrenceRule rule) {
        TaskItem task = factory.create(type, title, priority, due, rule, now());
        return taskRepo.save(task);
    }

    public TaskItem findById(String id) {
        return taskRepo.findById(id)
                .orElseThrow(() -> new ValidationException("Không tìm thấy công việc có id " + id));
    }

    public boolean exists(String id) {
        return taskRepo.findById(id).isPresent();
    }

    public List<TaskItem> listSorted() {
        return strategy.sort(taskRepo.findAll(), now());
    }

    // trả về lần tiếp theo nếu là việc định kỳ vừa xong
    public Optional<TaskItem> changeStatus(String id, TaskStatus next) {
        // chuyển sang Đã xong phải đi qua complete, không thì việc định kỳ không sinh lần sau
        if (next == TaskStatus.DONE) {
            return complete(id);
        }
        TaskItem task = findById(id);
        if (next == TaskStatus.IN_PROGRESS) {
            // kiểm tra ở đây để mọi đường bắt đầu việc (menu, Pomodoro) đều qua R4
            boardsOf(task).forEach(b -> b.ensureCanStart(task));
        }
        task.changeStatus(next, now());
        taskRepo.save(task);
        return Optional.empty();
    }

    public Optional<TaskItem> complete(String id) {
        TaskItem task = findById(id);
        Optional<TaskItem> next = task.complete(now());
        taskRepo.save(task);
        next.ifPresent(taskRepo::save);
        return next;
    }

    public void rename(String id, String title) {
        TaskItem task = findById(id);
        task.setTitle(title);
        taskRepo.save(task);
    }

    public void changePriority(String id, Priority priority) {
        TaskItem task = findById(id);
        task.setPriority(priority);
        taskRepo.save(task);
    }

    public void addTag(String id, String tag) {
        TaskItem task = findById(id);
        task.addTag(tag);
        taskRepo.save(task);
    }

    public void setEstimatedPomodoros(String id, int n) {
        TaskItem task = findById(id);
        task.setEstimatedPomodoros(n);
        taskRepo.save(task);
    }

    // các service khác sửa task (vd cộng pomodoro) thì gọi hàm này để lưu lại
    public void update(TaskItem task) {
        taskRepo.save(task);
    }

    // xóa việc thì gỡ khỏi các bảng luôn, để bảng không giữ việc không còn tồn tại
    public void delete(String id) {
        TaskItem task = findById(id);
        for (ProjectBoard b : boardsOf(task)) {
            b.removeTask(task);
            boardRepo.save(b);
        }
        taskRepo.deleteById(id);
    }

    public void setStrategy(PriorityStrategy strategy) {
        this.strategy = strategy;
    }

    public PriorityStrategy getStrategy() {
        return strategy;
    }

    // trạng thái nào chưa có việc vẫn hiện số 0
    public Map<TaskStatus, Long> countByStatus() {
        Map<TaskStatus, Long> counts = new EnumMap<>(TaskStatus.class);
        for (TaskStatus s : TaskStatus.values()) {
            counts.put(s, 0L);
        }
        taskRepo.findAll().forEach(t -> counts.merge(t.getStatus(), 1L, Long::sum));
        return counts;
    }

    public List<TaskItem> overdueTasks() {
        LocalDateTime now = now();
        return taskRepo.findAll().stream()
                .filter(t -> t.isOverdue(now))
                .toList();
    }

    public int totalPomodoros() {
        return taskRepo.findAll().stream()
                .mapToInt(TaskItem::getCompletedPomodoros)
                .sum();
    }

    private List<ProjectBoard> boardsOf(TaskItem task) {
        return boardRepo.findAll().stream()
                .filter(b -> b.contains(task))
                .toList();
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock);
    }
}
