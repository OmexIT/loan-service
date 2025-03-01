# Loan Service API - Postman Collection

This repository contains a Postman collection and environment for testing the Loan Service API. The collection includes endpoints for managing loans, loan offers, and loan transactions.

## Files

- `Loan-Service-API.postman_collection.json`: The Postman collection containing all API requests
- `Loan-Service-API.postman_environment.json`: The Postman environment containing all variables used in the collection

## Setup Instructions

### Importing the Collection and Environment

1. Open Postman
2. Click on "Import" in the top left corner
3. Select "Upload Files" and choose both the collection and environment JSON files
4. Click "Import" to add them to your Postman workspace

### Setting Up the Environment

1. In the top right corner of Postman, click on the environment dropdown
2. Select "Loan Service API Environment" from the list
3. The environment variables are pre-populated with default values
4. You can modify these values as needed for your specific testing environment

## Using the Collection

The collection is organized into three folders:

### Loan Controller

Contains endpoints for managing loans:
- Apply for Loan
- Get Loan by ID
- Get Loans by Customer ID
- Get Loans by Status
- Approve Loan
- Reject Loan
- Disburse Loan
- Record Repayment
- Waive Charge
- Write Off Loan
- Close Loan
- Get Repayment Schedule
- Recalculate Loan Schedule

### Loan Offer Controller

Contains endpoints for managing loan offers:
- Generate Offers
- Get Customer Offers
- Accept Offer

### Loan Transaction Controller

Contains endpoints for managing loan transactions:
- Create Transaction
- Reverse Transaction
- Get Transaction by ID
- Get Transactions by Type
- Get Transactions by Date Range
- Get Transactions by Repayment ID
- Get Transaction History

## Testing Flow

For a complete testing flow, follow these steps:

1. **Generate Loan Offers**:
   - Use the "Generate Offers" request in the Loan Offer Controller folder
   - This will return a list of loan offers and automatically save the first offer ID to the environment

2. **Accept an Offer**:
   - Use the "Accept Offer" request in the Loan Offer Controller folder
   - This will create a loan and return the loan ID

3. **Approve the Loan**:
   - Use the "Approve Loan" request in the Loan Controller folder

4. **Disburse the Loan**:
   - Use the "Disburse Loan" request in the Loan Controller folder
   - This will activate the loan

5. **Record Repayments**:
   - Use the "Record Repayment" request in the Loan Controller folder
   - This will create a transaction and save the transaction ID to the environment

6. **View Transaction History**:
   - Use the "Get Transaction History" request in the Loan Transaction Controller folder
   - This will show all transactions for the loan

7. **Close the Loan**:
   - Once all repayments are made, use the "Close Loan" request in the Loan Controller folder

## Environment Variables

The environment includes the following variables:

- `baseUrl`: The base URL for the API (default: http://localhost:8080/api/v1)
- `customerId`: The ID of the customer
- `productId`: The ID of the loan product
- `loanId`: The ID of the loan (automatically set when creating a loan)
- `offerId`: The ID of the loan offer (automatically set when generating offers)
- `transactionId`: The ID of a transaction (automatically set when creating a transaction)
- `chargeId`: The ID of a loan charge
- `repaymentId`: The ID of a repayment
- `principalAmount`: The principal amount for the loan
- `termInDays`: The term of the loan in days
- `preferredDisbursementDate`: The preferred date for loan disbursement
- `age`: The age of the customer
- `creditScore`: The credit score of the customer
- `monthlyIncome`: The monthly income of the customer
- `employmentStatus`: The employment status of the customer
- `loanStatus`: The status of the loan for filtering
- `rejectionReason`: The reason for rejecting a loan
- `writeOffReason`: The reason for writing off a loan
- `disbursementDate`: The date for disbursing the loan
- `repaymentAmount`: The amount for a repayment
- `paymentDate`: The date for a repayment
- `transactionType`: The type of transaction for filtering
- `startDate`: The start date for filtering transactions
- `endDate`: The end date for filtering transactions
- `page`: The page number for pagination
- `size`: The page size for pagination
- `sortField`: The field to sort by
- `sortDirection`: The direction to sort (asc or desc)
- `reversalNotes`: Notes for reversing a transaction

## Automatic Variable Setting

The collection includes scripts that automatically set certain variables:
- When you create a loan, the loan ID is automatically saved to the environment
- When you generate offers, the first offer ID is automatically saved to the environment
- When you create a transaction, the transaction ID is automatically saved to the environment

This allows for seamless testing without having to manually copy and paste IDs between requests.
