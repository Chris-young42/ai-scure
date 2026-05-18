[CmdletBinding()]
param(
  [switch]$SkipBackend,
  [switch]$SkipAgentGateway,
  [switch]$SkipUi,
  [switch]$SkipHookService
)

$ErrorActionPreference = 'Stop'

$root = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$logRoot = Join-Path $root '.logs\dev'
New-Item -ItemType Directory -Force -Path $logRoot | Out-Null

function Assert-Command {
  param([Parameter(Mandatory = $true)][string]$Name)

  if (-not (Get-Command $Name -ErrorAction SilentlyContinue)) {
    throw "Missing required command: $Name"
  }
}

function Test-CommandAvailable {
  param([Parameter(Mandatory = $true)][string]$Name)

  return [bool](Get-Command $Name -ErrorAction SilentlyContinue)
}

function Test-PortListening {
  param([Parameter(Mandatory = $true)][int]$Port)

  $conn = Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue | Select-Object -First 1
  return [bool]$conn
}

function Start-ServiceProcess {
  param(
    [Parameter(Mandatory = $true)][string]$Name,
    [Parameter(Mandatory = $true)][string]$WorkingDir,
    [Parameter(Mandatory = $true)][string[]]$Arguments,
    [int]$Port = 0
  )

  if ($Port -gt 0 -and (Test-PortListening -Port $Port)) {
    Write-Host ("[{0}] port {1} already listening, skipping start." -f $Name, $Port) -ForegroundColor Yellow
    return [pscustomobject]@{
      Name = $Name
      Port = $Port
      Pid = $null
      StdOut = $null
      StdErr = $null
      Skipped = $true
    }
  }

  $stdout = Join-Path $logRoot "$Name.out.log"
  $stderr = Join-Path $logRoot "$Name.err.log"
  $proc = Start-Process `
    -FilePath $env:ComSpec `
    -ArgumentList (@('/c') + $Arguments) `
    -WorkingDirectory $WorkingDir `
    -WindowStyle Hidden `
    -RedirectStandardOutput $stdout `
    -RedirectStandardError $stderr `
    -PassThru

  return [pscustomobject]@{
    Name = $Name
    Port = $Port
    Pid = $proc.Id
    StdOut = $stdout
    StdErr = $stderr
    Skipped = $false
  }
}

function Ensure-AgentGatewayEnv {
  if (-not (Test-CommandAvailable -Name 'uv')) {
    Write-Warning 'Skipping aegis-agent-gateway: uv is not installed.'
    return $false
  }

  return $true
}

function Ensure-UiDeps {
  $dir = Join-Path $root 'aegis-ui'
  $nodeModules = Join-Path $dir 'node_modules'

  if (Test-Path $nodeModules) {
    return $true
  }

  if (-not (Test-CommandAvailable -Name 'npm')) {
    Write-Warning 'Skipping aegis-ui: npm is not installed.'
    return $false
  }

  Push-Location $dir
  try {
    npm install
  }
  catch {
    Write-Warning "Skipping aegis-ui: npm install failed. $($_.Exception.Message)"
    return $false
  }
  finally {
    Pop-Location
  }

  return $true
}

$agentGatewayReady = $false
$uiReady = $false

if (-not $SkipAgentGateway) {
  $agentGatewayReady = Ensure-AgentGatewayEnv
}

if (-not $SkipUi) {
  $uiReady = Ensure-UiDeps
}

$processes = @()

if (-not $SkipBackend) {
  if (Test-CommandAvailable -Name 'mvn') {
    $backendRoot = Join-Path $root 'aegis-backend'
    $processes += Start-ServiceProcess -Name 'aegis-incident-service' -WorkingDir (Join-Path $backendRoot 'aegis-incident-service') -Arguments @('mvn', 'spring-boot:run') -Port 8081
    $processes += Start-ServiceProcess -Name 'aegis-decision-service' -WorkingDir (Join-Path $backendRoot 'aegis-decision-service') -Arguments @('mvn', 'spring-boot:run') -Port 8082
    $processes += Start-ServiceProcess -Name 'aegis-sdk-gateway' -WorkingDir (Join-Path $backendRoot 'aegis-sdk-gateway') -Arguments @('mvn', 'spring-boot:run') -Port 8083

    if (-not $SkipHookService) {
      $processes += Start-ServiceProcess -Name 'aegis-hook-service' -WorkingDir (Join-Path $backendRoot 'aegis-hook-service') -Arguments @('mvn', 'spring-boot:run') -Port 8084
    }
  }
  else {
    Write-Warning 'Skipping backend services: mvn is not installed.'
  }
}

if (-not $SkipAgentGateway -and $agentGatewayReady) {
  $gatewayDir = Join-Path $root 'aegis-agent-gateway'
  $processes += Start-ServiceProcess -Name 'aegis-agent-gateway' -WorkingDir $gatewayDir -Arguments @('uv', 'run', 'uvicorn', 'app.main:app', '--reload', '--port', '8090') -Port 8090
}

if (-not $SkipUi -and $uiReady) {
  $uiDir = Join-Path $root 'aegis-ui'
  $processes += Start-ServiceProcess -Name 'aegis-ui' -WorkingDir $uiDir -Arguments @('npm', 'run', 'dev') -Port 3000
}

Write-Host ''
Write-Host 'Started services:' -ForegroundColor Green
foreach ($item in $processes) {
  if ($item.Skipped) {
    Write-Host ("- {0} (already running on {1})" -f $item.Name, $item.Port)
    continue
  }

  Write-Host ("- {0} pid={1} port={2}" -f $item.Name, $item.Pid, $item.Port)
  Write-Host ("  logs: {0}" -f $item.StdOut)
  Write-Host ("  err : {0}" -f $item.StdErr)
}

Write-Host ''
Write-Host ("Logs: {0}" -f $logRoot)
