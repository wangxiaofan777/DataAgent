#Requires -Version 5.1
param(
    [Parameter(ValueFromRemainingArguments = $true)]
    [string[]]$ComposeArgs
)

$ErrorActionPreference = 'Stop'

$RootDir = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
$ComposeFile = Join-Path $RootDir 'docker-file\docker-compose.yml'
$BackendJar = Join-Path $RootDir 'data-agent-management\target\spring-ai-alibaba-data-agent-management-1.0.0-SNAPSHOT.jar'
$FrontendDir = Join-Path $RootDir 'data-agent-frontend'
$FrontendDistIndex = Join-Path $FrontendDir 'dist\index.html'
$MavenSettings = if ($env:MAVEN_SETTINGS) { $env:MAVEN_SETTINGS } else { Join-Path $RootDir 'docker-file\config\aliyun-settings.xml' }
$ForceLocalPackage = if ($null -ne $env:FORCE_LOCAL_PACKAGE) { $env:FORCE_LOCAL_PACKAGE } else { '1' }
$ForceImageBuild = if ($null -ne $env:FORCE_IMAGE_BUILD) { $env:FORCE_IMAGE_BUILD } else { '0' }
$SkipLocalPackage = if ($null -ne $env:SKIP_LOCAL_PACKAGE) { $env:SKIP_LOCAL_PACKAGE } else { '0' }
$SkipCompose = if ($null -ne $env:SKIP_COMPOSE) { $env:SKIP_COMPOSE } else { '0' }
if ($null -eq $env:COMPOSE_PROFILES) {
    $env:COMPOSE_PROFILES = 'observability'
}
$BackendImage = 'saa-data-agent-backend:1.0.0-SNAPSHOT'
$FrontendImage = 'saa-data-agent-frontend:1.0.0-SNAPSHOT'
$ImageBuildRequired = 0

function Write-Log {
    param([string]$Message)
    Write-Host "[local-package-compose] $Message"
}

function Write-Fail {
    param([string]$Message)
    Write-Error "[local-package-compose] ERROR: $Message"
    exit 1
}

function Test-HasNewerInput {
    param(
        [string]$Artifact,
        [string[]]$Inputs
    )

    if ($ForceLocalPackage -eq '1' -or -not (Test-Path -LiteralPath $Artifact)) {
        return $true
    }

    $existingInputs = @($Inputs | Where-Object { Test-Path -LiteralPath $_ })
    if ($existingInputs.Count -eq 0) {
        return $false
    }

    $artifactTime = (Get-Item -LiteralPath $Artifact).LastWriteTimeUtc

    foreach ($input in $existingInputs) {
        $item = Get-Item -LiteralPath $input -Force
        if ($item.PSIsContainer) {
            $newerFile = Get-ChildItem -LiteralPath $input -Recurse -File -Force -ErrorAction SilentlyContinue |
                Where-Object { $_.LastWriteTimeUtc -gt $artifactTime } |
                Select-Object -First 1
            if ($newerFile) {
                return $true
            }
        }
        elseif ($item.LastWriteTimeUtc -gt $artifactTime) {
            return $true
        }
    }

    return $false
}

function Ensure-Command {
    param([string]$CommandName)

    if (-not (Get-Command $CommandName -ErrorAction SilentlyContinue)) {
        Write-Fail "Missing required command: $CommandName"
    }
}

function Get-MvnwPath {
    $mvnwCmd = Join-Path $RootDir 'mvnw.cmd'
    if (Test-Path -LiteralPath $mvnwCmd) {
        return $mvnwCmd
    }

    $mvnw = Join-Path $RootDir 'mvnw'
    if (Test-Path -LiteralPath $mvnw) {
        return $mvnw
    }

    Write-Fail 'mvnw is not available'
}

function Invoke-PackageBackend {
    $needsPackage = Test-HasNewerInput -Artifact $BackendJar -Inputs @(
        (Join-Path $RootDir 'pom.xml'),
        (Join-Path $RootDir '.mvn'),
        (Join-Path $RootDir 'mvnw'),
        (Join-Path $RootDir 'mvnw.cmd'),
        (Join-Path $RootDir 'data-agent-management\pom.xml'),
        (Join-Path $RootDir 'data-agent-management\src')
    )

    if (-not $needsPackage) {
        Write-Log 'Backend jar is up to date; skipping Maven package.'
        return
    }

    $mvnwPath = Get-MvnwPath
    $mvnArgs = @(
        '-pl', 'data-agent-management',
        '-am', 'package',
        '-DskipTests',
        '-Djacoco.skip=true',
        '-Dspotless.skip=true'
    )

    if (Test-Path -LiteralPath $MavenSettings) {
        $mvnArgs += @('-s', $MavenSettings)
    }

    Write-Log 'Packaging backend jar locally.'
    Push-Location $RootDir
    try {
        & $mvnwPath @mvnArgs
        if ($LASTEXITCODE -ne 0) {
            Write-Fail "Maven package failed with exit code $LASTEXITCODE"
        }
    }
    finally {
        Pop-Location
    }

    if (-not (Test-Path -LiteralPath $BackendJar)) {
        Write-Fail "Backend jar was not produced: $BackendJar"
    }

    $script:ImageBuildRequired = 1
}

