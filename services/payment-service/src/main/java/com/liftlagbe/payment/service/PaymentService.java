package com.liftlagbe.payment.service;

import com.liftlagbe.payment.domain.FinancialLedger;
import com.liftlagbe.payment.domain.LedgerEntryType;
import com.liftlagbe.payment.domain.PassengerPayment;
import com.liftlagbe.payment.domain.PaymentMethod;
import com.liftlagbe.payment.domain.PassengerWeight;
import com.liftlagbe.payment.domain.PaymentStatus;
import com.liftlagbe.payment.domain.RideSettlement;
import com.liftlagbe.payment.dto.InitializeSettlementRequest;
import com.liftlagbe.payment.dto.PassengerPaymentSummary;
import com.liftlagbe.payment.dto.PaymentRetryRequest;
import com.liftlagbe.payment.dto.SettlementResponse;
import com.liftlagbe.payment.exception.PaymentException;
import com.liftlagbe.payment.repository.FinancialLedgerRepository;
import com.liftlagbe.payment.repository.PassengerPaymentRepository;
import com.liftlagbe.payment.repository.RideSettlementRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;

@Service
public class PaymentService {
    private final RideSettlementRepository settlementRepository;
    private final PassengerPaymentRepository passengerPaymentRepository;
    private final FinancialLedgerRepository ledgerRepository;
    private final FareAllocator fareAllocator;
    private final BigDecimal commissionRate;
    private final String currency;

    public PaymentService(
            RideSettlementRepository settlementRepository,
            PassengerPaymentRepository passengerPaymentRepository,
            FinancialLedgerRepository ledgerRepository,
            FareAllocator fareAllocator,
            @Value("${payment.commission-rate}") BigDecimal commissionRate,
            @Value("${payment.currency}") String currency
    ) {
        if (commissionRate.signum() < 0 || commissionRate.compareTo(BigDecimal.ONE) > 0) {
            throw new IllegalArgumentException("Commission rate must be between 0 and 1");
        }
        this.settlementRepository = settlementRepository;
        this.passengerPaymentRepository = passengerPaymentRepository;
        this.ledgerRepository = ledgerRepository;
        this.fareAllocator = fareAllocator;
        this.commissionRate = commissionRate;
        this.currency = currency;
    }

    @Transactional
    public SettlementResponse initializeSettlement(InitializeSettlementRequest request) {
        RideSettlement existing = settlementRepository.findById(request.rideId()).orElse(null);
        if (existing != null) {
            if (!existing.getDriverId().equals(request.driverId())
                    || existing.getOriginalFare().compareTo(request.originalFare()) != 0) {
                throw new PaymentException(HttpStatus.CONFLICT, "Ride settlement does not match the completed ride");
            }
            return toResponse(existing);
        }

        BigDecimal fare = request.originalFare().setScale(2, RoundingMode.HALF_UP);
        RideSettlement settlement =
                new RideSettlement(request.rideId(), request.driverId(), fare);
        settlement.setFrozen(true);
        BigDecimal commission = fare.multiply(commissionRate).setScale(2, RoundingMode.HALF_UP);
        settlement.setPlatformCommission(commission);
        settlement.setDriverEarnings(fare.subtract(commission).setScale(2, RoundingMode.HALF_UP));
        settlement = settlementRepository.save(settlement);

        List<BigDecimal> allocations = fareAllocator.allocate(fare, request.passengerWeights());
        for (int index = 0; index < request.passengerWeights().size(); index++) {
            PassengerWeight passenger = request.passengerWeights().get(index);
            passengerPaymentRepository.save(
                    new PassengerPayment(request.rideId(), passenger.passengerId(), allocations.get(index)));
        }
        return toResponse(settlement);
    }

