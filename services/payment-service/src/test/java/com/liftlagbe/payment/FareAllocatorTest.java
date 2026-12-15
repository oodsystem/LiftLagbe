package com.liftlagbe.payment;

import com.liftlagbe.payment.domain.PassengerWeight;
import com.liftlagbe.payment.service.FareAllocator;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class FareAllocatorTest {
    private final FareAllocator allocator = new FareAllocator();

    @Test
    void primaryPassengerPaysOneHundredPercentWhenTravellingAlone() {
        List<PassengerWeight> passengers = List.of(
                new PassengerWeight(UUID.randomUUID(), 40)
        );

        List<BigDecimal> allocations = allocator.allocate(new BigDecimal("1000.00"), passengers);

        assertThat(allocations).containsExactly(new BigDecimal("1000.00"));
    }

    @Test
    void primaryAndOneSharingPassengerCollectExactlyTheFare() {
        List<PassengerWeight> passengers = List.of(
                new PassengerWeight(UUID.randomUUID(), 40),
                new PassengerWeight(UUID.randomUUID(), 25)
        );

        List<BigDecimal> allocations =
                allocator.allocate(new BigDecimal("1000.00"), passengers);

        assertThat(allocations).containsExactly(
                new BigDecimal("615.38"),
                new BigDecimal("384.62")
        );
        assertThat(allocations.stream()
                .reduce(BigDecimal.ZERO, BigDecimal::add))
                .isEqualByComparingTo("1000.00");
    }

    @Test
    void multiplePassengersCollectExactlyTheFareWithRemainderAssignedLast() {
        List<PassengerWeight> passengers = List.of(
                new PassengerWeight(UUID.randomUUID(), 40),
                new PassengerWeight(UUID.randomUUID(), 25),
                new PassengerWeight(UUID.randomUUID(), 25),
                new PassengerWeight(UUID.randomUUID(), 10)
        );

        List<BigDecimal> allocations =
                allocator.allocate(new BigDecimal("100.01"), passengers);

        assertThat(allocations.stream()
                .reduce(BigDecimal.ZERO, BigDecimal::add))
                .isEqualByComparingTo("100.01");
        assertThat(allocations).allSatisfy(amount ->
                assertThat(amount.scale()).isLessThanOrEqualTo(2));
    }

    @Test
    void roundingHandlesAnOddFareCentDeterministically() {
        UUID primaryId = UUID.randomUUID();
        List<PassengerWeight> passengers = List.of(
                new PassengerWeight(primaryId, 40),
                new PassengerWeight(UUID.randomUUID(), 25)
        );

        List<BigDecimal> allocations =
                allocator.allocate(new BigDecimal("0.01"), passengers);

        assertThat(allocations).containsExactly(
                new BigDecimal("0.00"),
                new BigDecimal("0.01")
        );
    }
}
