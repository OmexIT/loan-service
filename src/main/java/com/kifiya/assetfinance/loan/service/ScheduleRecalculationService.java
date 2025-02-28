package com.kifiya.assetfinance.loan.service;

import java.util.UUID;

/**
 * Service for recalculating loan repayment schedules
 */
public interface ScheduleRecalculationService {

	/**
	 * Process schedule recalculation for a specific loan
	 * 
	 * @param loanId
	 *            The loan ID
	 * @param reason
	 *            The reason for recalculation
	 * @return True if the recalculation was successful
	 */
	boolean recalculateSchedule(UUID loanId, String reason);
}
