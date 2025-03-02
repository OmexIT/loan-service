package com.kifiya.assetfinance.loan.controller;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.math.BigDecimal;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kifiya.assetfinance.common.enums.ErrorCode;
import com.kifiya.assetfinance.common.exception.ResourceNotFoundException;
import com.kifiya.assetfinance.loan.controller.LoanChargeController.FeeApplicationMethodUpdateRequest;
import com.kifiya.assetfinance.loan.enums.ChargeCalculationMethod;
import com.kifiya.assetfinance.loan.enums.ChargeTime;
import com.kifiya.assetfinance.loan.enums.FeeApplicationMethod;
import com.kifiya.assetfinance.loan.exception.LoanProcessingException;
import com.kifiya.assetfinance.loan.model.LoanCharge;
import com.kifiya.assetfinance.loan.service.LoanChargeService;

@WebMvcTest(LoanChargeController.class)
public class LoanChargeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private LoanChargeService loanChargeService;

    private UUID loanId;
    private UUID chargeId;
    private LoanCharge charge;

    @BeforeEach
    public void setUp() {
        loanId = UUID.randomUUID();
        chargeId = UUID.randomUUID();

        // Create charge
        charge = LoanCharge.builder()
                .id(chargeId)
                .loanId(loanId)
                .name("Processing Fee")
                .chargeTime(ChargeTime.DISBURSEMENT)
                .calculationMethod(ChargeCalculationMethod.FLAT)
                .amount(BigDecimal.valueOf(500))
                .feeApplicationMethod(FeeApplicationMethod.UPFRONT_DEDUCTION)
                .paid(false)
                .waived(false)
                .build();
    }

    @Test
    public void testUpdateFeeApplicationMethod_Success() throws Exception {
        // Setup
        FeeApplicationMethodUpdateRequest request = new FeeApplicationMethodUpdateRequest();
        request.setFeeApplicationMethod(FeeApplicationMethod.UPFRONT_DEDUCTION);

        when(loanChargeService.updateFeeApplicationMethod(loanId, chargeId, FeeApplicationMethod.UPFRONT_DEDUCTION))
                .thenReturn(charge);

        // Execute & Verify
        mockMvc.perform(put("/api/v1/loans/{loanId}/charges/{chargeId}/fee-application-method", loanId, chargeId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(chargeId.toString()))
                .andExpect(jsonPath("$.feeApplicationMethod").value(FeeApplicationMethod.UPFRONT_DEDUCTION.name()));

        verify(loanChargeService).updateFeeApplicationMethod(loanId, chargeId, FeeApplicationMethod.UPFRONT_DEDUCTION);
    }

    @Test
    public void testUpdateFeeApplicationMethod_LoanNotFound() throws Exception {
        // Setup
        FeeApplicationMethodUpdateRequest request = new FeeApplicationMethodUpdateRequest();
        request.setFeeApplicationMethod(FeeApplicationMethod.UPFRONT_DEDUCTION);

        when(loanChargeService.updateFeeApplicationMethod(loanId, chargeId, FeeApplicationMethod.UPFRONT_DEDUCTION))
                .thenThrow(new ResourceNotFoundException("Loan not found with ID: " + loanId));

        // Execute & Verify
        mockMvc.perform(put("/api/v1/loans/{loanId}/charges/{chargeId}/fee-application-method", loanId, chargeId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());

        verify(loanChargeService).updateFeeApplicationMethod(loanId, chargeId, FeeApplicationMethod.UPFRONT_DEDUCTION);
    }

    @Test
    public void testUpdateFeeApplicationMethod_ChargeNotFound() throws Exception {
        // Setup
        FeeApplicationMethodUpdateRequest request = new FeeApplicationMethodUpdateRequest();
        request.setFeeApplicationMethod(FeeApplicationMethod.UPFRONT_DEDUCTION);

        when(loanChargeService.updateFeeApplicationMethod(loanId, chargeId, FeeApplicationMethod.UPFRONT_DEDUCTION))
                .thenThrow(new ResourceNotFoundException("Charge not found with ID: " + chargeId));

        // Execute & Verify
        mockMvc.perform(put("/api/v1/loans/{loanId}/charges/{chargeId}/fee-application-method", loanId, chargeId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());

        verify(loanChargeService).updateFeeApplicationMethod(loanId, chargeId, FeeApplicationMethod.UPFRONT_DEDUCTION);
    }

    @Test
    public void testUpdateFeeApplicationMethod_InvalidLoanStatus() throws Exception {
        // Setup
        FeeApplicationMethodUpdateRequest request = new FeeApplicationMethodUpdateRequest();
        request.setFeeApplicationMethod(FeeApplicationMethod.UPFRONT_DEDUCTION);

        when(loanChargeService.updateFeeApplicationMethod(loanId, chargeId, FeeApplicationMethod.UPFRONT_DEDUCTION))
                .thenThrow(
                        new LoanProcessingException("Cannot update fee application method for loan with status: ACTIVE",
                                ErrorCode.INVALID_LOAN_STATUS));

        // Execute & Verify
        mockMvc.perform(put("/api/v1/loans/{loanId}/charges/{chargeId}/fee-application-method", loanId, chargeId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(loanChargeService).updateFeeApplicationMethod(loanId, chargeId, FeeApplicationMethod.UPFRONT_DEDUCTION);
    }

    @Test
    public void testUpdateFeeApplicationMethod_ChargePaid() throws Exception {
        // Setup
        FeeApplicationMethodUpdateRequest request = new FeeApplicationMethodUpdateRequest();
        request.setFeeApplicationMethod(FeeApplicationMethod.UPFRONT_DEDUCTION);

        when(loanChargeService.updateFeeApplicationMethod(loanId, chargeId, FeeApplicationMethod.UPFRONT_DEDUCTION))
                .thenThrow(new LoanProcessingException("Cannot update fee application method for a paid charge",
                        ErrorCode.CHARGE_ALREADY_PAID));

        // Execute & Verify
        mockMvc.perform(put("/api/v1/loans/{loanId}/charges/{chargeId}/fee-application-method", loanId, chargeId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(loanChargeService).updateFeeApplicationMethod(loanId, chargeId, FeeApplicationMethod.UPFRONT_DEDUCTION);
    }

    @Test
    public void testUpdateFeeApplicationMethod_InvalidFeeApplicationMethod() throws Exception {
        // Setup
        FeeApplicationMethodUpdateRequest request = new FeeApplicationMethodUpdateRequest();
        request.setFeeApplicationMethod(FeeApplicationMethod.UPFRONT_DEDUCTION);

        when(loanChargeService.updateFeeApplicationMethod(loanId, chargeId, FeeApplicationMethod.UPFRONT_DEDUCTION))
                .thenThrow(new LoanProcessingException(
                        "Fee application method UPFRONT_DEDUCTION is not allowed for charge time INSTALLMENT",
                        ErrorCode.INVALID_LOAN_STATUS));

        // Execute & Verify
        mockMvc.perform(put("/api/v1/loans/{loanId}/charges/{chargeId}/fee-application-method", loanId, chargeId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(loanChargeService).updateFeeApplicationMethod(loanId, chargeId, FeeApplicationMethod.UPFRONT_DEDUCTION);
    }
}
