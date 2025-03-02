package com.kifiya.assetfinance.loan.service.impl;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.kifiya.assetfinance.loan.config.LoanProductConfigProperties;
import com.kifiya.assetfinance.loan.dto.CustomerProfileDto;
import com.kifiya.assetfinance.loan.dto.EligibilityCheckResult;
import com.kifiya.assetfinance.loan.dto.EligibilityResultDto;
import com.kifiya.assetfinance.loan.dto.LoanApplicationDto;
import com.kifiya.assetfinance.loan.dto.LoanApplicationMapper;
import com.kifiya.assetfinance.loan.dto.product.LoanProduct;
import com.kifiya.assetfinance.loan.service.LoanEligibilityService;
import com.kifiya.assetfinance.loan.service.eligibility.EligibilityRuleEngine;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Implementation of the loan eligibility service using a rule-based engine
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LoanEligibilityServiceImpl implements LoanEligibilityService {

	private final LoanProductConfigProperties loanProductConfig;
	private final EligibilityRuleEngine ruleEngine;
	private final LoanApplicationMapper applicationMapper;

	@Override
	public boolean checkEligibility(LoanApplicationDto application, LoanProduct product) {
		log.debug("Checking eligibility for loan application, customer: {}, product: {}",
				application.getCustomerId(), product.getProductId());

		// Convert LoanApplicationDto to CustomerProfileDto
		CustomerProfileDto customerProfile = applicationMapper.toCustomerProfile(application);

		// Delegate to rule engine
		return ruleEngine.isEligible(customerProfile, product);
	}

	@Override
	public boolean checkEligibility(CustomerProfileDto profile, LoanProduct product) {
		log.debug("Checking eligibility for customer: {}, product: {}", profile.getCustomerId(),
				product.getProductId());

		// Delegate to rule engine
		return ruleEngine.isEligible(profile, product);
	}

	@Override
	public Map<UUID, Boolean> checkEligibilityForAllProducts(CustomerProfileDto profile) {
		log.debug("Checking eligibility for all products for customer: {}", profile.getCustomerId());

		Map<UUID, Boolean> results = new HashMap<>();

		// Get all products from configuration
		Map<UUID, LoanProduct> products = loanProductConfig.getProducts();

		// Check eligibility for each product
		for (Map.Entry<UUID, LoanProduct> entry : products.entrySet()) {
			UUID productId = entry.getKey();
			LoanProduct product = entry.getValue();

			// Skip inactive products
			if (!product.isActive()) {
				continue;
			}

			boolean isEligible = ruleEngine.isEligible(profile, product);
			results.put(productId, isEligible);
		}

		return results;
	}

	@Override
	public EligibilityResultDto checkEligibilityWithReasons(CustomerProfileDto profile, UUID productId) {
		log.debug("Checking eligibility with reasons for customer: {}, product: {}", profile.getCustomerId(),
				productId);

		// Get product from configuration
		LoanProduct product = loanProductConfig.getProductById(productId);
		if (product == null) {
			throw new IllegalArgumentException("Product not found with ID: " + productId);
		}

		// Evaluate all rules
		List<EligibilityCheckResult> ruleResults = ruleEngine.evaluateAllRules(profile, product);

		// Create result object
		EligibilityResultDto result = EligibilityResultDto.builder()
				.productId(productId)
				.productName(product.getName())
				.eligible(ruleResults.stream().allMatch(EligibilityCheckResult::isPassed))
				.build();

		// Add all rule results
		for (EligibilityCheckResult ruleResult : ruleResults) {
			result.addCheckResult(
					ruleResult.getRuleName(),
					ruleResult.isPassed(),
					ruleResult.getFailureReason(),
					ruleResult.getExpectedValue(),
					ruleResult.getActualValue());
		}

		return result;
	}
}
