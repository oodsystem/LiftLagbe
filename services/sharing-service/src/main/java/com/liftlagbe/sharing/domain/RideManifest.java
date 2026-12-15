package com.liftlagbe.sharing.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.util.UUID;

@Entity
@Table(name = "ride_manifests")
public class RideManifest {
    @Id
    @Column(name = "ride_id")
    private UUID rideId;

    @Column(nullable = false)
    private UUID primaryPassengerId;

    @Enumerated(EnumType.STRING)
    private PassengerSeat primarySeat;

    @Column(nullable = false)
    private boolean sharingEnabled;

    @Version
    private long version;

    protected RideManifest() {
    }

    public RideManifest(UUID rideId, UUID primaryPassengerId) {
        this.rideId = rideId;
        this.primaryPassengerId = primaryPassengerId;
    }

    public UUID getRideId() {
        return rideId;
    }

    public UUID getPrimaryPassengerId() {
        return primaryPassengerId;
    }

    public PassengerSeat getPrimarySeat() {
        return primarySeat;
    }

    public void setPrimarySeat(PassengerSeat primarySeat) {
        this.primarySeat = primarySeat;
    }

    public boolean isSharingEnabled() {
        return sharingEnabled;
    }

    public void setSharingEnabled(boolean sharingEnabled) {
        this.sharingEnabled = sharingEnabled;
    }

    public long getVersion() {
        return version;
    }
}
