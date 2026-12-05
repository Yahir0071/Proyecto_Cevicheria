package pe.edu.utp.Cevicheria_GP.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@RequiredArgsConstructor
public class WebConfig implements WebMvcConfigurer {

    private final RolInterceptor rolInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(rolInterceptor)
                .addPathPatterns(
                        "/salon/**",
                        "/pedidos/**",
                        "/cocina/**",
                        "/caja/**",
                        "/pagos/**",
                        "/admin/carta/**"
                )
                .excludePathPatterns(
                        "/",
                        "/auth/**",
                        "/css/**",
                        "/js/**",
                        "/images/**",
                        "/error"
                );
    }
}
