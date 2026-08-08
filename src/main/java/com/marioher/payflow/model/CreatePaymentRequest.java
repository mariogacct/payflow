package com.marioher.payflow.model;

import java.math.BigDecimal;

import com.marioher.payflow.domain.PaymentStatus;

/**
 * Request body for registering a new payment.
 */
public record CreatePaymentRequest(
		String concept,
		Integer quantity,
		String payer,
		String payee,
		BigDecimal amount,
		PaymentStatus status) {
}
