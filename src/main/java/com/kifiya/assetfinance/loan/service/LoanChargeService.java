package com.kifiya.assetfinance.loan.service;

import java.util.UUID;

import com.kifiya.assetfinance.loan.enums.FeeApplicationMethod;
import com.kifiya.assetfinance.loan.model.LoanCharge;

/**
 * Service for managing loan charges
 */
public interface LoanChargeService {

    /**
     * Updates the fee application method for a loan charge
     * 
     * @param loanId               The loan ID
     * @param chargeId             The charge ID
     * @param feeApplicationMethod The new fee application method
     * @return The updated loan charge
     */
    LoanCharge updateFeeApplicationMethod(UUID loanId, UUID chargeId, FeeApplicationMethod feeApplicationMethod);
}
