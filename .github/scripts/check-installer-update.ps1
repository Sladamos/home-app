# Installs older HomeApp releases, leaves HomeApp running or closed, installs the new
# installer the way the updater does and checks that a restart of the computer keeps
# every file and that the new HomeApp starts. Then cuts an update off in the middle,
# signs in again and gives the updater a broken installer (ADR-0043).
param(
    [Parameter(Mandatory = $true)] [string] $Installer,
    [Parameter(Mandatory = $true)] [string] $Version,
    [Parameter(Mandatory = $true)] [string[]] $From,
    [Parameter(Mandatory = $true)] [string] $LauncherClasses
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

function Wait-HomeAppAddress([string] $localAppData) {
    $address = Join-Path $localAppData 'HomeApp\instance.address'
    for ($second = 0; $second -lt 120; $second++) {
        if (Test-Path $address) {
            return (Get-Content $address -Raw).Trim()
        }
        Start-Sleep -Seconds 1
    }
    return $null
}

function Start-WithLocalAppData([string] $localAppData, [string] $program, [string[]] $arguments) {
    $environment = [Environment]::GetEnvironmentVariable('LOCALAPPDATA')
    [Environment]::SetEnvironmentVariable('LOCALAPPDATA', $localAppData)
    try {
        if ($arguments) {
            return Start-Process $program -PassThru -ArgumentList $arguments
        }
        return Start-Process $program -PassThru
    } finally {
        [Environment]::SetEnvironmentVariable('LOCALAPPDATA', $environment)
    }
}

function Start-HomeApp([string] $localAppData) {
    Remove-Item (Join-Path $localAppData 'HomeApp\instance.address') -ErrorAction Ignore
    Start-WithLocalAppData $localAppData (Join-Path $installed 'HomeApp.exe') @() | Out-Null
    return Wait-HomeAppAddress $localAppData
}

function Get-AnswerProblems([string] $address, [string] $who) {
    if (-not $address) {
        return @("$who did not start")
    }
    $port = ([Uri] $address).Port
    try {
        $answer = Invoke-WebRequest "http://127.0.0.1:$port/api/core/modules" -UseBasicParsing -TimeoutSec 30 -SkipHttpErrorCheck
        if ($answer.StatusCode -ne 200) { return @("$who answers $($answer.StatusCode)") }
    } catch {
        return @("$who does not answer: $($_.Exception.Message)")
    }
    return @()
}

function Get-VersionProblems([string] $expected) {
    $config = Join-Path $installed 'app\HomeApp.cfg'
    $line = Get-Content $config -ErrorAction Ignore | Select-String "app-version=$([regex]::Escape($expected))$"
    if ($line) { return @() }
    return @("the installed version is not $expected")
}

function Get-InstallProblems([string] $expected) {
    $missing = @(Get-MissingFiles)
    $problems = @()
    if ($missing.Count -gt 0) { $problems += "$($missing.Count) files are missing, such as $($missing[0])" }
    return $problems + @(Get-VersionProblems $expected)
}

function Get-NextSignInMark {
    $key = 'HKCU:\Software\Microsoft\Windows\CurrentVersion\RunOnce'
    return (Get-ItemProperty $key -Name HomeAppUpdate -ErrorAction Ignore).HomeAppUpdate
}

# HomeApp remembers shown and put off versions there; anything else is rubbish.
function Get-LeftoverProblems([string] $updates, [string[]] $alsoAllowed = @(), [int] $keptInstallers = 1) {
    $problems = @()
    $names = @('install-update\.cmd', 'install-update\.log', 'install-back\.log', 'seen\.properties', 'put-off\.properties') + $alsoAllowed
    $allowed = '^(HomeApp-[0-9.]+\.msi|' + ($names -join '|') + ')$'
    # HomeApp removes the older installers in the background after it started.
    for ($second = 0; $second -lt 60; $second++) {
        $installers = @(Get-ChildItem $updates -Filter 'HomeApp-*.msi' -File -ErrorAction Ignore)
        if ($installers.Count -le $keptInstallers) { break }
        Start-Sleep -Seconds 1
    }
    $files = @(Get-ChildItem $updates -Recurse -File -ErrorAction Ignore)
    $unexpected = @($files | Where-Object { $_.Name -notmatch $allowed })
    if ($unexpected.Count -gt 0) { $problems += "the updates folder keeps $($unexpected.Name -join ', ')" }
    $installers = @($files | Where-Object { $_.Name -like 'HomeApp-*.msi' })
    if ($installers.Count -gt $keptInstallers) { $problems += "the updates folder keeps $($installers.Count) installers: $($installers.Name -join ', ')" }
    $megabytes = [Math]::Round((($files | Measure-Object Length -Sum).Sum) / 1MB)
    Write-Host "The updates folder holds $($files.Count) files, $megabytes MB: $($files.Name -join ', ')"
    return $problems
}

function Wait-ResultRead([string] $updates) {
    $result = Join-Path $updates 'update-result.txt'
    for ($second = 0; $second -lt 60; $second++) {
        if (-not (Test-Path $result)) { return @() }
        Start-Sleep -Seconds 1
    }
    return @('HomeApp did not read update-result.txt after starting')
}

function Report([string] $case, [string[]] $problems, [string] $works) {
    Write-Host '::endgroup::'
    if ($problems.Count -gt 0) {
        $script:failures += "${case}: $($problems -join '; ')"
        Write-Host "::error::$case breaks HomeApp: $($problems -join '; ')"
    } else {
        Write-Host "$case $works"
    }
}

function New-CaseFolder([string] $name) {
    $folder = Join-Path $work $name
    $localAppData = Join-Path $folder 'local'
    New-Item -ItemType Directory -Force (Join-Path $localAppData 'HomeApp\config') | Out-Null
    New-Item -ItemType Directory -Force (Join-Path $localAppData 'HomeApp\updates') | Out-Null
    Set-Content (Join-Path $localAppData 'HomeApp\config\application.properties') 'spring.profiles.active=local'
    return $folder
}

function Install-Release([string] $old, [string] $folder) {
    Remove-HomeApp
    $oldInstaller = Join-Path $folder 'old'
    gh release download "core-pc-v$old" -R $env:GITHUB_REPOSITORY -p '*.msi' -D $oldInstaller | Out-Null
    if ($LASTEXITCODE -ne 0) { throw "The installer of $old could not be downloaded" }
    $oldMsi = (Get-ChildItem $oldInstaller -Filter '*.msi' | Select-Object -First 1).FullName
    $exit = Install-Quietly $oldMsi (Join-Path $folder 'old.log')
    if ($exit -ne 0) { throw "HomeApp $old could not be installed: $exit" }
    return $oldMsi
}

function Write-UpdateScript([string] $folder, [string] $wanted, [string] $kept) {
    $finished = Start-Process cmd.exe -Wait -PassThru -ArgumentList '/c', 'exit'
    $script = Join-Path $folder 'local\HomeApp\updates\install-update.cmd'
    & java -cp $LauncherClasses (Join-Path $PSScriptRoot 'WriteUpdateScript.java') $script $finished.Id $wanted $kept (Join-Path $installed 'HomeApp.exe')
    if ($LASTEXITCODE -ne 0) { throw 'The update script could not be written' }
    return $script
}

function Wait-Exit($process, [int] $seconds) {
    if (-not $process.WaitForExit($seconds * 1000)) {
        $process | Stop-Process -Force -ErrorAction Ignore
        return $false
    }
    return $true
}

foreach ($old in $From) {
    foreach ($running in @($true, $false)) {
        $case = "from $old, HomeApp " + $(if ($running) { 'running' } else { 'closed' })
        Write-Host "::group::$case"
        $folder = New-CaseFolder "$old-$running"
        $localAppData = Join-Path $folder 'local'
        Install-Release $old $folder | Out-Null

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
        $problems += @(Get-InstallProblems $Version)

        if ($problems.Count -eq 0) {
            $address = Start-HomeApp $localAppData
            $problems += @(Get-AnswerProblems $address 'the new HomeApp')
            Stop-HomeApp
        }
        Report "Updating HomeApp $case" $problems 'keeps it working'
    }
}

$previous = $From[-1]

# A hard stop (power cut, task manager) leaves the instance files behind; the next start must not trust them.
Write-Host '::group::start again after a hard stop'
$folder = New-CaseFolder 'hard-stop'
$localAppData = Join-Path $folder 'local'
Remove-HomeApp
$exit = Install-Quietly $Installer (Join-Path $folder 'install.log')
$problems = @()
if ($exit -ne 0) { $problems += "the installer ended with $exit" }
$address = Start-HomeApp $localAppData
$problems += @(Get-AnswerProblems $address 'HomeApp')
Get-HomeAppProcesses | Stop-Process -Force -ErrorAction Ignore
Start-Sleep -Seconds 2
$address = Start-HomeApp $localAppData
$problems += @(Get-AnswerProblems $address 'HomeApp after a hard stop')
Stop-HomeApp
Report 'Starting HomeApp again after a hard stop' $problems 'works'

# Another program may hold the ports HomeApp prefers (her computer used port 80).
Write-Host '::group::start with the preferred ports taken'
$listeners = @()
$problems = @()
foreach ($port in 80, 41810) {
    try {
        $listener = [System.Net.Sockets.TcpListener]::new([System.Net.IPAddress]::Loopback, $port)
        $listener.Start()
        $listeners += $listener
    } catch {
        Write-Host "Port $port is already closed to programs here, so HomeApp cannot use it either"
    }
}
$address = Start-HomeApp $localAppData
$problems += @(Get-AnswerProblems $address 'HomeApp with ports 80 and 41810 taken')
if ($address -and @(80, 41810) -contains ([Uri] $address).Port) { $problems += "HomeApp says it uses a taken port: $address" }
Stop-HomeApp
$listeners | ForEach-Object { $_.Stop() }
Report 'Starting HomeApp with its ports taken' $problems 'works'

# The computer goes off while the updater copies files: the next sign-in finishes the update.
Write-Host "::group::update from $previous cut off in the middle"
$folder = New-CaseFolder 'cut-off'
$localAppData = Join-Path $folder 'local'
$updates = Join-Path $localAppData 'HomeApp\updates'
$oldMsi = Install-Release $previous $folder
$wanted = Join-Path $updates "HomeApp-$Version.msi"
$kept = Join-Path $updates "HomeApp-$previous.msi"
Copy-Item $Installer $wanted
Copy-Item $oldMsi $kept
$script = Write-UpdateScript $folder $wanted $kept
$updater = Start-WithLocalAppData $localAppData cmd.exe @('/c', "`"$script`"")
$log = Join-Path $updates 'install-update.log'
for ($i = 0; $i -lt 1200; $i++) {
    if ((Test-Path $log) -and (Select-String -Path $log -Pattern 'Action start .*: InstallFiles\.' -Quiet)) { break }
    Start-Sleep -Milliseconds 100
}
Start-Sleep -Milliseconds 1500
$updater | Stop-Process -Force -ErrorAction Ignore
Get-Process msiexec -ErrorAction Ignore | Stop-Process -Force -ErrorAction Ignore
Start-Sleep -Seconds 5
$broken = @(Get-MissingFiles).Count
Write-Host "Files missing after the cut: $broken"
if ($broken -eq 0) { Write-Host '::warning::The cut came too late to break HomeApp; the sign-in is still checked' }
$problems = @()
$mark = Get-NextSignInMark
if (-not $mark) {
    $problems += 'nothing asks Windows to finish the update at the next sign-in'
} else {
    Write-Host "At the next sign-in Windows runs: $mark"
    $signIn = Start-WithLocalAppData $localAppData cmd.exe @($mark -replace '^cmd\.exe\s+', '')
    if (-not (Wait-Exit $signIn 600)) { $problems += 'finishing the update at sign-in took over 10 minutes' }
    $problems += @(Get-InstallProblems $Version)
    if (Get-NextSignInMark) { $problems += 'the update is still left for the next sign-in' }
    $result = Get-Content (Join-Path $updates 'update-result.txt') -ErrorAction Ignore
    if ($result -ne 'installed') { $problems += "the updater wrote '$result' instead of installed" }
    $address = Wait-HomeAppAddress $localAppData
    $problems += @(Get-AnswerProblems $address 'HomeApp after the sign-in')
    $problems += @(Wait-ResultRead $updates)
    $problems += @(Get-LeftoverProblems $updates)
}
Stop-HomeApp
Report "Signing in after an update from $previous was cut off" $problems 'finishes it'

# The updater gets an installer that cannot be opened: it tries again, then goes back to the kept version.
Write-Host "::group::broken installer for an update from $previous"
$folder = New-CaseFolder 'broken-installer'
$localAppData = Join-Path $folder 'local'
$updates = Join-Path $localAppData 'HomeApp\updates'
$oldMsi = Install-Release $previous $folder
$wanted = Join-Path $updates "HomeApp-$Version.msi"
$kept = Join-Path $updates "HomeApp-$previous.msi"
$bytes = [System.IO.File]::ReadAllBytes($Installer)
$start = [byte[]]::new(1MB)
[Array]::Copy($bytes, $start, 1MB)
[System.IO.File]::WriteAllBytes($wanted, $start)
Copy-Item $oldMsi $kept
$script = Write-UpdateScript $folder $wanted $kept
$updater = Start-WithLocalAppData $localAppData cmd.exe @('/c', "`"$script`"")
$problems = @()
if (-not (Wait-Exit $updater 600)) { $problems += 'the updater took over 10 minutes' }
$problems += @(Get-InstallProblems $previous)
if (Get-NextSignInMark) { $problems += 'the update is still left for the next sign-in' }
$result = Get-Content (Join-Path $updates 'update-result.txt') -ErrorAction Ignore
if ($result -notlike 'failed *') { $problems += "the updater wrote '$result' instead of failed" }
$address = Wait-HomeAppAddress $localAppData
$problems += @(Get-AnswerProblems $address "HomeApp $previous after the failed update")
# The version it went back to may be older than this release and not read the result yet; the next update overwrites it.
# The broken installer stays next to the kept one until the next update replaces it.
$problems += @(Get-LeftoverProblems $updates @('update-result\.txt') 2)
Stop-HomeApp
Report "A broken installer for an update from $previous" $problems 'leaves the working version'

# Uninstalling leaves no program files and no mark for the next sign-in.
Write-Host '::group::uninstall'
Stop-HomeApp
$problems = @()
$keys = 'HKLM:\SOFTWARE\Microsoft\Windows\CurrentVersion\Uninstall\*'
foreach ($product in Get-ItemProperty $keys -ErrorAction Ignore | Where-Object { $_.DisplayName -eq 'HomeApp' }) {
    $removal = Start-Process msiexec -Wait -PassThru -ArgumentList '/x', $product.PSChildName, '/qn', '/norestart'
    if ($removal.ExitCode -ne 0) { $problems += "uninstalling ended with $($removal.ExitCode)" }
}
if (Test-Path $installed) {
    $left = @(Get-ChildItem $installed -Recurse -File -ErrorAction Ignore)
    $problems += "uninstalling leaves $installed with $($left.Count) files, such as $($left[0].FullName)"
}
if (Get-NextSignInMark) { $problems += 'uninstalling leaves the update for the next sign-in' }
Report 'Uninstalling HomeApp' $problems 'leaves nothing in Program Files'

Remove-HomeApp
if ($failures.Count -gt 0) {
    exit 1
}
