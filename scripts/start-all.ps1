# [SCRIPT] DevFlow: start the infrastructure (Docker) and all six Spring Boot services.
# Run it from anywhere:  .\scripts\start-all.ps1
# Optional parameters:   .\scripts\start-all.ps1 -Only ai-service,api-gateway  -TimeoutSeconds 300

# [ATTRIBUTE] CmdletBinding makes this script behave like a built-in command (supports -Verbose, etc.)
[CmdletBinding()]
# [PARAM] Parameters the caller can pass on the command line.
param(
    # [PARAM] Start only these services (by folder name). Empty = start all of them.
    [string[]]$Only = @(),
    # [PARAM] How long to wait for all services to open their ports before giving up.
    [int]$TimeoutSeconds = 240
)

# [VARIABLE] $PSScriptRoot is automatic: the folder this script lives in (devflow\scripts).
#            Split-Path -Parent goes one level up, to the devflow root folder.
$Root = Split-Path -Parent $PSScriptRoot
# [VARIABLE] Where log files and PID files go: devflow\logs
$LogDir = Join-Path $Root 'logs'
# [VARIABLE] The compose file that defines Postgres, Kafka and Redis.
$ComposeFile = Join-Path $Root 'docker-compose.yml'

# [VARIABLE] The list of services: folder name under devflow\services, and the port each one listens on.
#            [pscustomobject] turns a hashtable into an object, so we can write $svc.Name and $svc.Port.
$Services = @(
    [pscustomobject]@{ Name = 'user-service';         Port = 8081 },
    [pscustomobject]@{ Name = 'marketplace-service';  Port = 8082 },
    [pscustomobject]@{ Name = 'analytics-service';    Port = 8083 },
    [pscustomobject]@{ Name = 'notification-service'; Port = 8084 },
    [pscustomobject]@{ Name = 'ai-service';           Port = 8085 },
    [pscustomobject]@{ Name = 'api-gateway';          Port = 8088 }
)

# [IF] If -Only was given, keep just the services whose names are in that list.
if ($Only.Count -gt 0) {
    # [PIPELINE] Where-Object filters a list; $_ is "the current item".
    $Services = @($Services | Where-Object { $Only -contains $_.Name })
}

# [FUNCTION] Returns $true if some process is LISTENING on the given TCP port.
function Test-PortListening {
    param([int]$Port)
    # [CMDLET] Get-NetTCPConnection asks Windows for its TCP connection table.
    #          -State Listen = only server sockets waiting for connections.
    #          -ErrorAction SilentlyContinue = "nothing found" is not an error, just return nothing.
    $conn = Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue
    # [CAST] [bool] turns "something" into $true and "nothing" into $false.
    return [bool]$conn
}

# [FUNCTION] Returns $true if the Docker engine answers.
function Test-DockerReady {
    # [CALL] We run "docker info" through cmd.exe and throw its output away (>nul 2>&1).
    #        Going through cmd avoids PowerShell 5.1 treating Docker's stderr text as errors.
    cmd /c "docker info >nul 2>&1"
    # [VARIABLE] $LASTEXITCODE = exit code of the last native program. 0 means success.
    return ($LASTEXITCODE -eq 0)
}

# [VARIABLE] A stopwatch, so we can print how many seconds things took.
$clock = [System.Diagnostics.Stopwatch]::StartNew()

Write-Host ''
Write-Host '=== DevFlow startup ===' -ForegroundColor Cyan

# ---------------------------------------------------------------------------
# 1) Docker engine
# ---------------------------------------------------------------------------
# [IF] Docker engine not answering?
if (-not (Test-DockerReady)) {
    # [VARIABLE] The default install location of Docker Desktop.
    $dockerExe = Join-Path $env:ProgramFiles 'Docker\Docker\Docker Desktop.exe'
    if (Test-Path $dockerExe) {
        Write-Host 'Docker is not running - starting Docker Desktop...' -ForegroundColor Yellow
        # [BG-PROCESS 1] Launch Docker Desktop; it keeps running after this script ends.
        Start-Process -FilePath $dockerExe
        # [VARIABLE] Give Docker up to 2 minutes to come up.
        $dockerDeadline = (Get-Date).AddSeconds(120)
        # [LOOP] Poll every 3 seconds until "docker info" succeeds.
        while (-not (Test-DockerReady)) {
            if ((Get-Date) -gt $dockerDeadline) {
                Write-Host 'Docker did not start within 2 minutes. Start Docker Desktop manually and retry.' -ForegroundColor Red
                # [EXIT] Non-zero exit code = "this script failed".
                exit 1
            }
            Start-Sleep -Seconds 3
        }
    }
    else {
        Write-Host "Docker is not running and Docker Desktop was not found at $dockerExe" -ForegroundColor Red
        exit 1
    }
}
Write-Host 'Docker engine: OK' -ForegroundColor Green

# ---------------------------------------------------------------------------
# 2) Infrastructure containers (Postgres, Kafka, Redis)
# ---------------------------------------------------------------------------
Write-Host 'Starting containers (Postgres, Kafka, Redis) and waiting until they are ready...'
# [CALL] up -d   = create/start the containers in the background (does nothing if already running)
#        --wait  = block until every container is running, and "healthy" where a healthcheck exists
#        -f      = which compose file; .env is read from the same folder
# [BG-PROCESS 2] The containers keep running in Docker after this script ends.
docker compose -f $ComposeFile up -d --wait
if ($LASTEXITCODE -ne 0) {
    Write-Host 'Containers failed to start. Current state:' -ForegroundColor Red
    docker compose -f $ComposeFile ps
    exit 1
}
Write-Host 'Containers: OK' -ForegroundColor Green

