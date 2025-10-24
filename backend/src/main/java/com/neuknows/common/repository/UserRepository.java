package com.neuknows.common.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.neuknows.common.entity.User;

/**
 * 用户实体的仓库接口
 */
@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    /**
     * 根据用户名查找用户。
     * 这是 Spring Security 进行用户认证时需要用到的核心方法。
     * @param username 用户名
     * @return 包含用户的 Optional 对象
     */
    Optional<User> findByUsername(String username);

    /**
     * 根据邮箱查找用户。
     * @param email 邮箱地址
     * @return 包含用户的 Optional 对象
     */
    Optional<User> findByEmail(String email);

    /**
     * 检查指定的用户名是否已存在。
     * 用于注册时验证用户名唯一性，比 findByUsername 更高效。
     * @param username 用户名
     * @return 如果存在返回 true，否则返回 false
     */
    boolean existsByUsername(String username);

    /**
     * 检查指定的邮箱是否已存在。
     * 用于注册时验证邮箱唯一性。
     * @param email 邮箱地址
     * @return 如果存在返回 true，否则返回 false
     */
    boolean existsByEmail(String email);
}