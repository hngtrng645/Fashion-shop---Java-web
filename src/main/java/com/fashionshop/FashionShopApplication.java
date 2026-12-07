package com.fashionshop;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class FashionShopApplication {
    public static void main(String[] args) {
        SpringApplication.run(FashionShopApplication.class, args);
        System.out.println("========================================");
        System.out.println("  http://localhost:8088");
        System.out.println("========================================");
    }
}
