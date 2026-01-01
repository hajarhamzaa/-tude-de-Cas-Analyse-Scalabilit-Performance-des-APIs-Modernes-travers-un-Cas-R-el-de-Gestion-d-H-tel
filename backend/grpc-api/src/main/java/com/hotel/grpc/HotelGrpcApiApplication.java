package com.hotel.grpc;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.transaction.annotation.EnableTransactionManagement;

@SpringBootApplication(scanBasePackages = {"com.hotel.grpc", "com.hotel.shared"})
@EnableJpaRepositories(basePackages = {"com.hotel.shared.repository"})
@EnableTransactionManagement
@EnableCaching
public class HotelGrpcApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(HotelGrpcApiApplication.class, args);
    }
}
