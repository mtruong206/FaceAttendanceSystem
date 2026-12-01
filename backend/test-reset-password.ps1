$apiKey = "AIzaSyC6Ji0Ya7fX_-5zhqGcvDHnu16TKRyaIZw"

$email = Read-Host "Email Admin"
$securePassword = Read-Host "Mat khau Admin" -AsSecureString
$password = [System.Net.NetworkCredential]::new("", $securePassword).Password
$uid = Read-Host "UID tai khoan can cap lai mat khau"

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
    $result = Invoke-RestMethod -Method Post -Uri "http://127.0.0.1:8000/admin/accounts/$uid/reset-password" -Headers $headers
    $result | Select-Object success, uid, temporaryPassword
}
catch {
    $_.ErrorDetails.Message
}