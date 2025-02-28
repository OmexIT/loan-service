package com.kifiya.assetfinance.loan.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.kifiya.assetfinance.common.enums.ErrorCode;
import com.kifiya.assetfinance.loan.config.LoanOfferConfigProperties;
import com.kifiya.assetfinance.loan.config.LoanProductConfigProperties;
import com.kifiya.assetfinance.loan.exception.LoanProcessingException;
import com.kifiya.assetfinance.loan.dto.CustomerProfileDto;
import com.kifiya.assetfinance.loan.dto.LoanApplicationDto;
import com.kifiya.assetfinance.loan.dto.LoanDetailsDto;
import com.kifiya.assetfinance.loan.dto.LoanOfferCalculationResult;
import com.kifiya.assetfinance.loan.dto.LoanOfferDto;
import com.kifiya.assetfinance.loan.dto.OfferAcceptanceDto;
import com.kifiya.assetfinance.loan.dto.OfferParameters;
import com.kifiya.assetfinance.loan.dto.product.AmortizationMethod;
import com.kifiya.assetfinance.loan.dto.product.LoanProduct;
import com.kifiya.assetfinance.loan.enums.OfferInvalidationReason;
import com.kifiya.assetfinance.loan.enums.OfferStatus;
import com.kifiya.assetfinance.loan.model.LoanOffer;
import com.kifiya.assetfinance.loan.repository.LoanOfferRepository;
import com.kifiya.assetfinance.loan.service.impl.LoanOfferServiceImpl;

@ExtendWith(MockitoExtension.class)
public class LoanOfferServiceTest {

	@Mock
	private LoanOfferRepository offerRepository;

	@Mock
	private LoanEligibilityService eligibilityService;

	@Mock
	private LoanProductConfigProperties loanProductConfig;

	@Mock
	private LoanService loanService;

	@Mock
	private Map<String, RepaymentCalculationStrategy> calculationStrategies;

	@Mock
	private RepaymentCalculationStrategy calculationStrategy;

	@Mock
	private LoanOfferConfigProperties loanOfferConfig;

	@InjectMocks
	private LoanOfferServiceImpl loanOfferService;

	private UUID customerId;
	private UUID productId;
	private UUID offerId;
	private CustomerProfileDto customerProfile;
	private LoanProduct product;
	private LoanOffer offer;
	private LoanOfferDto offerDto;
	private LoanDetailsDto loanDetailsDto;

	@BeforeEach
	void setUp() {
		customerId = UUID.randomUUID();
		productId = UUID.randomUUID();
		offerId = UUID.randomUUID();

		// Set up customer profile
		customerProfile = CustomerProfileDto.builder().customerId(customerId).age(30).creditScore(700)
				.monthlyIncome(new BigDecimal("5000")).requestedAmount(new BigDecimal("1000")).preferredTerm(180)
				.preferredPaymentFrequency("MONTHLY").build();

		// Set up product
		product = LoanProduct.builder().productId(productId).name("Test Product")
				.description("Test Product Description").active(true)
				.amortizationMethod(AmortizationMethod.EQUAL_INSTALLMENTS).build();

		// Set up offer
		offer = LoanOffer.builder().id(offerId).customerId(customerId).productId(productId).productName("Test Product")
				.productDescription("Test Product Description").principalAmount(new BigDecimal("1000"))
				.totalCost(new BigDecimal("1100")).totalInterest(new BigDecimal("90")).totalFees(new BigDecimal("10"))
				.repaymentAmount(new BigDecimal("183.33")).numberOfInstallments(6).paymentFrequency("MONTHLY")
				.interestRate("3%").serviceFee("1%").paymentStartDate(LocalDate.now().plusDays(30))
				.createdDate(LocalDate.now()).expiryDate(LocalDate.now().plusDays(1)).status(OfferStatus.ACTIVE)
				.build();

		// Set up offer DTO
		offerDto = LoanOfferDto.builder().offerId(offerId).productId(productId).planName("Test Product")
				.principalAmount(new BigDecimal("1000")).totalCost(new BigDecimal("1100"))
				.totalInterest(new BigDecimal("90")).totalFees(new BigDecimal("10"))
				.repaymentAmount(new BigDecimal("183.33")).numberOfInstallments(6).paymentFrequency("MONTHLY")
				.interestRate("3%").serviceFee("1%").paymentStartDate(LocalDate.now().plusDays(30))
				.expiryDate(LocalDate.now().plusDays(1)).productDescription("Test Product Description").build();

		// Set up loan details DTO
		loanDetailsDto = LoanDetailsDto.builder().id(UUID.randomUUID()).customerId(customerId).productId(productId)
				.productName("Test Product").principal(new BigDecimal("1000")).build();
	}

