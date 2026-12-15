package com.liftlagbe.ride.repository;

import com.liftlagbe.ride.domain.DriverAvailability;
import com.liftlagbe.ride.domain.DriverAvailabilityStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.List;
import java.util.UUID;

public interface DriverAvailabilityRepository extends JpaRepository<DriverAvailability, UUID> {
    List<DriverAvailability> findByStatus(DriverAvailabilityStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select availability from DriverAvailability availability where availability.driverId = :driverId")
    Optional<DriverAvailability> findByDriverIdForUpdate(@Param("driverId") UUID driverId);
}
