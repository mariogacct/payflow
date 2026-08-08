package com.marioher.payflow.service;

import java.time.Instant;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.marioher.payflow.domain.Payment;
import com.marioher.payflow.domain.PaymentStatus;
import com.marioher.payflow.event.PaymentStatusChangedEvent;
import com.marioher.payflow.model.CreatePaymentRequest;
import com.marioher.payflow.repository.PaymentRepository;

/**
 * Core business logic: create payments, read status, and update status
 * (notifying RabbitMQ only when the status value changes).
 */
@Service
public class PaymentService {

	private final PaymentRepository paymentRepository;
	private final PaymentStatusNotifier paymentStatusNotifier;

	public PaymentService(
			PaymentRepository paymentRepository,
			PaymentStatusNotifier paymentStatusNotifier) {
		this.paymentRepository = paymentRepository;
		this.paymentStatusNotifier = paymentStatusNotifier;
	}

	@Transactional
	public Payment create(CreatePaymentRequest request) {
		Payment payment = Payment.builder()
				.concept(request.concept())
				.quantity(request.quantity())
				.payer(request.payer())
				.payee(request.payee())
				.amount(request.amount())
				.status(request.status())
				.build();
		return paymentRepository.save(payment);
	}

	@Transactional(readOnly = true)
	public PaymentStatus getStatus(Long id) {
		return findPayment(id).getStatus();
	}

	@Transactional
	public Payment updateStatus(Long id, PaymentStatus newStatus) {
		Payment payment = findPayment(id);
		payment.changeStatus(newStatus).ifPresent(previousStatus -> {
			paymentRepository.save(payment);
			paymentStatusNotifier.notify(new PaymentStatusChangedEvent(
					payment.getId(),
					previousStatus,
					payment.getStatus(),
					Instant.now()));
		});
		return payment;
	}

	private Payment findPayment(Long id) {
		return paymentRepository.findById(id)
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.NOT_FOUND,
						"Payment not found: " + id));
	}
}
