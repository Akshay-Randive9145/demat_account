package com.demat.account;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.mongodb.repository.config.EnableMongoRepositories;

@SpringBootApplication
@EnableMongoRepositories(basePackages = "com.demat.account.repository")
public class DematAccountApplication {
    public static void main(String[] args) {
        SpringApplication.run(DematAccountApplication.class, args);
    }
}
