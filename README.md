# Personal Time Manager

Ứng dụng quản lý thời gian và công việc cá nhân, dùng được bằng menu console hoặc giao diện form (Swing). Người dùng ghi lại việc cần làm, sắp xếp theo độ ưu tiên, gom việc theo dự án, chạy phiên Pomodoro và đặt nhắc việc trước hạn.

Bài tập lớn môn Lập trình hướng đối tượng, Phí Việt Hiếu (202419055), lớp HT thông tin quản lý 02 K69, Đại học Bách khoa Hà Nội.

## Yêu cầu

- JDK 17 trở lên
- Maven 3.8 trở lên (chỉ cần khi build)

## Chạy nhanh

Windows:

```bat
run.bat
```

Linux hoặc macOS:

```bash
sh run.sh
```

Muốn dùng giao diện form thay cho menu console thì chạy `run-gui.bat` (Windows) hoặc `sh run-gui.sh` (Linux, macOS).

Script tự build bằng Maven nếu chưa có file jar. Lần chạy đầu, khi thư mục `data/` chưa có dữ liệu, script chép dữ liệu mẫu từ `sample/` sang để có sẵn việc mà thử. Muốn quay về dữ liệu mẫu thì xóa thư mục `data/` rồi chạy lại.

## Build và chạy bằng tay

```bash
mvn package
java -jar target/personal-time-manager.jar        # menu console
java -jar target/personal-time-manager.jar --gui  # giao diện form
```

Script chỉ build khi chưa có file jar, nên sau khi kéo code mới về thì chạy lại `mvn package` một lần.

Chạy riêng test:

```bash
mvn test
```

Hiện có 64 ca test JUnit 5, gồm cả 12 testcase T1 đến T12 trong slide (tên hiển thị của mỗi ca ghi mã T tương ứng).

## Cấu hình

File `config.properties` ở thư mục gốc:

```properties
storage.type=file
data.dir=data
```

- `storage.type=file`: công việc và bảng dự án được lưu vào `data/tasks.tsv` và `data/boards.tsv`, tắt chương trình mở lại vẫn còn.
- `storage.type=memory`: chỉ giữ trong bộ nhớ, tắt là mất. Dùng khi muốn thử mà không đụng dữ liệu thật.
- `data.dir`: thư mục chứa file dữ liệu và file log nhắc việc `reminders.log`.

Không có file cấu hình thì chương trình dùng giá trị mặc định ở trên. Ghi sai giá trị `storage.type` thì chương trình báo lỗi rồi dừng.

## Chức năng

Menu chính có 10 mục:

1. Thêm công việc: việc thường, việc có hạn chót, hoặc việc định kỳ (hằng ngày, hằng tuần, hằng tháng)
2. Danh sách công việc theo cách sắp xếp đang chọn, việc quá hạn được đánh dấu
3. Đổi trạng thái: Chưa làm, Đang làm, Đã xong, Đã hủy
4. Sửa công việc: đổi tên, đổi mức ưu tiên, gắn tag, đặt số pomodoro dự kiến
5. Xóa công việc
6. Chọn cách sắp xếp: theo mức ưu tiên, theo hạn chót, hoặc theo ma trận Eisenhower
7. Thống kê số việc theo trạng thái, tổng pomodoro, việc quá hạn, tiến độ từng bảng
8. Bảng dự án: tạo bảng, đưa việc vào hoặc bỏ ra, xem tiến độ
9. Pomodoro: bắt đầu phiên cho một việc, xem phiên đang chạy, kết thúc, hủy, xem lịch sử
10. Nhắc việc: đặt lời nhắc cho việc có hạn, xem các lời nhắc chưa gửi

Khi đến giờ nhắc, lời nhắc hiện ở đầu menu và được ghi thêm một dòng vào `data/reminders.log`.

### Giao diện form

Cửa sổ có 5 tab, làm được mọi việc như menu console mà không phải gõ id:

- Công việc: bảng danh sách (việc quá hạn tô đỏ, việc đã xong tô xám), chọn cách sắp xếp, các nút Thêm việc, Sửa, Đổi trạng thái, Tập trung, Xóa. Bấm đúp vào một dòng để sửa.
- Bảng dự án: tạo, xóa bảng, chọn bảng để xem việc bên trong, đưa việc vào hoặc bỏ ra.
- Pomodoro: chọn việc và số phút, đồng hồ đếm ngược, hết giờ tự kết thúc phiên để được tính, kèm lịch sử phiên.
- Nhắc việc: chọn việc, giờ nhắc và nội dung. Đến giờ thì hiện hộp thoại.
- Thống kê: số việc theo trạng thái, tổng pomodoro, việc quá hạn, thanh tiến độ của từng bảng.

