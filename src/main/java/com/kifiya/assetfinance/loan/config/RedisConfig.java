package com.kifiya.assetfinance.loan.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.kifiya.assetfinance.loan.model.LoanOffer;

/**
 * Redis configuration for the loan service
 */
@Configuration
@ConditionalOnProperty(name = "spring.data.redis.enabled", havingValue = "true", matchIfMissing = true)
public class RedisConfig {

	/**
	 * Creates a Redis template for LoanOffer objects
	 * 
	 * @param connectionFactory
	 *            The Redis connection factory
	 * @return A configured RedisTemplate
	 */
	@Bean
	public RedisTemplate<String, LoanOffer> loanOfferRedisTemplate(RedisConnectionFactory connectionFactory) {
		RedisTemplate<String, LoanOffer> template = new RedisTemplate<>();
		template.setConnectionFactory(connectionFactory);

		// Configure key serializer
		template.setKeySerializer(new StringRedisSerializer());

		// Configure value serializer with Jackson2JsonRedisSerializer
		ObjectMapper objectMapper = new ObjectMapper();
		objectMapper.registerModule(new JavaTimeModule()); // For LocalDate serialization

		Jackson2JsonRedisSerializer<LoanOffer> serializer = new Jackson2JsonRedisSerializer<>(objectMapper,
				LoanOffer.class);
		template.setValueSerializer(serializer);

		return template;
	}
}
