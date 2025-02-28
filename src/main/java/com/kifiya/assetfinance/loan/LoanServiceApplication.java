package com.kifiya.assetfinance.loan;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Main application class for the Loan Service Enables scheduling for tasks like
 * offer expiration
 */
@SpringBootApplication(exclude = {RedisAutoConfiguration.class})
@EnableScheduling
@ComponentScan(basePackages = {"com.kifiya.assetfinance.loan", "com.kifiya.assetfinance.common"})
public class LoanServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(LoanServiceApplication.class, args);
	}

}
