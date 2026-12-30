package com.campusconnect.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        registry.addViewController("/").setViewName("forward:/index.html");
        registry.addViewController("/about").setViewName("forward:/about.html");
        registry.addViewController("/features").setViewName("forward:/features.html");
        registry.addViewController("/contact").setViewName("forward:/contact.html");
        registry.addViewController("/login").setViewName("forward:/login.html");
        registry.addViewController("/faculty-login").setViewName("forward:/faculty-login.html");
        registry.addViewController("/register").setViewName("forward:/register.html");
        registry.addViewController("/forgot-password").setViewName("forward:/forgot-password.html");
        registry.addViewController("/privacy").setViewName("forward:/privacy.html");
        registry.addViewController("/terms").setViewName("forward:/terms.html");
        registry.addViewController("/student").setViewName("forward:/student/dashboard.html");
        registry.addViewController("/student/").setViewName("forward:/student/dashboard.html");
        registry.addViewController("/faculty").setViewName("forward:/faculty/dashboard.html");
        registry.addViewController("/faculty/").setViewName("forward:/faculty/dashboard.html");
        registry.addViewController("/admin").setViewName("forward:/admin/dashboard.html");
        registry.addViewController("/admin/").setViewName("forward:/admin/dashboard.html");
    }
}
