package com.kifiya.assetfinance.loan.dto;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Data Transfer Object for detailed eligibility check results
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EligibilityResultDto {
	private UUID productId;
	private String productName;
	private boolean eligible;

	@Builder.Default
	private List<EligibilityCheckResult> checkResults = new ArrayList<>();

	/**
	 * Represents the result of a specific eligibility check
	 */
	@Data
	@Builder
	@NoArgsConstructor
	@AllArgsConstructor
	public static class EligibilityCheckResult {
		private String checkName;
		private boolean passed;
		private String reason;
		private String requiredValue;
		private String actualValue;
	}

	/**
	 * Add a check result to the list
	 * 
	 * @param checkName
	 *            The name of the check
	 * @param passed
	 *            Whether the check passed
	 * @param reason
	 *            The reason for failure (if failed)
	 * @param requiredValue
	 *            The required value
	 * @param actualValue
	 *            The actual value
	 * @return This EligibilityResultDto for chaining
	 */
	public EligibilityResultDto addCheckResult(String checkName, boolean passed, String reason, String requiredValue,
			String actualValue) {
		checkResults.add(EligibilityCheckResult.builder().checkName(checkName).passed(passed).reason(reason)
				.requiredValue(requiredValue).actualValue(actualValue).build());
		return this;
	}
}
