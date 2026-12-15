package com.liftlagbe.payment;

import com.liftlagbe.payment.domain.LedgerEntryType;
import com.liftlagbe.payment.domain.PassengerPayment;
import com.liftlagbe.payment.domain.PaymentMethod;
import com.liftlagbe.payment.domain.PaymentStatus;
import com.liftlagbe.payment.domain.RideSettlement;
import com.liftlagbe.payment.dto.InitializeSettlementRequest;
import com.liftlagbe.payment.domain.PassengerWeight;
import com.liftlagbe.payment.repository.FinancialLedgerRepository;
import com.liftlagbe.payment.repository.PassengerPaymentRepository;
import com.liftlagbe.payment.repository.RideSettlementRepository;
import com.liftlagbe.payment.service.FareAllocator;
import com.liftlagbe.payment.service.PaymentService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {
    @Mock
    private RideSettlementRepository settlementRepository;

    @Mock
    private PassengerPaymentRepository passengerPaymentRepository;

    @Mock
    private FinancialLedgerRepository ledgerRepository;

    private PaymentService service() {
        return new PaymentService(
                settlementRepository,
                passengerPaymentRepository,
                ledgerRepository,
                new FareAllocator(),
                new BigDecimal("0.10"),
                "BDT"
        );
    }

    @Test
    void initializesTenPercentCommissionFromTheFullRideFare() {
        UUID rideId = UUID.randomUUID();
        UUID driverId = UUID.randomUUID();
        UUID passengerId = UUID.randomUUID();
        when(settlementRepository.findById(rideId)).thenReturn(Optional.empty());
        when(settlementRepository.save(any(RideSettlement.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(passengerPaymentRepository.findByRideId(rideId)).thenReturn(List.of());

        var response = service().initializeSettlement(new InitializeSettlementRequest(
                rideId,
                driverId,
                new BigDecimal("1000.00"),
                List.of(new PassengerWeight(passengerId, 40))
        ));

        assertThat(response.platformCommission()).isEqualByComparingTo("100.00");
        assertThat(response.driverEarnings()).isEqualByComparingTo("900.00");
    }

    @Test
    void cashButtonRecordsThePassengerPaymentAndSettlement() {
        UUID rideId = UUID.randomUUID();
        UUID passengerId = UUID.randomUUID();
        RideSettlement settlement = new RideSettlement(rideId, UUID.randomUUID(), new BigDecimal("100.00"));
        settlement.setPlatformCommission(new BigDecimal("10.00"));
        PassengerPayment payment = new PassengerPayment(rideId, passengerId, new BigDecimal("100.00"));
        when(settlementRepository.findByRideIdForUpdate(rideId)).thenReturn(Optional.of(settlement));
        when(passengerPaymentRepository.findByRidePassengerForUpdate(rideId, passengerId))
                .thenReturn(Optional.of(payment));
        when(passengerPaymentRepository.findByRideId(rideId)).thenReturn(List.of(payment));
        when(settlementRepository.save(settlement)).thenReturn(settlement);

        var response = service().recordCashPayment(rideId, passengerId);

        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.PAID);
        assertThat(payment.getPaymentMethod()).isEqualTo(PaymentMethod.CASH);
        assertThat(response.settled()).isTrue();
        assertThat(response.platformCommission()).isEqualByComparingTo("10.00");
        verify(ledgerRepository).save(org.mockito.ArgumentMatchers.argThat(entry ->
                entry.getEntryType() == LedgerEntryType.PLATFORM_COMMISSION
        ));
    }

    @Test
    void driverSettlementHistoryIncludesEarningsAndCashCollection() {
        UUID rideId = UUID.randomUUID();
        UUID driverId = UUID.randomUUID();
        UUID passengerId = UUID.randomUUID();
        RideSettlement settlement = new RideSettlement(rideId, driverId, new BigDecimal("100.00"));
        settlement.setTotalCollected(new BigDecimal("100.00"));
        settlement.setOutstandingBalance(BigDecimal.ZERO);
        settlement.setSettled(true);
        settlement.setPlatformCommission(new BigDecimal("10.00"));
        settlement.setDriverEarnings(new BigDecimal("90.00"));
        PassengerPayment payment = new PassengerPayment(rideId, passengerId, new BigDecimal("100.00"));
        payment.setStatus(PaymentStatus.PAID);
        payment.setAmountPaid(new BigDecimal("100.00"));
        payment.setPaymentMethod(PaymentMethod.CASH);
        when(settlementRepository.findByDriverId(driverId)).thenReturn(List.of(settlement));
        when(passengerPaymentRepository.findByRideId(rideId)).thenReturn(List.of(payment));

        var history = service().driverSettlements(driverId);

        assertThat(history).hasSize(1);
        assertThat(history.getFirst().totalCollected()).isEqualByComparingTo("100.00");
        assertThat(history.getFirst().platformCommission()).isEqualByComparingTo("10.00");
        assertThat(history.getFirst().driverEarnings()).isEqualByComparingTo("90.00");
        assertThat(history.getFirst().payments().getFirst().paymentMethod()).isEqualTo(PaymentMethod.CASH);
    }

    @Test
    void adminSettlementHistoryIncludesCommissionReceivable() {
        UUID rideId = UUID.randomUUID();
        RideSettlement settlement = new RideSettlement(
                rideId,
                UUID.randomUUID(),
                new BigDecimal("100.00")
        );
        settlement.setPlatformCommission(new BigDecimal("10.00"));
        settlement.setDriverEarnings(new BigDecimal("90.00"));
        when(settlementRepository.findAll()).thenReturn(List.of(settlement));
        when(passengerPaymentRepository.findByRideId(rideId)).thenReturn(List.of());

        var history = service().adminSettlements();

        assertThat(history).hasSize(1);
        assertThat(history.getFirst().platformCommission()).isEqualByComparingTo("10.00");
        assertThat(history.getFirst().driverEarnings()).isEqualByComparingTo("90.00");
    }
}
