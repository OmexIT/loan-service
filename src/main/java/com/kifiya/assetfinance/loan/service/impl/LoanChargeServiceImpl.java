package com.kifiya.assetfinance.loan.service.impl;

import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kifiya.assetfinance.common.enums.ErrorCode;
import com.kifiya.assetfinance.common.exception.ResourceNotFoundException;
import com.kifiya.assetfinance.loan.enums.FeeApplicationMethod;
import com.kifiya.assetfinance.loan.enums.LoanStatus;
import com.kifiya.assetfinance.loan.exception.LoanProcessingException;
import com.kifiya.assetfinance.loan.model.Loan;
import com.kifiya.assetfinance.loan.model.LoanCharge;
import com.kifiya.assetfinance.loan.repository.LoanRepository;
import com.kifiya.assetfinance.loan.service.LoanChargeService;
import com.kifiya.assetfinance.loan.service.validation.ChargeTypeFeeMethodValidator;

import lombok.RequiredArgsConstructor;

/**
 * Implementation of the loan charge service
 */
@Service
@RequiredArgsConstructor
public class LoanChargeServiceImpl implements LoanChargeService {

    private final LoanRepository loanRepository;
    private final ChargeTypeFeeMethodValidator validator;

    @Override
    @Transactional
    public LoanCharge updateFeeApplicationMethod(UUID loanId, UUID chargeId,
            FeeApplicationMethod feeApplicationMethod) {
        Loan loan = loanRepository.findById(loanId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan not found with ID: " + loanId));

        // Validate loan status
        if (loan.getStatus() != LoanStatus.PENDING_APPROVAL && loan.getStatus() != LoanStatus.APPROVED) {
            throw new LoanProcessingException("Cannot update fee application method for loan with status: "
                    + loan.getStatus(), ErrorCode.INVALID_LOAN_STATUS);
        }

        // Find charge
        Optional<LoanCharge> chargeOpt = loan.getCharges().stream()
                .filter(c -> c.getId().equals(chargeId))
                .findFirst();

        if (chargeOpt.isEmpty()) {
            throw new ResourceNotFoundException("Charge not found with ID: " + chargeId);
        }

        LoanCharge charge = chargeOpt.get();

        // Validate charge can be updated
        if (!charge.canChangeFeeApplicationMethod()) {
            throw new LoanProcessingException("Cannot update fee application method for a paid or waived charge",
                    ErrorCode.CHARGE_ALREADY_PAID);
        }

        // Validate fee application method is allowed for this charge type
        if (!validator.isValid(charge.getChargeTime(), feeApplicationMethod)) {
            throw new LoanProcessingException(
                    "Fee application method " + feeApplicationMethod +
                            " is not allowed for charge time " + charge.getChargeTime(),
                    ErrorCode.INVALID_LOAN_STATUS); // Using existing error code
        }

        // Update fee application method
        charge.setFeeApplicationMethod(feeApplicationMethod);

        // Save loan
        loan = loanRepository.save(loan);

        // Return updated charge
        return loan.getCharges().stream()
                .filter(c -> c.getId().equals(chargeId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Charge not found after update"));
    }
}
