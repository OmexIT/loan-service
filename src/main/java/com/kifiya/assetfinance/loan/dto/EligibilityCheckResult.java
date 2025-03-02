package com.kifiya.assetfinance.loan.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Represents the result of a single eligibility rule check
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EligibilityCheckResult {
    private String ruleName;
    private boolean passed;
    private String failureReason;
    private String expectedValue;
    private String actualValue;
}
