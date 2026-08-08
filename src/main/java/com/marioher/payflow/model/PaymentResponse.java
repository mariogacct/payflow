package com.marioher.payflow.model;

import java.math.BigDecimal;

import com.marioher.payflow.domain.Payment;
import com.marioher.payflow.domain.PaymentStatus;

/**
 * Full payment representation returned by create and update endpoints.
 */
public record PaymentResponse(
		Long id,
		String concept,
		Integer quantity,
		String payer,
		String payee,
		BigDecimal amount,
		PaymentStatus status) {

	public static PaymentResponse from(Payment payment) {
		return new PaymentResponse(
				payment.getId(),
				payment.getConcept(),
				payment.getQuantity(),
				payment.getPayer(),
				payment.getPayee(),
				payment.getAmount(),
				payment.getStatus());
	}
}
