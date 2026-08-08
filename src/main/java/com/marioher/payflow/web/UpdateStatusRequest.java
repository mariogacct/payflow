package com.marioher.payflow.web;

import com.marioher.payflow.domain.PaymentStatus;

/**
 * Request body for changing an existing payment's status.
 */
public record UpdateStatusRequest(PaymentStatus status) {
}
