package vn.edu.hust.timemanager.model;

import java.util.Locale;
import java.util.Objects;

import vn.edu.hust.timemanager.exception.ValidationException;

/**
 * Nhãn phân loại công việc, ví dụ #hoc, #nha.
 * Tên được chuẩn hóa để "#Hoc" và "hoc" là cùng một nhãn.
 */
public final class Tag {

    public static final int MAX_LENGTH = 30;

    private final String name;

    public Tag(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new ValidationException("Tên tag không được để trống");
        }
        String s = raw.trim().toLowerCase(Locale.ROOT);
        if (s.startsWith("#")) {
            s = s.substring(1);
        }
        if (s.isEmpty() || s.length() > MAX_LENGTH) {
            throw new ValidationException("Tên tag dài từ 1 đến " + MAX_LENGTH + " ký tự");
        }
        // không cho dấu cách, dấu phẩy để còn lưu nhiều tag trên một dòng file
        if (!s.matches("[\\p{L}\\p{N}_-]+")) {
            throw new ValidationException("Tag chỉ gồm chữ, số, - và _");
        }
        this.name = s;
    }

    public String getName() {
        return name;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Tag other && name.equals(other.name);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name);
    }

    @Override
    public String toString() {
        return "#" + name;
    }
}
