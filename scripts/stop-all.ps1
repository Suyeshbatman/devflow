# [SCRIPT] DevFlow: stop the Spring Boot services (and optionally the Docker containers).
# Usage:  .\scripts\stop-all.ps1                 stop all six services
#         .\scripts\stop-all.ps1 -Only ai-service stop just one
#         .\scripts\stop-all.ps1 -All             services AND containers

[CmdletBinding()]
param(
    # [PARAM] Stop only these services. Empty = all.
    [string[]]$Only = @(),
    # [PARAM] [switch] = a flag with no value: present means $true.
    [switch]$All
)

# [VARIABLE] Same paths and service list as start-all.ps1.
$Root = Split-Path -Parent $PSScriptRoot
$LogDir = Join-Path $Root 'logs'
$ComposeFile = Join-Path $Root 'docker-compose.yml'

$Services = @(
    [pscustomobject]@{ Name = 'user-service';         Port = 8081 },
    [pscustomobject]@{ Name = 'marketplace-service';  Port = 8082 },
    [pscustomobject]@{ Name = 'analytics-service';    Port = 8083 },
    [pscustomobject]@{ Name = 'notification-service'; Port = 8084 },
    [pscustomobject]@{ Name = 'ai-service';           Port = 8085 },
    [pscustomobject]@{ Name = 'api-gateway';          Port = 8088 }
)
if ($Only.Count -gt 0) {
    $Services = @($Services | Where-Object { $Only -contains $_.Name })
}

Write-Host ''
Write-Host '=== DevFlow shutdown ===' -ForegroundColor Cyan

# [LOOP] For each service...
foreach ($svc in $Services) {
    $stopped = $false
    $pidFile = Join-Path $LogDir "$($svc.Name).pid"

    # --- 1) Kill the process tree recorded by start-all.ps1 ---
    if (Test-Path $pidFile) {
        # [VARIABLE] NOTE: we can't call it $pid, because $PID is a built-in read-only
        #            variable in PowerShell (the PID of PowerShell itself).
        $procId = [int]((Get-Content $pidFile -Raw).Trim())
        # [CMDLET] Look the process up; SilentlyContinue = return nothing if it no longer exists.
        $proc = Get-Process -Id $procId -ErrorAction SilentlyContinue
        # [IF] Only kill it if it is still OUR cmd.exe (Windows may have reused the number).
        if ($proc -and $proc.ProcessName -eq 'cmd') {
            # [CALL] taskkill /T = kill the process AND all of its children (Maven + the app), /F = force.
            cmd /c "taskkill /PID $procId /T /F >nul 2>&1"
            $stopped = $true
        }
        # [CMDLET] The PID file is no longer valid either way.
        Remove-Item $pidFile -Force
    }

    # --- 2) Fallback: a java process still listening on the port (e.g. started from IntelliJ) ---
    $conns = Get-NetTCPConnection -LocalPort $svc.Port -State Listen -ErrorAction SilentlyContinue
    # [PIPELINE] OwningProcess = the PID that owns the socket; -Unique removes duplicates (IPv4 + IPv6).
    foreach ($ownerId in @($conns | Select-Object -ExpandProperty OwningProcess -Unique)) {
        $owner = Get-Process -Id $ownerId -ErrorAction SilentlyContinue
        # [IF] Only stop Java processes. Never kill some unrelated program that happens to use the port.
        if ($owner -and $owner.ProcessName -eq 'java') {
            Stop-Process -Id $ownerId -Force -ErrorAction SilentlyContinue
            $stopped = $true
        }
    }

    if ($stopped) {
        Write-Host ('  {0,-22} stopped' -f $svc.Name) -ForegroundColor Green
    }
    else {
        Write-Host ('  {0,-22} was not running' -f $svc.Name) -ForegroundColor DarkGray
    }
}

# [IF] -All: also stop the containers. "stop" keeps them (and their volumes); "down" would remove them.
if ($All) {
    Write-Host 'Stopping containers...'
    docker compose -f $ComposeFile stop
}

Write-Host 'Done.' -ForegroundColor Cyan