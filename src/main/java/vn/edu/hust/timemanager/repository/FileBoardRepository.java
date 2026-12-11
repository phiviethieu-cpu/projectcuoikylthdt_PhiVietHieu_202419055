package vn.edu.hust.timemanager.repository;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import vn.edu.hust.timemanager.exception.StorageException;
import vn.edu.hust.timemanager.model.ProjectBoard;
import vn.edu.hust.timemanager.model.TaskItem;

/**
 * Lưu bảng dự án ra file TSV. Bảng chỉ ghi id các việc,
 * lúc đọc lại thì lấy chính task từ kho công việc để hai bên dùng chung một đối tượng.
 */
public class FileBoardRepository implements Repository<ProjectBoard> {

    private static final String HEADER = "id\tname\tdescription\tmaxTasks\twipLimit\ttaskIds";

    private final Path file;
    private final Repository<TaskItem> taskRepo;
    private final Map<String, ProjectBoard> cache = new LinkedHashMap<>();

    public FileBoardRepository(Path file, Repository<TaskItem> taskRepo) {
        this.file = file;
        this.taskRepo = taskRepo;
        load();
    }

    @Override
    public ProjectBoard save(ProjectBoard board) {
        cache.put(board.getId(), board);
        flush();
        return board;
    }

    @Override
    public Optional<ProjectBoard> findById(String id) {
        return Optional.ofNullable(cache.get(id));
    }

    @Override
    public List<ProjectBoard> findAll() {
        return new ArrayList<>(cache.values());
    }

    @Override
    public boolean deleteById(String id) {
        if (cache.remove(id) == null) {
            return false;
        }
        flush();
        return true;
    }

    private void load() {
        List<String> lines = FileTaskRepository.readLines(file);
        for (int i = 1; i < lines.size(); i++) {
            if (lines.get(i).isBlank()) {
                continue;
            }
            try {
                ProjectBoard b = parse(lines.get(i).split("\t", -1));
                cache.put(b.getId(), b);
            } catch (RuntimeException e) {
                throw new StorageException("Dòng " + (i + 1) + " của file " + file + " bị lỗi: " + e.getMessage(), e);
            }
        }
    }

    private void flush() {
        List<String> lines = new ArrayList<>();
        lines.add(HEADER);
        cache.values().forEach(b -> lines.add(String.join("\t",
                b.getId(),
                FileTaskRepository.escape(b.getName()),
                FileTaskRepository.escape(b.getDescription()),
                String.valueOf(b.getMaxTasks()),
                String.valueOf(b.getWipLimit()),
                b.getTasks().stream().map(TaskItem::getId).collect(Collectors.joining(",")))));
        FileTaskRepository.writeLines(file, lines);
    }

    private ProjectBoard parse(String[] f) {
        ProjectBoard b = new ProjectBoard(f[0], FileTaskRepository.unescape(f[1]),
                Integer.parseInt(f[3]), Integer.parseInt(f[4]));
        b.setDescription(FileTaskRepository.unescape(f[2]));
        if (!f[5].isEmpty()) {
            // việc không còn trong kho thì bỏ qua
            for (String taskId : f[5].split(",")) {
                taskRepo.findById(taskId).ifPresent(b::addTask);
            }
        }
        return b;
    }
}
