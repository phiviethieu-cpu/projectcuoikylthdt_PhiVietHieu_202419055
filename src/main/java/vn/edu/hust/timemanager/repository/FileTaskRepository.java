package vn.edu.hust.timemanager.repository;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import vn.edu.hust.timemanager.exception.StorageException;
import vn.edu.hust.timemanager.factory.TaskFactory;
import vn.edu.hust.timemanager.model.Priority;
import vn.edu.hust.timemanager.model.RecurrenceRule;
import vn.edu.hust.timemanager.model.RecurringTask;
import vn.edu.hust.timemanager.model.Tag;
import vn.edu.hust.timemanager.model.TaskItem;
import vn.edu.hust.timemanager.model.TaskStatus;
import vn.edu.hust.timemanager.model.TaskType;

/**
 * Lưu công việc ra file TSV, mỗi việc một dòng.
 * Đọc hết vào bộ nhớ lúc khởi động, mỗi lần lưu hoặc xóa thì ghi lại cả file.
 */
public class FileTaskRepository implements Repository<TaskItem> {

    private static final String HEADER = "id\ttype\ttitle\tdescription\tpriority\tstatus\tcreatedAt"
            + "\tcompletedAt\tdueDate\trule\testimated\tpomodoros\ttags";

    private final Path file;
    private final Map<String, TaskItem> cache = new LinkedHashMap<>();

    public FileTaskRepository(Path file) {
        this.file = file;
        load();
    }

    @Override
    public TaskItem save(TaskItem task) {
        cache.put(task.getId(), task);
        flush();
        return task;
    }

    @Override
    public Optional<TaskItem> findById(String id) {
        return Optional.ofNullable(cache.get(id));
    }

    @Override
    public List<TaskItem> findAll() {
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
        List<String> lines = readLines(file);
        for (int i = 1; i < lines.size(); i++) {
            if (lines.get(i).isBlank()) {
                continue;
            }
            try {
                TaskItem t = parse(lines.get(i).split("\t", -1));
                cache.put(t.getId(), t);
            } catch (RuntimeException e) {
                throw new StorageException("Dòng " + (i + 1) + " của file " + file + " bị lỗi: " + e.getMessage(), e);
            }
        }
    }

    private void flush() {
        List<String> lines = new ArrayList<>();
        lines.add(HEADER);
        cache.values().forEach(t -> lines.add(format(t)));
        writeLines(file, lines);
    }

    private static String format(TaskItem t) {
        return String.join("\t",
                t.getId(),
                t.getType().name(),
                escape(t.getTitle()),
                escape(t.getDescription()),
                t.getPriority().name(),
                t.getStatus().name(),
                t.getCreatedAt().toString(),
                t.getCompletedAt().map(LocalDateTime::toString).orElse(""),
                t.getDueDate().map(LocalDateTime::toString).orElse(""),
                t instanceof RecurringTask r ? r.getRule().name() : "",
                String.valueOf(t.getEstimatedPomodoros()),
                String.valueOf(t.getCompletedPomodoros()),
                t.getTags().stream().map(Tag::getName).collect(Collectors.joining(",")));
    }

    // dựng lại task bằng chính các hàm của model, nên dữ liệu sai trong file vẫn bị luật chặn
    private static TaskItem parse(String[] f) {
        String id = f[0];
        LocalDateTime createdAt = LocalDateTime.parse(f[6]);
        LocalDateTime due = f[8].isEmpty() ? null : LocalDateTime.parse(f[8]);
        RecurrenceRule rule = f[9].isEmpty() ? null : RecurrenceRule.valueOf(f[9]);
        // hạn chót luôn sau lúc tạo, nên lấy lúc tạo làm "bây giờ" để không bị báo hạn ở quá khứ
        TaskItem t = new TaskFactory(() -> id).create(TaskType.valueOf(f[1]), unescape(f[2]),
                Priority.valueOf(f[4]), due, rule, createdAt);
        t.setDescription(unescape(f[3]));
        t.setEstimatedPomodoros(Integer.parseInt(f[10]));
        // cộng pomodoro khi task còn ở Chưa làm, trước khi đặt lại trạng thái
        for (int i = Integer.parseInt(f[11]); i > 0; i--) {
            t.recordPomodoro();
        }
        if (!f[12].isEmpty()) {
            for (String tag : f[12].split(",")) {
                t.addTag(tag);
            }
        }
        TaskStatus status = TaskStatus.valueOf(f[5]);
        if (status != TaskStatus.TODO) {
            LocalDateTime at = f[7].isEmpty() ? createdAt : LocalDateTime.parse(f[7]);
            t.changeStatus(status, at);
        }
        return t;
    }

    // tiêu đề có thể chứa tab hoặc xuống dòng, phải thay đi để không vỡ cột
    static String escape(String s) {
        return s.replace("\\", "\\\\").replace("\t", "\\t").replace("\n", "\\n").replace("\r", "");
    }

    static String unescape(String s) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < s.length()) {
                char n = s.charAt(++i);
                sb.append(n == 't' ? '\t' : n == 'n' ? '\n' : n);
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    static List<String> readLines(Path file) {
        if (!Files.exists(file)) {
            return List.of();
        }
        try {
            return Files.readAllLines(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new StorageException("Không đọc được file " + file, e);
        }
    }

    // ghi ra file tạm rồi mới thay file cũ, tắt ngang giữa chừng cũng không mất dữ liệu cũ
    static void writeLines(Path file, List<String> lines) {
        try {
            Path dir = file.toAbsolutePath().getParent();
            Files.createDirectories(dir);
            Path tmp = dir.resolve(file.getFileName() + ".tmp");
            Files.write(tmp, lines, StandardCharsets.UTF_8);
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new StorageException("Không ghi được file " + file, e);
        }
    }
}
