# Loan Service

A comprehensive loan management system that supports various loan products, offers, and transactions.

## Features

### Loan Management
- Loan application processing
- Loan approval and disbursement
- Repayment scheduling and collection
- Loan status tracking
- Transaction management

### Loan Fee Application Methods

The system supports four different methods for applying fees to loans:

1. **UPFRONT_DEDUCTION**
   - Fees are deducted from the disbursement amount
   - The borrower receives the principal minus the fee amount
   - The loan is still created with the full principal amount
   - Example: For a $10,000 loan with a $500 fee, the borrower receives $9,500

2. **CAPITALIZATION**
   - Fees are added to the principal amount
   - The borrower receives the full principal amount
   - The loan's outstanding principal is increased by the fee amount
   - The repayment schedule is recalculated to include the capitalized fee
   - Example: For a $10,000 loan with a $500 fee, the loan principal becomes $10,500

3. **SEPARATE_PAYMENT**
   - Fees are collected separately at disbursement
   - The borrower receives the full principal amount but must pay the fee separately
   - The fee is tracked separately from the principal
   - Example: For a $10,000 loan with a $500 fee, the borrower receives $10,000 and pays $500 separately

4. **AMORTIZATION**
   - Fees are spread across the repayment schedule
   - Each installment includes a portion of the fee
   - The borrower receives the full principal amount
   - Example: For a $10,000 loan with a $500 fee and 10 installments, each installment includes $50 of the fee

### Fee Application Method Validation

Different charge types support different fee application methods:

- **DISBURSEMENT** charges support UPFRONT_DEDUCTION, CAPITALIZATION, and SEPARATE_PAYMENT
- **INSTALLMENT** charges only support AMORTIZATION
- **SPECIFIED_DUE_DATE**, **OVERDUE_INSTALLMENT**, and **OVERDUE_MATURITY** charges only support SEPARATE_PAYMENT

### API Endpoints

The system provides RESTful API endpoints for all operations:

- Loan application and management
- Loan offer generation and acceptance
- Transaction creation and management
- Fee application method updates

## Architecture

The system follows SOLID principles and employs several design patterns:

- **Strategy Pattern**: Used for fee application methods, repayment calculation, and interest calculation
- **Factory Pattern**: Used for creating appropriate strategy implementations
- **Repository Pattern**: Used for data access
- **DTO Pattern**: Used for data transfer between layers

## Testing

The system includes comprehensive test coverage:

- Unit tests for all components
- Integration tests for end-to-end scenarios

## API Documentation

For detailed API documentation, refer to:
- [Postman Collection](Loan-Service-API-README.md)
- [Thunder Client Collection](README-Thunder-Client.md)
