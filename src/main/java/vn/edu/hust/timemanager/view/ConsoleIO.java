package vn.edu.hust.timemanager.view;

import java.io.InputStream;
import java.io.PrintStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Scanner;

/**
 * Đọc và in trên console. Nhập sai kiểu (chữ thay cho số, sai định dạng ngày)
 * thì hỏi lại ngay tại đây, controller không phải lo chuyện đó.
 */
public class ConsoleIO {

    public static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final Scanner in;
    private final PrintStream out;

    public ConsoleIO(InputStream in, PrintStream out) {
        this.in = new Scanner(in, "UTF-8");
        this.out = out;
    }

    public void println(String text) {
        out.println(text);
    }

    public String readLine(String prompt) {
        out.print(prompt);
        return in.nextLine().trim();
    }

    public int readInt(String prompt, int min, int max) {
        while (true) {
            String s = readLine(prompt);
            try {
                int n = Integer.parseInt(s);
                if (n >= min && n <= max) {
                    return n;
                }
            } catch (NumberFormatException e) {
                // rơi xuống dòng báo lỗi bên dưới
            }
            println("Nhập số từ " + min + " đến " + max);
        }
    }

    // in danh sách đánh số từ 1, trả về vị trí đã chọn (tính từ 0)
    public int readChoice(String title, List<String> options) {
        println(title);
        for (int i = 0; i < options.size(); i++) {
            println((i + 1) + ". " + options.get(i));
        }
        return readInt("Chọn: ", 1, options.size()) - 1;
    }

    // chỉ nhập ngày thì hiểu là cuối ngày đó, cho đỡ phải gõ giờ
    public LocalDateTime readDateTime(String prompt) {
        while (true) {
            String s = readLine(prompt);
            try {
                if (s.length() <= 10) {
                    return LocalDate.parse(s, DATE).atTime(LocalTime.of(23, 59));
                }
                return LocalDateTime.parse(s, DATE_TIME);
            } catch (DateTimeParseException e) {
                println("Nhập theo dạng dd/MM/yyyy HH:mm, ví dụ 15/12/2026 20:00");
            }
        }
    }
}
