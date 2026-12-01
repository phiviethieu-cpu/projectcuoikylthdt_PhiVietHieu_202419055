package vn.edu.hust.timemanager.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

import vn.edu.hust.timemanager.exception.BusinessRuleException;
import vn.edu.hust.timemanager.exception.ValidationException;

/**
 * Việc phải xong trước một thời điểm.
 */
public class DeadlineTask extends TaskItem {

    protected static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private LocalDateTime dueDate;

    public DeadlineTask(String id, String title, Priority priority,
                        LocalDateTime dueDate, LocalDateTime now) {
        super(id, title, priority, now);
        checkDue(dueDate, now);
        this.dueDate = dueDate;
    }

    // dời hạn khi chưa kịp làm
    public void reschedule(LocalDateTime newDue, LocalDateTime now) {
        if (isFinished()) {
            throw new BusinessRuleException("Công việc đã kết thúc, không dời hạn được");
        }
        checkDue(newDue, now);
        this.dueDate = newDue;
    }

    // R2: hạn ở quá khứ thường là nhập nhầm
    private static void checkDue(LocalDateTime due, LocalDateTime now) {
        if (due == null) {
            throw new ValidationException("Chưa nhập hạn chót");
        }
        if (!due.isAfter(now)) {
            throw new ValidationException("Hạn chót phải sau thời điểm hiện tại");
        }
    }

    @Override
    public Optional<LocalDateTime> getDueDate() {
        return Optional.of(dueDate);
    }

    @Override
    public TaskType getType() {
        return TaskType.DEADLINE;
    }

    @Override
    public String describeSchedule() {
        return "Hạn " + dueDate.format(FMT);
    }
}
