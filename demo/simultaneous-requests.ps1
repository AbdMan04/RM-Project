<#
.SYNOPSIS
    Live demonstration: several users request the SAME time slot at the SAME moment.

.DESCRIPTION
    Signs in the sample students and faculty members, then sends all of their
    reservation requests for one slot simultaneously (curl --parallel) to the
    running application. Exactly one request is accepted; every other request is
    refused because the slot is already taken.

    Start the application first (.\run.ps1) with the sample data loaded.

.EXAMPLE
    .\demo\simultaneous-requests.ps1
.EXAMPLE
    .\demo\simultaneous-requests.ps1 -Date 2026-12-10 -Start 14:00 -End 15:00 -RequestsPerUser 4
#>
param(
    [string]$BaseUrl = "http://localhost:8095/rms",
    [int]$ResourceId = 5,                                   # IT Meeting Room M1 - every sample user can book it
    [string]$Date = (Get-Date).AddDays(3).ToString("yyyy-MM-dd"),
    [string]$Start = "15:00",
    [string]$End = "16:00",
    [int]$RequestsPerUser = 2
)
$ErrorActionPreference = "Stop"

$users = @("omar.khalil@university.edu", "maya.yousef@university.edu", "yazan.amin@university.edu",
           "rana.saleh@university.edu", "samir.odeh@university.edu")
$password = "Password@123"
$work = Join-Path $env:TEMP ("rms-demo-" + [guid]::NewGuid().ToString("N").Substring(0, 8))
New-Item -ItemType Directory -Path $work | Out-Null

function Get-FormToken([string]$jar, [string]$path) {
    $html = (curl.exe -s -c $jar -b $jar "$BaseUrl$path") -join "`n"
    $match = [regex]::Match($html, 'name="_csrf" value="([^"]+)"')
    if (-not $match.Success) { throw "Could not open $BaseUrl$path - is the application running (.\run.ps1)?" }
    return $match.Groups[1].Value
}

try {
    # ---- 1. every user signs in with their own session --------------------------
    $sessions = @()
    foreach ($email in $users) {
        $jar = Join-Path $work ($email.Split("@")[0] + ".txt")
        $token = Get-FormToken $jar "/login"
        $code = curl.exe -s -o NUL -w "%{http_code}" -c $jar -b $jar --data-urlencode "email=$email" `
            --data-urlencode "password=$password" --data-urlencode "_csrf=$token" "$BaseUrl/login"
        if ($code -ne "302") { throw "Sign-in failed for $email (HTTP $code). Load database\seed.sql first." }
        $token = Get-FormToken $jar "/resources/view?id=$ResourceId"
        # parallel curl transfers share one cookie store, so each request carries its session cookie explicitly
        $cookieLine = Get-Content $jar | Where-Object { $_ -match "`tJSESSIONID`t" } | Select-Object -Last 1
        $sessionId = ($cookieLine -split "`t")[-1]
        $sessions += [pscustomobject]@{ Email = $email; SessionId = $sessionId; Token = $token }
    }

    # ---- 2. one curl call fires every request at the same moment -----------------
    $curlArgs = @("--parallel", "--parallel-immediate", "--parallel-max", "100")
    $first = $true
    foreach ($s in $sessions) {
        for ($i = 1; $i -le $RequestsPerUser; $i++) {
            if (-not $first) { $curlArgs += "--next" }
            $first = $false
            $curlArgs += @("-s", "-o", "NUL", "-H", "Cookie: JSESSIONID=$($s.SessionId)", "-w", "$($s.Email) %{http_code} %{redirect_url}\n",
                "-d", "_csrf=$($s.Token)&resourceId=$ResourceId&date=$Date&start=$Start&end=$End&purpose=MEETING",
                "$BaseUrl/reservations/create")
        }
    }
    $total = $sessions.Count * $RequestsPerUser
    Write-Host ""
    Write-Host "Sending $total reservation requests for resource #$ResourceId, $Date $Start-$End, all at the same moment..."
    $lines = & curl.exe @curlArgs

    # ---- 3. results ---------------------------------------------------------------
    $accepted = @()
    $refused = 0
    foreach ($line in $lines) {
        if (-not $line) { continue }
        $parts = $line -split " ", 3
        if ($parts[2] -match "/reservations/view\?id=(\d+)") {
            $accepted += "reservation #$($Matches[1]) for $($parts[0])"
        } elseif ($parts[2] -match "/resources/view") {
            $refused++
        } else {
            Write-Warning "Unexpected response: $line"
        }
    }
    Write-Host ""
    Write-Host ("  Accepted : {0}" -f $accepted.Count) -ForegroundColor Green
    foreach ($a in $accepted) { Write-Host "             $a (Pending Approval)" }
    Write-Host ("  Refused  : {0}  (the slot was already taken)" -f $refused) -ForegroundColor Yellow
    Write-Host ""
    if ($accepted.Count -eq 1) {
        Write-Host "Only one request got the slot. Sign in as labadmin.se@university.edu and open"
        Write-Host "'Reservation requests' to see that exactly one request exists for $Date $Start-$End."
    } elseif ($accepted.Count -eq 0) {
        Write-Host "No request was accepted: this slot is probably already booked (for example by an earlier run)."
        Write-Host "Try another slot, e.g.  .\demo\simultaneous-requests.ps1 -Start 16:00 -End 17:00"
    } else {
        Write-Host "More than one request was accepted - this should never happen." -ForegroundColor Red
    }
} finally {
    Remove-Item $work -Recurse -Force -ErrorAction SilentlyContinue
}
