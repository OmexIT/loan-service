package com.kifiya.assetfinance.loan.mapper;

import org.mapstruct.Mapper;

import com.kifiya.assetfinance.loan.dto.transaction.LoanTransactionDto;
import com.kifiya.assetfinance.loan.model.LoanTransaction;

@Mapper(componentModel = "spring")
public interface LoanTransactionMapper {

	LoanTransactionDto toDto(LoanTransaction transaction);
}
