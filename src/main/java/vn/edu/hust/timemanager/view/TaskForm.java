package vn.edu.hust.timemanager.view;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;

import vn.edu.hust.timemanager.controller.GuiController;
import vn.edu.hust.timemanager.model.Priority;
import vn.edu.hust.timemanager.model.RecurrenceRule;
import vn.edu.hust.timemanager.model.RecurringTask;
import vn.edu.hust.timemanager.model.TaskItem;
import vn.edu.hust.timemanager.model.TaskType;

/**
 * Hộp thoại thêm hoặc sửa một công việc. Dữ liệu sai thì báo lỗi và giữ hộp thoại để sửa tiếp.
 */
public class TaskForm extends JDialog {

    private static final List<String> TYPE_LABELS = List.of("Việc thường", "Việc có hạn chót", "Việc định kỳ");

    private final GuiController controller;
    // trống khi thêm mới
    private final Optional<TaskItem> editing;
    private final JComboBox<String> type = new JComboBox<>(TYPE_LABELS.toArray(String[]::new));
    private final JTextField title = new JTextField(28);
    private final JComboBox<String> priority = new JComboBox<>(
            Arrays.stream(Priority.values()).map(Priority::getLabel).toArray(String[]::new));
    private final JTextField due = new JTextField(16);
    private final JComboBox<String> rule = new JComboBox<>(
            Arrays.stream(RecurrenceRule.values()).map(RecurrenceRule::getLabel).toArray(String[]::new));
    private final JSpinner estimate = new JSpinner(new SpinnerNumberModel(0, 0, TaskItem.MAX_POMODOROS, 1));
    private final JTextField tags = new JTextField(28);
    private Optional<String> result = Optional.empty();

    public TaskForm(JFrame owner, GuiController controller, Optional<TaskItem> editing) {
        super(owner, editing.isPresent() ? "Sửa công việc" : "Thêm công việc", true);
        this.controller = controller;
        this.editing = editing;
        fill();
        add(fields(), BorderLayout.CENTER);
        add(buttons(), BorderLayout.SOUTH);
        pack();
        setLocationRelativeTo(owner);
    }

    // trả về câu báo khi lưu được, đóng hộp thoại mà không lưu thì trống
    public Optional<String> open() {
        setVisible(true);
        return result;
    }

    private void fill() {
        // mặc định hạn chót là 17h ngày mai cho đỡ phải gõ
        LocalDateTime suggested = controller.now().toLocalDate().plusDays(1).atTime(17, 0);
        due.setText(suggested.format(ConsoleIO.DATE_TIME));
        due.setToolTipText("Gõ theo dạng dd/MM/yyyy HH:mm");
        tags.setToolTipText("Nhiều tag thì cách nhau bởi dấu cách, vd #hoc #oop");
        priority.setSelectedIndex(Priority.MEDIUM.ordinal());
        type.addActionListener(e -> syncEnabled());
        editing.ifPresent(this::fillFrom);
        syncEnabled();
    }

    // loại việc, hạn chót và kiểu lặp không đổi được sau khi tạo nên chỉ hiện ra để xem
    private void fillFrom(TaskItem t) {
        type.setSelectedIndex(t.getType().ordinal());
        type.setEnabled(false);
        title.setText(t.getTitle());
        priority.setSelectedIndex(t.getPriority().ordinal());
        t.getDueDate().ifPresent(d -> due.setText(d.format(ConsoleIO.DATE_TIME)));
        if (t instanceof RecurringTask r) {
            rule.setSelectedIndex(r.getRule().ordinal());
        }
        estimate.setValue(t.getEstimatedPomodoros());
        tags.setToolTipText("Tag đang có: " + t.getTags().stream().map(Object::toString)
                .collect(Collectors.joining(" ")));
    }

    private void syncEnabled() {
        TaskType t = selectedType();
        boolean creating = editing.isEmpty();
        due.setEnabled(creating && t != TaskType.SIMPLE);
        rule.setEnabled(creating && t == TaskType.RECURRING);
    }

    private JPanel fields() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBorder(BorderFactory.createEmptyBorder(14, 14, 6, 14));
        addRow(p, 0, "Loại việc", type);
        addRow(p, 1, "Tiêu đề", title);
        addRow(p, 2, "Mức ưu tiên", priority);
        addRow(p, 3, "Hạn chót", due);
        addRow(p, 4, "Lặp lại", rule);
        addRow(p, 5, "Pomodoro dự kiến", estimate);
        addRow(p, 6, editing.isPresent() ? "Thêm tag" : "Tag", tags);
        return p;
    }

    private static void addRow(JPanel p, int row, String label, JComponent field) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = row;
        c.insets = new Insets(4, 4, 4, 16);
        c.anchor = GridBagConstraints.WEST;
        p.add(new JLabel(label), c);
        c.gridx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        p.add(field, c);
    }

    private JPanel buttons() {
        JButton ok = new JButton("Lưu");
        JButton cancel = new JButton("Hủy");
        ok.addActionListener(e -> save());
        cancel.addActionListener(e -> dispose());
        getRootPane().setDefaultButton(ok);
        JPanel p = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        p.add(cancel);
        p.add(ok);
        return p;
    }

    private void save() {
        Optional<LocalDateTime> when = readDue();
        if (due.isEnabled() && when.isEmpty()) {
            return;
        }
        Priority p = Priority.values()[priority.getSelectedIndex()];
        int n = (Integer) estimate.getValue();
        List<String> tagList = Arrays.stream(tags.getText().split("[\\s,]+")).filter(s -> !s.isBlank()).toList();
        RecurrenceRule r = rule.isEnabled() ? RecurrenceRule.values()[rule.getSelectedIndex()] : null;
        Optional<String> done = editing.isPresent()
                ? controller.editTask(editing.get().getId(), title.getText(), p, n, tagList)
                : controller.addTask(selectedType(), title.getText(), p, when.orElse(null), r, n, tagList);
        if (done.isPresent()) {
            result = done;
            dispose();
        }
    }

    // ô hạn chót đang khóa thì không cần đọc, gõ sai dạng thì báo ngay tại form
    private Optional<LocalDateTime> readDue() {
        if (!due.isEnabled()) {
            return Optional.empty();
        }
        try {
            return Optional.of(LocalDateTime.parse(due.getText().trim(), ConsoleIO.DATE_TIME));
        } catch (DateTimeParseException e) {
            JOptionPane.showMessageDialog(this, "Hạn chót phải theo dạng dd/MM/yyyy HH:mm, vd 28/12/2026 17:00",
                    "Sai ngày giờ", JOptionPane.WARNING_MESSAGE);
            return Optional.empty();
        }
    }

    private TaskType selectedType() {
        return TaskType.values()[type.getSelectedIndex()];
    }
}
