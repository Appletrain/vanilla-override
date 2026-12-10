param([Parameter(ValueFromRemainingArguments=$true)][string[]]$GradleArguments = @('build'))
$ErrorActionPreference = 'Stop'
if (-not $env:JAVA_HOME -or -not (Test-Path "$env:JAVA_HOME\bin\javac.exe")) {
    Write-Error 'Set JAVA_HOME to your JDK 21 installation before running this script.'
    exit 1
}
$project = Split-Path $PSScriptRoot -Parent
$wrapper = Join-Path $project 'gradlew.bat'
$process = $null
$exitCode = 1
$owned = @{}
$marker = 'va-verification-' + [guid]::NewGuid().ToString('N')
$oldOptions = $env:JAVA_TOOL_OPTIONS
$env:JAVA_TOOL_OPTIONS = "$oldOptions -Dva.verification.id=$marker"
$failed = $false
$cleanupConfirmed = $false
try {
    $version = (& "$env:JAVA_HOME\bin\javac.exe" -version 2>&1 | Out-String).Trim()
    if ($LASTEXITCODE -ne 0 -or $version -notmatch '^javac 21(?:\.|$)') {
        throw 'JAVA_HOME must point to JDK 21.'
    }
    # The cmd wrapper accepts task/property arguments, not additional shell commands.
    foreach ($argument in $GradleArguments) {
        if ($argument -match '["&|<>^%!\r\n]') { throw 'Unsupported shell character in Gradle argument.' }
    }
    # cmd owns the wrapper; the unique JVM marker distinguishes it from other builds and games.
    $arguments = @($GradleArguments | ForEach-Object { '"' + $_.Replace('"', '') + '"' })
    $process = Start-Process -FilePath $env:ComSpec -ArgumentList "/d /s /c `"`"$wrapper`" $arguments --no-daemon`"" -WorkingDirectory $project -NoNewWindow -PassThru
    do {
        Get-CimInstance Win32_Process -Filter "Name = 'java.exe'" | Where-Object {
            $_.CommandLine -and $_.CommandLine.Contains($marker)
        } | ForEach-Object { $owned[$_.ProcessId] = $_.CreationDate }
        if (-not $process.HasExited) { Start-Sleep -Milliseconds 200 }
    } until ($process.HasExited)
    $process.WaitForExit()
    $exitCode = $process.ExitCode
} catch {
    $failed = $true
    Write-Warning "Gradle invocation failed: $_"
} finally {
    try {
        if ($process -and -not $process.HasExited) {
            $process.WaitForExit()
            $exitCode = $process.ExitCode
        }
        $deadline = (Get-Date).AddSeconds(120)
        do {
            $remaining = @(Get-CimInstance Win32_Process -Filter "Name = 'java.exe'" | Where-Object {
                ($_.CommandLine -and $_.CommandLine.Contains($marker)) -or
                ($owned.ContainsKey($_.ProcessId) -and $owned[$_.ProcessId] -eq $_.CreationDate)
            })
            if ($remaining.Count -eq 0) { break }
            Start-Sleep -Milliseconds 200
        } while ((Get-Date) -lt $deadline)
        & $wrapper --status --no-daemon
        # The status invocation also starts Java; include it in the final ownership check.
        $deadline = (Get-Date).AddSeconds(120)
        do {
            $remaining = @(Get-CimInstance Win32_Process -Filter "Name = 'java.exe'" | Where-Object {
                ($_.CommandLine -and $_.CommandLine.Contains($marker)) -or
                ($owned.ContainsKey($_.ProcessId) -and $owned[$_.ProcessId] -eq $_.CreationDate)
            })
            if ($remaining.Count -eq 0) { break }
            Start-Sleep -Milliseconds 200
        } while ((Get-Date) -lt $deadline)
        if ($remaining.Count -gt 0) {
            Write-Warning ('Owned Java processes have not exited: ' + ($remaining.ProcessId -join ', '))
            Write-Warning 'No process was terminated. Inspect these PIDs before any targeted cleanup.'
        } else {
            $cleanupConfirmed = $true
            Write-Host 'Verified: no Java process from this invocation remains.'
        }
    } catch { Write-Warning "Unable to confirm Java cleanup: $_" }
    $env:JAVA_TOOL_OPTIONS = $oldOptions
    Write-Host "Original Gradle exit code: $exitCode"
}
if ($exitCode -ne 0) { exit $exitCode }
if ($failed -or -not $cleanupConfirmed) { exit 2 }
exit 0
