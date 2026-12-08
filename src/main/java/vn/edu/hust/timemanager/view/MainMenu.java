package vn.edu.hust.timemanager.view;

import java.util.NoSuchElementException;

import vn.edu.hust.timemanager.controller.FocusController;
import vn.edu.hust.timemanager.controller.TaskController;

/**
 * Menu chính. Chỉ hiện lựa chọn và chuyển cho controller, không tự xử lý nghiệp vụ.
 */
public class MainMenu {

    private static final String MENU = """

            --- Quản lý công việc ---
            1. Thêm công việc
            2. Danh sách công việc
            3. Đổi trạng thái
            4. Sửa công việc
            5. Xóa công việc
            6. Chọn cách sắp xếp
            7. Thống kê
            8. Bảng dự án
            9. Pomodoro
            10. Nhắc việc
            0. Thoát""";

    private final ConsoleIO io;
    private final TaskController taskController;
    private final FocusController focusController;

    public MainMenu(ConsoleIO io, TaskController taskController, FocusController focusController) {
        this.io = io;
        this.taskController = taskController;
        this.focusController = focusController;
    }

    public void run() {
        try {
            while (true) {
                // lời nhắc đến giờ được gửi mỗi lần quay về menu chính
                focusController.checkReminders();
                io.println(MENU);
                int choice = io.readInt("Chọn: ", 0, 10);
                if (choice == 0) {
                    break;
                }
                dispatch(choice);
            }
        } catch (NoSuchElementException e) {
            // hết dữ liệu nhập (vd chạy demo bằng file), coi như thoát
        }
        io.println("Tạm biệt");
    }

    private void dispatch(int choice) {
        switch (choice) {
            case 1 -> taskController.addTask();
            case 2 -> taskController.listTasks();
            case 3 -> taskController.changeStatus();
            case 4 -> taskController.editTask();
            case 5 -> taskController.deleteTask();
            case 6 -> taskController.chooseStrategy();
            case 7 -> taskController.showStats();
            case 8 -> taskController.boardMenu();
            case 9 -> focusController.focusMenu();
            default -> focusController.reminderMenu();
        }
    }
}
