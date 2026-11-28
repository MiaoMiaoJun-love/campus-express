package com.campus.express.repo;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/**
 * 内存版仓储：不依赖数据库，单元自测 / 课堂演示时用它验证业务规则。
 * 与 Jdbc 版实现同一个接口，可无缝替换。
 */
public class MemoryRepository<T> implements Repository<T> {
    private final Map<String, T> store = new LinkedHashMap<>();
    private final Function<T, String> idOf;

    public MemoryRepository(Function<T, String> idOf) {
        this.idOf = idOf;
    }

    @Override
    public void save(T entity) {
        store.put(idOf.apply(entity), entity);
    }

    @Override
    public void delete(String id) {
        store.remove(id);
    }

    @Override
    public Optional<T> findById(String id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public List<T> findAll() {
        return new ArrayList<>(store.values());
    }

    @Override
    public int count() {
        return store.size();
    }
}
