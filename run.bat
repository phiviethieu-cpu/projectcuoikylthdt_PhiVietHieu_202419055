@echo off
rem Chạy chương trình trên Windows: build nếu chưa có jar, chép dữ liệu mẫu nếu chưa có dữ liệu
chcp 65001 >nul
cd /d "%~dp0"

if not exist target\personal-time-manager.jar (
    echo Chưa có file jar, đang build bằng Maven...
    call mvn -q package
    if errorlevel 1 (
        echo Build lỗi, xem thông báo ở trên
        exit /b 1
    )
)

if not exist data\tasks.tsv (
    if not exist data mkdir data
    copy /y sample\tasks.tsv data\ >nul
    copy /y sample\boards.tsv data\ >nul
    echo Đã chép dữ liệu mẫu vào thư mục data
)

rem chuyển tiếp tham số, vd --gui để mở giao diện form
java -jar target\personal-time-manager.jar %*