Nhập sai (tiêu đề trống, hạn chót trước giờ tạo, bảng đã đủ việc đang làm...) thì hiện hộp thoại báo lỗi với đúng câu mà bản console in ra, vì cả hai giao diện đều để model kiểm tra.

## Dữ liệu mẫu

`sample/tasks.tsv` có 8 việc, đủ 3 loại công việc, có việc Chưa làm, Đang làm và Đã xong. `sample/boards.tsv` có bảng "Bài tập lớn OOP" giới hạn 2 việc đang làm. Một số thứ thử được ngay:

- Chọn mục 6 rồi chọn ma trận Eisenhower, xem lại danh sách: việc Khẩn cấp và việc quá hạn "Đóng học phí kỳ 2" lên đầu.
- Đổi trạng thái việc "Đọc lại chương 5 giáo trình OOP" sang Đang làm: bị chặn vì bảng đã có 2 việc đang làm (R4).
- Chạy Pomodoro cho "Nộp báo cáo bài tập lớn OOP", rồi mở phiên thứ hai: bị chặn (R5).
- Đặt nhắc việc cho "Ôn thi Giải tích" với thời điểm sau ngày 28/12/2026: bị từ chối vì sau hạn chót (R7).

Ngày tháng trong dữ liệu mẫu cố định quanh tháng 12/2026, nên chạy vào thời điểm khác thì việc nào quá hạn sẽ khác đi.

## Quy tắc nghiệp vụ

| Mã | Quy tắc | Lớp kiểm tra |
| --- | --- | --- |
| R1 | Tiêu đề không rỗng, tối đa 100 ký tự | `TaskItem` |
| R2 | Hạn chót phải sau thời điểm tạo | `DeadlineTask` |
| R3 | Chỉ chuyển trạng thái theo sơ đồ, việc đã xong không mở lại | `TaskStatus` |
| R4 | Mỗi bảng có giới hạn số việc đang làm | `ProjectBoard` |
| R5 | Chỉ 1 phiên Pomodoro chạy tại một thời điểm | `PomodoroService` |
| R6 | Phiên đủ thời gian mới được tính | `PomodoroSession` |
| R7 | Thời điểm nhắc phải trước hạn chót | `ReminderNotification` |
| R8 | Việc định kỳ xong thì sinh lần sau, hạn mới không rơi vào quá khứ | `RecurringTask` |

## Cấu trúc mã nguồn

Mã nằm trong `src/main/java/vn/edu/hust/timemanager/`, chia theo tầng:

| Gói | Nội dung |
| --- | --- |
| `view` | menu console, đọc dữ liệu nhập, in lời nhắc ra màn hình; cửa sổ form `MainWindow` và hộp thoại `TaskForm` |
| `controller` | nhận lựa chọn từ menu hoặc form, gọi service, bắt lỗi để báo cho người dùng (`GuiController` dành cho form) |
| `service` | nghiệp vụ: công việc, bảng dự án, Pomodoro, nhắc việc |
| `strategy` | 3 cách sắp xếp công việc |
| `factory` | tạo đúng loại công việc theo lựa chọn |
| `notification` | các kênh nhận nhắc việc |
| `repository` | lưu trong bộ nhớ hoặc lưu ra file TSV |
| `model` | 8 lớp thực thể và 5 enum |
| `exception` | 4 loại lỗi của chương trình |
| `config` | đọc file cấu hình |

`Main` tạo các đối tượng và nối chúng với nhau. Chỉ ở đây chương trình mới biết đang lưu dữ liệu kiểu nào và có những cách sắp xếp nào. Hai giao diện dùng chung các service, chỉ khác lớp ở tầng view và controller, nên thêm giao diện form không phải sửa service hay model.

Ba mẫu thiết kế được dùng:

- Strategy: mỗi cách sắp xếp là một lớp cài `PriorityStrategy`, đổi được lúc đang chạy. Cách Eisenhower được thêm sau cùng mà không phải sửa `TaskService`.
- Observer: `ReminderService` chỉ giữ danh sách `NotificationListener`. Màn hình (`ConsoleNotifier`) và file log (`FileLogNotifier`) là hai người nghe được đăng ký trong `Main`. Giao diện form đăng ký thêm một người nghe để hiện hộp thoại.
- Simple Factory: `TaskFactory` tạo việc thường, việc có hạn hoặc việc định kỳ.

## Giới hạn hiện tại

- Phiên Pomodoro và lời nhắc chỉ giữ trong bộ nhớ, tắt chương trình là mất. Công việc và bảng dự án thì được lưu ra file.
- Ở menu console, lời nhắc chỉ được kiểm tra mỗi lần quay về menu chính. Giao diện form thì cứ 15 giây kiểm tra một lần.
