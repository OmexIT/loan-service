package com.kifiya.assetfinance.loan.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.kifiya.assetfinance.loan.dto.LoanDetailsDto;
import com.kifiya.assetfinance.loan.model.Loan;

@Mapper(componentModel = "spring")
public interface LoanMapper {

	@Mapping(target = "productName", ignore = true)
	LoanDetailsDto toDto(Loan loan);

}
