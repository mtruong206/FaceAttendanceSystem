$apiKey = "AIzaSyC6Ji0Ya7fX_-5zhqGcvDHnu16TKRyaIZw"
$baseUrl = "http://127.0.0.1:8000"

function Read-Utf8 {
    param($Stream)

    if ($Stream.CanSeek) {
        $Stream.Position = 0
    }

    $reader = New-Object System.IO.StreamReader($Stream, [System.Text.Encoding]::UTF8)
    $reader.ReadToEnd()
}

function Invoke-Api {
    param($Method, $Uri, $Headers)

    try {
        $response = Invoke-WebRequest -Method $Method -Uri $Uri -Headers $Headers -UseBasicParsing
        Read-Utf8 $response.RawContentStream
    }
    catch {
        if ($_.Exception.Response) {
            Read-Utf8 $_.Exception.Response.GetResponseStream()
        }
        else {
            $_.Exception.Message
        }
    }
}

$email = Read-Host "Email sinh vien"
$securePassword = Read-Host "Mat khau" -AsSecureString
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

Write-Host "--- GET /student/schedule ---"
Invoke-Api -Method Get -Uri "$baseUrl/student/schedule" -Headers $headers