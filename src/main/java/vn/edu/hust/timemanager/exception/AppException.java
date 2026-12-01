package vn.edu.hust.timemanager.exception;

/**
 * Lớp cha của các lỗi trong ứng dụng. Controller chỉ cần bắt AppException
 * là in được thông báo cho người dùng rồi quay lại menu.
 */
public class AppException extends RuntimeException {

    public AppException(String message) {
        super(message);
    }

    public AppException(String message, Throwable cause) {
        super(message, cause);
    }
}
