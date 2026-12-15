package com.liftlagbe.sharing.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;

import java.util.UUID;

@Entity
@Table(
        name = "sharing_requests",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_sharing_request_ride_passenger", columnNames = {"ride_id", "passenger_id"})
        }
)
public class SharingRequest {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "ride_id", nullable = false)
    private UUID rideId;

    @Column(name = "passenger_id", nullable = false)
    private UUID passengerId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PassengerSeat seat;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SharingStatus status = SharingStatus.PENDING;

    @Version
    private long version;

    protected SharingRequest() {
    }

    public SharingRequest(UUID rideId, UUID passengerId, PassengerSeat seat) {
        this.rideId = rideId;
        this.passengerId = passengerId;
        this.seat = seat;
    }

    public UUID getId() {
        return id;
    }

    public UUID getRideId() {
        return rideId;
    }

    public UUID getPassengerId() {
        return passengerId;
    }

    public PassengerSeat getSeat() {
        return seat;
    }

    public SharingStatus getStatus() {
        return status;
    }

    public void setStatus(SharingStatus status) {
        this.status = status;
    }

    public long getVersion() {
        return version;
    }
}
