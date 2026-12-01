[Console]::OutputEncoding = [System.Text.Encoding]::UTF8

$apiKey = "AIzaSyC6Ji0Ya7fX_-5zhqGcvDHnu16TKRyaIZw"

$email = Read-Host "Email sinh vien"
$securePassword = Read-Host "Mat khau tam" -AsSecureString
$password = [System.Net.NetworkCredential]::new("", $securePassword).Password

$loginBody = @{
    email = $email
    password = $password
    returnSecureToken = $true
} | ConvertTo-Json

try {
    $login = Invoke-RestMethod -Method Post -Uri "https://identitytoolkit.googleapis.com/v1/accounts:signInWithPassword?key=$apiKey" -ContentType "application/json" -Body $loginBody
}
catch {
    Write-Host "Dang nhap that bai:"
    $_.ErrorDetails.Message
    exit
}

$headers = @{ Authorization = "Bearer $($login.idToken)" }

try {
    Invoke-RestMethod -Method Get -Uri "http://127.0.0.1:8000/auth/me" -Headers $headers | ConvertTo-Json -Depth 5
}
catch {
    $_.ErrorDetails.Message
}
