package vn.edu.hust.timemanager.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vn.edu.hust.timemanager.exception.ValidationException;

class AppConfigTest {

    @TempDir
    Path dir;

    @Test
    @DisplayName("Không có file cấu hình thì dùng mặc định: lưu file vào thư mục data")
    void defaults() {
        AppConfig cfg = AppConfig.load(dir.resolve("khong-co.properties"));
        assertEquals(AppConfig.STORAGE_FILE, cfg.storageType());
        assertEquals(Path.of("data"), cfg.dataDir());
    }

    @Test
    @DisplayName("Đọc đúng giá trị trong file, ghi sai kiểu lưu thì báo lỗi")
    void readValues() throws IOException {
        Path p = dir.resolve("config.properties");
        Files.writeString(p, "storage.type= Memory \ndata.dir=du-lieu\n");
        AppConfig cfg = AppConfig.load(p);
        assertEquals(AppConfig.STORAGE_MEMORY, cfg.storageType());
        assertEquals(Path.of("du-lieu"), cfg.dataDir());
        Files.writeString(p, "storage.type=sql\n");
        assertThrows(ValidationException.class, () -> AppConfig.load(p).storageType());
    }
}
