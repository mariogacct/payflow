package com.marioher.payflow.model;

import com.marioher.payflow.domain.PaymentStatus;

/**
 * Lightweight response for the get-status endpoint.
 */
public record PaymentStatusResponse(Long id, PaymentStatus status) {
}