# ---------------------------------------------------------------------------
# 3) Launch the Spring Boot services
# ---------------------------------------------------------------------------
# [CMDLET] Create devflow\logs if it does not exist (-Force = no error if it does). Out-Null hides the output.
New-Item -ItemType Directory -Force -Path $LogDir | Out-Null

# [VARIABLE] ArrayList = a resizable list; we add one entry per service we launch.
$launched = New-Object System.Collections.ArrayList

# [LOOP] For each service in the list...
foreach ($svc in $Services) {
    # [IF] Port already in use? Then it's already running (script, IntelliJ, ...). Skip it.
    if (Test-PortListening $svc.Port) {
        Write-Host ('  {0,-22} already running on port {1} - skipped' -f $svc.Name, $svc.Port) -ForegroundColor Yellow
        # [KEYWORD] continue = jump to the next item in the loop.
        continue
    }

    # [VARIABLE] Paths for this service: its folder, its two log files, its PID file.
    $folder  = Join-Path $Root "services\$($svc.Name)"
    $outLog  = Join-Path $LogDir "$($svc.Name).log"
    $errLog  = Join-Path $LogDir "$($svc.Name).err.log"
    $pidFile = Join-Path $LogDir "$($svc.Name).pid"

    # [IF] Safety check: the folder must contain the Maven Wrapper.
    if (-not (Test-Path (Join-Path $folder 'mvnw.cmd'))) {
        Write-Host "  $($svc.Name): mvnw.cmd not found in $folder - skipped" -ForegroundColor Red
        continue
    }

    # [BG-PROCESS 3] Start "cmd /c mvnw.cmd spring-boot:run" hidden, in the service's folder,
    #                with stdout and stderr redirected to files.
    #   -PassThru returns a Process object, so we can read its PID and check later whether it died.
    $proc = Start-Process -FilePath 'cmd.exe' `
        -ArgumentList '/c', 'mvnw.cmd', 'spring-boot:run' `
        -WorkingDirectory $folder `
        -RedirectStandardOutput $outLog `
        -RedirectStandardError $errLog `
        -WindowStyle Hidden `
        -PassThru

    # [CMDLET] Save the PID of the top process (cmd.exe) so stop-all.ps1 can kill the whole tree.
    Set-Content -Path $pidFile -Value $proc.Id

    # [CALL] Remember what we launched. [void] discards the index that ArrayList.Add returns.
    [void]$launched.Add([pscustomobject]@{ Service = $svc; Process = $proc; Log = $outLog })
    Write-Host ('  {0,-22} launched (PID {1}), log: logs\{0}.log' -f $svc.Name, $proc.Id)
}

# ---------------------------------------------------------------------------
# 4) Wait until every launched service is listening on its port
# ---------------------------------------------------------------------------
# [VARIABLE] A copy of the list; we remove entries as they come UP or FAIL.
$pending = New-Object System.Collections.ArrayList
foreach ($item in $launched) { [void]$pending.Add($item) }
$failed = @()
$deadline = (Get-Date).AddSeconds($TimeoutSeconds)

if ($pending.Count -gt 0) {
    Write-Host "Waiting for services (first run compiles code, this can take a minute or two)..."
}

# [LOOP] Keep polling while something is still pending and we have time left.
while ($pending.Count -gt 0 -and (Get-Date) -lt $deadline) {
    # [LOOP] @($pending) iterates over a COPY, because we remove items from $pending inside the loop.
    foreach ($item in @($pending)) {
        $seconds = [int]$clock.Elapsed.TotalSeconds
        if (Test-PortListening $item.Service.Port) {
            Write-Host ('  {0,-22} UP on port {1} ({2}s)' -f $item.Service.Name, $item.Service.Port, $seconds) -ForegroundColor Green
            $pending.Remove($item)
        }
        # [IF] The process ended before opening its port = startup failed (compile error, port clash, ...).
        elseif ($item.Process.HasExited) {
            Write-Host ('  {0,-22} FAILED - last lines of its log:' -f $item.Service.Name) -ForegroundColor Red
            # [CMDLET] -Tail 25 = only the last 25 lines (like "tail" on Linux).
            Get-Content $item.Log -Tail 25 | ForEach-Object { Write-Host "      $_" -ForegroundColor DarkGray }
            $failed += $item
            $pending.Remove($item)
        }
    }
    if ($pending.Count -gt 0) { Start-Sleep -Seconds 2 }
}

# [LOOP] Anything still pending timed out (still starting, or stuck).
foreach ($item in $pending) {
    Write-Host ('  {0,-22} not up after {1}s - check logs\{0}.log' -f $item.Service.Name, $TimeoutSeconds) -ForegroundColor Red
    $failed += $item
}

# ---------------------------------------------------------------------------
# 5) Summary
# ---------------------------------------------------------------------------
Write-Host ''
if ($failed.Count -eq 0) {
    Write-Host ("All done in {0}s." -f [int]$clock.Elapsed.TotalSeconds) -ForegroundColor Cyan
    Write-Host '  Gateway (use this for API calls): http://localhost:8088'
    Write-Host '  Notifications test page:          http://localhost:8084'
    Write-Host '  Follow a log live:   Get-Content logs\ai-service.log -Wait -Tail 50'
    Write-Host '  Stop everything:     .\scripts\stop-all.ps1   (add -All to stop Docker containers too)'
    exit 0
}
else {
    Write-Host ("{0} service(s) did not start. Fix the error, then run the script again" -f $failed.Count) -ForegroundColor Red
    Write-Host '(services that are already up will be skipped).'
    exit 1
}