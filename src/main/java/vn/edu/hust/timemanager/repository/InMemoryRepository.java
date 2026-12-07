package vn.edu.hust.timemanager.repository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/**
 * Lưu trong bộ nhớ, tắt chương trình là mất. Dùng khi chạy thử và khi test.
 */
public class InMemoryRepository<T> implements Repository<T> {

    // giữ thứ tự thêm vào để danh sách in ra không bị đảo lộn
    private final Map<String, T> items = new LinkedHashMap<>();
    private final Function<T, String> idOf;

    // idOf cho biết lấy id của đối tượng bằng cách nào, vd TaskItem::getId
    public InMemoryRepository(Function<T, String> idOf) {
        this.idOf = idOf;
    }

    @Override
    public T save(T item) {
        items.put(idOf.apply(item), item);
        return item;
    }

    @Override
    public Optional<T> findById(String id) {
        return Optional.ofNullable(items.get(id));
    }

    @Override
    public List<T> findAll() {
        return new ArrayList<>(items.values());
    }

    @Override
    public boolean deleteById(String id) {
        return items.remove(id) != null;
    }
}
