# Installs older HomeApp releases, leaves HomeApp running or closed, installs the new
# installer the way the updater does and checks that a restart of the computer keeps
# every file and that the new HomeApp starts (ADR-0043).
param(
    [Parameter(Mandatory = $true)] [string] $Installer,
    [Parameter(Mandatory = $true)] [string] $Version,
    [Parameter(Mandatory = $true)] [string[]] $From
)

$ErrorActionPreference = 'Stop'
$installed = 'C:\Program Files\HomeApp'
$work = Join-Path $env:RUNNER_TEMP 'installer-update'
$failures = @()

function Get-HomeAppProcesses {
    Get-Process -ErrorAction Ignore | Where-Object { $_.Path -like "$installed\*" }
}

function Stop-HomeApp {
    Get-HomeAppProcesses | Stop-Process -Force -ErrorAction Ignore
    Start-Sleep -Seconds 2
}

function Remove-HomeApp {
    Stop-HomeApp
    $keys = 'HKLM:\SOFTWARE\Microsoft\Windows\CurrentVersion\Uninstall\*'
    foreach ($product in Get-ItemProperty $keys -ErrorAction Ignore | Where-Object { $_.DisplayName -eq 'HomeApp' }) {
        $code = $product.PSChildName
        Start-Process msiexec -Wait -ArgumentList '/x', $code, '/qn' | Out-Null
    }
    if (Test-Path $installed) {
        Remove-Item $installed -Recurse -Force -ErrorAction Ignore
    }
}

function Install-Quietly([string] $msi, [string] $log) {
    $process = Start-Process msiexec -Wait -PassThru -ArgumentList '/i', "`"$msi`"", '/qn', '/norestart', '/l*v', "`"$log`""
    return $process.ExitCode
}

function Get-FilesRemovedAtRestart {
    $key = 'HKLM:\SYSTEM\CurrentControlSet\Control\Session Manager'
    $operations = @((Get-ItemProperty $key -Name PendingFileRenameOperations -ErrorAction Ignore).PendingFileRenameOperations)
    $removed = @()
    for ($i = 0; $i + 1 -lt $operations.Count; $i += 2) {
        if ($operations[$i] -like "*$installed*" -and [string]::IsNullOrEmpty($operations[$i + 1])) {
            $removed += $operations[$i]
        }
    }
    return $removed
}

function Get-MissingFiles {
    $app = Join-Path $installed 'app'
    $config = Join-Path $app 'HomeApp.cfg'
    if (-not (Test-Path $config)) {
        return @($config)
    }
    $files = @('home-app-launcher-1.0.jar') + (Get-Content $config |
        Select-String '^app\.classpath=\$APPDIR\\(.*)$' |
        ForEach-Object { $_.Matches[0].Groups[1].Value })
    return @($files | Where-Object { -not (Test-Path (Join-Path $app $_)) }) +
        @("$installed\HomeApp.exe", "$installed\runtime\bin\java.dll" | Where-Object { -not (Test-Path $_) })
}

function Start-HomeApp([string] $localAppData) {
    $folder = Join-Path $localAppData 'HomeApp'
    Remove-Item (Join-Path $folder 'instance.address') -ErrorAction Ignore
    $environment = [Environment]::GetEnvironmentVariable('LOCALAPPDATA')
    [Environment]::SetEnvironmentVariable('LOCALAPPDATA', $localAppData)
    try {
        Start-Process (Join-Path $installed 'HomeApp.exe') | Out-Null
    } finally {
        [Environment]::SetEnvironmentVariable('LOCALAPPDATA', $environment)
    }
    $address = Join-Path $folder 'instance.address'
    for ($second = 0; $second -lt 120; $second++) {
        if (Test-Path $address) {
            return (Get-Content $address -Raw).Trim()
        }
        Start-Sleep -Seconds 1
    }
    return $null
}

foreach ($old in $From) {
    foreach ($running in @($true, $false)) {
        $case = "from $old, HomeApp " + $(if ($running) { 'running' } else { 'closed' })
        Write-Host "::group::$case"
        $folder = Join-Path $work "$old-$running"
        $localAppData = Join-Path $folder 'local'
        New-Item -ItemType Directory -Force (Join-Path $localAppData 'HomeApp\config') | Out-Null
        Set-Content (Join-Path $localAppData 'HomeApp\config\application.properties') 'spring.profiles.active=local'

        Remove-HomeApp
        $oldInstaller = Join-Path $folder 'old'
        gh release download "core-pc-v$old" -R $env:GITHUB_REPOSITORY -p '*.msi' -D $oldInstaller
        if ($LASTEXITCODE -ne 0) { throw "The installer of $old could not be downloaded" }
        $oldMsi = (Get-ChildItem $oldInstaller -Filter '*.msi' | Select-Object -First 1).FullName
        $exit = Install-Quietly $oldMsi (Join-Path $folder 'old.log')
        if ($exit -ne 0) { throw "HomeApp $old could not be installed: $exit" }

        if ($running) {
            $address = Start-HomeApp $localAppData
            if (-not (Get-HomeAppProcesses)) { throw "HomeApp $old did not start before the update" }
            Write-Host "HomeApp $old runs at $address"
        }

        $removedBefore = @(Get-FilesRemovedAtRestart)
        $log = Join-Path $folder 'update.log'
        $process = Start-Process msiexec -Wait -PassThru -ArgumentList '/i', "`"$Installer`"", '/passive', '/norestart', '/l*v', "`"$log`""
        $problems = @()
        if ($process.ExitCode -ne 0) { $problems += "the installer ended with $($process.ExitCode)" }
        if (Get-HomeAppProcesses) { $problems += 'the old HomeApp still runs' }
        $removed = @(Get-FilesRemovedAtRestart | Where-Object { $removedBefore -notcontains $_ })
        if ($removed.Count -gt 0) { $problems += "a restart would remove $($removed.Count) files, such as $($removed[0])" }
        $missing = @(Get-MissingFiles)
        if ($missing.Count -gt 0) { $problems += "$($missing.Count) files are missing, such as $($missing[0])" }
        $versionLine = Get-Content (Join-Path $installed 'app\HomeApp.cfg') -ErrorAction Ignore | Select-String "app-version=$([regex]::Escape($Version))$"
        if (-not $versionLine) { $problems += "the installed version is not $Version" }

        if ($problems.Count -eq 0) {
            $address = Start-HomeApp $localAppData
            if (-not $address) {
                $problems += 'the new HomeApp did not start'
            } else {
                $local = ([Uri] $address).Port
                try {
                    $answer = Invoke-WebRequest "http://127.0.0.1:$local/api/core/modules" -UseBasicParsing -TimeoutSec 30 -SkipHttpErrorCheck
                    if ($answer.StatusCode -ne 200) { $problems += "the new HomeApp answers $($answer.StatusCode)" }
                } catch {
                    $problems += "the new HomeApp does not answer: $($_.Exception.Message)"
                }
            }
            Stop-HomeApp
        }
        Write-Host '::endgroup::'
        if ($problems.Count -gt 0) {
            $failures += "${case}: $($problems -join '; ')"
            Write-Host "::error::Updating HomeApp $case breaks it: $($problems -join '; ')"
        } else {
            Write-Host "Updating HomeApp $case keeps it working"
        }
    }
}

Remove-HomeApp
if ($failures.Count -gt 0) {
    exit 1
}
