package vn.edu.hust.timemanager.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static vn.edu.hust.timemanager.service.ServiceFixture.NOW;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.edu.hust.timemanager.exception.BusinessRuleException;
import vn.edu.hust.timemanager.exception.ValidationException;
import vn.edu.hust.timemanager.model.Priority;
import vn.edu.hust.timemanager.model.ProjectBoard;
import vn.edu.hust.timemanager.model.RecurrenceRule;
import vn.edu.hust.timemanager.model.TaskItem;
import vn.edu.hust.timemanager.model.TaskStatus;
import vn.edu.hust.timemanager.model.TaskType;
import vn.edu.hust.timemanager.strategy.DeadlineFirstStrategy;

class TaskServiceTest {

    private final ServiceFixture f = new ServiceFixture();

    private TaskItem simple(String title, Priority p) {
        return f.tasks.createTask(TaskType.SIMPLE, title, p, null, null);
    }

    @Test
    @DisplayName("T5: bảng giới hạn 1 việc đang làm thì việc thứ hai trong bảng không bắt đầu được")
    void wipLimitCheckedByService() {
        TaskItem a = simple("A", Priority.LOW);
        TaskItem b = simple("B", Priority.LOW);
        TaskItem outside = simple("Ngoài bảng", Priority.LOW);
        ProjectBoard board = f.boards.createBoard("BTL", 5, 1);
        f.boards.addTask(board.getId(), a.getId());
        f.boards.addTask(board.getId(), b.getId());

        f.tasks.changeStatus(a.getId(), TaskStatus.IN_PROGRESS);
        assertThrows(BusinessRuleException.class, () -> f.tasks.changeStatus(b.getId(), TaskStatus.IN_PROGRESS));
        assertEquals(TaskStatus.TODO, f.tasks.findById(b.getId()).getStatus());
        // việc không thuộc bảng nào thì không bị giới hạn
        f.tasks.changeStatus(outside.getId(), TaskStatus.IN_PROGRESS);
    }

    @Test
    @DisplayName("Chuyển việc định kỳ sang Đã xong thì lần sau được tạo và lưu lại")
    void recurringDoneCreatesNext() {
        TaskItem r = f.tasks.createTask(TaskType.RECURRING, "Họp nhóm", Priority.MEDIUM, NOW.plusDays(1),
                RecurrenceRule.WEEKLY);
        TaskItem next = f.tasks.changeStatus(r.getId(), TaskStatus.DONE).orElseThrow();
        assertEquals(NOW.plusDays(8), next.getDueDate().orElseThrow());
        assertEquals(2, f.taskRepo.findAll().size());
        assertEquals(TaskStatus.DONE, f.tasks.findById(r.getId()).getStatus());
    }

    @Test
    @DisplayName("Đổi cách sắp xếp lúc đang chạy thì danh sách đổi thứ tự")
    void switchStrategy() {
        f.tasks.createTask(TaskType.DEADLINE, "Gấp", Priority.LOW, NOW.plusHours(1), null);
        simple("Quan trọng", Priority.URGENT);
        assertEquals("Quan trọng", f.tasks.listSorted().get(0).getTitle());
        f.tasks.setStrategy(new DeadlineFirstStrategy());
        assertEquals("Gấp", f.tasks.listSorted().get(0).getTitle());
    }

    @Test
    @DisplayName("Xóa việc thì việc đó rời khỏi các bảng chứa nó")
    void deleteRemovesFromBoards() {
        TaskItem a = simple("A", Priority.LOW);
        ProjectBoard board = f.boards.createBoard("BTL", 5, 2);
        f.boards.addTask(board.getId(), a.getId());
        f.tasks.delete(a.getId());
        assertTrue(f.boards.findById(board.getId()).getTasks().isEmpty());
        assertFalse(f.tasks.exists(a.getId()));
        assertThrows(ValidationException.class, () -> f.tasks.findById(a.getId()));
    }

    @Test
    @DisplayName("Thống kê đếm đủ mọi trạng thái và tìm đúng việc quá hạn")
    void stats() {
        TaskItem late = f.tasks.createTask(TaskType.DEADLINE, "Trễ", Priority.LOW, NOW.plusHours(1), null);
        TaskItem done = simple("Xong", Priority.LOW);
        f.tasks.complete(done.getId());
        f.clock.advance(Duration.ofHours(2));
        Map<TaskStatus, Long> counts = f.tasks.countByStatus();
        assertEquals(1L, counts.get(TaskStatus.TODO));
        assertEquals(1L, counts.get(TaskStatus.DONE));
        assertEquals(0L, counts.get(TaskStatus.CANCELLED));
        assertEquals(List.of(late), f.tasks.overdueTasks());
    }

    @Test
    @DisplayName("Sửa tên, ưu tiên, tag qua service thì task được cập nhật")
    void edit() {
        TaskItem a = simple("A", Priority.LOW);
        f.tasks.rename(a.getId(), "Tên mới");
        f.tasks.changePriority(a.getId(), Priority.HIGH);
        f.tasks.addTag(a.getId(), "#hoc");
        f.tasks.setEstimatedPomodoros(a.getId(), 4);
        TaskItem saved = f.tasks.findById(a.getId());
        assertEquals("Tên mới", saved.getTitle());
        assertEquals(Priority.HIGH, saved.getPriority());
        assertEquals(1, saved.getTags().size());
        assertEquals(4, saved.getEstimatedPomodoros());
        assertThrows(ValidationException.class, () -> f.tasks.rename(a.getId(), ""));
    }
}
