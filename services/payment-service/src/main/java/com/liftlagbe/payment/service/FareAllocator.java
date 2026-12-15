package com.liftlagbe.payment.service;

import com.liftlagbe.payment.domain.PassengerWeight;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

@Component
public class FareAllocator {
    public List<BigDecimal> allocate(BigDecimal fare, List<PassengerWeight> passengers) {
        if (passengers == null || passengers.isEmpty()) {
            throw new IllegalArgumentException("At least one travelling passenger is required");
        }
        if (fare == null || fare.signum() <= 0) {
            throw new IllegalArgumentException("Fare must be positive");
        }

        int totalWeight = 0;
        for (PassengerWeight passenger : passengers) {
            if (passenger.weight() <= 0) {
                throw new IllegalArgumentException("Passenger weights must be positive");
            }
            if (passenger.passengerId() == null) {
                throw new IllegalArgumentException("Passenger ID is required");
            }
            totalWeight += passenger.weight();
        }

        BigDecimal normalizedFare = fare.setScale(2, RoundingMode.HALF_UP);
        long fareCents = normalizedFare.movePointRight(2).longValueExact();
        long[] cents = new long[passengers.size()];
        long allocatedCents = 0;

        for (int index = 0; index < passengers.size(); index++) {
            PassengerWeight passenger = passengers.get(index);
            java.math.RoundingMode mode = RoundingMode.DOWN;
            long passengerCents = java.math.BigDecimal.valueOf(fareCents)
                    .multiply(java.math.BigDecimal.valueOf(passenger.weight()))
                    .divide(java.math.BigDecimal.valueOf(totalWeight), 0, mode)
                    .longValue();
            cents[index] = passengerCents;
            allocatedCents += passengerCents;
        }

        long remainder = fareCents - allocatedCents;
        if (remainder > 0) {
            cents[passengers.size() - 1] += remainder;
        }

        List<BigDecimal> allocations = new ArrayList<>(passengers.size());
        long allocationCheck = 0;
        for (long amount : cents) {
            allocationCheck += amount;
            allocations.add(BigDecimal.valueOf(amount).movePointLeft(2).setScale(2, RoundingMode.UNNECESSARY));
        }
        if (allocationCheck != fareCents) {
            throw new IllegalStateException("Fare allocation does not equal the original fare");
        }
        return List.copyOf(allocations);
    }
}
