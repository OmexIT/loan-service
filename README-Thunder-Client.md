# Loan Service API - Thunder Client Collection

This repository contains a Thunder Client collection for testing the Loan Service API. The collection includes requests for all controllers in the Loan Service application.

## Collection Structure

The collection is organized into three folders:

1. **Loan Controller** - Endpoints for managing loans
2. **Loan Offer Controller** - Endpoints for generating and accepting loan offers
3. **Loan Transaction Controller** - Endpoints for managing loan transactions

## How to Import the Collection

1. Install the Thunder Client extension in VS Code if you haven't already
   - Open VS Code
   - Go to Extensions (Ctrl+Shift+X or Cmd+Shift+X)
   - Search for "Thunder Client"
   - Click "Install"

2. Import the collection
   - Open Thunder Client in VS Code (click the Thunder Client icon in the Activity Bar)
   - Click on "Collections" in the Thunder Client sidebar
   - Click on the "Import" button (or use the menu and select "Import")
   - Select the `thunder-collection_Loan-Service-API.json` file
   - The collection will be imported with all requests

## Using the Collection

### Base URL

All requests in the collection use `http://localhost:8080` as the base URL. If your service is running on a different host or port, you'll need to update the URLs in the requests.

### Authentication

The collection doesn't include authentication headers. If your API requires authentication, you'll need to add the appropriate headers to each request or set up an environment with authentication variables.

### Request Examples

#### Loan Controller

- **Apply for Loan**: POST request to create a new loan application
- **Get Loan by ID**: GET request to retrieve a specific loan
- **Approve Loan**: POST request to approve a pending loan
- **Disburse Loan**: POST request to disburse an approved loan
- **Record Repayment**: POST request to record a loan repayment

#### Loan Offer Controller

- **Generate Offers**: POST request to generate loan offers based on customer profile
- **Get Customer Offers**: GET request to retrieve active offers for a customer
- **Accept Offer**: POST request to accept a loan offer

#### Loan Transaction Controller

- **Create Transaction**: POST request to create a new transaction
- **Reverse Transaction**: POST request to reverse an existing transaction
- **Get Transaction History**: GET request to retrieve transaction history with filtering

## Request Parameters

Most requests include example UUIDs and values that should be replaced with actual values from your system. For example:

- Replace `123e4567-e89b-12d3-a456-426614174000` with actual customer IDs
- Replace `123e4567-e89b-12d3-a456-426614174001` with actual product IDs
- Replace date parameters with actual dates in the required format

## Response Handling

Thunder Client will display the response from the API in a structured format. You can view:

- Status code
- Response headers
- Response body (formatted as JSON if applicable)
- Response time

## Troubleshooting

If you encounter issues with the requests:

1. Verify that the Loan Service is running and accessible
2. Check that the URLs match your service configuration
3. Ensure any required authentication is properly configured
4. Verify that the request parameters and body match the expected format
