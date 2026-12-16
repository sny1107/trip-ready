package com.tripready.global.config;

import com.tripready.global.common.ProfileImageStore;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** 업로드한 프로필 사진을 /uploads/profile/파일명 주소로 볼 수 있게 연결합니다. */
@Configuration
@RequiredArgsConstructor
public class WebConfig implements WebMvcConfigurer {

    private final ProfileImageStore profileImageStore;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String location = profileImageStore.getBaseDir().toUri().toString();
        if (!location.endsWith("/")) {
            location += "/";
        }
        registry.addResourceHandler(ProfileImageStore.URL_PREFIX + "**")
                .addResourceLocations(location);
    }
}
