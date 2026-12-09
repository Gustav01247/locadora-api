package br.edu.uea.locadora.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

@Configuration
public class AppConfig {

    public static final ZoneId ZONE_MANAUS = ZoneId.of("America/Manaus");

    @Bean
    public Clock clock() {
        return Clock.system(ZONE_MANAUS);
    }
}
