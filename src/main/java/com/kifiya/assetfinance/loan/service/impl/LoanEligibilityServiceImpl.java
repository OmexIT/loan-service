package com.kifiya.assetfinance.loan.service.impl;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.kifiya.assetfinance.loan.config.LoanProductConfigProperties;
import com.kifiya.assetfinance.loan.dto.CustomerProfileDto;
import com.kifiya.assetfinance.loan.dto.EligibilityResultDto;
import com.kifiya.assetfinance.loan.dto.LoanApplicationDto;
import com.kifiya.assetfinance.loan.dto.product.LoanProduct;
import com.kifiya.assetfinance.loan.service.LoanEligibilityService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Implementation of the loan eligibility service
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LoanEligibilityServiceImpl implements LoanEligibilityService {

	private final LoanProductConfigProperties loanProductConfig;

	@Override
	public boolean checkEligibility(LoanApplicationDto application, LoanProduct product) {
		// Check age eligibility
		if (product.getMinimumAge() != null
				&& (application.getAge() == null || application.getAge() < product.getMinimumAge())) {
			return false;
		}

		if (product.getMaximumAge() != null
				&& (application.getAge() == null || application.getAge() > product.getMaximumAge())) {
			return false;
		}

		// Check credit score
		if (product.getMinimumCreditScore() != null && (application.getCreditScore() == null
				|| application.getCreditScore() < product.getMinimumCreditScore())) {
			return false;
		}

		// Check monthly income
		if (product.getMinimumMonthlyIncome() != null && (application.getMonthlyIncome() == null
				|| application.getMonthlyIncome().compareTo(product.getMinimumMonthlyIncome()) < 0)) {
			return false;
		}

		// Check employment status
		if (product.getEligibleEmploymentStatuses() != null && !product.getEligibleEmploymentStatuses().isEmpty()
				&& (application.getEmploymentStatus() == null
						|| !product.getEligibleEmploymentStatuses().contains(application.getEmploymentStatus()))) {
			return false;
		}

		// Check eligibility tags
		if (product.getEligibilityTags() != null && !product.getEligibilityTags().isEmpty()) {

			Set<String> customerTags = application.getCustomerTags();

			// If customer has no tags or none of the required tags, they're not eligible
			if (customerTags == null || customerTags.isEmpty()
					|| customerTags.stream().noneMatch(product.getEligibilityTags()::contains)) {
				return false;
			}
		}

		// All eligibility checks passed
		return true;
	}

	@Override
	public boolean checkEligibility(CustomerProfileDto profile, LoanProduct product) {
		log.debug("Checking eligibility for customer: {}, product: {}", profile.getCustomerId(),
				product.getProductId());

		// Check age eligibility
		if (product.getMinimumAge() != null
				&& (profile.getAge() == null || profile.getAge() < product.getMinimumAge())) {
			return false;
		}

		if (product.getMaximumAge() != null
				&& (profile.getAge() == null || profile.getAge() > product.getMaximumAge())) {
			return false;
		}

		// Check credit score
		if (product.getMinimumCreditScore() != null
				&& (profile.getCreditScore() == null || profile.getCreditScore() < product.getMinimumCreditScore())) {
			return false;
		}

		// Check monthly income
		if (product.getMinimumMonthlyIncome() != null && (profile.getMonthlyIncome() == null
				|| profile.getMonthlyIncome().compareTo(product.getMinimumMonthlyIncome()) < 0)) {
			return false;
		}

		// Check employment status
		if (product.getEligibleEmploymentStatuses() != null && !product.getEligibleEmploymentStatuses().isEmpty()
				&& (profile.getEmploymentStatus() == null
						|| !product.getEligibleEmploymentStatuses().contains(profile.getEmploymentStatus()))) {
			return false;
		}

		// Check eligibility tags
		if (product.getEligibilityTags() != null && !product.getEligibilityTags().isEmpty()) {
			Set<String> customerTags = profile.getCustomerTags();

			// If customer has no tags or none of the required tags, they're not eligible
			if (customerTags == null || customerTags.isEmpty()
					|| customerTags.stream().noneMatch(product.getEligibilityTags()::contains)) {
				return false;
			}
		}

		// All eligibility checks passed
		return true;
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

			boolean isEligible = checkEligibility(profile, product);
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

		// Create result object
		EligibilityResultDto result = EligibilityResultDto.builder().productId(productId).productName(product.getName())
				.eligible(true) // Will be set to false if any check fails
				.build();

		// Check age eligibility
		if (product.getMinimumAge() != null) {
			boolean passed = profile.getAge() != null && profile.getAge() >= product.getMinimumAge();
			result.addCheckResult("Minimum Age", passed,
					passed ? null : "Customer age is below the minimum required age",
					product.getMinimumAge().toString(),
					profile.getAge() != null ? profile.getAge().toString() : "Not provided");

			if (!passed) {
				result.setEligible(false);
			}
		}

		if (product.getMaximumAge() != null) {
			boolean passed = profile.getAge() != null && profile.getAge() <= product.getMaximumAge();
			result.addCheckResult("Maximum Age", passed,
					passed ? null : "Customer age is above the maximum allowed age", product.getMaximumAge().toString(),
					profile.getAge() != null ? profile.getAge().toString() : "Not provided");

			if (!passed) {
				result.setEligible(false);
			}
		}

		// Check credit score
		if (product.getMinimumCreditScore() != null) {
			boolean passed = profile.getCreditScore() != null
					&& profile.getCreditScore() >= product.getMinimumCreditScore();
			result.addCheckResult("Credit Score", passed,
					passed ? null : "Customer credit score is below the minimum required score",
					product.getMinimumCreditScore().toString(),
					profile.getCreditScore() != null ? profile.getCreditScore().toString() : "Not provided");

			if (!passed) {
				result.setEligible(false);
			}
		}

		// Check monthly income
		if (product.getMinimumMonthlyIncome() != null) {
			boolean passed = profile.getMonthlyIncome() != null
					&& profile.getMonthlyIncome().compareTo(product.getMinimumMonthlyIncome()) >= 0;
			result.addCheckResult("Monthly Income", passed,
					passed ? null : "Customer monthly income is below the minimum required income",
					product.getMinimumMonthlyIncome().toString(),
					profile.getMonthlyIncome() != null ? profile.getMonthlyIncome().toString() : "Not provided");

			if (!passed) {
				result.setEligible(false);
			}
		}

		// Check employment status
		if (product.getEligibleEmploymentStatuses() != null && !product.getEligibleEmploymentStatuses().isEmpty()) {
			boolean passed = profile.getEmploymentStatus() != null
					&& product.getEligibleEmploymentStatuses().contains(profile.getEmploymentStatus());
			result.addCheckResult("Employment Status", passed,
					passed ? null : "Customer employment status is not eligible for this product",
					product.getEligibleEmploymentStatuses().toString(),
					profile.getEmploymentStatus() != null ? profile.getEmploymentStatus().toString() : "Not provided");

			if (!passed) {
				result.setEligible(false);
			}
		}

		// Check eligibility tags
		if (product.getEligibilityTags() != null && !product.getEligibilityTags().isEmpty()) {
			Set<String> customerTags = profile.getCustomerTags();
			boolean passed = customerTags != null && !customerTags.isEmpty()
					&& customerTags.stream().anyMatch(product.getEligibilityTags()::contains);

			result.addCheckResult("Eligibility Tags", passed,
					passed ? null : "Customer does not have any of the required eligibility tags",
					product.getEligibilityTags().toString(),
					customerTags != null ? customerTags.toString() : "Not provided");

			if (!passed) {
				result.setEligible(false);
			}
		}

		return result;
	}
}
