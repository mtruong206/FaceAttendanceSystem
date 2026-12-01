$apiKey = "AIzaSyC6Ji0Ya7fX_-5zhqGcvDHnu16TKRyaIZw"

$email = Read-Host "Email Admin"
$securePassword = Read-Host "Mat khau Admin" -AsSecureString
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

$accountBody = @{
    role = "student"
    fullName = "Nguyen Van A"
    email = "truongtm1712sv01@gmail.com"
    studentId = "SV001"
} | ConvertTo-Json

try {
    Invoke-RestMethod -Method Post -Uri "http://127.0.0.1:8000/admin/accounts" -Headers $headers -ContentType "application/json; charset=utf-8" -Body ([System.Text.Encoding]::UTF8.GetBytes($accountBody))
}
catch {
    $_.ErrorDetails.Message
}