package com.kifiya.assetfinance.loan.enums;

import lombok.Getter;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Enum representing how a charge amount should be calculated
 */
public enum ChargeCalculationMethod {
	FLAT {
		@Override
		public BigDecimal calculateCharge(LoanChargeCalculationContext context) {
			return context.getChargeValue();
		}
	},

	PERCENTAGE_OF_AMOUNT {
		@Override
		public BigDecimal calculateCharge(LoanChargeCalculationContext context) {
			return context.getAmount()
					.multiply(context.getChargeValue().divide(HUNDRED, context.getScale(), RoundingMode.HALF_UP));
		}
	},

	PERCENTAGE_OF_AMOUNT_AND_INTEREST {
		@Override
		public BigDecimal calculateCharge(LoanChargeCalculationContext context) {
			return context.getAmount().add(context.getInterest())
					.multiply(context.getChargeValue().divide(HUNDRED, context.getScale(), RoundingMode.HALF_UP));
		}
	},

	PERCENTAGE_OF_INTEREST {
		@Override
		public BigDecimal calculateCharge(LoanChargeCalculationContext context) {
			return context.getInterest()
					.multiply(context.getChargeValue().divide(HUNDRED, context.getScale(), RoundingMode.HALF_UP));
		}
	},

	PERCENTAGE_OF_DISBURSEMENT_AMOUNT {
		@Override
		public BigDecimal calculateCharge(LoanChargeCalculationContext context) {
			return context.getDisbursementAmount()
					.multiply(context.getChargeValue().divide(HUNDRED, context.getScale(), RoundingMode.HALF_UP));
		}
	},

	PERCENTAGE_OF_AMOUNT_OVERDUE {
		@Override
		public BigDecimal calculateCharge(LoanChargeCalculationContext context) {
			return context.getAmountOverdue()
					.multiply(context.getChargeValue().divide(HUNDRED, context.getScale(), RoundingMode.HALF_UP));
		}
	};

	private static final BigDecimal HUNDRED = new BigDecimal("100");

	/**
	 * Calculate the charge amount based on the calculation method
	 *
	 * @param context
	 *            The context containing all necessary values for calculation
	 * @return The calculated charge amount
	 */
	public abstract BigDecimal calculateCharge(LoanChargeCalculationContext context);

	/**
	 * Context class that holds all possible parameters for charge calculations
	 */
	@Getter
	public static class LoanChargeCalculationContext {
		private final BigDecimal amount;
		private final BigDecimal interest;
		private final BigDecimal chargeValue;
		private final BigDecimal disbursementAmount;
		private final BigDecimal amountOverdue;
		private final int scale;

		private LoanChargeCalculationContext(Builder builder) {
			this.amount = builder.amount;
			this.interest = builder.interest;
			this.chargeValue = builder.chargeValue;
			this.disbursementAmount = builder.disbursementAmount;
			this.amountOverdue = builder.amountOverdue;
			this.scale = builder.scale;
		}

		public static class Builder {
			private BigDecimal amount = BigDecimal.ZERO;
			private BigDecimal interest = BigDecimal.ZERO;
			private BigDecimal chargeValue = BigDecimal.ZERO;
			private BigDecimal disbursementAmount = BigDecimal.ZERO;
			private BigDecimal amountOverdue = BigDecimal.ZERO;
			private int scale = 4;

			public Builder amount(BigDecimal amount) {
				this.amount = amount;
				return this;
			}

			public Builder interest(BigDecimal interest) {
				this.interest = interest;
				return this;
			}

			public Builder chargeValue(BigDecimal chargeValue) {
				this.chargeValue = chargeValue;
				return this;
			}

			public Builder disbursementAmount(BigDecimal disbursementAmount) {
				this.disbursementAmount = disbursementAmount;
				return this;
			}

			public Builder amountOverdue(BigDecimal amountOverdue) {
				this.amountOverdue = amountOverdue;
				return this;
			}

			public Builder scale(int scale) {
				this.scale = scale;
				return this;
			}

			public LoanChargeCalculationContext build() {
				return new LoanChargeCalculationContext(this);
			}
		}
	}
}
