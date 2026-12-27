package com.shopnest.api.admin;

import java.nio.file.Path;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class MediaWebConfiguration implements WebMvcConfigurer {

    private final String mediaDirectory;

    public MediaWebConfiguration(@Value("${shopnest.media.directory:uploads}") String mediaDirectory) {
        this.mediaDirectory = Path.of(mediaDirectory).toAbsolutePath().normalize().toUri().toString();
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations(mediaDirectory.endsWith("/") ? mediaDirectory : mediaDirectory + "/");
    }
}
