package vn.edu.hust.timemanager.exception;

// dữ liệu nhập sai hoặc id không tồn tại
public class ValidationException extends AppException {

    public ValidationException(String message) {
        super(message);
    }
}
