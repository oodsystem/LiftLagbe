package com.liftlagbe.payment.repository;

import com.liftlagbe.payment.domain.RideSettlement;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.List;
import java.util.UUID;

public interface RideSettlementRepository extends JpaRepository<RideSettlement, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select settlement from RideSettlement settlement where settlement.rideId = :rideId")
    Optional<RideSettlement> findByRideIdForUpdate(@Param("rideId") UUID rideId);



    List<RideSettlement> findByDriverId(UUID driverId);

}
