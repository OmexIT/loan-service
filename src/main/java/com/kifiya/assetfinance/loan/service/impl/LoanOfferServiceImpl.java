package com.kifiya.assetfinance.loan.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.kifiya.assetfinance.common.enums.ErrorCode;
import com.kifiya.assetfinance.common.exception.ResourceNotFoundException;
import com.kifiya.assetfinance.loan.config.LoanProductConfigProperties;
import com.kifiya.assetfinance.loan.dto.CustomerProfileDto;
import com.kifiya.assetfinance.loan.dto.EligibilityResultDto;
import com.kifiya.assetfinance.loan.dto.LoanApplicationDto;
import com.kifiya.assetfinance.loan.dto.LoanDetailsDto;
import com.kifiya.assetfinance.loan.dto.LoanOfferCalculationResult;
import com.kifiya.assetfinance.loan.dto.LoanOfferDto;
import com.kifiya.assetfinance.loan.dto.OfferAcceptanceDto;
import com.kifiya.assetfinance.loan.dto.OfferParameters;
import com.kifiya.assetfinance.loan.dto.product.LoanProduct;
import com.kifiya.assetfinance.loan.enums.OfferInvalidationReason;
import com.kifiya.assetfinance.loan.enums.OfferStatus;
import com.kifiya.assetfinance.loan.exception.LoanProcessingException;
import com.kifiya.assetfinance.loan.model.LoanOffer;
import com.kifiya.assetfinance.loan.repository.LoanOfferRepository;
import com.kifiya.assetfinance.loan.service.LoanEligibilityService;
import com.kifiya.assetfinance.loan.service.LoanOfferService;
import com.kifiya.assetfinance.loan.service.LoanService;
import com.kifiya.assetfinance.loan.service.RepaymentCalculationStrategy;

