$ErrorActionPreference = 'Stop'

$baseUrls = @(
    'http://localhost:8080/actuator/health',
    'http://localhost:8081/api/auth/health',
    'http://localhost:8082/api/rides/health',
    'http://localhost:8083/api/sharing/health',
    'http://localhost:8084/api/payments/health',
    'http://localhost:8085/api/notifications/health'
)

foreach ($url in $baseUrls) {
    try {
        $response = Invoke-RestMethod -Uri $url -Method Get -TimeoutSec 5
        $status = if ($response.status) { $response.status } else { 'UP' }
        Write-Host "UP $url $status"
    } catch {
        Write-Host "DOWN $url"
        throw
    }
}
