package com.kifiya.assetfinance.loan.model;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.relational.core.mapping.Table;

import com.kifiya.assetfinance.loan.enums.OfferStatus;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Represents a loan offer generated for a customer based on their profile. This
 * is stored in Redis with a TTL.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("loan_offers")
public class LoanOffer implements Serializable {
	@Serial
	private static final long serialVersionUID = 1L;

	@Id
	private UUID id;
	private UUID customerId;
	private UUID productId;

	@Version
	private Long version;

	// Offer details
	private String paymentFrequency;
	private Integer numberOfInstallments;
	private BigDecimal totalCost;
	private BigDecimal repaymentAmount;
	private String serviceFee;
	private String interestRate;
	private LocalDate paymentStartDate;
	private LocalDate createdDate;
	private LocalDate expiryDate;
	private OfferStatus status;

	// Additional fields for offer details
	private BigDecimal principalAmount;
	private BigDecimal totalInterest;
	private BigDecimal totalFees;

	// Product details (cached to avoid lookups)
	private String productName;
	private String productDescription;
}
