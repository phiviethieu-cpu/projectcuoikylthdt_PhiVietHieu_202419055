package vn.edu.hust.timemanager.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.KeyboardFocusManager;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

import vn.edu.hust.timemanager.controller.GuiController;
import vn.edu.hust.timemanager.model.PomodoroSession;
import vn.edu.hust.timemanager.model.ProjectBoard;
import vn.edu.hust.timemanager.model.ReminderNotification;
import vn.edu.hust.timemanager.model.SessionState;
import vn.edu.hust.timemanager.model.TaskItem;
import vn.edu.hust.timemanager.model.TaskStatus;
import vn.edu.hust.timemanager.service.PomodoroService;
import vn.edu.hust.timemanager.strategy.PriorityStrategy;

/**
 * Cửa sổ chính của giao diện form. Mỗi tab ứng với một nhóm chức năng của menu console,
 * mọi thao tác đi qua GuiController nên quy tắc nghiệp vụ vẫn do model kiểm tra.
 */
public class MainWindow extends JFrame {

    private static final Color OVERDUE = new Color(200, 40, 40);
    private static final Color FINISHED = Color.GRAY;
    private static final int REMINDER_CHECK_MS = 15_000;

    private final GuiController controller;
    private final JTabbedPane tabs = new JTabbedPane();
    private final JLabel status = new JLabel(" ");

    private final DefaultTableModel taskModel = readOnlyModel("Công việc", "Ưu tiên", "Trạng thái", "Lịch",
            "Pomodoro", "Tag");
    private final JTable taskTable = new JTable(taskModel);
    // các việc đang hiện trong bảng, theo đúng thứ tự dòng
    private List<TaskItem> shown = List.of();
    private Set<TaskItem> overdue = Set.of();

    private final DefaultTableModel boardModel = readOnlyModel("Bảng", "Số việc", "Đang làm", "Xong");
    private final JTable boardTable = new JTable(boardModel);
    private final DefaultTableModel boardTaskModel = readOnlyModel("Công việc", "Trạng thái", "Lịch");
    private final JTable boardTaskTable = new JTable(boardTaskModel);
    private List<ProjectBoard> boards = List.of();

    private final JComboBox<String> focusTask = new JComboBox<>();
    private final JSpinner focusMinutes = new JSpinner(new SpinnerNumberModel(PomodoroService.DEFAULT_FOCUS_MINUTES,
            1, PomodoroSession.MAX_FOCUS_MINUTES, 5));
    private final JLabel clockLabel = new JLabel("--:--", SwingConstants.CENTER);
    private final JLabel focusInfo = new JLabel("Chưa có phiên nào đang chạy", SwingConstants.CENTER);
    private final DefaultTableModel sessionModel = readOnlyModel("Bắt đầu", "Công việc", "Số phút", "Kết quả");
    private List<TaskItem> openTasks = List.of();

    private final JComboBox<String> remindTask = new JComboBox<>();
    private final JTextField remindAt = new JTextField(14);
    private final JTextField remindText = new JTextField(24);
    private final DefaultTableModel reminderModel = readOnlyModel("Nhắc lúc", "Công việc", "Nội dung");

    private final JPanel statsPanel = new JPanel();

    public MainWindow(GuiController controller) {
        super("Personal Time Manager");
        this.controller = controller;
        controller.onError(this::showError);
        // lời nhắc đến giờ thì hiện hộp thoại, đợi sự kiện hiện tại xong rồi mới mở cho khỏi chặn timer
        controller.addReminderListener(r -> SwingUtilities.invokeLater(() -> showReminder(r)));
        tabs.addTab("Công việc", taskTab());
        tabs.addTab("Bảng dự án", boardTab());
        tabs.addTab("Pomodoro", focusTab());
        tabs.addTab("Nhắc việc", reminderTab());
        tabs.addTab("Thống kê", new JScrollPane(statsPanel));
        status.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        add(tabs, BorderLayout.CENTER);
        add(status, BorderLayout.SOUTH);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1100, 680);
        setLocationRelativeTo(null);
        refresh();
        new Timer(1000, e -> tickFocus()).start();
        new Timer(REMINDER_CHECK_MS, e -> controller.checkReminders()).start();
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
        JPanel bar = toolbar(new JLabel("Sắp xếp theo"), strategyBox(),
                button("Thêm việc", this::addTask), button("Sửa", this::editTask),
                button("Đổi trạng thái", this::changeStatus), button("Tập trung", this::focusSelected),
                button("Xóa", this::deleteTask));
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
        return withBar(bar, new JScrollPane(taskTable));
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

    // bắt đầu Pomodoro ngay cho việc đang chọn rồi chuyển sang tab đồng hồ
    private void focusSelected() {
        selectedTask().ifPresent(t -> controller.startFocus(t, (Integer) focusMinutes.getValue()).ifPresent(msg -> {
            done(msg);
            tabs.setSelectedIndex(2);
        }));
    }

