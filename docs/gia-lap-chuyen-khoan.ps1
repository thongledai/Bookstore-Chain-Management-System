param(
    [Parameter(Mandatory = $true)][string]$Ma,
    [Parameter(Mandatory = $true)][long]$SoTien,
    [string]$Url
)

$ErrorActionPreference = 'Stop'
$envFile = Join-Path $PSScriptRoot '..\.env'
$key = $null
$port = '8080'
if (Test-Path $envFile) {
    foreach ($line in Get-Content $envFile) {
        if ($line -match '^\s*PAYMENT_CASSO_CHECKSUM_KEY\s*=\s*(.*?)\s*$') { $key = $Matches[1].Trim('"', "'") }
        if ($line -match '^\s*SERVER_PORT\s*=\s*(\d+)') { $port = $Matches[1] }
    }
}
if (-not $key) { $key = $env:PAYMENT_CASSO_CHECKSUM_KEY }
if (-not $key) { throw 'Chua co PAYMENT_CASSO_CHECKSUM_KEY trong file .env' }

if (-not $Url) { $Url = "http://localhost:$port" }

$now = Get-Date
$id = [DateTimeOffset]::UtcNow.ToUnixTimeMilliseconds()
$time = $now.ToString('yyyy-MM-dd HH:mm:ss', [Globalization.CultureInfo]::InvariantCulture)
$code = $Ma.Trim().ToUpper()
$body = '{"data":{"accountNumber":"0000000000","amount":' + $SoTien + ',"counterAccountBankId":"970422","counterAccountName":"KHACH THU","counterAccountNumber":"1111111111","description":"' + $code + '","id":' + $id + ',"reference":"TEST' + $id + '","transactionDateTime":"' + $time + '"},"error":0}'

$utf8 = [Text.Encoding]::UTF8
$hmac = New-Object System.Security.Cryptography.HMACSHA512
$hmac.Key = $utf8.GetBytes($key)
$hash = $hmac.ComputeHash($utf8.GetBytes("$id.$body"))
$signature = -join ($hash | ForEach-Object { $_.ToString('x2') })

Invoke-RestMethod -Method Post -Uri "$Url/api/payment/casso/webhook" -ContentType 'application/json' -Headers @{ 'X-Casso-Signature' = "t=$id,v1=$signature" } -Body $body
