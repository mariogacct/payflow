package com.marioher.payflow.service;

import com.marioher.payflow.event.PaymentStatusChangedEvent;

/**
 * Abstraction for notifying external systems about payment status changes.
 */
public interface PaymentStatusNotifier {

	void notify(PaymentStatusChangedEvent event);
}
