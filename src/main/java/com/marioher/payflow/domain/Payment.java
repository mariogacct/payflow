package com.marioher.payflow.domain;

import java.math.BigDecimal;
import java.util.Optional;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Persisted payment aggregate. Status changes go through {@link #changeStatus}
 * so the service can detect real transitions before notifying RabbitMQ.
 */
@Entity
@Table(name = "payment")
public class Payment {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false)
	private String concept;

	@Column(nullable = false)
	private Integer quantity;

	@Column(nullable = false)
	private String payer;

	@Column(nullable = false)
	private String payee;

	@Column(nullable = false, precision = 19, scale = 2)
	private BigDecimal amount;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 32)
	private PaymentStatus status;

	protected Payment() {
	}

	public Payment(
			String concept,
			Integer quantity,
			String payer,
			String payee,
			BigDecimal amount,
			PaymentStatus status) {
		this.concept = concept;
		this.quantity = quantity;
		this.payer = payer;
		this.payee = payee;
		this.amount = amount;
		this.status = status;
	}

	/**
	 * Updates the status when it differs from the current value.
	 *
	 * @return previous status when a change happened; empty when unchanged
	 */
	public Optional<PaymentStatus> changeStatus(PaymentStatus newStatus) {
		if (this.status == newStatus) {
			return Optional.empty();
		}
		PaymentStatus previous = this.status;
		this.status = newStatus;
		return Optional.of(previous);
	}

	public Long getId() {
		return id;
	}

	public String getConcept() {
		return concept;
	}

	public Integer getQuantity() {
		return quantity;
	}

	public String getPayer() {
		return payer;
	}

	public String getPayee() {
		return payee;
	}

	public BigDecimal getAmount() {
		return amount;
	}

	public PaymentStatus getStatus() {
		return status;
	}
}
