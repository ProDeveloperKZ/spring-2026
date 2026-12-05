package kz.kbtu.tasktracker.common;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class ClockConfig {

    public static final ZoneId ALMATY = ZoneId.of("Asia/Almaty");

    @Bean
    Clock clock() {
        return Clock.system(ALMATY);
    }
}

