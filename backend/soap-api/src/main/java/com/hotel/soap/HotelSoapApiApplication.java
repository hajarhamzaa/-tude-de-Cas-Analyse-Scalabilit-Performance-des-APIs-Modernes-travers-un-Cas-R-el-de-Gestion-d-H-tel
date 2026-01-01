package com.hotel.soap;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.transaction.annotation.EnableTransactionManagement;

@SpringBootApplication(scanBasePackages = {"com.hotel.soap", "com.hotel.shared"})
@EnableJpaRepositories(basePackages = {"com.hotel.shared.repository"})
@EnableTransactionManagement
@EnableCaching
public class HotelSoapApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(HotelSoapApiApplication.class, args);
    }
}
