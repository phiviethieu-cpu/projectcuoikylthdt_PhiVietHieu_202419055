package vn.edu.hust.timemanager;

import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Clock;
import java.util.Arrays;
import java.util.List;

import vn.edu.hust.timemanager.config.AppConfig;
import vn.edu.hust.timemanager.controller.FocusController;
import vn.edu.hust.timemanager.controller.GuiController;
import vn.edu.hust.timemanager.controller.TaskController;
import vn.edu.hust.timemanager.exception.AppException;
import vn.edu.hust.timemanager.factory.TaskFactory;
import vn.edu.hust.timemanager.model.PomodoroSession;
import vn.edu.hust.timemanager.model.ProjectBoard;
import vn.edu.hust.timemanager.model.ReminderNotification;
import vn.edu.hust.timemanager.model.TaskItem;
import vn.edu.hust.timemanager.notification.FileLogNotifier;
import vn.edu.hust.timemanager.repository.FileBoardRepository;
import vn.edu.hust.timemanager.repository.FileTaskRepository;
import vn.edu.hust.timemanager.repository.InMemoryRepository;
import vn.edu.hust.timemanager.repository.Repository;
import vn.edu.hust.timemanager.service.BoardService;
import vn.edu.hust.timemanager.service.PomodoroService;
import vn.edu.hust.timemanager.service.ReminderService;
import vn.edu.hust.timemanager.service.TaskService;
import vn.edu.hust.timemanager.strategy.DeadlineFirstStrategy;
import vn.edu.hust.timemanager.strategy.EisenhowerStrategy;
import vn.edu.hust.timemanager.strategy.PriorityLevelStrategy;
import vn.edu.hust.timemanager.strategy.PriorityStrategy;
import vn.edu.hust.timemanager.view.ConsoleIO;
import vn.edu.hust.timemanager.view.ConsoleNotifier;
import vn.edu.hust.timemanager.view.MainMenu;
import vn.edu.hust.timemanager.view.MainWindow;

/**
 * Điểm khởi động: tạo các đối tượng, nối chúng với nhau rồi chạy menu console,
 * hoặc mở cửa sổ form khi chạy với tham số --gui.
 * Chỉ ở đây mới biết dùng cách lưu nào và có những cách sắp xếp nào.
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        // in bằng UTF-8 để không vỡ chữ tiếng Việt trên console Windows
        PrintStream out = new PrintStream(System.out, true, StandardCharsets.UTF_8);
        boolean gui = Arrays.asList(args).contains("--gui");
        try {
            run(AppConfig.load(Path.of("config.properties")), out, gui);
        } catch (AppException e) {
            // lỗi lúc khởi động (file cấu hình, file dữ liệu hỏng) thì báo rõ rồi dừng
            out.println("Không khởi động được: " + e.getMessage());
        }
    }

    private static void run(AppConfig cfg, PrintStream out, boolean gui) {
        Repository<TaskItem> taskRepo = createTaskRepo(cfg);
        Repository<ProjectBoard> boardRepo = createBoardRepo(cfg, taskRepo);
        // phiên pomodoro và lời nhắc chỉ cần trong lúc chạy nên để trong bộ nhớ
        Repository<PomodoroSession> sessionRepo = new InMemoryRepository<>(PomodoroSession::getId);
        Repository<ReminderNotification> reminderRepo = new InMemoryRepository<>(ReminderNotification::getId);
        // cách đầu tiên trong danh sách là cách mặc định
        List<PriorityStrategy> strategies = List.of(new PriorityLevelStrategy(), new DeadlineFirstStrategy(),
                new EisenhowerStrategy());
        Clock clock = Clock.systemDefaultZone();
        TaskService taskService = new TaskService(taskRepo, boardRepo, new TaskFactory(), strategies.get(0), clock);
        BoardService boardService = new BoardService(boardRepo, taskService, TaskItem::generateId);
        PomodoroService pomodoroService = new PomodoroService(sessionRepo, taskService, TaskItem::generateId, clock);
        ReminderService reminderService = new ReminderService(reminderRepo, taskService, TaskItem::generateId, clock);

        // đăng ký các kênh nhận nhắc việc, service không biết có những kênh nào
        reminderService.addListener(new FileLogNotifier(cfg.dataDir().resolve("reminders.log")));
        // hai giao diện dùng chung các service ở trên, chỉ khác lớp view và controller
        if (gui) {
            MainWindow.launch(new GuiController(taskService, boardService, pomodoroService, reminderService,
                    strategies));
            return;
        }

        ConsoleIO io = new ConsoleIO(System.in, out);
        reminderService.addListener(new ConsoleNotifier(out));
        TaskController taskController = new TaskController(taskService, boardService, io, strategies);
        FocusController focusController = new FocusController(pomodoroService, reminderService, io);

        io.println("Personal Time Manager");
        new MainMenu(io, taskController, focusController).run();
    }

    // đổi nơi lưu chỉ cần sửa config, service không biết gì về việc này
    private static Repository<TaskItem> createTaskRepo(AppConfig cfg) {
        if (cfg.storageType().equals(AppConfig.STORAGE_FILE)) {
            return new FileTaskRepository(cfg.dataDir().resolve("tasks.tsv"));
        }
        return new InMemoryRepository<>(TaskItem::getId);
    }

    private static Repository<ProjectBoard> createBoardRepo(AppConfig cfg, Repository<TaskItem> taskRepo) {
        if (cfg.storageType().equals(AppConfig.STORAGE_FILE)) {
            return new FileBoardRepository(cfg.dataDir().resolve("boards.tsv"), taskRepo);
        }
        return new InMemoryRepository<>(ProjectBoard::getId);
    }
}
