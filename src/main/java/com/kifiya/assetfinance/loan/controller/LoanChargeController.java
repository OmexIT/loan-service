package com.kifiya.assetfinance.loan.controller;

import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kifiya.assetfinance.loan.enums.FeeApplicationMethod;
import com.kifiya.assetfinance.loan.model.LoanCharge;
import com.kifiya.assetfinance.loan.service.LoanChargeService;

import lombok.Data;
import lombok.RequiredArgsConstructor;

/**
 * Controller for loan charge operations
 */
@RestController
@RequestMapping("/api/v1/loans/{loanId}/charges")
@RequiredArgsConstructor
public class LoanChargeController {

    private final LoanChargeService loanChargeService;

    /**
     * Update the fee application method for a loan charge
     * 
     * @param loanId   The loan ID
     * @param chargeId The charge ID
     * @param request  The request containing the new fee application method
     * @return The updated loan charge
     */
    @PutMapping("/{chargeId}/fee-application-method")
    public ResponseEntity<LoanCharge> updateFeeApplicationMethod(
            @PathVariable UUID loanId,
            @PathVariable UUID chargeId,
            @RequestBody FeeApplicationMethodUpdateRequest request) {

        LoanCharge updatedCharge = loanChargeService.updateFeeApplicationMethod(
                loanId, chargeId, request.getFeeApplicationMethod());

        return ResponseEntity.ok(updatedCharge);
    }

    /**
     * Request object for updating fee application method
     */
    @Data
    public static class FeeApplicationMethodUpdateRequest {
        private FeeApplicationMethod feeApplicationMethod;
    }
}
