package vn.edu.hust.timemanager.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.KeyboardFocusManager;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

import vn.edu.hust.timemanager.controller.GuiController;
import vn.edu.hust.timemanager.model.TaskItem;
import vn.edu.hust.timemanager.model.TaskStatus;
import vn.edu.hust.timemanager.strategy.PriorityStrategy;

/**
 * Cửa sổ chính của giao diện form. Mỗi tab ứng với một nhóm chức năng của menu console,
 * mọi thao tác đi qua GuiController nên quy tắc nghiệp vụ vẫn do model kiểm tra.
 */
public class MainWindow extends JFrame {

    private static final Color OVERDUE = new Color(200, 40, 40);
    private static final Color FINISHED = Color.GRAY;

    private final GuiController controller;
    private final DefaultTableModel taskModel = readOnlyModel("Công việc", "Ưu tiên", "Trạng thái", "Lịch",
            "Pomodoro", "Tag");
    private final JTable taskTable = new JTable(taskModel);
    private final JLabel status = new JLabel(" ");
    // các việc đang hiện trong bảng, theo đúng thứ tự dòng
    private List<TaskItem> shown = List.of();
    private Set<TaskItem> overdue = Set.of();

    public MainWindow(GuiController controller) {
        super("Personal Time Manager");
        this.controller = controller;
        controller.onError(this::showError);
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Công việc", taskTab());
        status.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        add(tabs, BorderLayout.CENTER);
        add(status, BorderLayout.SOUTH);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1100, 680);
        setLocationRelativeTo(null);
        refresh();
    }

    // Swing chỉ được vẽ trên luồng giao diện của nó nên mở cửa sổ qua invokeLater
    public static void launch(GuiController controller) {
        SwingUtilities.invokeLater(() -> {
            useSystemLook();
            new MainWindow(controller).setVisible(true);
        });
    }

    private static void useSystemLook() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (ReflectiveOperationException | UnsupportedLookAndFeelException e) {
            // không lấy được giao diện của hệ điều hành thì giữ giao diện mặc định của Swing, vẫn dùng được
            return;
        }
    }

    private JPanel taskTab() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 6));
        bar.add(new JLabel("Sắp xếp theo"));
        bar.add(strategyBox());
        bar.add(button("Thêm việc", this::addTask));
        bar.add(button("Sửa", this::editTask));
        bar.add(button("Đổi trạng thái", this::changeStatus));
        bar.add(button("Xóa", this::deleteTask));

        setupTable(taskTable);
        taskTable.setDefaultRenderer(Object.class, new TaskRenderer());
        taskTable.getColumnModel().getColumn(0).setPreferredWidth(280);
        taskTable.getColumnModel().getColumn(3).setPreferredWidth(220);
        // bấm đúp vào một dòng để sửa cho nhanh
        taskTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    editTask();
                }
            }
        });

        JPanel p = new JPanel(new BorderLayout());
        p.add(bar, BorderLayout.NORTH);
        p.add(new JScrollPane(taskTable), BorderLayout.CENTER);
        return p;
    }

    private JComboBox<String> strategyBox() {
        List<PriorityStrategy> all = controller.strategies();
        JComboBox<String> box = new JComboBox<>(all.stream().map(PriorityStrategy::name).toArray(String[]::new));
        box.setSelectedIndex(all.indexOf(controller.strategy()));
        box.addActionListener(e -> {
            PriorityStrategy s = all.get(box.getSelectedIndex());
            controller.useStrategy(s);
            done("Đang sắp xếp theo " + s.name().toLowerCase());
        });
        return box;
    }

    private void addTask() {
        new TaskForm(this, controller, Optional.empty()).open().ifPresent(this::done);
    }

    private void editTask() {
        selectedTask().ifPresent(t -> new TaskForm(this, controller, Optional.of(t)).open().ifPresent(this::done));
    }

    private void changeStatus() {
        selectedTask().ifPresent(t -> {
            String[] labels = Arrays.stream(TaskStatus.values()).map(TaskStatus::getLabel).toArray(String[]::new);
            Object picked = JOptionPane.showInputDialog(this, "Chuyển \"" + t.getTitle() + "\" sang:",
                    "Đổi trạng thái", JOptionPane.QUESTION_MESSAGE, null, labels, t.getStatus().getLabel());
            if (picked != null) {
                TaskStatus next = TaskStatus.values()[Arrays.asList(labels).indexOf(picked)];
                controller.changeStatus(t, next).ifPresent(this::done);
            }
        });
    }

    private void deleteTask() {
        selectedTask().ifPresent(t -> {
            int ok = JOptionPane.showConfirmDialog(this, "Xóa \"" + t.getTitle() + "\"?", "Xóa công việc",
                    JOptionPane.YES_NO_OPTION);
            if (ok == JOptionPane.YES_OPTION) {
                controller.deleteTask(t).ifPresent(this::done);
            }
        });
    }

    private Optional<TaskItem> selectedTask() {
        int row = taskTable.getSelectedRow();
        if (row < 0) {
            status.setText("Chọn một việc trong bảng trước");
            return Optional.empty();
        }
        return Optional.of(shown.get(row));
    }

    // sau mỗi thao tác thành công thì báo ở thanh dưới và vẽ lại dữ liệu
    private void done(String message) {
        status.setText(message);
        refresh();
    }

    private void refresh() {
        shown = controller.tasks();
        overdue = controller.overdue();
        taskModel.setRowCount(0);
        for (TaskItem t : shown) {
            taskModel.addRow(new Object[] {t.getTitle(), t.getPriority().getLabel(), t.getStatus().getLabel(),
                t.describeSchedule(), pomodoros(t), t.getTags().stream().map(Object::toString)
                    .collect(Collectors.joining(" "))});
        }
    }

    private void showError(String message) {
        // lỗi có thể đến từ hộp thoại đang mở nên gắn vào cửa sổ đang được chọn
        Window active = KeyboardFocusManager.getCurrentKeyboardFocusManager().getActiveWindow();
        JOptionPane.showMessageDialog(active != null ? active : this, message, "Không làm được",
                JOptionPane.WARNING_MESSAGE);
    }

    private static String pomodoros(TaskItem t) {
        if (t.getEstimatedPomodoros() == 0 && t.getCompletedPomodoros() == 0) {
            return "";
        }
        return t.getCompletedPomodoros() + "/" + t.getEstimatedPomodoros();
    }

    private static JButton button(String text, Runnable action) {
        JButton b = new JButton(text);
        b.addActionListener(e -> action.run());
        return b;
    }

    private static DefaultTableModel readOnlyModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private static void setupTable(JTable table) {
        table.setRowHeight(26);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setReorderingAllowed(false);
        table.setFillsViewportHeight(true);
    }

    // việc quá hạn tô đỏ, việc đã kết thúc tô xám để nhìn là biết việc nào cần làm
    private class TaskRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                       boolean focused, int row, int column) {
            Component c = super.getTableCellRendererComponent(table, value, selected, focused, row, column);
            if (!selected) {
                TaskItem t = shown.get(row);
                c.setForeground(overdue.contains(t) ? OVERDUE : t.isFinished() ? FINISHED : table.getForeground());
            }
            return c;
        }
    }
}
