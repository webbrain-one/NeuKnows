package com.neuknows.common.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.neuknows.common.entity.UserApiKey;

@Repository
public interface UserApiKeyRepository extends JpaRepository<UserApiKey, Long> {

    /**
     * 根据用户ID查找该用户的所有API Key配置
     * @param userId 用户ID
     * @return API Key配置列表
     */
    List<UserApiKey> findByUser_Id(Long userId);

    /**
     * 根据用户ID和提供商名称查找唯一的API Key配置
     * @param userId 用户ID
     * @param providerName 提供商名称
     * @return 包含API Key配置的Optional对象
     */
    Optional<UserApiKey> findByUser_IdAndProviderName(Long userId, String providerName);
}