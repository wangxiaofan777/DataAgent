#Requires -Version 5.1
$ErrorActionPreference = 'Stop'

$RootDir = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
$BackendDockerfile = Join-Path $RootDir 'docker-file\Dockerfile-backend'
$FrontendDockerfile = Join-Path $RootDir 'docker-file\Dockerfile-frontend'
$ComposeFile = Join-Path $RootDir 'docker-file\docker-compose.yml'
$Dockerignore = Join-Path $RootDir '.dockerignore'
$LocalPackageScriptSh = Join-Path $RootDir 'docker-file\scripts\local-package-compose.sh'
$LocalPackageScriptPs1 = Join-Path $RootDir 'docker-file\scripts\local-package-compose.ps1'

function Write-Fail {
    param([string]$Message)
    Write-Error "FAIL: $Message"
    exit 1
}

function Assert-NotContains {
    param(
        [string]$File,
        [string]$Pattern,
        [string]$Label
    )

    if (Select-String -Path $File -Pattern $Pattern -Quiet) {
        Write-Fail "$Label still contains pattern: $Pattern"
    }
}

function Assert-Contains {
    param(
        [string]$File,
        [string]$Pattern,
        [string]$Label
    )

    if (-not (Select-String -Path $File -Pattern $Pattern -Quiet)) {
        Write-Fail "$Label is missing pattern: $Pattern"
    }
}

Assert-NotContains -File $BackendDockerfile -Pattern ' AS build|maven|mvn |COPY --from=build|apt install .*git' -Label 'backend Dockerfile'
Assert-Contains -File $BackendDockerfile -Pattern 'COPY +data-agent-management/target/.*\.jar +/app/app\.jar' -Label 'backend Dockerfile'

Assert-NotContains -File $FrontendDockerfile -Pattern 'node:|npm install|npm ci|npm run build| AS builder|COPY --from=builder' -Label 'frontend Dockerfile'
Assert-Contains -File $FrontendDockerfile -Pattern 'COPY +data-agent-frontend/dist/ +/usr/share/nginx/html' -Label 'frontend Dockerfile'

Assert-Contains -File $ComposeFile -Pattern 'Dockerfile-backend' -Label 'compose backend build'
Assert-Contains -File $ComposeFile -Pattern 'Dockerfile-frontend' -Label 'compose frontend build'
Assert-Contains -File $ComposeFile -Pattern 'image: +saa-data-agent-backend:1\.0\.0-SNAPSHOT' -Label 'compose backend image'
Assert-Contains -File $ComposeFile -Pattern 'image: +saa-data-agent-frontend:1\.0\.0-SNAPSHOT' -Label 'compose frontend image'
Assert-Contains -File $Dockerignore -Pattern '^\*\*$' -Label 'root dockerignore'
Assert-Contains -File $Dockerignore -Pattern '^!data-agent-management/target/.*\.jar' -Label 'root dockerignore backend artifact'
Assert-Contains -File $Dockerignore -Pattern '^!data-agent-frontend/dist/\*\*' -Label 'root dockerignore frontend artifact'
Assert-Contains -File $LocalPackageScriptSh -Pattern '^FORCE_LOCAL_PACKAGE="\$\{FORCE_LOCAL_PACKAGE:-1\}"' -Label 'local package bash script default packaging mode'
Assert-Contains -File $LocalPackageScriptPs1 -Pattern '\$ForceLocalPackage = if \(\$null -ne \$env:FORCE_LOCAL_PACKAGE\) \{ \$env:FORCE_LOCAL_PACKAGE \} else \{ ''1'' \}' -Label 'local package PowerShell script default packaging mode'

if (-not (Test-Path -LiteralPath $LocalPackageScriptSh)) {
    Write-Fail 'local package compose script should exist at docker-file/scripts/local-package-compose.sh'
}

if (-not (Test-Path -LiteralPath $LocalPackageScriptPs1)) {
    Write-Fail 'local package compose script should exist at docker-file/scripts/local-package-compose.ps1'
}

$legacyScriptPaths = @(
    (Join-Path $RootDir 'docker-file\local-package-compose.sh'),
    (Join-Path $RootDir 'docker-file\verify-local-package-images.sh'),
    (Join-Path $RootDir 'docker-file\local-package-compose.ps1'),
    (Join-Path $RootDir 'docker-file\verify-local-package-images.ps1')
)

foreach ($legacyPath in $legacyScriptPaths) {
    if (Test-Path -LiteralPath $legacyPath) {
        Write-Fail 'Docker helper scripts should live under docker-file/scripts'
    }
}

$legacyDockerignorePaths = @(
    (Join-Path $RootDir 'docker-file\Dockerfile-backend.dockerignore'),
    (Join-Path $RootDir 'docker-file\Dockerfile-frontend.dockerignore')
)

foreach ($legacyDockerignorePath in $legacyDockerignorePaths) {
    if (Test-Path -LiteralPath $legacyDockerignorePath) {
        Write-Fail 'Dockerfile-specific dockerignore files should be merged into root .dockerignore'
    }
}

Write-Host 'Local package image verification passed.'
