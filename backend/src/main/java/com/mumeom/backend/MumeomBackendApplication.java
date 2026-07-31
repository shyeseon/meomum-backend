package com.mumeom.backend;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@MapperScan("com.mumeom.backend.domain.*.mapper")
@EnableScheduling
public class MumeomBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(MumeomBackendApplication.class, args);
    }
}
