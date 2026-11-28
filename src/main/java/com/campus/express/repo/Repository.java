package com.campus.express.repo;

import java.util.List;
import java.util.Optional;

/**
 * 通用仓储接口（泛型 + 接口）：业务层只依赖这个接口，
 * 底层可以是 MySQL（{@link JdbcUserRepository}）也可以是内存（{@link MemoryRepository}），
 * 这就是「面向接口编程 + 多态」的实际用法。
 */
public interface Repository<T> {
    void save(T entity);

    void delete(String id);

    Optional<T> findById(String id);

    List<T> findAll();

    int count();
}
