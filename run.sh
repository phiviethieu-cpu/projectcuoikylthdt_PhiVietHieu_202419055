#!/bin/sh
# Chạy chương trình trên Linux/macOS: build nếu chưa có jar, chép dữ liệu mẫu nếu chưa có dữ liệu
cd "$(dirname "$0")" || exit 1

if [ ! -f target/personal-time-manager.jar ]; then
    echo "Chưa có file jar, đang build bằng Maven..."
    mvn -q package || { echo "Build lỗi, xem thông báo ở trên"; exit 1; }
fi

if [ ! -f data/tasks.tsv ]; then
    mkdir -p data
    cp sample/tasks.tsv sample/boards.tsv data/
    echo "Đã chép dữ liệu mẫu vào thư mục data"
fi

# chuyển tiếp tham số, vd --gui để mở giao diện form
java -jar target/personal-time-manager.jar "$@"
