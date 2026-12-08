package vn.edu.hust.timemanager.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Supplier;

import vn.edu.hust.timemanager.model.ReminderNotification;
import vn.edu.hust.timemanager.model.TaskItem;
import vn.edu.hust.timemanager.notification.NotificationListener;
import vn.edu.hust.timemanager.repository.Repository;

/**
 * Đặt lời nhắc và gửi các lời nhắc đã đến giờ.
 * Là Subject của mẫu Observer: chỉ biết interface NotificationListener,
 * không biết lời nhắc được in ra màn hình hay ghi vào file.
 */
public class ReminderService {

    private final Repository<ReminderNotification> repo;
    private final TaskService taskService;
    private final Supplier<String> idGenerator;
    private final Clock clock;
    private final List<NotificationListener> listeners = new ArrayList<>();

    public ReminderService(Repository<ReminderNotification> repo, TaskService taskService,
                           Supplier<String> idGenerator, Clock clock) {
        this.repo = repo;
        this.taskService = taskService;
        this.idGenerator = idGenerator;
        this.clock = clock;
    }

    public void addListener(NotificationListener listener) {
        listeners.add(listener);
    }

    public void removeListener(NotificationListener listener) {
        listeners.remove(listener);
    }

    // R7 do ReminderNotification tự kiểm tra lúc tạo
    public ReminderNotification schedule(String taskId, LocalDateTime remindAt, String message) {
        TaskItem task = taskService.findById(taskId);
        ReminderNotification r = new ReminderNotification(idGenerator.get(), task, remindAt, message, now());
        return repo.save(r);
    }

    // trả về số lời nhắc vừa gửi
    public int checkDue() {
        LocalDateTime now = now();
        int sent = 0;
        for (ReminderNotification r : repo.findAll()) {
            // việc đã bị xóa thì bỏ luôn lời nhắc của nó
            if (!taskExists(r.getTask())) {
                repo.deleteById(r.getId());
                continue;
            }
            if (r.isDue(now)) {
                // đánh dấu trước khi báo để lỗi ở một kênh không làm nhắc lại lần sau
                r.markSent();
                repo.save(r);
                notifyListeners(r);
                sent++;
            }
        }
        return sent;
    }

    // các lời nhắc còn chờ gửi, sớm nhất lên đầu; việc đã xong hoặc hủy thì không nhắc nữa
    public List<ReminderNotification> listPending() {
        return repo.findAll().stream()
                .filter(r -> !r.isSent() && !r.getTask().isFinished() && taskExists(r.getTask()))
                .sorted(Comparator.comparing(ReminderNotification::getRemindAt))
                .toList();
    }

    private void notifyListeners(ReminderNotification r) {
        listeners.forEach(l -> l.onReminder(r));
    }

    private boolean taskExists(TaskItem task) {
        return taskService.exists(task.getId());
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock);
    }
}
