package vn.edu.hust.timemanager.model;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDateTime;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.edu.hust.timemanager.exception.BusinessRuleException;
import vn.edu.hust.timemanager.exception.ValidationException;

class ProjectBoardTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 8, 8, 0);

    private static SimpleTask task(String id) {
        return new SimpleTask(id, "Việc " + id, Priority.MEDIUM, NOW);
    }

    @Test
    @DisplayName("T5: giới hạn đang làm là 3 thì việc thứ 4 không bắt đầu được")
    void wipLimit() {
        ProjectBoard b = new ProjectBoard("b1", "BTL OOP", 10, 3);
        for (int i = 1; i <= 4; i++) {
            b.addTask(task("t" + i));
        }
        for (int i = 0; i < 3; i++) {
            TaskItem t = b.getTasks().get(i);
            b.ensureCanStart(t);
            t.changeStatus(TaskStatus.IN_PROGRESS, NOW);
        }
        assertThrows(BusinessRuleException.class, () -> b.ensureCanStart(b.getTasks().get(3)));
        // việc đang làm rồi thì không bị chặn
        assertDoesNotThrow(() -> b.ensureCanStart(b.getTasks().get(0)));
    }

    @Test
    @DisplayName("Bảng đủ số việc thì không thêm được, thêm trùng cũng bị chặn")
    void maxTasksAndDuplicate() {
        ProjectBoard b = new ProjectBoard("b1", "BTL OOP", 2, 1);
        SimpleTask t1 = task("t1");
        b.addTask(t1);
        assertThrows(BusinessRuleException.class, () -> b.addTask(t1));
        b.addTask(task("t2"));
        assertThrows(BusinessRuleException.class, () -> b.addTask(task("t3")));
    }

    @Test
    @DisplayName("Tiến độ không tính việc đã hủy")
    void progressIgnoresCancelled() {
        ProjectBoard b = new ProjectBoard("b1", "BTL OOP", 5, 2);
        SimpleTask done = task("t1");
        SimpleTask todo = task("t2");
        SimpleTask cancelled = task("t3");
        b.addTask(done);
        b.addTask(todo);
        b.addTask(cancelled);
        done.complete(NOW);
        cancelled.changeStatus(TaskStatus.CANCELLED, NOW);
        assertEquals(50, b.progressPercent());
    }

    @Test
    @DisplayName("Giới hạn đang làm phải từ 1 và không lớn hơn số việc tối đa")
    void invalidLimits() {
        assertThrows(ValidationException.class, () -> new ProjectBoard("b1", "BTL", 5, 0));
        assertThrows(ValidationException.class, () -> new ProjectBoard("b1", "BTL", 2, 3));
        assertThrows(ValidationException.class, () -> new ProjectBoard("b1", " ", 5, 2));
    }
}
