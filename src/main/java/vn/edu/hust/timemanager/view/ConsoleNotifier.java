package vn.edu.hust.timemanager.view;

import java.io.PrintStream;
import java.time.format.DateTimeFormatter;

import vn.edu.hust.timemanager.model.ReminderNotification;
import vn.edu.hust.timemanager.notification.NotificationListener;

/**
 * In lời nhắc ra màn hình. Nằm ở tầng view nên service không phải tự in.
 */
public class ConsoleNotifier implements NotificationListener {

    private static final DateTimeFormatter HOUR = DateTimeFormatter.ofPattern("HH:mm dd/MM");

    private final PrintStream out;

    public ConsoleNotifier(PrintStream out) {
        this.out = out;
    }

    @Override
    public void onReminder(ReminderNotification r) {
        out.println("[Nhắc] " + r.getMessage() + " (lúc " + r.getRemindAt().format(HOUR) + ")");
    }
}