function Install-FrontendDependenciesIfNeeded {
    Ensure-Command npm

    $packageLock = Join-Path $FrontendDir 'package-lock.json'
    $nodeModules = Join-Path $FrontendDir 'node_modules'
    $packageLockMarker = Join-Path $nodeModules '.package-lock.json'

    if (Test-Path -LiteralPath $packageLock) {
        $needsInstall = (-not (Test-Path -LiteralPath $nodeModules)) -or
            (-not (Test-Path -LiteralPath $packageLockMarker)) -or
            ((Get-Item -LiteralPath $packageLock).LastWriteTime -gt (Get-Item -LiteralPath $packageLockMarker).LastWriteTime)

        if ($needsInstall) {
            Write-Log 'Installing frontend dependencies with npm ci.'
            Push-Location $FrontendDir
            try {
                & npm ci
                if ($LASTEXITCODE -ne 0) {
                    Write-Fail "npm ci failed with exit code $LASTEXITCODE"
                }
            }
            finally {
                Pop-Location
            }
        }
        return
    }

    if (-not (Test-Path -LiteralPath $nodeModules)) {
        Write-Log 'Installing frontend dependencies with npm install.'
        Push-Location $FrontendDir
        try {
            & npm install
            if ($LASTEXITCODE -ne 0) {
                Write-Fail "npm install failed with exit code $LASTEXITCODE"
            }
        }
        finally {
            Pop-Location
        }
    }
}

function Invoke-PackageFrontend {
    $needsPackage = Test-HasNewerInput -Artifact $FrontendDistIndex -Inputs @(
        (Join-Path $FrontendDir 'package.json'),
        (Join-Path $FrontendDir 'package-lock.json'),
        (Join-Path $FrontendDir 'index.html'),
        (Join-Path $FrontendDir 'vite.config.js'),
        (Join-Path $FrontendDir 'src')
    )

    if (-not $needsPackage) {
        Write-Log 'Frontend dist is up to date; skipping npm build.'
        return
    }

    Install-FrontendDependenciesIfNeeded

    Write-Log 'Packaging frontend dist locally.'
    Push-Location $FrontendDir
    try {
        & npm run build
        if ($LASTEXITCODE -ne 0) {
            Write-Fail "npm run build failed with exit code $LASTEXITCODE"
        }
    }
    finally {
        Pop-Location
    }

    if (-not (Test-Path -LiteralPath $FrontendDistIndex)) {
        Write-Fail "Frontend dist was not produced: $FrontendDistIndex"
    }

    $script:ImageBuildRequired = 1
}

function Test-DockerImagesExist {
    param([string[]]$Images)

    & docker image inspect @Images 2>$null | Out-Null
    return $LASTEXITCODE -eq 0
}

function Invoke-Compose {
    if ($SkipCompose -eq '1') {
        Write-Log 'SKIP_COMPOSE=1; local artifacts are ready.'
        return
    }

    Ensure-Command docker

    if ($ComposeArgs.Count -eq 0) {
        $needsBuild = ($ForceImageBuild -eq '1') -or ($ImageBuildRequired -eq 1) -or (-not (Test-DockerImagesExist -Images @($BackendImage, $FrontendImage)))
        if ($needsBuild) {
            $ComposeArgs = @('up', '-d', '--build')
        }
        else {
            $ComposeArgs = @('up', '-d')
        }
    }

    Write-Log "Running: docker compose -f docker-file/docker-compose.yml $($ComposeArgs -join ' ')"
    Push-Location $RootDir
    try {
        & docker compose -f $ComposeFile @ComposeArgs
        if ($LASTEXITCODE -ne 0) {
            Write-Fail "docker compose failed with exit code $LASTEXITCODE"
        }
    }
    finally {
        Pop-Location
    }
}

if ($SkipLocalPackage -ne '1') {
    Invoke-PackageBackend
    Invoke-PackageFrontend
}
else {
    Write-Log 'SKIP_LOCAL_PACKAGE=1; using existing local artifacts.'
}

Invoke-Compose
