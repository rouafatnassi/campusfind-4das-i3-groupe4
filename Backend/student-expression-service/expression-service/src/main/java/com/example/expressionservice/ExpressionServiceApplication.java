package com.example.expressionservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableFeignClients
public class ExpressionServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(ExpressionServiceApplication.class, args);
    }

}