import com.kifiya.assetfinance.loan.config.LoanOfferConfigProperties;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Implementation of the loan offer service
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LoanOfferServiceImpl implements LoanOfferService {

	private final LoanOfferRepository offerRepository;
	private final LoanEligibilityService eligibilityService;
	private final LoanProductConfigProperties loanProductConfig;
	private final LoanOfferConfigProperties loanOfferConfig;
	private final LoanService loanService;
	private final Map<String, RepaymentCalculationStrategy> calculationStrategies;

	@Override
	public List<LoanOfferDto> generateOffersForCustomer(CustomerProfileDto customerProfile) {
		log.debug("Generating offers for customer: {}", customerProfile.getCustomerId());

		// Check if customer already has maximum number of active offers
		List<LoanOffer> activeOffers = offerRepository.findByCustomerIdAndStatus(customerProfile.getCustomerId(),
				OfferStatus.ACTIVE);

		if (activeOffers.size() >= loanOfferConfig.getMaxActiveOffers()) {
			throw new LoanProcessingException(
					"Customer already has maximum number of active offers (%d). Please accept or reject existing offers before requesting new ones."
							.formatted(loanOfferConfig.getMaxActiveOffers()),
					ErrorCode.MAX_ACTIVE_OFFERS_EXCEEDED);
		}

		// Check eligibility for all products
		Map<UUID, Boolean> eligibilityResults = eligibilityService.checkEligibilityForAllProducts(customerProfile);

		// Log ineligibility reasons for products that customer is not eligible for
		eligibilityResults.entrySet().stream().filter(entry -> !entry.getValue()) // Only ineligible products
				.forEach(entry -> {
					UUID productId = entry.getKey();
					LoanProduct product = loanProductConfig.getProductById(productId);

					if (product != null) {
						// Get detailed eligibility results with reasons
						EligibilityResultDto eligibilityResult = eligibilityService
								.checkEligibilityWithReasons(customerProfile, productId);

						// Log the ineligibility reasons
						log.info("Customer {} is not eligible for product {} ({}). Reasons:",
								customerProfile.getCustomerId(), productId, product.getName());

						eligibilityResult.getCheckResults().stream().filter(check -> !check.isPassed())
								.forEach(check -> log.info("  - {}: Required: {}, Actual: {}, Reason: {}",
										check.getCheckName(), check.getRequiredValue(), check.getActualValue(),
										check.getReason()));
					}
				});

		// Generate offers for eligible products
		List<LoanOffer> offers = eligibilityResults.entrySet().stream().filter(Map.Entry::getValue) // Only eligible
																									// products
				.map(entry -> {
					UUID productId = entry.getKey();
					LoanProduct product = loanProductConfig.getProductById(productId);

					// Skip if product not found or not active
					if (product == null || !product.isActive()) {
						return null;
					}

					// Get appropriate calculation strategy
					RepaymentCalculationStrategy strategy = getCalculationStrategy(product);

					// Calculate offer
					OfferParameters params = OfferParameters.builder()
							.requestedAmount(customerProfile.getRequestedAmount())
							.preferredTerm(customerProfile.getPreferredTerm())
							.preferredFrequency(customerProfile.getPreferredPaymentFrequency()).build();

					LoanOfferCalculationResult result = strategy.calculateOffer(customerProfile, product, params);

					// Create and save offer
					LoanOffer offer = createOfferFromCalculation(customerProfile.getCustomerId(), product, result);
					offerRepository.save(offer);

					return offer;
				}).filter(Objects::nonNull).toList();

		// Convert to DTOs
		return offers.stream().map(this::convertToDto).toList();
	}

	@Override
	public List<LoanOfferDto> getActiveOffersForCustomer(UUID customerId) {
		log.debug("Getting active offers for customer: {}", customerId);

		List<LoanOffer> activeOffers = offerRepository.findByCustomerIdAndStatus(customerId, OfferStatus.ACTIVE);
		return activeOffers.stream().map(this::convertToDto).toList();
	}

	@Override
	public LoanDetailsDto acceptOffer(UUID customerId, UUID offerId, OfferAcceptanceDto acceptanceDetails) {
		log.debug("Accepting offer: {} for customer: {}", offerId, customerId);

		// Find the offer
		LoanOffer offer = offerRepository.findById(offerId)
				.orElseThrow(() -> new ResourceNotFoundException("Offer not found with ID: " + offerId));

		// Validate customer
		if (!offer.getCustomerId().equals(customerId)) {
			throw new LoanProcessingException("Offer does not belong to this customer", ErrorCode.UNAUTHORIZED);
		}

		// Validate offer status
		if (offer.getStatus() != OfferStatus.ACTIVE) {
			throw new LoanProcessingException("Offer is no longer active", ErrorCode.INVALID_LOAN_STATUS);
		}

		// Convert offer to loan application
		LoanApplicationDto application = LoanApplicationDto.builder().customerId(customerId)
				.productId(offer.getProductId()).principalAmount(offer.getPrincipalAmount())
				.termInDays(calculateTermInDays(offer.getNumberOfInstallments(), offer.getPaymentFrequency()))
				.preferredDisbursementDate(acceptanceDetails.getPreferredDisbursementDate())
				// Copy eligibility information from the customer profile
				.age(null) // These would come from a customer service in a real annotation
				.creditScore(null).monthlyIncome(null).employmentStatus(null).customerTags(null)
				// Set flag to indicate this application is from an offer acceptance
				.fromOfferAcceptance(true).build();

		// Invalidate all offers for this customer
		invalidateOffers(customerId, OfferInvalidationReason.OFFER_SELECTED);

		// Create the loan
		return loanService.applyForLoan(application);
	}

	@Override
	public void invalidateOffers(UUID customerId, OfferInvalidationReason reason) {
		log.debug("Invalidating offers for customer: {} with reason: {}", customerId, reason);

		List<LoanOffer> activeOffers = offerRepository.findByCustomerIdAndStatus(customerId, OfferStatus.ACTIVE);

		for (LoanOffer offer : activeOffers) {
			OfferStatus newStatus;
			switch (reason) {
				case OFFER_SELECTED :
					newStatus = OfferStatus.SELECTED;
					break;
				case CUSTOMER_REJECTED :
					newStatus = OfferStatus.REJECTED;
					break;
				case EXPIRED, PRODUCT_UNAVAILABLE :
				default :
					newStatus = OfferStatus.EXPIRED;
					break;
			}

			offer.setStatus(newStatus);
			offerRepository.save(offer);
		}
	}

	// Helper methods

	/**
	 * Get the appropriate calculation strategy for a product
	 */
	private RepaymentCalculationStrategy getCalculationStrategy(LoanProduct product) {
		String strategyKey = product.getAmortizationMethod().name().toLowerCase();
		return calculationStrategies.getOrDefault(strategyKey, calculationStrategies.get("equalInstallments")); // Default
																												// strategy
	}

	/**
	 * Create a loan offer from calculation result
	 */
	private LoanOffer createOfferFromCalculation(UUID customerId, LoanProduct product,
			LoanOfferCalculationResult result) {
		return LoanOffer.builder().id(UUID.randomUUID()).customerId(customerId).productId(product.getProductId())
				.productName(product.getName()).productDescription(product.getDescription())
				.paymentFrequency(result.getPaymentFrequency()).numberOfInstallments(result.getNumberOfInstallments())
				.totalCost(result.getTotalCost()).repaymentAmount(result.getRepaymentAmount())
				.serviceFee(formatPercentage(result.getServiceFeePercentage()))
				.interestRate(formatPercentage(result.getInterestRatePercentage()))
				.paymentStartDate(result.getPaymentStartDate()).principalAmount(result.getPrincipalAmount())
				.totalInterest(result.getTotalInterest()).totalFees(result.getTotalFees())
				.expiryDate(LocalDate.now().plusDays(1)) // 24 hours validity
				.status(OfferStatus.ACTIVE).build();
	}

	/**
	 * Convert a loan offer to DTO
	 */
	private LoanOfferDto convertToDto(LoanOffer offer) {
		return LoanOfferDto.builder().offerId(offer.getId()).productId(offer.getProductId())
				.planName(offer.getProductName()) // Using product name as plan name
				.paymentFrequency(offer.getPaymentFrequency()).numberOfInstallments(offer.getNumberOfInstallments())
				.totalCost(offer.getTotalCost()).repaymentAmount(offer.getRepaymentAmount())
				.serviceFee(offer.getServiceFee()).interestRate(offer.getInterestRate())
				.paymentStartDate(offer.getPaymentStartDate()).expiryDate(offer.getExpiryDate())
				.totalInterest(offer.getTotalInterest()).totalFees(offer.getTotalFees())
				.principalAmount(offer.getPrincipalAmount()).productDescription(offer.getProductDescription()).build();
	}

	/**
	 * Format a percentage value
	 */
	private String formatPercentage(BigDecimal percentage) {
		return percentage.setScale(2, RoundingMode.HALF_UP) + "%";
	}

	/**
	 * Calculate term in days based on number of installments and frequency
	 */
	private int calculateTermInDays(int numberOfInstallments, String frequency) {
		int daysPerInstallment = switch (frequency.toUpperCase()) {
			case "DAILY" -> 1;
			case "WEEKLY" -> 7;
			case "BIWEEKLY" -> 14;
			case "MONTHLY" -> 30;
			case "QUARTERLY" -> 90;
			default -> 30; // Default to monthly
		};

		// Ensure the term is within the valid range (1-365 days)
		int termInDays = numberOfInstallments * daysPerInstallment;
		return Math.min(termInDays, 365); // Cap at 365 days
	}
}
