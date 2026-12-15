package com.liftlagbe.sharing.repository;

import com.liftlagbe.sharing.domain.OfferedSeat;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface OfferedSeatRepository extends JpaRepository<OfferedSeat, OfferedSeat.OfferedSeatId> {
    List<OfferedSeat> findByRideId(UUID rideId);

    void deleteByRideId(UUID rideId);
}
