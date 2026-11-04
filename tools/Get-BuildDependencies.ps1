param(
    [string]$DependencyDirectory = (Join-Path $PSScriptRoot '../vendor'),
    [switch]$VerifyOnly
)
$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot -Parent
$hashes = Get-Content (Join-Path $root 'migration/dependencies.json') -Raw | ConvertFrom-Json
$downloads = @{
    'cobblemon-neoforge-1.8.0.jar' = 'https://cdn.modrinth.com/data/MdwFAVRL/versions/2oL01rSF/Cobblemon-neoforge-1.8.0%2B1.21.1.jar'
    'rctapi-neoforge-1.21.1-0.15.2-beta.jar' = 'https://cdn.modrinth.com/data/CBfM2yw7/versions/zpphgptV/rctapi-neoforge-1.21.1-0.15.2-beta.jar'
    'rctmod-neoforge-1.21.1-0.18.1-beta.jar' = 'https://cdn.modrinth.com/data/lRwTUnD7/versions/qyxrdzND/rctmod-neoforge-1.21.1-0.18.1-beta.jar'
}
if (-not $VerifyOnly) { New-Item -ItemType Directory -Force -Path $DependencyDirectory | Out-Null }
foreach ($name in ($downloads.Keys | Sort-Object)) {
    $target = Join-Path $DependencyDirectory $name
    $expected = $hashes.('vendor/' + $name)
    if (-not (Test-Path -LiteralPath $target)) {
        if ($VerifyOnly) { throw "Missing dependency: $name" }
        $temporary = $target + '.download'
        try {
            Write-Host "Downloading $name from Modrinth..."
            Invoke-WebRequest -Uri $downloads[$name] -OutFile $temporary
            if ((Get-FileHash -LiteralPath $temporary -Algorithm SHA256).Hash.ToLowerInvariant() -ne $expected) {
                throw "Checksum mismatch: $name"
            }
            Move-Item -LiteralPath $temporary -Destination $target
        } finally {
            if (Test-Path -LiteralPath $temporary) { Remove-Item -LiteralPath $temporary }
        }
    }
    if ((Get-FileHash -LiteralPath $target -Algorithm SHA256).Hash.ToLowerInvariant() -ne $expected) {
        throw "Checksum mismatch: $name. Restore the exact dependency listed in migration/dependencies.json."
    }
    Write-Host "Verified $name"
}
