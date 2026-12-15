param(
    [Parameter(Mandatory)] [string] $Image,
    [Parameter(Mandatory)] [string] $Evidence
)

$ErrorActionPreference = 'Stop'
if (-not $IsWindows) {
    throw 'This check requires native Windows and PowerShell 7.'
}

$sourceImage = (Resolve-Path -LiteralPath $Image).Path
$evidenceDirectory = (New-Item -ItemType Directory -Path $Evidence -Force).FullName
$scratch = Join-Path ([System.IO.Path]::GetTempPath()) "NChess verification $([guid]::NewGuid())"
$installed = Join-Path $scratch 'Installed app'
$launcher = Join-Path $installed 'NChess.exe'
$resultFile = Join-Path $scratch 'smoke result.txt'
$firewallGroup = "NChess acceptance $([guid]::NewGuid())"
$process = $null

try {
    New-Item -ItemType Directory -Path $scratch | Out-Null
    Copy-Item -LiteralPath $sourceImage -Destination $installed -Recurse
    $app = Join-Path $installed 'app'
    $expectedFiles = @(
        $launcher
        (Join-Path $app 'LICENSE.md')
        (Join-Path $app 'licenses\CC-BY-4.0.txt')
        (Join-Path $app 'licenses\CC0-1.0.txt')
        (Join-Path $app 'THIRD-PARTY-NOTICES.md')
        (Join-Path $app 'licenses\NeitzelLib-MIT.txt')
        (Join-Path $app 'licenses\OpenJFX-GPL-2.0-Classpath.txt')
        (Join-Path $app 'licenses\JetBrains-Annotations-Apache-2.0.txt')
        (Join-Path $app 'licenses\SLF4J-MIT.txt')
        (Join-Path $app 'licenses\openjfx-notices\jpeg_fx.md')
        (Join-Path $installed 'runtime\release')
        (Join-Path $installed 'runtime\bin\server\jvm.dll')
    )
    foreach ($file in $expectedFiles) {
        if (-not (Test-Path -LiteralPath $file -PathType Leaf)) {
            throw "Missing application image file $file"
        }
    }

    $version = (Get-Item -LiteralPath $launcher).VersionInfo
    if ($version.CompanyName -ne 'Konrad Neitzel' -or $version.FileDescription -ne 'NChess von Konrad Neitzel') {
        throw 'Missing author in the Windows launcher properties.'
    }

    $modules = @(Get-ChildItem -LiteralPath (Join-Path $app 'fx') -File -Filter '*.jar')
    if ($modules.Count -ne 3) {
        throw 'Expected exactly three named JavaFX module JARs.'
    }
    foreach ($module in @('base', 'graphics', 'controls')) {
        if (@($modules | Where-Object Name -Like "javafx-$module-*-win*.jar").Count -ne 1) {
            throw "Missing platform-specific JavaFX module $module."
        }
    }

    # Extract the icon Windows associates with the installed executable.
    Add-Type -AssemblyName System.Drawing
    $icon = [System.Drawing.Icon]::ExtractAssociatedIcon($launcher)
    $bitmap = $icon.ToBitmap()
    try {
        $bitmap.Save((Join-Path $evidenceDirectory 'launcher.png'), [System.Drawing.Imaging.ImageFormat]::Png)
        $base = $bitmap.GetPixel([int]($bitmap.Width * 0.5), [int]($bitmap.Height * 0.8))
        if ($base.R -lt 200 -or $base.G -lt 130 -or $base.B -gt 140) {
            throw 'Unexpected Windows launcher artwork.'
        }
    } finally {
        $bitmap.Dispose()
        $icon.Dispose()
    }

    # Record version and digest for both providers, even for identical basenames.
    $graphics = ($modules | Where-Object Name -Like 'javafx-graphics-*-win*.jar').FullName
    $fx = Join-Path $scratch 'javafx'
    [IO.Compression.ZipFile]::ExtractToDirectory($graphics, $fx)
    $files = foreach ($root in @($fx, (Join-Path $installed 'runtime'))) {
        foreach ($file in Get-ChildItem -LiteralPath $root -File -Recurse -Filter '*.dll') {
            $info = $file.VersionInfo
            $version = '{0}.{1}.{2}.{3}' -f $info.FileMajorPart, $info.FileMinorPart, $info.FileBuildPart, $info.FilePrivatePart
            [pscustomobject]@{
                Origin = Split-Path $root -Leaf
                File = [IO.Path]::GetRelativePath($root, $file.FullName)
                Version = $version
                Company = $info.CompanyName
                SHA256 = (Get-FileHash -LiteralPath $file.FullName).Hash
            }
        }
    }
    $files | Export-Csv -NoTypeInformation -LiteralPath (Join-Path $evidenceDirectory 'native.csv')
    Copy-Item -LiteralPath (Join-Path $env:JAVA_HOME 'release') -Destination (Join-Path $evidenceDirectory 'jdk.txt')
    $actual = Join-Path $installed 'runtime\lib\modules'
    # Recreate jpackage's stripped runtime from the runner's exact JDK.
    $modulesLine = Get-Content -LiteralPath (Join-Path $installed 'runtime\release') |
        Where-Object { $_ -like 'MODULES=*' }
    $names = ($modulesLine.Split('"')[1] -split ' ') -join ','
    $rebuilt = Join-Path $scratch 'regenerated'
    & (Join-Path $env:JAVA_HOME 'bin\jlink.exe') --add-modules $names --strip-native-commands --strip-debug --no-man-pages --no-header-files --output $rebuilt
    if ($LASTEXITCODE) { throw 'Cannot rebuild Java modules.' }
    $reference = Join-Path $rebuilt 'lib\modules'
    foreach ($pair in @(@('image',$actual), @('rebuilt',$reference))) {
        $directory = Join-Path $scratch $pair[0]
        & (Join-Path $env:JAVA_HOME 'bin\jimage.exe') extract --dir $directory $pair[1]
        if ($LASTEXITCODE) { throw 'Cannot inspect Java modules.' }
        $rows = foreach ($item in [IO.Directory]::EnumerateFiles($directory, '*', [IO.SearchOption]::AllDirectories)) {
            $stream = [IO.File]::OpenRead($item)
            try {
                $digest = [Convert]::ToHexString([Security.Cryptography.SHA256]::HashData($stream))
                "$digest  $([IO.Path]::GetRelativePath($directory, $item))"
            } finally { $stream.Dispose() }
        }
        $rows | Set-Content -LiteralPath (Join-Path $evidenceDirectory ($pair[0] + '-modules.sha256'))
    }

    $inventory = Get-ChildItem -LiteralPath $app -File -Recurse | ForEach-Object {
        $hash = (Get-FileHash -LiteralPath $_.FullName -Algorithm SHA256).Hash
        "$hash  $([System.IO.Path]::GetRelativePath($installed, $_.FullName))"
    }
    $inventory | Set-Content -LiteralPath (Join-Path $evidenceDirectory 'app-inventory.sha256')
    Copy-Item -LiteralPath (Join-Path $installed 'runtime\release') -Destination (Join-Path $evidenceDirectory 'runtime-release.txt')
    Get-CimInstance Win32_OperatingSystem | Select-Object Caption, Version, BuildNumber, OSArchitecture |
        Format-List | Out-String | Set-Content -LiteralPath (Join-Path $evidenceDirectory 'windows.txt')

    $profiles = Get-NetFirewallProfile -PolicyStore ActiveStore
    if (@($profiles).Count -ne 3 -or @($profiles | Where-Object { $_.Enabled -ne 'True' }).Count -gt 0) {
        throw 'Windows Defender Firewall must be enabled for all profiles.'
    }
    $programs = @($launcher)
    foreach ($name in @('java.exe', 'javaw.exe')) {
        $runtimeLauncher = Join-Path $installed "runtime\bin\$name"
        if (Test-Path -LiteralPath $runtimeLauncher -PathType Leaf) {
            $programs += $runtimeLauncher
        }
    }
    foreach ($program in $programs) {
        foreach ($direction in @('Inbound', 'Outbound')) {
            $ruleName = "NChess-$([guid]::NewGuid())"
            $block = @{
                Name = $ruleName
                DisplayName = $ruleName
                Group = $firewallGroup
                Direction = $direction
                Action = 'Block'
                Program = $program
                Profile = 'Any'
                Enabled = 'True'
            }
            New-NetFirewallRule @block | Out-Null
            $rule = Get-NetFirewallRule -Name $ruleName -PolicyStore ActiveStore
            $filter = Get-NetFirewallApplicationFilter -AssociatedNetFirewallRule $rule
            if ($rule.Action -ne 'Block' -or $rule.Enabled -ne 'True' -or $rule.Direction -ne $direction -or
                    $rule.Profile -ne 'Any' -or $filter.Program -ne $program) {
                throw "Could not verify an active $direction firewall block for $program."
            }
            "$($rule.Direction): $($rule.Action), $($rule.Profile), $($filter.Program)" |
                Add-Content -LiteralPath (Join-Path $evidenceDirectory 'firewall.txt')
        }
    }

    $start = [System.Diagnostics.ProcessStartInfo]::new($launcher)
    $start.UseShellExecute = $false
    $start.WorkingDirectory = $scratch
    $start.RedirectStandardOutput = $true
    $start.RedirectStandardError = $true
    $start.ArgumentList.Add('--smoke-test')
    $start.ArgumentList.Add("--smoke-result=$resultFile")
    $process = [System.Diagnostics.Process]::Start($start)
    $stdout = $process.StandardOutput.ReadToEndAsync()
    $stderr = $process.StandardError.ReadToEndAsync()
    if (-not $process.WaitForExit(90000)) {
        throw 'The packaged NChess launcher timed out.'
    }
    $stdout.GetAwaiter().GetResult() | Set-Content -LiteralPath (Join-Path $evidenceDirectory 'launcher.stdout.txt')
    $stderr.GetAwaiter().GetResult() | Set-Content -LiteralPath (Join-Path $evidenceDirectory 'launcher.stderr.txt')
    "exitCode=$($process.ExitCode)" | Set-Content -LiteralPath (Join-Path $evidenceDirectory 'launcher-exit.txt')
    if ($process.ExitCode -ne 0 -or -not (Test-Path -LiteralPath $resultFile -PathType Leaf)) {
        throw "The packaged launcher did not complete its smoke test (exit code $($process.ExitCode))."
    }
    $result = Get-Content -LiteralPath $resultFile -Raw
    if ($result.Trim() -ne ('NChess offline check passed: legal game, paused live study, B20, defensive fork line, ' +
            'exact rook mate, native document and annotated PGN round-trip.')) {
        throw 'The packaged launcher did not return the full acceptance result.'
    }
    Copy-Item -LiteralPath $resultFile -Destination (Join-Path $evidenceDirectory 'smoke-result.txt')
    Write-Output $result.Trim()
} finally {
    if ($null -ne $process) {
        if (-not $process.HasExited) {
            $process.Kill($true)
            $process.WaitForExit()
        }
        $process.Dispose()
    }
    Get-NetFirewallRule -Group $firewallGroup -ErrorAction SilentlyContinue | Remove-NetFirewallRule
    if (Test-Path -LiteralPath $scratch) {
        Remove-Item -LiteralPath $scratch -Recurse -Force
    }
}
