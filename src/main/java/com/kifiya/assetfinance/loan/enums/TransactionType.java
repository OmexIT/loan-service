package com.kifiya.assetfinance.loan.enums;

/**
 * Enum representing different types of loan transactions
 */
public enum TransactionType {
	/**
	 * Disbursement of loan funds to the borrower
	 */
	DISBURSEMENT(true),

	/**
	 * Repayment of loan by the borrower
	 */
	REPAYMENT(false),

	/**
	 * Interest accrual on the loan
	 */
	INTEREST_ACCRUAL(false),

	/**
	 * Waiver of fees or charges
	 */
	WAIVER(true),

	/**
	 * Reversal of a previous transaction
	 */
	REVERSAL(false),

	/**
	 * Write-off of the loan
	 */
	WRITE_OFF(true),

	CHARGE_APPLIED(false);

	private final boolean isCredit;

	TransactionType(boolean isCredit) {
		this.isCredit = isCredit;
	}

	/**
	 * Determines if this transaction type is a credit (increases borrower's balance
	 * or decreases what they owe)
	 * 
	 * @return true if this is a credit transaction
	 */
	public boolean isCredit() {
		return isCredit;
	}

	/**
	 * Determines if this transaction type is a debit (decreases borrower's balance
	 * or increases what they owe)
	 * 
	 * @return true if this is a debit transaction
	 */
	public boolean isDebit() {
		return !isCredit;
	}
}
