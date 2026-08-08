package com.marioher.payflow.event;

import java.time.Instant;

import com.marioher.payflow.domain.PaymentStatus;

/**
 * Message published to RabbitMQ after a payment status actually changes.
 */
public record PaymentStatusChangedEvent(
		Long paymentId,
		PaymentStatus previousStatus,
		PaymentStatus newStatus,
		Instant occurredAt) {
}
