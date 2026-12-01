$apiKey = "AIzaSyC6Ji0Ya7fX_-5zhqGcvDHnu16TKRyaIZw"
$baseUrl = "http://127.0.0.1:8000"
$classId = "CS201-01"
$sessionId = "BH-CS201-TEST"

function Read-Utf8 {
    param($Stream)

    if ($Stream.CanSeek) {
        $Stream.Position = 0
    }

    $reader = New-Object System.IO.StreamReader($Stream, [System.Text.Encoding]::UTF8)
    $reader.ReadToEnd()
}

function Invoke-Api {
    param($Method, $Uri, $Headers, $Body)

    $params = @{
        Method = $Method
        Uri = $Uri
        Headers = $Headers
        UseBasicParsing = $true
    }

    if ($Body) {
        $params.ContentType = "application/json; charset=utf-8"
        $params.Body = [System.Text.Encoding]::UTF8.GetBytes($Body)
    }

    try {
        $response = Invoke-WebRequest @params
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

$email = Read-Host "Email giang vien"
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

Write-Host "--- GET /lecturer/classes ---"
Invoke-Api -Method Get -Uri "$baseUrl/lecturer/classes" -Headers $headers

Write-Host "--- GET students ---"
Invoke-Api -Method Get -Uri "$baseUrl/lecturer/classes/$classId/students" -Headers $headers

Write-Host "--- GET sessions ---"
Invoke-Api -Method Get -Uri "$baseUrl/lecturer/classes/$classId/sessions" -Headers $headers

$latText = Read-Host "Vi do GPS (Enter = tam co so 10.8049)"
if ([string]::IsNullOrWhiteSpace($latText)) { $latText = "10.8049" }

$lonText = Read-Host "Kinh do GPS (Enter = tam co so 106.71678)"
if ([string]::IsNullOrWhiteSpace($lonText)) { $lonText = "106.71678" }

$culture = [System.Globalization.CultureInfo]::InvariantCulture

$openBody = @{
    latitude = [double]::Parse($latText, $culture)
    longitude = [double]::Parse($lonText, $culture)
    accuracyMeters = 12
} | ConvertTo-Json

Write-Host "--- POST open ---"
Invoke-Api -Method Post -Uri "$baseUrl/lecturer/sessions/$sessionId/open" -Headers $headers -Body $openBody

$closeAnswer = Read-Host "Dong diem danh? (y/n)"

if ($closeAnswer -eq "y") {
    Write-Host "--- POST close ---"
    Invoke-Api -Method Post -Uri "$baseUrl/lecturer/sessions/$sessionId/close" -Headers $headers
}