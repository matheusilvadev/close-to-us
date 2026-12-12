package astr.api.config;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ApiSecurityHeadersConfig {

    @Bean
    public FilterRegistrationBean<ApiSecurityHeadersFilter> apiSecurityHeadersFilter() {
        FilterRegistrationBean<ApiSecurityHeadersFilter> registration = new FilterRegistrationBean<>();
        registration.setFilter(new ApiSecurityHeadersFilter());
        registration.addUrlPatterns("/api", "/api/*");
        return registration;
    }
}
