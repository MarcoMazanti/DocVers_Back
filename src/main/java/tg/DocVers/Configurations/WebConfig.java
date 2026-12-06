package tg.DocVers.Configurations;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {
    @Autowired
    private InterceptorGeneral interceptorGeneral;
    @Autowired
    private InterceptorIntern interceptorIntern;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(interceptorGeneral)
                .addPathPatterns("/**")
                .excludePathPatterns(
                        "/swagger",
                        "/swagger-ui/**",
                        "/api-docs/**",
                        "/v3/api-docs/**",
                        "/api/instituicao/create/matriz"
                ).order(0);
        registry.addInterceptor(interceptorIntern)
                .addPathPatterns("/api/instituicao/create/matriz")
                .order(1);
    }
}
