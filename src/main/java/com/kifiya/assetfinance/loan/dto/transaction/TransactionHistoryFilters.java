package com.kifiya.assetfinance.loan.dto.transaction;

import java.time.Instant;
import java.util.Set;

import com.kifiya.assetfinance.loan.enums.TransactionType;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Filters for transaction history queries
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransactionHistoryFilters {
	private Instant startDate;
	private Instant endDate;
	private Set<TransactionType> types;
	private boolean includeReversed;
	private String repaymentId;

	@Builder.Default
	private String sortDirection = "desc";

	@Builder.Default
	private String sortField = "transactionDate";

	/**
	 * Validates and normalizes filter values
	 */
	public void normalize() {
		// Default sort direction to desc if invalid
		if (sortDirection != null && !sortDirection.equalsIgnoreCase("asc")
				&& !sortDirection.equalsIgnoreCase("desc")) {
			sortDirection = "desc";
		}

		// Default sort field to transactionDate if invalid
		if (sortField == null || sortField.trim().isEmpty()) {
			sortField = "transactionDate";
		}

		// Ensure date range is valid
		if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
			Instant temp = startDate;
			startDate = endDate;
			endDate = temp;
		}
	}

}
