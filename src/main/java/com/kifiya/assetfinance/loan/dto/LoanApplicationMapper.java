package com.kifiya.assetfinance.loan.dto;

import org.springframework.stereotype.Component;

import com.kifiya.assetfinance.common.enums.EmploymentStatus;

/**
 * Mapper for converting between loan application related DTOs
 */
@Component
public class LoanApplicationMapper {

    /**
     * Converts a LoanApplicationDto to a CustomerProfileDto
     *
     * @param application The loan application to convert
     * @return A CustomerProfileDto with the same customer data
     */
    public CustomerProfileDto toCustomerProfile(LoanApplicationDto application) {
        if (application == null) {
            return null;
        }

        // Parse employment status string to enum if present
        EmploymentStatus employmentStatus = null;
        if (application.getEmploymentStatus() != null) {
            try {
                employmentStatus = EmploymentStatus.valueOf(application.getEmploymentStatus());
            } catch (IllegalArgumentException e) {
                // Invalid employment status, leave as null
            }
        }

        return CustomerProfileDto.builder()
                .customerId(application.getCustomerId())
                .age(application.getAge())
                .creditScore(application.getCreditScore())
                .monthlyIncome(application.getMonthlyIncome())
                .employmentStatus(employmentStatus)
                .customerTags(application.getCustomerTags())
                .requestedAmount(application.getPrincipalAmount())
                .preferredTerm(application.getTermInDays())
                .build();
    }
}
