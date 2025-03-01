package com.kifiya.assetfinance.loan.service.impl;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.kifiya.assetfinance.common.system.SystemProcess;
import com.kifiya.assetfinance.loan.enums.LoanStatus;
import com.kifiya.assetfinance.loan.model.Loan;
import com.kifiya.assetfinance.loan.repository.LoanRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Example service that demonstrates how to use the @SystemProcess annotation
 * with auditable entities.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuditableSystemProcessExample {

    private final LoanRepository loanRepository;

    /**
     * Example of a system process that creates a loan. The @SystemProcess
     * annotation ensures that the "system" user is set in the security context,
     * which will be used by the auditing functionality to set the createdBy and
     * lastModifiedBy fields.
     */
    @SystemProcess
    public Loan createSystemLoan(UUID customerId, UUID productId, BigDecimal principal) {
        log.info("Creating system loan for customer: {}", customerId);

        Loan loan = Loan.builder()
                .id(UUID.randomUUID())
                .accountNumber("SYS-" + System.currentTimeMillis())
                .customerId(customerId)
                .productId(productId)
                .principal(principal)
                .interestRate(BigDecimal.valueOf(10.0))
                .termInDays(365)
                .disbursementDate(LocalDate.now())
                .maturityDate(LocalDate.now().plusDays(365))
                .status(LoanStatus.PENDING_APPROVAL)
                .outstandingPrincipal(principal)
                .outstandingInterest(BigDecimal.ZERO)
                .outstandingFees(BigDecimal.ZERO)
                .outstandingPenalties(BigDecimal.ZERO)
                .totalOutstanding(principal)
                .completedInstallments(0)
                .remainingInstallments(12)
                .build();

        // Save the loan - the audit fields will be populated automatically
        Loan savedLoan = loanRepository.save(loan);

        log.info("Created system loan with ID: {}", savedLoan.getId());
        log.info("Audit information - Created by: {}, Created on: {}",
                savedLoan.getCreatedBy(), savedLoan.getCreatedOn());

        return savedLoan;
    }

    /**
     * Example of a system process that updates a loan. The @SystemProcess
     * annotation ensures that the "system" user is set in the security context,
     * which will be used by the auditing functionality to set the lastModifiedBy
     * field.
     */
    @SystemProcess
    public Loan updateSystemLoan(UUID loanId, LoanStatus newStatus) {
        log.info("Updating system loan: {}", loanId);

        Loan loan = loanRepository.findById(loanId)
                .orElseThrow(() -> new IllegalArgumentException("Loan not found: " + loanId));

        loan.setStatus(newStatus);

        // Save the loan - the audit fields will be updated automatically
        Loan updatedLoan = loanRepository.save(loan);

        log.info("Updated system loan with ID: {}", updatedLoan.getId());
        log.info("Audit information - Last modified by: {}, Last modified on: {}",
                updatedLoan.getLastModifiedBy(), updatedLoan.getLastModifiedOn());

        return updatedLoan;
    }
}
