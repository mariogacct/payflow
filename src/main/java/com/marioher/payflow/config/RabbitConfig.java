package com.marioher.payflow.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Declares the RabbitMQ exchange, queue, binding, and JSON message converter.
 */
@Configuration
public class RabbitConfig {

	public static final String EXCHANGE = "payment.status";
	public static final String QUEUE = "payment.status.changed.q";
	public static final String ROUTING_KEY = "payment.status.changed";

	@Bean
	DirectExchange paymentStatusExchange() {
		return new DirectExchange(EXCHANGE);
	}

	@Bean
	Queue paymentStatusQueue() {
		return QueueBuilder.durable(QUEUE).build();
	}

	@Bean
	Binding paymentStatusBinding(Queue paymentStatusQueue, DirectExchange paymentStatusExchange) {
		return BindingBuilder.bind(paymentStatusQueue)
				.to(paymentStatusExchange)
				.with(ROUTING_KEY);
	}

	@Bean
	MessageConverter jacksonMessageConverter() {
		return new JacksonJsonMessageConverter();
	}
}
