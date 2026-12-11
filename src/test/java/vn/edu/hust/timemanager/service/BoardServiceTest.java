package vn.edu.hust.timemanager.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.edu.hust.timemanager.exception.ValidationException;
import vn.edu.hust.timemanager.model.Priority;
import vn.edu.hust.timemanager.model.ProjectBoard;
import vn.edu.hust.timemanager.model.TaskItem;
import vn.edu.hust.timemanager.model.TaskType;

class BoardServiceTest {

    private final ServiceFixture f = new ServiceFixture();

    @Test
    @DisplayName("Xóa bảng thì các việc trong bảng vẫn còn")
    void deleteBoardKeepsTasks() {
        TaskItem a = f.tasks.createTask(TaskType.SIMPLE, "A", Priority.LOW, null, null);
        ProjectBoard b = f.boards.createBoard("BTL", 5, 2);
        f.boards.addTask(b.getId(), a.getId());
        f.boards.deleteBoard(b.getId());
        assertTrue(f.boards.listBoards().isEmpty());
        assertEquals(a, f.tasks.findById(a.getId()));
    }

    @Test
    @DisplayName("Bỏ việc không có trong bảng, hoặc dùng mã bảng sai thì báo lỗi")
    void invalidIds() {
        TaskItem a = f.tasks.createTask(TaskType.SIMPLE, "A", Priority.LOW, null, null);
        ProjectBoard b = f.boards.createBoard("BTL", 5, 2);
        assertThrows(ValidationException.class, () -> f.boards.removeTask(b.getId(), a.getId()));
        assertThrows(ValidationException.class, () -> f.boards.addTask("khong-co", a.getId()));
        assertThrows(ValidationException.class, () -> f.boards.deleteBoard("khong-co"));
    }
}