	@Test
	void testGenerateOffersForCustomer() {
		// Set up eligibility results
		Map<UUID, Boolean> eligibilityResults = new HashMap<>();
		eligibilityResults.put(productId, true);

		// Set up mocks for active offers check (no active offers)
		when(offerRepository.findByCustomerIdAndStatus(customerId, OfferStatus.ACTIVE)).thenReturn(Arrays.asList()); // No
																														// active
																														// offers
		when(loanOfferConfig.getMaxActiveOffers()).thenReturn(5); // Max is 5

		// Set up calculation result
		LoanOfferCalculationResult calculationResult = LoanOfferCalculationResult.builder()
				.principalAmount(new BigDecimal("1000")).totalCost(new BigDecimal("1100"))
				.totalInterest(new BigDecimal("90")).totalFees(new BigDecimal("10"))
				.repaymentAmount(new BigDecimal("183.33")).numberOfInstallments(6).paymentFrequency("MONTHLY")
				.serviceFeePercentage(new BigDecimal("1")).interestRatePercentage(new BigDecimal("3"))
				.paymentStartDate(LocalDate.now().plusDays(30)).build();

		// Set up mocks
		when(eligibilityService.checkEligibilityForAllProducts(customerProfile)).thenReturn(eligibilityResults);
		when(loanProductConfig.getProductById(productId)).thenReturn(product);
		when(calculationStrategies.getOrDefault(eq("equal_installments"), any())).thenReturn(calculationStrategy);
		when(calculationStrategy.calculateOffer(eq(customerProfile), eq(product), any(OfferParameters.class)))
				.thenReturn(calculationResult);

		// Call the service method
		List<LoanOfferDto> offers = loanOfferService.generateOffersForCustomer(customerProfile);

		// Verify results
		assertNotNull(offers);
		assertEquals(1, offers.size());

		// Verify that the offer was saved
		verify(offerRepository, times(1)).save(any(LoanOffer.class));
	}

	@Test
        void testGetActiveOffersForCustomer() {
                // Set up mocks
                when(offerRepository.findByCustomerIdAndStatus(customerId, OfferStatus.ACTIVE))
                                .thenReturn(Arrays.asList(offer));

                // Call the service method
                List<LoanOfferDto> offers = loanOfferService.getActiveOffersForCustomer(customerId);

                // Verify results
                assertNotNull(offers);
                assertEquals(1, offers.size());
                assertEquals(offerId, offers.get(0).getOfferId());
        }

	@Test
	void testAcceptOffer() {
		// Set up acceptance details
		OfferAcceptanceDto acceptanceDetails = OfferAcceptanceDto.builder().customerId(customerId).offerId(offerId)
				.preferredDisbursementDate(LocalDate.now().plusDays(7)).build();

		// Set up mocks
		when(offerRepository.findById(offerId)).thenReturn(Optional.of(offer));
		when(loanService.applyForLoan(any(LoanApplicationDto.class))).thenReturn(loanDetailsDto);

		// Call the service method
		LoanDetailsDto result = loanOfferService.acceptOffer(customerId, offerId, acceptanceDetails);

		// Verify results
		assertNotNull(result);
		assertEquals(customerId, result.getCustomerId());
		assertEquals(productId, result.getProductId());

		// Verify that offers were invalidated
		verify(offerRepository, times(1)).findByCustomerIdAndStatus(customerId, OfferStatus.ACTIVE);
	}

	@Test
        void testInvalidateOffers() {
                // Set up mocks
                when(offerRepository.findByCustomerIdAndStatus(customerId, OfferStatus.ACTIVE))
                                .thenReturn(Arrays.asList(offer));

                // Call the service method
                loanOfferService.invalidateOffers(customerId, OfferInvalidationReason.OFFER_SELECTED);

                // Verify that the offer was updated and saved
                verify(offerRepository, times(1)).save(any(LoanOffer.class));
        }

	@Test
        void testGenerateOffersExceedsMaximumActiveOffers() {
                // Set up mocks
                when(offerRepository.findByCustomerIdAndStatus(customerId, OfferStatus.ACTIVE))
                                .thenReturn(Arrays.asList(offer, offer, offer, offer, offer)); // 5 active offers
                when(loanOfferConfig.getMaxActiveOffers()).thenReturn(5); // Max is 5

                // Call the service method and verify exception is thrown
                LoanProcessingException exception = assertThrows(LoanProcessingException.class, () -> {
                        loanOfferService.generateOffersForCustomer(customerProfile);
                });

                // Verify exception details
                assertEquals(ErrorCode.MAX_ACTIVE_OFFERS_EXCEEDED, exception.getErrorCode());
                assertEquals(String.format(
                                "Customer already has maximum number of active offers (%d). Please accept or reject existing offers before requesting new ones.",
                                5), exception.getMessage());
        }
}
