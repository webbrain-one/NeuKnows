package com.neuknows.common.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.neuknows.common.entity.ChatSession;

@Repository
public interface ChatSessionRepository extends JpaRepository<ChatSession, String> {

    /**
     * 根据用户ID查找该用户的所有会话，并按更新时间降序排列。
     *
     * @param userId 用户ID
     * @return 该用户的会话列表
     */
    List<ChatSession> findByUserIdOrderByUpdatedAtDesc(Long userId);

    /**
     * 根据会话ID和用户ID查找会话。 用于权限校验，确保用户只能操作自己的会话。
     *
     * @param id 会话ID
     * @param userId 用户ID
     * @return 包含会话实体的Optional对象
     */
    Optional<ChatSession> findByIdAndUserId(String id, Long userId);
}
