package vn.edu.hust.timemanager.service;

import java.time.LocalDateTime;

import vn.edu.hust.timemanager.factory.TaskFactory;
import vn.edu.hust.timemanager.model.PomodoroSession;
import vn.edu.hust.timemanager.model.ProjectBoard;
import vn.edu.hust.timemanager.model.ReminderNotification;
import vn.edu.hust.timemanager.model.TaskItem;
import vn.edu.hust.timemanager.repository.InMemoryRepository;
import vn.edu.hust.timemanager.repository.Repository;
import vn.edu.hust.timemanager.strategy.PriorityLevelStrategy;

/**
 * Nối các service với kho trong bộ nhớ, giống Main nhưng giờ cố định và id dễ đoán.
 */
class ServiceFixture {

    static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 8, 8, 0);

    final TestClock clock = new TestClock(NOW);
    final Repository<TaskItem> taskRepo = new InMemoryRepository<>(TaskItem::getId);
    final Repository<ProjectBoard> boardRepo = new InMemoryRepository<>(ProjectBoard::getId);
    final Repository<PomodoroSession> sessionRepo = new InMemoryRepository<>(PomodoroSession::getId);
    final Repository<ReminderNotification> reminderRepo = new InMemoryRepository<>(ReminderNotification::getId);
    private int taskCount;
    private int otherCount;

    final TaskService tasks = new TaskService(taskRepo, boardRepo, new TaskFactory(() -> "t" + (++taskCount)),
            new PriorityLevelStrategy(), clock);
    final BoardService boards = new BoardService(boardRepo, tasks, () -> "b" + (++otherCount));
    final PomodoroService pomodoros = new PomodoroService(sessionRepo, tasks, () -> "s" + (++otherCount), clock);
    final ReminderService reminders = new ReminderService(reminderRepo, tasks, () -> "r" + (++otherCount), clock);
}
