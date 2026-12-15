package com.liftlagbe.sharing.repository;

import com.liftlagbe.sharing.domain.RideManifest;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface RideManifestRepository extends JpaRepository<RideManifest, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select manifest from RideManifest manifest where manifest.rideId = :rideId")
    Optional<RideManifest> findByRideIdForUpdate(@Param("rideId") UUID rideId);
}
