package com.liftlagbe.payment.repository;

import com.liftlagbe.payment.domain.FinancialLedger;
import com.liftlagbe.payment.domain.LedgerEntryType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface FinancialLedgerRepository extends JpaRepository<FinancialLedger, UUID> {
    List<FinancialLedger> findByRideId(UUID rideId);

    boolean existsByRideIdAndEntryType(UUID rideId, LedgerEntryType entryType);
}
