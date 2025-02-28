package com.kifiya.assetfinance.loan.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kifiya.assetfinance.loan.dto.CustomerProfileDto;
import com.kifiya.assetfinance.loan.dto.LoanDetailsDto;
import com.kifiya.assetfinance.loan.dto.LoanOfferDto;
import com.kifiya.assetfinance.loan.dto.OfferAcceptanceDto;
import com.kifiya.assetfinance.loan.service.LoanOfferService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * REST controller for loan offers
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/offers")
@RequiredArgsConstructor
public class LoanOfferController {

	private final LoanOfferService loanOfferService;

	/**
	 * Generate loan offers based on customer profile
	 * 
	 * @param profile
	 *            The customer profile data
	 * @return A list of loan offers
	 */
	@PostMapping("/generate")
	public ResponseEntity<List<LoanOfferDto>> generateOffers(@Valid @RequestBody CustomerProfileDto profile) {
		log.info("Generating offers for customer: {}", profile.getCustomerId());
		List<LoanOfferDto> offers = loanOfferService.generateOffersForCustomer(profile);
		return ResponseEntity.status(HttpStatus.CREATED).body(offers);
	}

	/**
	 * Get active offers for a customer
	 * 
	 * @param customerId
	 *            The customer ID
	 * @return A list of active loan offers
	 */
	@GetMapping("/customer/{customerId}")
	public ResponseEntity<List<LoanOfferDto>> getCustomerOffers(@PathVariable UUID customerId) {
		log.info("Getting active offers for customer: {}", customerId);
		List<LoanOfferDto> offers = loanOfferService.getActiveOffersForCustomer(customerId);
		return ResponseEntity.ok(offers);
	}

	/**
	 * Accept an offer and convert to loan application
	 * 
	 * @param acceptance
	 *            The offer acceptance details
	 * @return The created loan details
	 */
	@PostMapping("/accept")
	public ResponseEntity<LoanDetailsDto> acceptOffer(@Valid @RequestBody OfferAcceptanceDto acceptance) {
		log.info("Accepting offer: {} for customer: {}", acceptance.getOfferId(), acceptance.getCustomerId());
		LoanDetailsDto loanDetails = loanOfferService.acceptOffer(acceptance.getCustomerId(), acceptance.getOfferId(),
				acceptance);
		return ResponseEntity.status(HttpStatus.CREATED).body(loanDetails);
	}
}