    @Transactional
    public SettlementResponse retryPayment(UUID rideId, PaymentRetryRequest request) {
        RideSettlement settlement = settlementRepository.findByRideIdForUpdate(rideId)
                .orElseThrow(() -> new PaymentException(HttpStatus.NOT_FOUND, "Settlement not found"));
        PassengerPayment payment = passengerPaymentRepository.findByRidePassengerForUpdate(
                        rideId, request.passengerId())
                .orElseThrow(() -> new PaymentException(HttpStatus.NOT_FOUND, "Passenger payment not found"));

        if (payment.getStatus() == PaymentStatus.PAID) {
            throw new PaymentException(HttpStatus.CONFLICT, "Payment is already paid");
        }
        if (payment.getStatus() == PaymentStatus.REFUNDED) {
            throw new PaymentException(HttpStatus.CONFLICT, "Refunded payments cannot be retried");
        }

        if (Boolean.TRUE.equals(request.succeed())) {
            payment.setStatus(PaymentStatus.PAID);
            payment.setAmountPaid(payment.getAmountDue());
            payment.setPaymentMethod(PaymentMethod.SIMULATED);
        } else {
            payment.setStatus(PaymentStatus.FAILED);
            payment.setAmountPaid(BigDecimal.ZERO);
            payment.setPaymentMethod(null);
        }
        passengerPaymentRepository.save(payment);
        recalculateSettlement(settlement);
        return toResponse(settlementRepository.save(settlement));
    }

    @Transactional
    public SettlementResponse recordCashPayment(UUID rideId, UUID passengerId) {
        RideSettlement settlement = settlementRepository.findByRideIdForUpdate(rideId)
                .orElseThrow(() -> new PaymentException(HttpStatus.NOT_FOUND, "Settlement not found"));
        PassengerPayment payment = passengerPaymentRepository.findByRidePassengerForUpdate(
                        rideId, passengerId)
                .orElseThrow(() -> new PaymentException(HttpStatus.NOT_FOUND, "Passenger payment not found"));
        if (payment.getStatus() == PaymentStatus.PAID) {
            if (payment.getPaymentMethod() == PaymentMethod.CASH) {
                return toResponse(settlement);
            }
            throw new PaymentException(HttpStatus.CONFLICT, "Payment is already recorded");
        }
        if (payment.getStatus() == PaymentStatus.REFUNDED) {
            throw new PaymentException(HttpStatus.CONFLICT, "Refunded payments cannot be paid");
        }

        payment.setStatus(PaymentStatus.PAID);
        payment.setAmountPaid(payment.getAmountDue());
        payment.setPaymentMethod(PaymentMethod.CASH);
        passengerPaymentRepository.save(payment);
        recalculateSettlement(settlement);
        return toResponse(settlementRepository.save(settlement));
    }

    @Transactional
    public SettlementResponse refundPayment(UUID rideId, UUID passengerId) {
        RideSettlement settlement = settlementRepository.findByRideIdForUpdate(rideId)
                .orElseThrow(() -> new PaymentException(HttpStatus.NOT_FOUND, "Settlement not found"));
        PassengerPayment payment = passengerPaymentRepository.findByRidePassengerForUpdate(
                        rideId, passengerId)
                .orElseThrow(() -> new PaymentException(HttpStatus.NOT_FOUND, "Passenger payment not found"));
        if (payment.getStatus() != PaymentStatus.PAID) {
            throw new PaymentException(HttpStatus.CONFLICT, "Only paid payments can be refunded");
        }
        payment.setStatus(PaymentStatus.REFUNDED);
        payment.setAmountPaid(BigDecimal.ZERO);
        payment.setPaymentMethod(null);
        passengerPaymentRepository.save(payment);
        ledgerRepository.save(new FinancialLedger(
                rideId,
                LedgerEntryType.PAYMENT_REFUND,
                payment.getAmountDue(),
                currency
        ));
        recalculateSettlement(settlement);
        return toResponse(settlementRepository.save(settlement));
    }

