package com.hotel.rest;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.transaction.annotation.EnableTransactionManagement;

@SpringBootApplication(scanBasePackages = {"com.hotel.rest", "com.hotel.shared"})
@EnableJpaRepositories(basePackages = {"com.hotel.shared.repository"})
@EnableTransactionManagement
@EnableCaching
public class HotelRestApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(HotelRestApiApplication.class, args);
    }
}
