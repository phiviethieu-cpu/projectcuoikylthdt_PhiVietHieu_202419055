package vn.edu.hust.timemanager.exception;

// bọc IOException để tầng trên không phải khai báo throws IOException
public class StorageException extends AppException {

    public StorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
