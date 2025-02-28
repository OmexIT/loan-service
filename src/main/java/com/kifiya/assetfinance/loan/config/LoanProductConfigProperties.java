package com.kifiya.assetfinance.loan.config;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import com.kifiya.assetfinance.loan.dto.product.LoanProduct;

/**
 * Configuration properties for loan products
 */
@Setter
@Getter
@Component
@ConfigurationProperties(prefix = "loan.products")
public class LoanProductConfigProperties {

	private Map<UUID, LoanProduct> products = new HashMap<>();

	/**
	 * Gets a loan product by ID
	 *
	 * @param productId
	 *            The product ID
	 * @return The loan product, or null if not found
	 */
	public LoanProduct getProductById(UUID productId) {
		return products.get(productId);
	}
}
