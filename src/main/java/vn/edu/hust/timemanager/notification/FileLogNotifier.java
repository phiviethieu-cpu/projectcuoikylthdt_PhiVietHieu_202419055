package vn.edu.hust.timemanager.notification;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.format.DateTimeFormatter;

import vn.edu.hust.timemanager.exception.StorageException;
import vn.edu.hust.timemanager.model.ReminderNotification;

/**
 * Ghi mỗi lời nhắc đã gửi thành một dòng trong file log, để xem lại sau.
 */
public class FileLogNotifier implements NotificationListener {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final Path logFile;

    public FileLogNotifier(Path logFile) {
        this.logFile = logFile;
    }

    @Override
    public void onReminder(ReminderNotification r) {
        String line = r.getRemindAt().format(TIME) + "\t" + r.getTask().getId() + "\t" + r.getMessage()
                + System.lineSeparator();
        try {
            Path dir = logFile.toAbsolutePath().getParent();
            if (dir != null) {
                Files.createDirectories(dir);
            }
            Files.writeString(logFile, line, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            throw new StorageException("Không ghi được file log " + logFile, e);
        }
    }
}
