package vn.edu.hust.timemanager.repository;

import java.util.List;
import java.util.Optional;

/**
 * Nơi lưu đối tượng theo id. Service chỉ biết interface này,
 * nên đổi từ lưu trong bộ nhớ sang lưu file không phải sửa service.
 */
public interface Repository<T> {

    // thêm mới hoặc ghi đè bản cũ cùng id
    T save(T item);

    Optional<T> findById(String id);

    List<T> findAll();

    boolean deleteById(String id);
}
