package com.kifiya.assetfinance.loan.enums;

/**
 * Enum representing different methods of applying fees to loans
 */
public enum FeeApplicationMethod {
    /**
     * Fee is deducted from the disbursement amount
     */
    UPFRONT_DEDUCTION,

    /**
     * Fee is added to the principal amount
     */
    CAPITALIZATION,

    /**
     * Fee is collected separately at disbursement
     */
    SEPARATE_PAYMENT,

    /**
     * Fee is spread across the repayment schedule
     */
    AMORTIZATION
}
