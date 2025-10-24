package com.neuknows.common.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    // 从 application.properties 注入头像存储的物理路径
    @Value("${app.file.storage.path.avatars:./uploads/avatars/}")
    private String avatarStoragePath;

    // 注入拍照问答图片的存储物理路径
    @Value("${app.file.storage.path.qna-images:./uploads/qna-images/}")
    private String qnaImageStoragePath;

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        // 【重要】这是我们的全局CORS策略
        registry.addMapping("/**")
                .allowedOrigins(
                        "http://localhost:3000", // 允许本地开发环境的前端访问 (通常是 Vue/React 的默认端口)
                        "http://localhost:8081", // 也可以是其他端口
                        "http://localhost:5173",
                        "http://172.22.21.219:3000"
                // "https://www.neu-knows.com" // 【未来】部署上线后，在这里添加生产环境的前端域名
                )
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS") // 允许所有我们需要的HTTP方法
                .allowedHeaders("*") // 允许所有请求头
                .allowCredentials(true) // 【关键】允许浏览器发送凭证（如Cookies或Authorization头），我们的JWT认证必须依赖此项
                .maxAge(3600); // 预检请求（preflight request）的缓存时间，单位为秒
    }

    /**
     * 配置静态资源处理器
     *
     * @param registry a
     *                 {@link org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry}
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 映射 /avatars/** URL 到本地文件系统
        // 例如，访问 /avatars/user1_abc.png 会映射到 file:./uploads/avatars/user1_abc.png
        registry.addResourceHandler("/avatars/**")
                .addResourceLocations("file:" + avatarStoragePath);

        // 【新增】映射 /qna-images/** URL 到本地文件系统
        registry.addResourceHandler("/qna-images/**")
                .addResourceLocations("file:" + qnaImageStoragePath);

        // Spring Boot 默认会映射 classpath:/static/ 目录，
        // 所以我们的默认头像放在 resources/static/avatars/default-avatar.png
        // 就可以通过 /avatars/default-avatar.png 访问到。
        // 为了确保一致性，我们也可以显式配置一下。
        registry.addResourceHandler("/static/**")
                .addResourceLocations("classpath:/static/");
    }
}
