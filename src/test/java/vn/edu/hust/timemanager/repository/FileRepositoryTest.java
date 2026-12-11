package vn.edu.hust.timemanager.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vn.edu.hust.timemanager.exception.StorageException;
import vn.edu.hust.timemanager.model.DeadlineTask;
import vn.edu.hust.timemanager.model.Priority;
import vn.edu.hust.timemanager.model.ProjectBoard;
import vn.edu.hust.timemanager.model.RecurrenceRule;
import vn.edu.hust.timemanager.model.RecurringTask;
import vn.edu.hust.timemanager.model.SimpleTask;
import vn.edu.hust.timemanager.model.TaskItem;
import vn.edu.hust.timemanager.model.TaskStatus;

class FileRepositoryTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 1, 8, 0);

    @TempDir
    Path dir;

    // gom mọi thứ cần so sánh thành một chuỗi
    private static String snapshot(TaskItem t) {
        return String.join("|", t.getId(), t.getType().name(), t.getTitle(), t.getDescription(),
                t.getPriority().name(), t.getStatus().name(), t.getCreatedAt().toString(),
                String.valueOf(t.getCompletedAt()), String.valueOf(t.getDueDate()),
                t instanceof RecurringTask r ? r.getRule().name() : "",
                String.valueOf(t.getEstimatedPomodoros()), String.valueOf(t.getCompletedPomodoros()),
                t.getTags().toString());
    }

    @Test
    @DisplayName("T12: lưu ra file rồi đọc lại thì dữ liệu giống hệt, kể cả tiếng Việt, dấu phẩy, tab")
    void roundTrip() {
        Path file = dir.resolve("tasks.tsv");
        FileTaskRepository repo = new FileTaskRepository(file);

        SimpleTask a = new SimpleTask("t1", "Đọc sách, chương 3 \\ có\ttab", Priority.HIGH, NOW);
        a.setDescription("dòng 1\ndòng 2");
        a.setEstimatedPomodoros(4);
        a.recordPomodoro();
        a.addTag("#Học");
        a.addTag("oop");
        a.changeStatus(TaskStatus.IN_PROGRESS, NOW);
        DeadlineTask b = new DeadlineTask("t2", "Nộp BTL", Priority.URGENT, NOW.plusDays(3), NOW);
        b.complete(NOW.plusDays(1));
        RecurringTask c = new RecurringTask("t3", "Tập thể dục", Priority.LOW, NOW.plusDays(1),
                RecurrenceRule.WEEKLY, NOW);
        c.changeStatus(TaskStatus.CANCELLED, NOW);
        repo.save(a);
        repo.save(b);
        repo.save(c);

        FileTaskRepository reloaded = new FileTaskRepository(file);
        assertEquals(3, reloaded.findAll().size());
        for (TaskItem t : new TaskItem[] {a, b, c}) {
            assertEquals(snapshot(t), snapshot(reloaded.findById(t.getId()).orElseThrow()));
        }
    }

    @Test
    @DisplayName("Bảng đọc lại dùng chung đối tượng task với kho công việc")
    void boardRoundTrip() {
        FileTaskRepository tasks = new FileTaskRepository(dir.resolve("tasks.tsv"));
        SimpleTask a = new SimpleTask("t1", "A", Priority.LOW, NOW);
        tasks.save(a);
        ProjectBoard board = new ProjectBoard("b1", "BTL OOP", 5, 2);
        board.setDescription("học kỳ 1");
        board.addTask(a);
        new FileBoardRepository(dir.resolve("boards.tsv"), tasks).save(board);

        FileTaskRepository tasks2 = new FileTaskRepository(dir.resolve("tasks.tsv"));
        ProjectBoard loaded = new FileBoardRepository(dir.resolve("boards.tsv"), tasks2).findById("b1").orElseThrow();
        assertEquals("BTL OOP", loaded.getName());
        assertEquals("học kỳ 1", loaded.getDescription());
        assertEquals(2, loaded.getWipLimit());
        assertSame(tasks2.findById("t1").orElseThrow(), loaded.getTasks().get(0));
    }

    @Test
    @DisplayName("Xóa thì file cũng mất dòng đó, chưa có file thì kho rỗng")
    void deleteAndMissingFile() {
        Path file = dir.resolve("sub").resolve("tasks.tsv");
        FileTaskRepository repo = new FileTaskRepository(file);
        assertTrue(repo.findAll().isEmpty());
        repo.save(new SimpleTask("t1", "A", Priority.LOW, NOW));
        assertTrue(repo.deleteById("t1"));
        assertFalse(repo.deleteById("t1"));
        assertTrue(new FileTaskRepository(file).findAll().isEmpty());
    }

    @Test
    @DisplayName("Dòng hỏng trong file thì báo rõ số dòng")
    void corruptLine() throws IOException {
        Path file = dir.resolve("tasks.tsv");
        new FileTaskRepository(file).save(new SimpleTask("t1", "A", Priority.LOW, NOW));
        Files.writeString(file, "t2\tSIMPLE\t\t\tHIGH\tTODO\t2026-12-01T08:00\t\t\t\t0\t0\t\n",
                StandardCharsets.UTF_8, StandardOpenOption.APPEND);
        StorageException e = assertThrows(StorageException.class, () -> new FileTaskRepository(file));
        assertTrue(e.getMessage().startsWith("Dòng 3"));
    }

    @Test
    @DisplayName("Kho trong bộ nhớ lưu, tìm, xóa theo id")
    void inMemory() {
        InMemoryRepository<TaskItem> repo = new InMemoryRepository<>(TaskItem::getId);
        SimpleTask a = new SimpleTask("t1", "A", Priority.LOW, NOW);
        repo.save(a);
        assertSame(a, repo.findById("t1").orElseThrow());
        assertTrue(repo.deleteById("t1"));
        assertTrue(repo.findAll().isEmpty());
    }
}
