package vn.edu.hust.timemanager.controller;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import vn.edu.hust.timemanager.exception.AppException;
import vn.edu.hust.timemanager.model.Priority;
import vn.edu.hust.timemanager.model.RecurrenceRule;
import vn.edu.hust.timemanager.model.TaskItem;
import vn.edu.hust.timemanager.model.TaskStatus;
import vn.edu.hust.timemanager.model.TaskType;
import vn.edu.hust.timemanager.service.TaskService;
import vn.edu.hust.timemanager.strategy.PriorityStrategy;
import vn.edu.hust.timemanager.view.ConsoleIO;

/**
 * Nhận lệnh về công việc từ menu, hỏi dữ liệu qua ConsoleIO, gọi TaskService rồi in kết quả.
 * Lỗi nghiệp vụ được bắt ở đây để báo cho người dùng và quay lại menu.
 */
public class TaskController {

    private static final List<String> TYPE_LABELS = List.of("Việc thường", "Việc có hạn chót", "Việc định kỳ");
    private static final List<String> EDIT_LABELS = List.of("Đổi tên", "Đổi mức ưu tiên", "Gắn tag");

    private final TaskService service;
    private final ConsoleIO io;
    // các cách sắp xếp người dùng được chọn, Main đưa vào
    private final List<PriorityStrategy> strategies;

    public TaskController(TaskService service, ConsoleIO io, List<PriorityStrategy> strategies) {
        this.service = service;
        this.io = io;
        this.strategies = strategies;
    }

    public void addTask() {
        guard(() -> {
            TaskType type = TaskType.values()[io.readChoice("Loại công việc:", TYPE_LABELS)];
            String title = io.readLine("Tiêu đề: ");
            Priority priority = choosePriority();
            LocalDateTime due = null;
            RecurrenceRule rule = null;
            if (type != TaskType.SIMPLE) {
                due = io.readDateTime("Hạn chót (dd/MM/yyyy HH:mm): ");
            }
            if (type == TaskType.RECURRING) {
                rule = RecurrenceRule.values()[io.readChoice("Lặp lại:",
                        labels(RecurrenceRule.values(), RecurrenceRule::getLabel))];
            }
            TaskItem task = service.createTask(type, title, priority, due, rule);
            io.println("Đã thêm \"" + task.getTitle() + "\" (id " + task.getId() + ")");
        });
    }

    public void listTasks() {
        List<TaskItem> tasks = service.listSorted();
        if (tasks.isEmpty()) {
            io.println("Chưa có công việc nào");
            return;
        }
        io.println("--- Danh sách (" + service.getStrategy().name().toLowerCase() + ") ---");
        Set<TaskItem> overdue = new HashSet<>(service.overdueTasks());
        tasks.forEach(t -> io.println(format(t, overdue.contains(t))));
    }

    public void changeStatus() {
        guard(() -> {
            String id = io.readLine("Id công việc: ");
            TaskItem task = service.findById(id);
            io.println("Hiện tại: " + task.getStatus().getLabel());
            TaskStatus next = TaskStatus.values()[io.readChoice("Chuyển sang:",
                    labels(TaskStatus.values(), TaskStatus::getLabel))];
            Optional<TaskItem> created = service.changeStatus(id, next);
            io.println("Đã chuyển \"" + task.getTitle() + "\" sang " + next.getLabel());
            created.ifPresent(t -> io.println("Đã tạo lần tiếp theo: " + t.describeSchedule() + " (id " + t.getId() + ")"));
        });
    }

    public void editTask() {
        guard(() -> {
            String id = io.readLine("Id công việc: ");
            service.findById(id);
            switch (io.readChoice("Sửa gì:", EDIT_LABELS)) {
                case 0 -> service.rename(id, io.readLine("Tên mới: "));
                case 1 -> service.changePriority(id, choosePriority());
                default -> service.addTag(id, io.readLine("Tag (vd #hoc): "));
            }
            io.println("Đã cập nhật");
        });
    }

    public void deleteTask() {
        guard(() -> {
            String id = io.readLine("Id công việc: ");
            TaskItem task = service.findById(id);
            String ok = io.readLine("Xóa \"" + task.getTitle() + "\"? (c/k): ");
            if (ok.equalsIgnoreCase("c")) {
                service.delete(id);
                io.println("Đã xóa");
            }
        });
    }

    public void chooseStrategy() {
        int i = io.readChoice("Sắp xếp theo (đang dùng: " + service.getStrategy().name() + "):",
                strategies.stream().map(PriorityStrategy::name).toList());
        service.setStrategy(strategies.get(i));
        io.println("Đã chuyển sang sắp xếp " + strategies.get(i).name().toLowerCase());
    }

    public void showStats() {
        io.println("--- Thống kê ---");
        Map<TaskStatus, Long> counts = service.countByStatus();
        counts.forEach((s, n) -> io.println(s.getLabel() + ": " + n));
        io.println("Tổng số pomodoro đã làm: " + service.totalPomodoros());
        List<TaskItem> overdue = service.overdueTasks();
        if (!overdue.isEmpty()) {
            io.println("Quá hạn: " + overdue.stream().map(TaskItem::getTitle).collect(Collectors.joining(", ")));
        }
    }

    // mọi lệnh đi qua đây để lỗi chỉ cần bắt một chỗ
    private void guard(Runnable action) {
        try {
            action.run();
        } catch (AppException e) {
            io.println(e.getMessage());
        }
    }

    private Priority choosePriority() {
        return Priority.values()[io.readChoice("Mức ưu tiên:", labels(Priority.values(), Priority::getLabel))];
    }

    private String format(TaskItem t, boolean overdue) {
        StringBuilder sb = new StringBuilder()
                .append('[').append(t.getId()).append("] ")
                .append(t.getTitle())
                .append(" | ").append(t.getPriority().getLabel())
                .append(" | ").append(t.getStatus().getLabel())
                .append(" | ").append(t.describeSchedule());
        if (t.getEstimatedPomodoros() > 0 || t.getCompletedPomodoros() > 0) {
            sb.append(" | ").append(t.getCompletedPomodoros()).append('/')
                    .append(t.getEstimatedPomodoros()).append(" pomodoro");
        }
        if (!t.getTags().isEmpty()) {
            sb.append(" | ").append(t.getTags().stream().map(Object::toString).collect(Collectors.joining(" ")));
        }
        if (overdue) {
            sb.append("  (quá hạn)");
        }
        return sb.toString();
    }

    private static <E> List<String> labels(E[] values, Function<E, String> label) {
        return Arrays.stream(values).map(label).toList();
    }
}
