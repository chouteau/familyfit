[CmdletBinding(DefaultParameterSetName='File')]
param(
    [Parameter(Mandatory, ParameterSetName='File')]
    [string] $DeveloperKey,

    [Parameter(Mandatory, ParameterSetName='Local')]
    [switch] $LocalDevelopmentKey,

    [ValidateSet('fenix6', 'fenix6pro', 'fenix6s', 'fenix6spro', 'fenix6xpro')]
    [string] $Device = 'fenix6xpro',

    [string] $MonkeyC = 'monkeyc'
)

$ErrorActionPreference = 'Stop'
$compiler = Get-Command -Name $MonkeyC -CommandType Application -ErrorAction SilentlyContinue | Select-Object -First 1
if (-not $compiler -and $MonkeyC -eq 'monkeyc' -and $env:APPDATA) {
    $currentSdk = Join-Path $env:APPDATA 'Garmin/ConnectIQ/current-sdk.cfg'
    if (Test-Path -LiteralPath $currentSdk) {
        $sdkRoot = (Get-Content -LiteralPath $currentSdk -Raw).Trim()
        $compiler = Get-Command -Name (Join-Path $sdkRoot 'bin/monkeyc.bat') -CommandType Application
    }
}
if (-not $compiler) {
    throw "Activez le SDK dans Connect IQ SDK Manager ou indiquez le chemin de monkeyc avec -MonkeyC."
}
$output = Join-Path $PSScriptRoot "bin/$Device/HeavyFit.prg"
New-Item -ItemType Directory -Force -Path (Split-Path -Parent $output) | Out-Null

$temporaryKey = $null
try {
    if ($LocalDevelopmentKey) {
        if (-not $IsWindows -or $PSVersionTable.PSVersion.Major -lt 7) {
            throw 'La clé de développement locale nécessite PowerShell 7 sur Windows.'
        }
        # Keep a stable development identity across USB updates. Only this Windows
        # account can unprotect the key. monkeyc requires a temporary DER file.
        $directory = Join-Path $env:LOCALAPPDATA 'FamilyFit/ConnectIQ'
        New-Item -ItemType Directory -Force -Path $directory | Out-Null
        $protectedFile = Join-Path $directory 'FamilyFitReps.dpapi'
        $scope = [Security.Cryptography.DataProtectionScope]::CurrentUser
        if (-not (Test-Path -LiteralPath $protectedFile)) {
            $rsa = [Security.Cryptography.RSA]::Create(4096)
            try {
                $encrypted = [Security.Cryptography.ProtectedData]::Protect($rsa.ExportPkcs8PrivateKey(), $null, $scope)
                $stream = [IO.File]::Open($protectedFile, [IO.FileMode]::CreateNew)
                try { $stream.Write($encrypted, 0, $encrypted.Length) } finally { $stream.Dispose() }
            } finally { $rsa.Dispose() }
        }
        $temporaryKey = Join-Path $directory ("build-" + [guid]::NewGuid().ToString('N') + ".der")
        $keyPath = $temporaryKey
        [IO.File]::WriteAllBytes($keyPath, [Security.Cryptography.ProtectedData]::Unprotect(
            [IO.File]::ReadAllBytes($protectedFile), $null, $scope))
    } else {
        $keyPath = (Resolve-Path -LiteralPath $DeveloperKey).ProviderPath
    }

    Push-Location -LiteralPath $PSScriptRoot
    try {
        & $compiler.Source -f monkey.jungle -d $Device -y $keyPath -o $output -r -w
        if ($LASTEXITCODE -ne 0) {
            throw "Échec de la compilation pour $Device (code $LASTEXITCODE)."
        }
        Write-Output $output
    } finally { Pop-Location }
} finally {
    if ($temporaryKey -and (Test-Path -LiteralPath $temporaryKey)) {
        Remove-Item -LiteralPath $temporaryKey
    }
}
