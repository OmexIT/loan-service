package com.kifiya.assetfinance.loan.enums;

/**
 * Represents the status of a loan offer
 */
public enum OfferStatus {
	ACTIVE, // Offer is available for selection
	SELECTED, // Customer has selected this offer
	EXPIRED, // Offer has expired
	REJECTED // Customer has rejected this offer
}
