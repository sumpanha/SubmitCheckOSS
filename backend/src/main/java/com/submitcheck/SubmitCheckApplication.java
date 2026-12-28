package com.submitcheck;

import com.submitcheck.config.SubmitCheckProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(SubmitCheckProperties.class)
public class SubmitCheckApplication {

    public static void main(String[] args) {
        SpringApplication.run(SubmitCheckApplication.class, args);
    }
}
