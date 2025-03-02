package com.kifiya.assetfinance.loan.service.validation;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.kifiya.assetfinance.loan.enums.ChargeTime;
import com.kifiya.assetfinance.loan.enums.FeeApplicationMethod;

/**
 * Validator that enforces rules about which fee application methods can be used
 * with which charge types
 */
@Component
public class ChargeTypeFeeMethodValidator {
    // Map of ChargeTime to allowed FeeApplicationMethods
    private final Map<ChargeTime, Set<FeeApplicationMethod>> allowedMethodsByChargeTime;

    public ChargeTypeFeeMethodValidator() {
        allowedMethodsByChargeTime = new EnumMap<>(ChargeTime.class);

        // Configure allowed methods for each charge time
        allowedMethodsByChargeTime.put(ChargeTime.DISBURSEMENT,
                EnumSet.of(FeeApplicationMethod.UPFRONT_DEDUCTION,
                        FeeApplicationMethod.CAPITALIZATION,
                        FeeApplicationMethod.SEPARATE_PAYMENT));

        allowedMethodsByChargeTime.put(ChargeTime.INSTALLMENT,
                EnumSet.of(FeeApplicationMethod.AMORTIZATION));

        allowedMethodsByChargeTime.put(ChargeTime.SPECIFIED_DUE_DATE,
                EnumSet.of(FeeApplicationMethod.SEPARATE_PAYMENT));

        allowedMethodsByChargeTime.put(ChargeTime.OVERDUE_INSTALLMENT,
                EnumSet.of(FeeApplicationMethod.SEPARATE_PAYMENT));

        allowedMethodsByChargeTime.put(ChargeTime.OVERDUE_MATURITY,
                EnumSet.of(FeeApplicationMethod.SEPARATE_PAYMENT));
    }

    /**
     * Validates if the fee application method is allowed for the given charge time
     * 
     * @param chargeTime           The charge time
     * @param feeApplicationMethod The fee application method
     * @return true if valid, false otherwise
     */
    public boolean isValid(ChargeTime chargeTime, FeeApplicationMethod feeApplicationMethod) {
        Set<FeeApplicationMethod> allowedMethods = allowedMethodsByChargeTime.get(chargeTime);
        return allowedMethods != null && allowedMethods.contains(feeApplicationMethod);
    }

    /**
     * Gets the allowed fee application methods for a charge time
     * 
     * @param chargeTime The charge time
     * @return Set of allowed fee application methods
     */
    public Set<FeeApplicationMethod> getAllowedMethods(ChargeTime chargeTime) {
        return allowedMethodsByChargeTime.getOrDefault(chargeTime, EnumSet.noneOf(FeeApplicationMethod.class));
    }

    /**
     * Gets the default fee application method for a charge time
     * 
     * @param chargeTime The charge time
     * @return The default fee application method, or SEPARATE_PAYMENT if none
     *         defined
     */
    public FeeApplicationMethod getDefaultMethod(ChargeTime chargeTime) {
        Set<FeeApplicationMethod> allowedMethods = getAllowedMethods(chargeTime);
        return allowedMethods.stream()
                .findFirst()
                .orElse(FeeApplicationMethod.SEPARATE_PAYMENT);
    }
}
