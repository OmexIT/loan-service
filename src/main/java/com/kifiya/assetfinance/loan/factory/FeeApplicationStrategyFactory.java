package com.kifiya.assetfinance.loan.factory;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.kifiya.assetfinance.loan.enums.FeeApplicationMethod;
import com.kifiya.assetfinance.loan.service.FeeApplicationStrategy;

/**
 * Factory for creating fee application strategies based on the fee application
 * method
 */
@Component
public class FeeApplicationStrategyFactory {

    private final List<FeeApplicationStrategy> strategies;

    @Autowired
    public FeeApplicationStrategyFactory(List<FeeApplicationStrategy> strategies) {
        this.strategies = strategies;
    }

    /**
     * Gets the appropriate strategy for the given fee application method
     * 
     * @param method The fee application method
     * @return The strategy for the method
     * @throws UnsupportedOperationException if no strategy is found for the method
     */
    public FeeApplicationStrategy getStrategy(FeeApplicationMethod method) {
        return strategies.stream()
                .filter(strategy -> strategy.appliesTo(method))
                .findFirst()
                .orElseThrow(() -> new UnsupportedOperationException(
                        "No strategy found for fee application method: " + method));
    }
}
