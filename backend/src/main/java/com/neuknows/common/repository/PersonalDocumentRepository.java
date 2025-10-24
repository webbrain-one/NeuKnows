package com.neuknows.common.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import com.neuknows.common.entity.PersonalDocument;

@Repository
public interface PersonalDocumentRepository extends JpaRepository<PersonalDocument, Long>, JpaSpecificationExecutor<PersonalDocument>  {

    /**
     * 根据用户ID分页查找该用户的所有个人文档。
     * Spring Data JPA 会根据方法名自动生成查询。
     *
     * @param userId   用户ID
     * @param pageable 分页信息
     * @return 分页后的个人文档列表
     */
    Page<PersonalDocument> findByUserId(Long userId, Pageable pageable);

    /**
     * 根据文档ID和用户ID查找文档。
     * 这是进行权限校验的关键查询，确保用户只能操作自己的文档。
     *
     * @param docId  文档ID
     * @param userId 用户ID
     * @return 包含个人文档的Optional对象，如果文档不属于该用户则为空
     */
    Optional<PersonalDocument> findByIdAndUserId(Long docId, Long userId);
}