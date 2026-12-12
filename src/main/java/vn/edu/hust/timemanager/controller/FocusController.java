package vn.edu.hust.timemanager.controller;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import vn.edu.hust.timemanager.exception.AppException;
import vn.edu.hust.timemanager.model.PomodoroSession;
import vn.edu.hust.timemanager.model.ReminderNotification;
import vn.edu.hust.timemanager.model.SessionState;
import vn.edu.hust.timemanager.model.TaskItem;
import vn.edu.hust.timemanager.service.PomodoroService;
import vn.edu.hust.timemanager.service.ReminderService;
import vn.edu.hust.timemanager.view.ConsoleIO;

/**
 * Nhận lệnh về phiên tập trung và nhắc việc từ menu, gọi service rồi in kết quả.
 */
public class FocusController {

    private static final String FOCUS_MENU = """

            --- Pomodoro ---
            1. Bắt đầu phiên
            2. Xem phiên đang chạy
            3. Kết thúc phiên
            4. Hủy phiên
            5. Lịch sử phiên
            0. Quay lại""";
    private static final String REMINDER_MENU = """

            --- Nhắc việc ---
            1. Đặt nhắc việc
            2. Các lời nhắc chưa gửi
            0. Quay lại""";

    private final PomodoroService pomodoroService;
    private final ReminderService reminderService;
    private final ConsoleIO io;

    public FocusController(PomodoroService pomodoroService, ReminderService reminderService, ConsoleIO io) {
        this.pomodoroService = pomodoroService;
        this.reminderService = reminderService;
        this.io = io;
    }

    public void focusMenu() {
        while (true) {
            io.println(FOCUS_MENU);
            int choice = io.readInt("Chọn: ", 0, 5);
            if (choice == 0) {
                return;
            }
            guard(() -> {
                switch (choice) {
                    case 1 -> startSession();
                    case 2 -> showCurrent();
                    case 3 -> finishSession();
                    case 4 -> {
                        pomodoroService.abortCurrent();
                        io.println("Đã hủy phiên, không tính pomodoro");
                    }
                    default -> showHistory();
                }
            });
        }
    }

    public void reminderMenu() {
        while (true) {
            io.println(REMINDER_MENU);
            int choice = io.readInt("Chọn: ", 0, 2);
            if (choice == 0) {
                return;
            }
            guard(() -> {
                if (choice == 1) {
                    scheduleReminder();
                } else {
                    listReminders();
                }
            });
        }
    }

    // menu chính gọi mỗi lần hiện ra, lời nhắc được các listener in và ghi log
    public void checkReminders() {
        guard(reminderService::checkDue);
    }

    private void scheduleReminder() {
        String taskId = io.readLine("Id công việc: ");
        LocalDateTime at = io.readDateTime("Nhắc lúc (dd/MM/yyyy HH:mm): ");
        String message = io.readLine("Nội dung (bỏ trống để dùng câu mặc định): ");
        ReminderNotification r = reminderService.schedule(taskId, at, message);
        io.println("Sẽ nhắc \"" + r.getMessage() + "\" lúc " + r.getRemindAt().format(ConsoleIO.DATE_TIME));
    }

    private void listReminders() {
        List<ReminderNotification> pending = reminderService.listPending();
        if (pending.isEmpty()) {
            io.println("Không có lời nhắc nào đang chờ");
            return;
        }
        pending.forEach(r -> io.println(r.getRemindAt().format(ConsoleIO.DATE_TIME)
                + " | " + r.getTask().getTitle() + " | " + r.getMessage()));
    }

    private void startSession() {
        String taskId = io.readLine("Id công việc: ");
        int minutes = io.readInt("Số phút tập trung (1-" + PomodoroSession.MAX_FOCUS_MINUTES
                + ", thường là " + PomodoroService.DEFAULT_FOCUS_MINUTES + "): ",
                1, PomodoroSession.MAX_FOCUS_MINUTES);
        PomodoroSession s = pomodoroService.start(taskId, minutes);
        io.println("Bắt đầu " + minutes + " phút cho \"" + s.getTask().getTitle() + "\" lúc "
                + s.getStartedAt().format(ConsoleIO.DATE_TIME));
    }

    private void showCurrent() {
        pomodoroService.current().ifPresentOrElse(s -> {
            long passed = Duration.between(s.getStartedAt(), pomodoroService.now()).toMinutes();
            io.println("Đang làm \"" + s.getTask().getTitle() + "\": " + passed + "/"
                    + s.getFocusMinutes() + " phút");
        }, () -> io.println("Không có phiên nào đang chạy"));
    }

    private void finishSession() {
        PomodoroSession s = pomodoroService.finishCurrent();
        TaskItem task = s.getTask();
        if (s.getState() == SessionState.COMPLETED) {
            io.println("Xong 1 pomodoro cho \"" + task.getTitle() + "\" (" + task.getCompletedPomodoros()
                    + "/" + task.getEstimatedPomodoros() + ")");
        } else if (task.isFinished() || s.actualMinutes() >= s.getFocusMinutes()) {
            // đủ giờ mà vẫn bị ngắt thì chỉ có thể là việc đã xong hoặc bị xóa giữa chừng
            io.println("\"" + task.getTitle()
                    + "\" đã kết thúc hoặc bị xóa trong lúc chạy nên phiên không được tính");
        } else {
            io.println("Phiên bị ngắt sau " + s.actualMinutes() + "/" + s.getFocusMinutes()
                    + " phút, chưa đủ nên không tính");
        }
    }

    private void showHistory() {
        List<PomodoroSession> sessions = pomodoroService.history();
        if (sessions.isEmpty()) {
            io.println("Chưa có phiên nào");
            return;
        }
        sessions.forEach(s -> io.println(s.getStartedAt().format(ConsoleIO.DATE_TIME)
                + " | " + s.getTask().getTitle()
                + " | " + s.actualMinutes() + "/" + s.getFocusMinutes() + " phút"
                + " | " + label(s.getState())));
    }

    private static String label(SessionState state) {
        return switch (state) {
            case RUNNING -> "đang chạy";
            case COMPLETED -> "hoàn thành";
            case INTERRUPTED -> "bị ngắt";
        };
    }

    private void guard(Runnable action) {
        try {
            action.run();
        } catch (AppException e) {
            io.println(e.getMessage());
        }
    }
}
