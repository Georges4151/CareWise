package com.eldercare.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Paths;

/**
 * Spring MVC 配置：本地上传文件静态资源映射。
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    private final String uploadPath;
    private final String uploadUrlPrefix;

    public WebMvcConfig(@Value("${ec.upload.path:./uploads}") String uploadPath,
                        @Value("${ec.upload.url-prefix:/uploads}") String uploadUrlPrefix) {
        this.uploadPath = uploadPath;
        this.uploadUrlPrefix = uploadUrlPrefix;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String absolutePath = Paths.get(uploadPath).toAbsolutePath().normalize().toString().replace("\\", "/");
        if (!absolutePath.endsWith("/")) {
            absolutePath = absolutePath + "/";
        }
        registry.addResourceHandler(uploadUrlPrefix + "/**")
                .addResourceLocations("file:" + absolutePath);
    }
}
