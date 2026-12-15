package com.liftlagbe.payment.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "ride_settlements")
public class RideSettlement {
    @Id
    @Column(name = "ride_id")
    private UUID rideId;

    @Column(nullable = false)
    private UUID driverId;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal originalFare;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal totalDue;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal totalCollected = BigDecimal.ZERO;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal outstandingBalance = BigDecimal.ZERO;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal platformCommission = BigDecimal.ZERO;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal driverEarnings = BigDecimal.ZERO;

    @Column(nullable = false)
    private boolean settled;

    @Column(nullable = false)
    private boolean frozen;

    @Version
    private long version;

    protected RideSettlement() {
    }

    public RideSettlement(UUID rideId, UUID driverId, BigDecimal originalFare) {
        this.rideId = rideId;
        this.driverId = driverId;
        this.originalFare = originalFare;
        this.totalDue = originalFare;
        this.outstandingBalance = originalFare;
    }

    public UUID getRideId() {
        return rideId;
    }

    public UUID getDriverId() {
        return driverId;
    }

    public BigDecimal getOriginalFare() {
        return originalFare;
    }

    public BigDecimal getTotalDue() {
        return totalDue;
    }

    public void setTotalDue(BigDecimal totalDue) {
        this.totalDue = totalDue;
    }

    public BigDecimal getTotalCollected() {
        return totalCollected;
    }

    public void setTotalCollected(BigDecimal totalCollected) {
        this.totalCollected = totalCollected;
    }

    public BigDecimal getOutstandingBalance() {
        return outstandingBalance;
    }

    public void setOutstandingBalance(BigDecimal outstandingBalance) {
        this.outstandingBalance = outstandingBalance;
    }

    public BigDecimal getPlatformCommission() {
        return platformCommission;
    }

    public void setPlatformCommission(BigDecimal platformCommission) {
        this.platformCommission = platformCommission;
    }

    public BigDecimal getDriverEarnings() {
        return driverEarnings;
    }

    public void setDriverEarnings(BigDecimal driverEarnings) {
        this.driverEarnings = driverEarnings;
    }

    public boolean isSettled() {
        return settled;
    }

    public void setSettled(boolean settled) {
        this.settled = settled;
    }

    public boolean isFrozen() {
        return frozen;
    }

    public void setFrozen(boolean frozen) {
        this.frozen = frozen;
    }

    public long getVersion() {
        return version;
    }
}
