package vn.edu.hust.timemanager;

import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Clock;
import java.util.List;

import vn.edu.hust.timemanager.controller.FocusController;
import vn.edu.hust.timemanager.controller.TaskController;
import vn.edu.hust.timemanager.factory.TaskFactory;
import vn.edu.hust.timemanager.model.PomodoroSession;
import vn.edu.hust.timemanager.model.ProjectBoard;
import vn.edu.hust.timemanager.model.ReminderNotification;
import vn.edu.hust.timemanager.model.TaskItem;
import vn.edu.hust.timemanager.notification.FileLogNotifier;
import vn.edu.hust.timemanager.repository.InMemoryRepository;
import vn.edu.hust.timemanager.repository.Repository;
import vn.edu.hust.timemanager.service.BoardService;
import vn.edu.hust.timemanager.service.PomodoroService;
import vn.edu.hust.timemanager.service.ReminderService;
import vn.edu.hust.timemanager.service.TaskService;
import vn.edu.hust.timemanager.strategy.DeadlineFirstStrategy;
import vn.edu.hust.timemanager.strategy.PriorityLevelStrategy;
import vn.edu.hust.timemanager.strategy.PriorityStrategy;
import vn.edu.hust.timemanager.view.ConsoleIO;
import vn.edu.hust.timemanager.view.ConsoleNotifier;
import vn.edu.hust.timemanager.view.MainMenu;

/**
 * Điểm khởi động: tạo các đối tượng, nối chúng với nhau rồi chạy menu.
 * Chỉ ở đây mới biết dùng cách lưu nào và có những cách sắp xếp nào.
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        // TODO: chọn lưu file hay lưu bộ nhớ theo config.properties khi có FileTaskRepository
        Repository<TaskItem> taskRepo = new InMemoryRepository<>(TaskItem::getId);
        Repository<ProjectBoard> boardRepo = new InMemoryRepository<>(ProjectBoard::getId);
        Repository<PomodoroSession> sessionRepo = new InMemoryRepository<>(PomodoroSession::getId);
        Repository<ReminderNotification> reminderRepo = new InMemoryRepository<>(ReminderNotification::getId);
        // cách đầu tiên trong danh sách là cách mặc định
        List<PriorityStrategy> strategies = List.of(new PriorityLevelStrategy(), new DeadlineFirstStrategy());
        Clock clock = Clock.systemDefaultZone();
        TaskService taskService = new TaskService(taskRepo, boardRepo, new TaskFactory(), strategies.get(0), clock);
        BoardService boardService = new BoardService(boardRepo, taskService, TaskItem::generateId);
        PomodoroService pomodoroService = new PomodoroService(sessionRepo, taskService, TaskItem::generateId, clock);
        ReminderService reminderService = new ReminderService(reminderRepo, taskService, TaskItem::generateId, clock);

        // in bằng UTF-8 để không vỡ chữ tiếng Việt trên console Windows
        PrintStream out = new PrintStream(System.out, true, StandardCharsets.UTF_8);
        ConsoleIO io = new ConsoleIO(System.in, out);
        // đăng ký các kênh nhận nhắc việc, service không biết có những kênh nào
        reminderService.addListener(new ConsoleNotifier(out));
        // TODO: lấy đường dẫn log từ config.properties
        reminderService.addListener(new FileLogNotifier(Path.of("data", "reminders.log")));
        TaskController taskController = new TaskController(taskService, boardService, io, strategies);
        FocusController focusController = new FocusController(pomodoroService, reminderService, io);

        io.println("Personal Time Manager");
        new MainMenu(io, taskController, focusController).run();
    }
}
