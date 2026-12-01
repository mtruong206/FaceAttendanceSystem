$apiKey = "AIzaSyC6Ji0Ya7fX_-5zhqGcvDHnu16TKRyaIZw"
$baseUrl = "http://127.0.0.1:8000"
$studentUid = "UDdPw68USxUbevMrdeBS2XRnQxm2"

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

function New-ClassBody {
    param($ClassId)

    @{
        classId = $ClassId
        className = "Lop thu nghiem"
        courseId = "MOBILE_DEV"
        lecturerId = "demo-teacher-001"
        semester = "2026-1"
        dayOfWeek = 3
        startTime = "09:00"
        endTime = "11:30"
        firstSessionDate = "2026-12-09"
        totalWeeks = 3
        room = "B305"
        mode = "offline"
        campusId = "UTH-VO-OANH-02"
        studentUids = @($studentUid)
    } | ConvertTo-Json
}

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

Write-Host "--- GET /admin/classes ---"
Invoke-Api -Method Get -Uri "$baseUrl/admin/classes" -Headers $headers

Write-Host "--- GET /admin/class-options ---"
Invoke-Api -Method Get -Uri "$baseUrl/admin/class-options" -Headers $headers

$answer = Read-Host "Tao lop thu TEST-01 (GHI vao Firestore)? (y/n)"

if ($answer -ne "y") {
    exit
}

Write-Host "--- 1. POST tao TEST-01 (mong doi: thanh cong, 3 buoi, 1 sinh vien) ---"
Invoke-Api -Method Post -Uri "$baseUrl/admin/classes" -Headers $headers -Body (New-ClassBody "TEST-01")

Write-Host "--- 2. POST tao lai TEST-01 (mong doi: 409 da ton tai) ---"
Invoke-Api -Method Post -Uri "$baseUrl/admin/classes" -Headers $headers -Body (New-ClassBody "TEST-01")

Write-Host "--- 3. POST tao TEST-02 cung gio, cung giang vien (mong doi: 409 trung lich) ---"
Invoke-Api -Method Post -Uri "$baseUrl/admin/classes" -Headers $headers -Body (New-ClassBody "TEST-02")

Write-Host "--- 4. GET sinh vien cua TEST-01 ---"
Invoke-Api -Method Get -Uri "$baseUrl/admin/classes/TEST-01/students" -Headers $headers