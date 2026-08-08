package com.marioher.payflow.model;

import com.marioher.payflow.domain.PaymentStatus;

/**
 * Request body for changing an existing payment's status.
 */
public record UpdateStatusRequest(PaymentStatus status) {
}
