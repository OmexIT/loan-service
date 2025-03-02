package com.kifiya.assetfinance.loan.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.kifiya.assetfinance.common.enums.ErrorCode;
import com.kifiya.assetfinance.common.exception.ResourceNotFoundException;
import com.kifiya.assetfinance.loan.enums.ChargeCalculationMethod;
import com.kifiya.assetfinance.loan.enums.ChargeTime;
import com.kifiya.assetfinance.loan.enums.FeeApplicationMethod;
import com.kifiya.assetfinance.loan.enums.LoanStatus;
import com.kifiya.assetfinance.loan.exception.LoanProcessingException;
import com.kifiya.assetfinance.loan.model.Loan;
import com.kifiya.assetfinance.loan.model.LoanCharge;
import com.kifiya.assetfinance.loan.repository.LoanRepository;
import com.kifiya.assetfinance.loan.service.validation.ChargeTypeFeeMethodValidator;

@ExtendWith(MockitoExtension.class)
public class LoanChargeServiceImplTest {

    @Mock
    private LoanRepository loanRepository;

    @Mock
    private ChargeTypeFeeMethodValidator validator;

    @InjectMocks
    private LoanChargeServiceImpl loanChargeService;

    private UUID loanId;
    private UUID chargeId;
    private Loan loan;
    private LoanCharge charge;

    @BeforeEach
    public void setUp() {
        loanId = UUID.randomUUID();
        chargeId = UUID.randomUUID();

        // Create loan
        loan = Loan.builder()
                .id(loanId)
                .customerId(UUID.randomUUID())
                .productId(UUID.randomUUID())
                .accountNumber("LOAN-123")
                .principal(BigDecimal.valueOf(10000))
                .interestRate(BigDecimal.valueOf(0.15))
                .termInDays(365)
                .disbursementDate(LocalDate.now())
                .maturityDate(LocalDate.now().plusDays(365))
                .status(LoanStatus.APPROVED)
                .outstandingPrincipal(BigDecimal.valueOf(10000))
                .outstandingInterest(BigDecimal.ZERO)
                .outstandingFees(BigDecimal.ZERO)
                .outstandingPenalties(BigDecimal.ZERO)
                .totalOutstanding(BigDecimal.valueOf(10000))
                .completedInstallments(0)
                .remainingInstallments(12)
                .charges(new HashSet<>())
                .repaymentSchedule(new HashSet<>())
                .transactions(new HashSet<>())
                .build();

        // Create charge
        charge = LoanCharge.builder()
                .id(chargeId)
                .loanId(loanId)
                .name("Processing Fee")
                .chargeTime(ChargeTime.DISBURSEMENT)
                .calculationMethod(ChargeCalculationMethod.FLAT)
                .amount(BigDecimal.valueOf(500))
                .feeApplicationMethod(FeeApplicationMethod.SEPARATE_PAYMENT)
                .paid(false)
                .waived(false)
                .build();

        // Add charge to loan
        Set<LoanCharge> charges = new HashSet<>();
        charges.add(charge);
        loan.setCharges(charges);
    }

    @Test
    public void testUpdateFeeApplicationMethod_Success() {
        // Setup
        when(loanRepository.findById(loanId)).thenReturn(Optional.of(loan));
        when(validator.isValid(charge.getChargeTime(), FeeApplicationMethod.UPFRONT_DEDUCTION)).thenReturn(true);
        when(loanRepository.save(loan)).thenReturn(loan);

        // Execute
        LoanCharge result = loanChargeService.updateFeeApplicationMethod(
                loanId, chargeId, FeeApplicationMethod.UPFRONT_DEDUCTION);

        // Verify
        assertNotNull(result);
        assertEquals(FeeApplicationMethod.UPFRONT_DEDUCTION, result.getFeeApplicationMethod());
        verify(loanRepository).findById(loanId);
        verify(validator).isValid(charge.getChargeTime(), FeeApplicationMethod.UPFRONT_DEDUCTION);
        verify(loanRepository).save(loan);
    }

