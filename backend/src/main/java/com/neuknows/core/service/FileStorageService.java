package com.neuknows.core.service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.UUID;

import org.apache.tika.Tika;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import com.neuknows.common.exception.FileUploadException;

import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class FileStorageService {

    private final Path avatarStorageLocation;
    private final Path qnaImageStorageLocation;
    private final String avatarUrlPrefix;
    private final String qnaImageUrlPrefix;
    private final Tika tika;

    // 定义允许的图片MIME类型列表
    private static final List<String> ALLOWED_IMAGE_MIME_TYPES = List.of(
            "image/jpeg",
            "image/png",
            "image/gif",
            "image/webp"
    );

    public FileStorageService(@Value("${app.file.storage.path.avatars}") String avatarStoragePath,
            @Value("${app.file.storage.path.qna-images}") String qnaImageStoragePath,
            @Value("${app.url.base}") String baseUrl) {
        // 初始化头像存储          
        this.avatarStorageLocation = Paths.get(avatarStoragePath).toAbsolutePath().normalize();
        this.avatarUrlPrefix = baseUrl + "/avatars/";
        try {
            Files.createDirectories(this.avatarStorageLocation);
        } catch (IOException | SecurityException ex) {
            log.error("无法创建头像存储目录: {}", this.avatarStorageLocation, ex);
            throw new FileUploadException("无法创建用于存储上传文件的目录。请检查服务器文件系统权限或路径配置。");
        }

        // 初始化拍照问答图片存储
        this.qnaImageStorageLocation = Paths.get(qnaImageStoragePath).toAbsolutePath().normalize();
        this.qnaImageUrlPrefix = baseUrl + "/qna-images/";
        try {
            Files.createDirectories(this.qnaImageStorageLocation);
        } catch (IOException | SecurityException ex) {
            log.error("无法创建拍照问答图片存储目录", ex);
            throw new FileUploadException("初始化存储服务失败：无法创建问答图片目录。");
        }

        this.tika = new Tika();
    }

    /**
     * 存储上传的头像文件，并返回其可访问的URL。
     *
     * @param file 上传的头像文件
     * @param username 用于生成文件名，增加可读性
     * @return 文件的可访问URL
     */
    public String storeAvatar(MultipartFile file, String username) {
        if (file.isEmpty()) {
            throw new FileUploadException("无法存储空文件。");
        }

        validateImageFile(file);

        String originalFilename = StringUtils.cleanPath(file.getOriginalFilename());
        String fileExtension = StringUtils.getFilenameExtension(originalFilename);
        String uniqueFilename = username + "_" + UUID.randomUUID().toString() + "." + fileExtension;

        try {
            if (uniqueFilename.contains("..")) {
                throw new FileUploadException("文件名包含无效路径序列: " + uniqueFilename);
            }

            Path targetLocation = this.avatarStorageLocation.resolve(uniqueFilename);
            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, targetLocation, StandardCopyOption.REPLACE_EXISTING);
            }

            log.info("头像文件存储成功: {}", targetLocation);
            // 返回完整的、可供前端访问的URL
            return this.avatarUrlPrefix + uniqueFilename;
        } catch (IOException ex) {
            log.error("存储文件 {} 失败", uniqueFilename, ex);
            throw new FileUploadException("存储文件 " + uniqueFilename + " 失败，请重试。");
        }
    }

    /**
     * 删除一个头像文件。
     *
     * @param fileUrl 要删除的文件的完整URL
     */
    public void deleteAvatar(String fileUrl) {
        if (fileUrl != null && fileUrl.startsWith(this.avatarUrlPrefix)) {
            deleteFileByUrl(fileUrl);
        }
    }

    /**
     * 存储拍照问答的图片，并返回其可访问的URL。
     *
     * @param file 上传的图片文件
     * @param userId 当前用户的ID，用于创建子目录
     * @return 文件的可访问URL
     */
    public String storeQnaImage(MultipartFile file, Long userId) {
        if (file.isEmpty()) {
            throw new FileUploadException("无法存储空文件。");
        }

        // 文件类型校验逻辑
        validateImageFile(file);

        String originalFilename = StringUtils.cleanPath(file.getOriginalFilename());
        String fileExtension = StringUtils.getFilenameExtension(originalFilename);
        String uniqueFilename = UUID.randomUUID().toString() + "." + fileExtension;

        // 创建用户专属的子目录
        Path userQnaImageDir = this.qnaImageStorageLocation.resolve(String.valueOf(userId));
        try {
            Files.createDirectories(userQnaImageDir);
        } catch (IOException ex) {
            log.error("无法为用户 {} 创建问答图片子目录: {}", userId, userQnaImageDir, ex);
            throw new FileUploadException("创建用户专属存储目录失败。");
        }

        try {
            if (uniqueFilename.contains("..")) {
                throw new FileUploadException("文件名包含无效路径序列: " + uniqueFilename);
            }

            Path targetLocation = userQnaImageDir.resolve(uniqueFilename);
            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, targetLocation, StandardCopyOption.REPLACE_EXISTING);
            }

            log.info("拍照问答图片存储成功: {}", targetLocation);
            // 返回的URL包含了用户ID路径，例如 /qna-images/123/abc.png
            return this.qnaImageUrlPrefix + userId + "/" + uniqueFilename;
        } catch (IOException ex) {
            log.error("存储问答图片 {} 失败", uniqueFilename, ex);
            throw new FileUploadException("存储问答图片失败，请重试。");
        }
    }

    /**
     * 将文件校验逻辑提取为私有方法，以便复用。
     */
    private void validateImageFile(MultipartFile file) {
        try (InputStream inputStream = file.getInputStream()) {
            String detectedType = tika.detect(inputStream);
            if (!ALLOWED_IMAGE_MIME_TYPES.contains(detectedType)) {
                throw new FileUploadException("文件类型不合法，请上传合法的图片文件 (JPG, PNG, GIF, WEBP)。");
            }
        } catch (IOException e) {
            log.error("读取上传文件流失败", e);
            throw new FileUploadException("无法读取文件内容进行校验。");
        }
    }

    /**
     * 一个通用的文件删除方法。 根据文件的公共URL删除对应的物理文件。
     *
     * @param fileUrl 文件的完整公共访问URL
     */
    public void deleteFileByUrl(String fileUrl) {
        if (fileUrl == null || fileUrl.isBlank()) {
            return;
        }

        Path filePathToDelete;
        String filename;

        // 判断URL属于哪个存储区
        if (fileUrl.startsWith(this.avatarUrlPrefix)) {
            filename = fileUrl.substring(this.avatarUrlPrefix.length());
            filePathToDelete = this.avatarStorageLocation.resolve(filename).normalize();
        } else if (fileUrl.startsWith(this.qnaImageUrlPrefix)) {
            // qna-images URL 的结构是 prefix + userId + "/" + filename
            // 我们需要去掉前缀来获取相对路径
            String relativePath = fileUrl.substring(this.qnaImageUrlPrefix.length());
            filePathToDelete = this.qnaImageStorageLocation.resolve(relativePath).normalize();
        } else {
            log.warn("尝试删除一个非本系统管理的URL: {}", fileUrl);
            return;
        }

        try {
            // 安全检查，确保文件在预期的存储目录内
            if (Files.exists(filePathToDelete)
                    && (filePathToDelete.startsWith(this.avatarStorageLocation) || filePathToDelete.startsWith(this.qnaImageStorageLocation))) {
                Files.delete(filePathToDelete);
                log.info("成功删除文件: {}", filePathToDelete);
            } else {
                log.warn("尝试删除的文件不存在或路径不安全: {}", filePathToDelete);
            }
        } catch (IOException e) {
            log.error("删除文件失败，URL: {}", fileUrl, e);
            // 同样，只记录日志，不向上抛异常，避免影响主流程
        }
    }
}
