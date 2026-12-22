package com.prototype.aml;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
@ConfigurationPropertiesScan
public class AmlApplication {
    public static void main(String[] args) { SpringApplication.run(AmlApplication.class, args); }

    /** 보고기한을 한국 날짜로 세기 위해 시간대를 고정한다. */
    @Bean
    Clock clock() { return Clock.system(ZoneId.of("Asia/Seoul")); }
}
