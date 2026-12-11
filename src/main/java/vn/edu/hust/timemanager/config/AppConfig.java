package vn.edu.hust.timemanager.config;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import vn.edu.hust.timemanager.exception.StorageException;
import vn.edu.hust.timemanager.exception.ValidationException;

/**
 * Đọc file config.properties. Thiếu file hoặc thiếu khóa thì dùng giá trị mặc định
 * để chương trình vẫn chạy được ngay sau khi tải về.
 */
public class AppConfig {

    public static final String STORAGE_FILE = "file";
    public static final String STORAGE_MEMORY = "memory";

    private final Properties props;

    private AppConfig(Properties props) {
        this.props = props;
    }

    public static AppConfig load(Path path) {
        Properties props = new Properties();
        if (Files.exists(path)) {
            try (Reader r = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                props.load(r);
            } catch (IOException e) {
                throw new StorageException("Không đọc được file cấu hình " + path, e);
            }
        }
        return new AppConfig(props);
    }

    public String storageType() {
        String type = props.getProperty("storage.type", STORAGE_FILE).trim().toLowerCase();
        if (!type.equals(STORAGE_FILE) && !type.equals(STORAGE_MEMORY)) {
            throw new ValidationException("storage.type trong file cấu hình chỉ nhận file hoặc memory");
        }
        return type;
    }

    public Path dataDir() {
        return Path.of(props.getProperty("data.dir", "data").trim());
    }
}
