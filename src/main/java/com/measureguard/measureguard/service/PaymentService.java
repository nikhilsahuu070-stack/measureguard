package com.measureguard.measureguard.service;

import com.measureguard.measureguard.entity.Payment;
import com.measureguard.measureguard.entity.User;
import com.measureguard.measureguard.entity.VerificationApplication;
import com.measureguard.measureguard.enums.ApplicationStatus;
import com.measureguard.measureguard.enums.PaymentStatus;
import com.measureguard.measureguard.repository.PaymentRepository;
import com.measureguard.measureguard.repository.VerificationApplicationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.Year;
import java.util.UUID;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final VerificationApplicationRepository applicationRepository;

    public PaymentService(PaymentRepository paymentRepository,
                          VerificationApplicationRepository applicationRepository) {
        this.paymentRepository = paymentRepository;
        this.applicationRepository = applicationRepository;
    }

    public VerificationApplication getPayableApplication(Long applicationId, Long ownerId) {
        VerificationApplication app = applicationRepository.findWithDetailsById(applicationId)
                .orElseThrow(() -> new IllegalArgumentException("Application not found."));
        if (!app.getApplicant().getId().equals(ownerId)) {
            throw new IllegalArgumentException("You do not have access to this application.");
        }
        if (app.getStatus() != ApplicationStatus.FEE_PENDING) {
            throw new IllegalArgumentException("This application is not awaiting payment.");
        }
        return app;
    }

    @Transactional
    public Payment processMockPayment(Long applicationId, String paymentMethod, User payer) {
        VerificationApplication app = getPayableApplication(applicationId, payer.getId());

        Payment payment = new Payment();
        payment.setPaymentReference("PAY-" + Year.now().getValue() + "-"
                + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        payment.setApplication(app);
        payment.setPaidBy(payer);
        payment.setAmount(app.getFeeAmount());
        payment.setPaymentMethod(paymentMethod != null && !paymentMethod.isBlank() ? paymentMethod : "MOCK_UPI");
        payment.setStatus(PaymentStatus.PAID);
        payment.setPaidAt(LocalDateTime.now());
        payment = paymentRepository.save(payment);

        app.setStatus(ApplicationStatus.PAID);
        applicationRepository.save(app);

        return payment;
    }
}