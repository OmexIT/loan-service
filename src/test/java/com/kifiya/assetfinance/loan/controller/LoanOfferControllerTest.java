package com.kifiya.assetfinance.loan.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.kifiya.assetfinance.common.enums.ErrorCode;
import com.kifiya.assetfinance.loan.dto.CustomerProfileDto;
import com.kifiya.assetfinance.loan.dto.LoanDetailsDto;
import com.kifiya.assetfinance.loan.dto.LoanOfferDto;
import com.kifiya.assetfinance.loan.dto.OfferAcceptanceDto;
import com.kifiya.assetfinance.loan.exception.LoanProcessingException;
import com.kifiya.assetfinance.loan.service.LoanOfferService;

@WebMvcTest(LoanOfferController.class)
class LoanOfferControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private LoanOfferService loanOfferService;

	private ObjectMapper objectMapper;
	private UUID customerId;
	private UUID productId;
	private UUID offerId;
	private CustomerProfileDto customerProfile;
	private LoanOfferDto offerDto;
	private LoanDetailsDto loanDetailsDto;
	private OfferAcceptanceDto acceptanceDto;

	@BeforeEach
	void setUp() {
		objectMapper = new ObjectMapper();
		objectMapper.registerModule(new JavaTimeModule());

		customerId = UUID.randomUUID();
		productId = UUID.randomUUID();
		offerId = UUID.randomUUID();

		// Set up customer profile
		customerProfile = CustomerProfileDto.builder().customerId(customerId).age(30).creditScore(700)
				.monthlyIncome(new BigDecimal("5000")).requestedAmount(new BigDecimal("1000")).preferredTerm(180)
				.preferredPaymentFrequency("MONTHLY").build();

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

		// Set up acceptance DTO
		acceptanceDto = OfferAcceptanceDto.builder().customerId(customerId).offerId(offerId)
				.preferredDisbursementDate(LocalDate.now().plusDays(7)).build();
	}

	@Test
        @WithMockUser
        void testGenerateOffers() throws Exception {
                when(loanOfferService.generateOffersForCustomer(any(CustomerProfileDto.class)))
                                .thenReturn(Collections.singletonList(offerDto));

                mockMvc.perform(post("/api/v1/offers/generate")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(customerProfile)))
                                .andExpect(status().isCreated())
                                .andExpect(jsonPath("$[0].offerId").value(offerId.toString()))
                                .andExpect(jsonPath("$[0].productId").value(productId.toString()))
                                .andExpect(jsonPath("$[0].planName").value("Test Product"))
                                .andExpect(jsonPath("$[0].principalAmount").value(1000));
        }

	@Test
        @WithMockUser
        void testGetCustomerOffers() throws Exception {
                when(loanOfferService.getActiveOffersForCustomer(customerId))
                                .thenReturn(Collections.singletonList(offerDto));

                mockMvc.perform(get("/api/v1/offers/customer/{customerId}", customerId))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$[0].offerId").value(offerId.toString()))
                                .andExpect(jsonPath("$[0].productId").value(productId.toString()))
                                .andExpect(jsonPath("$[0].planName").value("Test Product"))
                                .andExpect(jsonPath("$[0].principalAmount").value(1000));
        }

	@Test
        @WithMockUser
        void testAcceptOffer() throws Exception {
                when(loanOfferService.acceptOffer(eq(customerId), eq(offerId), any(OfferAcceptanceDto.class)))
                                .thenReturn(loanDetailsDto);

                mockMvc.perform(post("/api/v1/offers/accept")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(acceptanceDto)))
                                .andExpect(status().isCreated())
                                .andExpect(jsonPath("$.customerId").value(customerId.toString()))
                                .andExpect(jsonPath("$.productId").value(productId.toString()))
                                .andExpect(jsonPath("$.productName").value("Test Product"))
                                .andExpect(jsonPath("$.principal").value(1000));
        }

	@Test
	@WithMockUser
	void testGenerateOffersMaxActiveOffersExceeded() throws Exception {
		// Set up the exception to be thrown when maximum active offers is exceeded
		String errorMessage = "Customer already has maximum number of active offers (5). Please accept or reject existing offers before requesting new ones.";
		when(loanOfferService.generateOffersForCustomer(any(CustomerProfileDto.class)))
				.thenThrow(new LoanProcessingException(errorMessage, ErrorCode.MAX_ACTIVE_OFFERS_EXCEEDED));

		// Perform the request and verify the response
		mockMvc.perform(post("/api/v1/offers/generate").contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(customerProfile))).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errorCode").value("MAX_ACTIVE_OFFERS_EXCEEDED"))
				.andExpect(jsonPath("$.errorMessage").value(errorMessage));
	}
}
