$ErrorActionPreference = "Stop"

$mysqlHost = if ($env:MYSQL_HOST) { $env:MYSQL_HOST } else { "127.0.0.1" }
$mysqlPort = if ($env:MYSQL_PORT) { $env:MYSQL_PORT } else { "3306" }
$mysqlUser = if ($env:MYSQL_USER) { $env:MYSQL_USER } else { "root" }
$mysqlPassword = if ($env:MYSQL_PASSWORD) { $env:MYSQL_PASSWORD } else { "123456" }

$mysqlBin = "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe"
$sourceSql = "G:\poetize\sql\poetize.sql"
$initSql = "G:\Poetize-Companion-Pet\deploy\sql\init-companion-mysql8.sql"
$migrateSql = "G:\Poetize-Companion-Pet\deploy\sql\migrate-poetize-to-companion.sql"

function Invoke-MysqlCommand {
    param(
        [string[]]$ArgumentList,
        [string]$InputFile
    )

    $quotedArguments = foreach ($argument in $ArgumentList) {
        if ($argument -match '\s') {
            '"' + ($argument -replace '"', '\"') + '"'
        } else {
            $argument
        }
    }

    $startInfo = New-Object System.Diagnostics.ProcessStartInfo
    $startInfo.FileName = $mysqlBin
    $startInfo.Arguments = ($quotedArguments -join ' ')
    $startInfo.UseShellExecute = $false
    $startInfo.RedirectStandardInput = $true
    $startInfo.RedirectStandardOutput = $true
    $startInfo.RedirectStandardError = $true

    $process = New-Object System.Diagnostics.Process
    $process.StartInfo = $startInfo
    [void]$process.Start()

    if ($InputFile) {
        $stream = [System.IO.File]::OpenRead($InputFile)
        try {
            $stream.CopyTo($process.StandardInput.BaseStream)
        } finally {
            $stream.Dispose()
        }
    }

    $process.StandardInput.Close()
    $stdout = $process.StandardOutput.ReadToEnd()
    $stderr = $process.StandardError.ReadToEnd()
    $process.WaitForExit()

    if ($stdout) {
        Write-Output $stdout.TrimEnd()
    }
    if ($process.ExitCode -ne 0) {
        if ($stderr) {
            throw $stderr.Trim()
        }
        throw "mysql exited with code $($process.ExitCode)"
    }
    if ($stderr) {
        Write-Warning $stderr.Trim()
    }
}

Write-Host "[1/4] Recreate poetize_legacy..."
Invoke-MysqlCommand -ArgumentList @(
    "--default-character-set=utf8mb4",
    "-h", $mysqlHost,
    "-P", $mysqlPort,
    "-u", $mysqlUser,
    "-p$mysqlPassword",
    "-e", "DROP DATABASE IF EXISTS poetize_legacy; CREATE DATABASE poetize_legacy DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;"
)

Write-Host "[2/4] Import poetize.sql..."
Invoke-MysqlCommand -ArgumentList @(
    "--default-character-set=utf8mb4",
    "-h", $mysqlHost,
    "-P", $mysqlPort,
    "-u", $mysqlUser,
    "-p$mysqlPassword",
    "poetize_legacy"
) -InputFile $sourceSql

Write-Host "[3/4] Initialize companion..."
Invoke-MysqlCommand -ArgumentList @(
    "--default-character-set=utf8mb4",
    "-h", $mysqlHost,
    "-P", $mysqlPort,
    "-u", $mysqlUser,
    "-p$mysqlPassword"
) -InputFile $initSql

Write-Host "[4/4] Run migration..."
Invoke-MysqlCommand -ArgumentList @(
    "--default-character-set=utf8mb4",
    "-h", $mysqlHost,
    "-P", $mysqlPort,
    "-u", $mysqlUser,
    "-p$mysqlPassword"
) -InputFile $migrateSql

Write-Host "Migration finished."