    @Test
    public void testUpdateFeeApplicationMethod_LoanNotFound() {
        // Setup
        when(loanRepository.findById(loanId)).thenReturn(Optional.empty());

        // Execute & Verify
        assertThrows(ResourceNotFoundException.class, () -> loanChargeService.updateFeeApplicationMethod(
                loanId, chargeId, FeeApplicationMethod.UPFRONT_DEDUCTION));

        verify(loanRepository).findById(loanId);
        verifyNoMoreInteractions(validator, loanRepository);
    }

    @Test
    public void testUpdateFeeApplicationMethod_ChargeNotFound() {
        // Setup
        UUID wrongChargeId = UUID.randomUUID();
        when(loanRepository.findById(loanId)).thenReturn(Optional.of(loan));

        // Execute & Verify
        assertThrows(ResourceNotFoundException.class, () -> loanChargeService.updateFeeApplicationMethod(
                loanId, wrongChargeId, FeeApplicationMethod.UPFRONT_DEDUCTION));

        verify(loanRepository).findById(loanId);
        verifyNoMoreInteractions(validator, loanRepository);
    }

    @Test
    public void testUpdateFeeApplicationMethod_InvalidLoanStatus() {
        // Setup
        loan.setStatus(LoanStatus.ACTIVE);
        when(loanRepository.findById(loanId)).thenReturn(Optional.of(loan));

        // Execute & Verify
        LoanProcessingException exception = assertThrows(LoanProcessingException.class,
                () -> loanChargeService.updateFeeApplicationMethod(
                        loanId, chargeId, FeeApplicationMethod.UPFRONT_DEDUCTION));

        assertEquals(ErrorCode.INVALID_LOAN_STATUS, exception.getErrorCode());
        verify(loanRepository).findById(loanId);
        verifyNoMoreInteractions(validator, loanRepository);
    }

    @Test
    public void testUpdateFeeApplicationMethod_ChargePaid() {
        // Setup
        charge.setPaid(true);
        when(loanRepository.findById(loanId)).thenReturn(Optional.of(loan));

        // Execute & Verify
        LoanProcessingException exception = assertThrows(LoanProcessingException.class,
                () -> loanChargeService.updateFeeApplicationMethod(
                        loanId, chargeId, FeeApplicationMethod.UPFRONT_DEDUCTION));

        assertEquals(ErrorCode.CHARGE_ALREADY_PAID, exception.getErrorCode());
        verify(loanRepository).findById(loanId);
        verifyNoMoreInteractions(validator, loanRepository);
    }

    @Test
    public void testUpdateFeeApplicationMethod_ChargeWaived() {
        // Setup
        charge.setWaived(true);
        when(loanRepository.findById(loanId)).thenReturn(Optional.of(loan));

        // Execute & Verify
        LoanProcessingException exception = assertThrows(LoanProcessingException.class,
                () -> loanChargeService.updateFeeApplicationMethod(
                        loanId, chargeId, FeeApplicationMethod.UPFRONT_DEDUCTION));

        assertEquals(ErrorCode.CHARGE_ALREADY_PAID, exception.getErrorCode());
        verify(loanRepository).findById(loanId);
        verifyNoMoreInteractions(validator, loanRepository);
    }

    @Test
    public void testUpdateFeeApplicationMethod_InvalidFeeApplicationMethod() {
        // Setup
        when(loanRepository.findById(loanId)).thenReturn(Optional.of(loan));
        when(validator.isValid(charge.getChargeTime(), FeeApplicationMethod.UPFRONT_DEDUCTION)).thenReturn(false);

        // Execute & Verify
        LoanProcessingException exception = assertThrows(LoanProcessingException.class,
                () -> loanChargeService.updateFeeApplicationMethod(
                        loanId, chargeId, FeeApplicationMethod.UPFRONT_DEDUCTION));

        assertEquals(ErrorCode.INVALID_LOAN_STATUS, exception.getErrorCode());
        verify(loanRepository).findById(loanId);
        verify(validator).isValid(charge.getChargeTime(), FeeApplicationMethod.UPFRONT_DEDUCTION);
        verifyNoMoreInteractions(loanRepository);
    }
}
