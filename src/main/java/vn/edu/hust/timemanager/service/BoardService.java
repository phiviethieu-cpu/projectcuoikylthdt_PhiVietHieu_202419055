package vn.edu.hust.timemanager.service;

import java.util.List;
import java.util.function.Supplier;

import vn.edu.hust.timemanager.exception.ValidationException;
import vn.edu.hust.timemanager.model.ProjectBoard;
import vn.edu.hust.timemanager.model.TaskItem;
import vn.edu.hust.timemanager.repository.Repository;

/**
 * Điều phối các use case về bảng dự án: tạo bảng, đưa việc vào hoặc bỏ việc ra khỏi bảng.
 * Giới hạn số việc và giới hạn đang làm do chính ProjectBoard kiểm tra.
 */
public class BoardService {

    private final Repository<ProjectBoard> boardRepo;
    private final TaskService taskService;
    private final Supplier<String> idGenerator;

    public BoardService(Repository<ProjectBoard> boardRepo, TaskService taskService,
                        Supplier<String> idGenerator) {
        this.boardRepo = boardRepo;
        this.taskService = taskService;
        this.idGenerator = idGenerator;
    }

    public ProjectBoard createBoard(String name, int maxTasks, int wipLimit) {
        ProjectBoard board = new ProjectBoard(idGenerator.get(), name, maxTasks, wipLimit);
        return boardRepo.save(board);
    }

    public ProjectBoard findById(String id) {
        return boardRepo.findById(id)
                .orElseThrow(() -> new ValidationException("Không tìm thấy bảng có id " + id));
    }

    public List<ProjectBoard> listBoards() {
        return boardRepo.findAll();
    }

    public void addTask(String boardId, String taskId) {
        ProjectBoard board = findById(boardId);
        board.addTask(taskService.findById(taskId));
        boardRepo.save(board);
    }

    public void removeTask(String boardId, String taskId) {
        ProjectBoard board = findById(boardId);
        if (!board.removeTask(taskService.findById(taskId))) {
            throw new ValidationException("Việc này không có trong bảng " + board.getName());
        }
        boardRepo.save(board);
    }

    // chỉ xóa bảng, các việc trong bảng vẫn còn
    public void deleteBoard(String id) {
        if (!boardRepo.deleteById(id)) {
            throw new ValidationException("Không tìm thấy bảng có id " + id);
        }
    }
}
