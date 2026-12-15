package br.dev.automatizador.config;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class ConfiguracaoGeral implements WebMvcConfigurer {

    private final Propriedades propriedades;

    public ConfiguracaoGeral(Propriedades propriedades) {
        this.propriedades = propriedades;
    }

    @Bean
    Clock relogio() {
        return Clock.systemUTC();
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins(propriedades.origensPermitidas().toArray(String[]::new))
                .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE");
        registry.addMapping("/webhook/**").allowedOrigins("*").allowedMethods("POST");
    }
}