    @Transactional(readOnly = true)
    public SettlementResponse getSettlement(UUID rideId) {
        RideSettlement settlement = settlementRepository.findById(rideId)
                .orElseThrow(() -> new PaymentException(HttpStatus.NOT_FOUND, "Settlement not found"));
        return toResponse(settlement);
    }

    @Transactional(readOnly = true)
    public List<PassengerPaymentSummary> passengerPayments(UUID passengerId) {
        return passengerPaymentRepository.findByPassengerId(passengerId).stream()
                .map(payment -> new PassengerPaymentSummary(
                        payment.getRideId(),
                        payment.getAmountDue(),
                        payment.getStatus(),
                        payment.getPaymentMethod()
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SettlementResponse> driverSettlements(UUID driverId) {
        return settlementRepository.findByDriverId(driverId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SettlementResponse> adminSettlements() {
        return settlementRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    private void recalculateSettlement(RideSettlement settlement) {
        List<PassengerPayment> payments =
                passengerPaymentRepository.findByRideId(settlement.getRideId());
        BigDecimal collected = payments.stream()
                .filter(payment -> payment.getStatus() == PaymentStatus.PAID)
                .map(PassengerPayment::getAmountPaid)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal outstanding = settlement.getOriginalFare().subtract(collected)
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal commission = settlement.getOriginalFare().multiply(commissionRate)
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal earnings = settlement.getOriginalFare().subtract(commission)
                .setScale(2, RoundingMode.HALF_UP);
        boolean hasOutstanding = collected.compareTo(settlement.getOriginalFare()) < 0;

        settlement.setTotalCollected(collected);
        settlement.setOutstandingBalance(outstanding);
        settlement.setPlatformCommission(commission);
        settlement.setDriverEarnings(earnings);
        settlement.setSettled(!hasOutstanding);

        if (!hasOutstanding) {
            createLedgerEntriesOnce(settlement);
        }
    }

    private void createLedgerEntriesOnce(RideSettlement settlement) {
        if (!ledgerRepository.existsByRideIdAndEntryType(
                settlement.getRideId(), LedgerEntryType.PAYMENT_RECEIVED)) {
            ledgerRepository.save(new FinancialLedger(
                    settlement.getRideId(),
                    LedgerEntryType.PAYMENT_RECEIVED,
                    settlement.getTotalCollected(),
                    currency
            ));
        }
        if (!ledgerRepository.existsByRideIdAndEntryType(
                settlement.getRideId(), LedgerEntryType.PLATFORM_COMMISSION)) {
            ledgerRepository.save(new FinancialLedger(
                    settlement.getRideId(),
                    LedgerEntryType.PLATFORM_COMMISSION,
                    settlement.getPlatformCommission(),
                    currency
            ));
        }
        if (!ledgerRepository.existsByRideIdAndEntryType(
                settlement.getRideId(), LedgerEntryType.DRIVER_EARNINGS)) {
            ledgerRepository.save(new FinancialLedger(
                    settlement.getRideId(),
                    LedgerEntryType.DRIVER_EARNINGS,
                    settlement.getDriverEarnings(),
                    currency
            ));
        }
    }

    private SettlementResponse toResponse(RideSettlement settlement) {
        List<SettlementResponse.PassengerPaymentResponse> payments =
                passengerPaymentRepository.findByRideId(settlement.getRideId()).stream()
                        .map(payment -> new SettlementResponse.PassengerPaymentResponse(
                                payment.getPassengerId(),
                                payment.getAmountDue(),
                                payment.getAmountPaid(),
                                payment.getStatus(),
                                payment.getPaymentMethod()
                        ))
                        .toList();
        return new SettlementResponse(
                settlement.getRideId(),
                settlement.getDriverId(),
                currency,
                settlement.getOriginalFare(),
                settlement.getTotalDue(),
                settlement.getTotalCollected(),
                settlement.getOutstandingBalance(),
                settlement.getPlatformCommission(),
                settlement.getDriverEarnings(),
                settlement.isSettled(),
                settlement.isFrozen(),
                payments
        );
    }
}