    private void deleteTask() {
        selectedTask().ifPresent(t -> {
            if (confirm("Xóa \"" + t.getTitle() + "\"?")) {
                controller.deleteTask(t).ifPresent(this::done);
            }
        });
    }

    private Optional<TaskItem> selectedTask() {
        return selected(taskTable, shown, "Chọn một việc trong bảng trước");
    }

    private JPanel boardTab() {
        setupTable(boardTable);
        setupTable(boardTaskTable);
        boardTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                showBoardTasks();
            }
        });
        JPanel left = withBar(toolbar(button("Tạo bảng", this::createBoard), button("Xóa bảng", this::deleteBoard)),
                new JScrollPane(boardTable));
        JPanel right = withBar(toolbar(button("Đưa việc vào bảng", this::addToBoard),
                button("Bỏ khỏi bảng", this::removeFromBoard)), new JScrollPane(boardTaskTable));
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, right);
        split.setResizeWeight(0.45);
        JPanel p = new JPanel(new BorderLayout());
        p.add(split, BorderLayout.CENTER);
        return p;
    }

    private void createBoard() {
        JTextField name = new JTextField(20);
        JSpinner max = new JSpinner(new SpinnerNumberModel(10, 1, 100, 1));
        JSpinner wip = new JSpinner(new SpinnerNumberModel(2, 1, 100, 1));
        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        form.add(new JLabel("Tên bảng"));
        form.add(name);
        form.add(new JLabel("Số việc tối đa"));
        form.add(max);
        form.add(new JLabel("Số việc được làm cùng lúc"));
        form.add(wip);
        int ok = JOptionPane.showConfirmDialog(this, form, "Tạo bảng", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);
        if (ok == JOptionPane.OK_OPTION) {
            controller.createBoard(name.getText(), (Integer) max.getValue(), (Integer) wip.getValue())
                    .ifPresent(this::done);
        }
    }

    private void deleteBoard() {
        selectedBoard().ifPresent(b -> {
            if (confirm("Xóa bảng " + b.getName() + "? Các việc trong bảng vẫn giữ nguyên")) {
                controller.deleteBoard(b).ifPresent(this::done);
            }
        });
    }

    private void addToBoard() {
        selectedBoard().ifPresent(b -> {
            List<TaskItem> outside = controller.tasks().stream().filter(t -> !b.contains(t)).toList();
            pickTask("Đưa việc nào vào bảng " + b.getName() + "?", outside)
                    .ifPresent(t -> controller.addToBoard(b, t).ifPresent(this::done));
        });
    }

    private void removeFromBoard() {
        selectedBoard().ifPresent(b -> selected(boardTaskTable, b.getTasks(), "Chọn một việc trong bảng bên phải")
                .ifPresent(t -> controller.removeFromBoard(b, t).ifPresent(this::done)));
    }

    private Optional<ProjectBoard> selectedBoard() {
        return selected(boardTable, boards, "Chọn một bảng ở danh sách bên trái trước");
    }

    private void showBoardTasks() {
        boardTaskModel.setRowCount(0);
        int row = boardTable.getSelectedRow();
        if (row >= 0) {
            boards.get(row).getTasks().forEach(t -> boardTaskModel.addRow(new Object[] {
                t.getTitle(), t.getStatus().getLabel(), t.describeSchedule()}));
        }
    }

    private JPanel focusTab() {
        JPanel bar = toolbar(new JLabel("Công việc"), focusTask, new JLabel("Số phút"), focusMinutes,
                button("Bắt đầu", this::startFocus), button("Kết thúc", this::finishFocus),
                button("Hủy phiên", this::abortFocus));
        clockLabel.setFont(clockLabel.getFont().deriveFont(Font.BOLD, 72f));
        focusInfo.setFont(focusInfo.getFont().deriveFont(16f));
        JPanel clock = new JPanel(new BorderLayout());
        clock.setBorder(BorderFactory.createEmptyBorder(30, 10, 30, 10));
        clock.add(clockLabel, BorderLayout.CENTER);
        clock.add(focusInfo, BorderLayout.SOUTH);
        JTable history = new JTable(sessionModel);
        setupTable(history);
        JPanel center = new JPanel(new BorderLayout());
        center.add(clock, BorderLayout.NORTH);
        center.add(new JScrollPane(history), BorderLayout.CENTER);
        return withBar(bar, center);
    }

    private void startFocus() {
        int i = focusTask.getSelectedIndex();
        if (i < 0) {
            status.setText("Chưa có việc nào để tập trung");
            return;
        }
        controller.startFocus(openTasks.get(i), (Integer) focusMinutes.getValue()).ifPresent(this::done);
    }

    private void finishFocus() {
        controller.finishFocus().ifPresent(this::done);
    }

    private void abortFocus() {
        controller.abortFocus().ifPresent(this::done);
    }

    // chạy mỗi giây: cập nhật đồng hồ, hết giờ thì tự kết thúc phiên để được tính pomodoro
    private void tickFocus() {
        Optional<PomodoroSession> running = controller.currentSession();
        if (running.isEmpty()) {
            clockLabel.setText("--:--");
            focusInfo.setText("Chưa có phiên nào đang chạy");
            return;
        }
        PomodoroSession s = running.get();
        long left = s.getFocusMinutes() * 60L - Duration.between(s.getStartedAt(), controller.now()).toSeconds();
        if (left <= 0) {
            Toolkit.getDefaultToolkit().beep();
            controller.finishFocus().ifPresent(msg -> {
                done(msg);
                JOptionPane.showMessageDialog(this, msg, "Hết giờ", JOptionPane.INFORMATION_MESSAGE);
            });
            return;
        }
        clockLabel.setText(String.format("%02d:%02d", left / 60, left % 60));
        focusInfo.setText("Đang tập trung: " + s.getTask().getTitle());
    }

    private JPanel reminderTab() {
        remindAt.setToolTipText("dd/MM/yyyy HH:mm");
        remindText.setToolTipText("Bỏ trống để dùng câu mặc định");
        JPanel bar = toolbar(new JLabel("Công việc"), remindTask, new JLabel("Nhắc lúc"), remindAt,
                new JLabel("Nội dung"), remindText, button("Đặt nhắc", this::scheduleReminder));
        JTable table = new JTable(reminderModel);
        setupTable(table);
        JLabel note = new JLabel("Lời nhắc chỉ giữ trong lúc chương trình đang mở. Đến giờ sẽ hiện hộp thoại "
                + "và ghi vào data/reminders.log");
        note.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        JPanel p = withBar(bar, new JScrollPane(table));
        p.add(note, BorderLayout.SOUTH);
        return p;
    }

    private void scheduleReminder() {
        int i = remindTask.getSelectedIndex();
        if (i < 0) {
            status.setText("Chưa có việc nào để đặt nhắc");
            return;
        }
        LocalDateTime at;
        try {
            at = LocalDateTime.parse(remindAt.getText().trim(), ConsoleIO.DATE_TIME);
        } catch (DateTimeParseException e) {
            showError("Thời điểm nhắc phải theo dạng dd/MM/yyyy HH:mm, vd 28/12/2026 08:00");
            return;
        }
        controller.scheduleReminder(openTasks.get(i), at, remindText.getText()).ifPresent(msg -> {
            remindText.setText("");
            done(msg);
        });
    }

    private void showReminder(ReminderNotification r) {
        Toolkit.getDefaultToolkit().beep();
        JOptionPane.showMessageDialog(this, r.getMessage(), "Nhắc việc", JOptionPane.INFORMATION_MESSAGE);
        refresh();
    }

    // sau mỗi thao tác thành công thì báo ở thanh dưới và vẽ lại dữ liệu
    private void done(String message) {
        status.setText(message);
        refresh();
    }

    private void refresh() {
        refreshTasks();
        refreshBoards();
        refreshFocus();
        refreshReminders();
        refreshStats();
    }

    private void refreshTasks() {
        shown = controller.tasks();
        overdue = controller.overdue();
        openTasks = shown.stream().filter(t -> !t.isFinished()).toList();
        taskModel.setRowCount(0);
        for (TaskItem t : shown) {
            taskModel.addRow(new Object[] {t.getTitle(), t.getPriority().getLabel(), t.getStatus().getLabel(),
                t.describeSchedule(), pomodoros(t), tagText(t)});
        }
    }

    private void refreshBoards() {
        int keep = boardTable.getSelectedRow();
        boards = controller.boards();
        boardModel.setRowCount(0);
        for (ProjectBoard b : boards) {
            boardModel.addRow(new Object[] {b.getName(), b.getTasks().size() + "/" + b.getMaxTasks(),
                b.countByStatus(TaskStatus.IN_PROGRESS) + "/" + b.getWipLimit(), b.progressPercent() + "%"});
        }
        // giữ bảng đang chọn sau khi vẽ lại để thêm nhiều việc liền tay
        if (keep >= 0 && keep < boards.size()) {
            boardTable.setRowSelectionInterval(keep, keep);
        }
        showBoardTasks();
    }

    private void refreshFocus() {
        fillTaskBox(focusTask);
        sessionModel.setRowCount(0);
        for (PomodoroSession s : controller.sessions()) {
            sessionModel.addRow(new Object[] {s.getStartedAt().format(ConsoleIO.DATE_TIME), s.getTask().getTitle(),
                s.actualMinutes() + "/" + s.getFocusMinutes(), label(s.getState())});
        }
        tickFocus();
    }

    private void refreshReminders() {
        fillTaskBox(remindTask);
        if (remindAt.getText().isBlank()) {
            remindAt.setText(controller.now().plusHours(1).withSecond(0).withNano(0).format(ConsoleIO.DATE_TIME));
        }
        reminderModel.setRowCount(0);
        for (ReminderNotification r : controller.pendingReminders()) {
            reminderModel.addRow(new Object[] {r.getRemindAt().format(ConsoleIO.DATE_TIME), r.getTask().getTitle(),
                r.getMessage()});
        }
    }

    private void refreshStats() {
        statsPanel.removeAll();
        statsPanel.setLayout(new BoxLayout(statsPanel, BoxLayout.Y_AXIS));
        statsPanel.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));
        heading("Số việc theo trạng thái");
        for (Map.Entry<TaskStatus, Long> e : controller.countByStatus().entrySet()) {
            line(e.getKey().getLabel() + ": " + e.getValue());
        }
        line("Tổng số pomodoro đã làm: " + controller.totalPomodoros());
        heading("Việc quá hạn");
        if (overdue.isEmpty()) {
            line("Không có việc nào quá hạn");
        }
        overdue.forEach(t -> line(t.getTitle() + " (" + t.describeSchedule() + ")"));
        heading("Tiến độ các bảng");
        for (ProjectBoard b : boards) {
            JProgressBar bar = new JProgressBar(0, 100);
            bar.setValue(b.progressPercent());
            bar.setStringPainted(true);
            bar.setString(b.getName() + ": xong " + b.progressPercent() + "%");
            bar.setAlignmentX(Component.LEFT_ALIGNMENT);
            statsPanel.add(bar);
            statsPanel.add(Box.createVerticalStrut(6));
        }
        statsPanel.revalidate();
        statsPanel.repaint();
    }

    private void heading(String text) {
        JLabel l = new JLabel(text);
        l.setFont(l.getFont().deriveFont(Font.BOLD, 15f));
        l.setBorder(BorderFactory.createEmptyBorder(12, 0, 6, 0));
        statsPanel.add(l);
    }

    private void line(String text) {
        statsPanel.add(new JLabel(text));
    }

    // chỉ việc chưa kết thúc mới chạy Pomodoro hay đặt nhắc được nên ô chọn chỉ liệt kê những việc đó
    private void fillTaskBox(JComboBox<String> box) {
        int keep = box.getSelectedIndex();
        box.removeAllItems();
        openTasks.forEach(t -> box.addItem(t.getTitle()));
        if (keep >= 0 && keep < openTasks.size()) {
            box.setSelectedIndex(keep);
        }
    }

    private Optional<TaskItem> pickTask(String question, List<TaskItem> choices) {
        if (choices.isEmpty()) {
            status.setText("Không còn việc nào để chọn");
            return Optional.empty();
        }
        String[] titles = choices.stream().map(TaskItem::getTitle).toArray(String[]::new);
        Object picked = JOptionPane.showInputDialog(this, question, "Chọn công việc", JOptionPane.QUESTION_MESSAGE,
                null, titles, titles[0]);
        return picked == null ? Optional.empty() : Optional.of(choices.get(Arrays.asList(titles).indexOf(picked)));
    }

    private <T> Optional<T> selected(JTable table, List<T> rows, String hint) {
        int row = table.getSelectedRow();
        if (row < 0 || row >= rows.size()) {
            status.setText(hint);
            return Optional.empty();
        }
        return Optional.of(rows.get(row));
    }

    private boolean confirm(String question) {
        return JOptionPane.showConfirmDialog(this, question, "Xác nhận", JOptionPane.YES_NO_OPTION)
                == JOptionPane.YES_OPTION;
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

    private static String tagText(TaskItem t) {
        return t.getTags().stream().map(Object::toString).collect(Collectors.joining(" "));
    }

    private static String label(SessionState state) {
        return switch (state) {
            case RUNNING -> "đang chạy";
            case COMPLETED -> "hoàn thành";
            case INTERRUPTED -> "bị ngắt";
        };
    }

    private static JButton button(String text, Runnable action) {
        JButton b = new JButton(text);
        b.addActionListener(e -> action.run());
        return b;
    }

    private static JPanel toolbar(Component... items) {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 6));
        Arrays.stream(items).forEach(bar::add);
        return bar;
    }

    private static JPanel withBar(JPanel bar, Component body) {
        JPanel p = new JPanel(new BorderLayout());
        p.add(bar, BorderLayout.NORTH);
        p.add(body, BorderLayout.CENTER);
        return p;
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
