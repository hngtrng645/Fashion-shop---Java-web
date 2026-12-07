package com.fashionshop.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {
    private final ManagementAccessInterceptor managementAccessInterceptor;
    private final StorefrontAccessInterceptor storefrontAccessInterceptor;

    public WebConfig(ManagementAccessInterceptor managementAccessInterceptor,
                     StorefrontAccessInterceptor storefrontAccessInterceptor) {
        this.managementAccessInterceptor = managementAccessInterceptor;
        this.storefrontAccessInterceptor = storefrontAccessInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(managementAccessInterceptor)
                .addPathPatterns("/admin", "/admin/**", "/seller", "/seller/**");
        registry.addInterceptor(storefrontAccessInterceptor).addPathPatterns("/**")
                .excludePathPatterns("/admin", "/admin/**", "/seller", "/seller/**", "/login", "/register", "/logout", "/error");
    }
}
