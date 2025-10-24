package com.neuknows.common.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.neuknows.common.entity.Role;

/**
 * 角色实体的仓库接口
 * 继承 JpaRepository 来获得所有基本的 CRUD 操作
 */
@Repository // 标记这是一个Spring管理的仓库Bean
public interface RoleRepository extends JpaRepository<Role, Long> {

    /**
     * 根据角色名称查询角色信息。
     * Spring Data JPA 会根据方法名自动生成SQL查询。
     * @param roleName 角色名称 (例如 "ROLE_STUDENT")
     * @return 包含角色的 Optional 对象，如果不存在则为空
     */
    Optional<Role> findByRoleName(String roleName);
}