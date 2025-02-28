package com.kifiya.assetfinance.loan.enums;

/**
 * Reasons for invalidating loan offers
 */
public enum OfferInvalidationReason {
	OFFER_SELECTED, // Customer selected one of the offers
	CUSTOMER_REJECTED, // Customer explicitly rejected the offer
	EXPIRED, // Offer has expired
	PRODUCT_UNAVAILABLE // Product is no longer available
}
