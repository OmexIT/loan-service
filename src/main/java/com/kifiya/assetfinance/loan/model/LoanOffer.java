package com.kifiya.assetfinance.loan.model;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.relational.core.mapping.Table;

import com.kifiya.assetfinance.common.model.Auditable;
import com.kifiya.assetfinance.loan.enums.OfferStatus;

/**
 * Represents a loan offer generated for a customer based on their profile. This
 * is stored in Redis with a TTL.
 */
@EqualsAndHashCode(callSuper = true)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("loan_offers")
public class LoanOffer extends Auditable<String> implements Serializable {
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
	// createdDate is now provided by Auditable<String> as createdOn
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
