package com.liftlagbe.ride.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.util.UUID;

@Entity
@Table(name = "driver_availability")
public class DriverAvailability {
    @Id
    @Column(name = "driver_id")
    private UUID driverId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DriverAvailabilityStatus status = DriverAvailabilityStatus.INACTIVE;

    @Version
    private long version;

    protected DriverAvailability() {
    }

    public DriverAvailability(UUID driverId) {
        this.driverId = driverId;
    }

    public UUID getDriverId() {
        return driverId;
    }

    public DriverAvailabilityStatus getStatus() {
        return status;
    }

    public void setStatus(DriverAvailabilityStatus status) {
        this.status = status;
    }

    public long getVersion() {
        return version;
    }
}
