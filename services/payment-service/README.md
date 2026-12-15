# Payment service

Spring Boot service for exact fare allocation and simulated payment settlement.

## Fare policy

- Primary passenger weight: 40
- Sharing passenger seat weights: 25, 25, 10, or 25
- Actual accepted passengers determine the normalized allocation
- Fares use `BigDecimal` and a scale of two decimal places
- The remainder of divided cents is assigned deterministically to the final passenger
- Allocations always sum exactly to the original fare

## Commission policy

The configured default is 10% commission and 90% driver earnings from successfully collected payments.
Set `PLATFORM_COMMISSION_RATE` between `0` and `1`.

## Endpoints

- `GET /api/payments/health`
- `POST /api/payments/settlements`
- `POST /api/payments/settlements/{rideId}/retry`
- `POST /api/payments/settlements/{rideId}/refund/{passengerId}`
- `GET /api/payments/settlements/{rideId}`

Failed or refunded payments are excluded from collected totals.
