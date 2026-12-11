package vn.edu.hust.timemanager.notification;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vn.edu.hust.timemanager.model.Priority;
import vn.edu.hust.timemanager.model.ReminderNotification;
import vn.edu.hust.timemanager.model.SimpleTask;

class FileLogNotifierTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 8, 8, 0);

    @TempDir
    Path dir;

    @Test
    @DisplayName("Mỗi lời nhắc ghi thêm một dòng, thư mục chưa có thì tự tạo")
    void appendsOneLinePerReminder() throws IOException {
        Path log = dir.resolve("data").resolve("reminders.log");
        FileLogNotifier notifier = new FileLogNotifier(log);
        SimpleTask t = new SimpleTask("t1", "Nộp BTL", Priority.HIGH, NOW);
        notifier.onReminder(new ReminderNotification("r1", t, NOW.plusHours(1), "Nộp bài", NOW));
        notifier.onReminder(new ReminderNotification("r2", t, NOW.plusHours(2), "", NOW));
        List<String> lines = Files.readAllLines(log, StandardCharsets.UTF_8);
        assertEquals(List.of("08/12/2026 09:00\tt1\tNộp bài", "08/12/2026 10:00\tt1\tSắp đến hạn: Nộp BTL"), lines);
    }
}
