package com.marioher.payflow.service;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import com.marioher.payflow.config.RabbitConfig;
import com.marioher.payflow.event.PaymentStatusChangedEvent;

/**
 * Publishes status-change events to the configured RabbitMQ exchange.
 */
@Component
public class RabbitPaymentStatusNotifier implements PaymentStatusNotifier {

	private final RabbitTemplate rabbitTemplate;

	public RabbitPaymentStatusNotifier(RabbitTemplate rabbitTemplate) {
		this.rabbitTemplate = rabbitTemplate;
	}

	@Override
	public void notify(PaymentStatusChangedEvent event) {
		rabbitTemplate.convertAndSend(
				RabbitConfig.EXCHANGE,
				RabbitConfig.ROUTING_KEY,
				event);
	}
}
