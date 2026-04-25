@echo off
powershell -ExecutionPolicy Bypass -Command "
$uf2Path = 'C:\Users\Raoul\climate-comfort-indicator\firmware\build\climate_comfort.uf2'
$buildDir = 'C:\Users\Raoul\climate-comfort-indicator\firmware\build'
$cmakePath = 'C:\Users\Raoul\.pico-sdk\cmake\v3.31.5\bin\cmake.exe'

Write-Host ''
Write-Host '========================================' -ForegroundColor Cyan
Write-Host '  Climate Comfort Indicator - Flasher  ' -ForegroundColor Cyan
Write-Host '========================================' -ForegroundColor Cyan
Write-Host ''

if (-Not (Test-Path $uf2Path)) {
    Write-Host 'UF2 not found. Recompiling first...' -ForegroundColor Yellow
    Set-Location $buildDir
    & $cmakePath --build .
    Write-Host ''
}

Write-Host 'ACTION REQUIRED:' -ForegroundColor Yellow
Write-Host ''
Write-Host '  1. Hold the BOOTSEL button on your Pico' -ForegroundColor White
Write-Host '  2. While holding it plug the USB into your laptop' -ForegroundColor White
Write-Host '  3. Let go of the button' -ForegroundColor White
Write-Host '  4. Wait for the RP2350 drive to appear in File Explorer' -ForegroundColor White
Write-Host ''
Read-Host 'Press ENTER when the RP2350 drive appears'

Write-Host 'Looking for RP2350 drive...' -ForegroundColor Cyan
$picoDriver = $null
$attempts = 0

while ($null -eq $picoDriver -and $attempts -lt 10) {
    $picoDriver = Get-WmiObject Win32_LogicalDisk | Where-Object { $_.VolumeName -like 'RP2350*' -or $_.VolumeName -like 'RPI-RP2*' }
    if ($null -eq $picoDriver) {
        Start-Sleep -Seconds 1
        $attempts++
    }
}

if ($null -eq $picoDriver) {
    Write-Host ''
    Write-Host 'ERROR: Could not find RP2350 drive.' -ForegroundColor Red
    Write-Host 'Make sure you held BOOTSEL while plugging in.' -ForegroundColor Red
    Write-Host ''
    Read-Host 'Press ENTER to exit'
    exit 1
}

$driveLetter = $picoDriver.DeviceID
Write-Host 'Found Pico at: ' $driveLetter -ForegroundColor Green
Write-Host 'Flashing firmware...' -ForegroundColor Cyan

Copy-Item -Path $uf2Path -Destination ($driveLetter + '\') -Force

Write-Host ''
Write-Host '========================================' -ForegroundColor Green
Write-Host '   Flash complete! Pico is rebooting   ' -ForegroundColor Green
Write-Host '========================================' -ForegroundColor Green
Write-Host ''
Write-Host 'Next steps:' -ForegroundColor White
Write-Host '  - Open PuTTY on COM4 at 115200 to see the IP' -ForegroundColor White
Write-Host '  - Connect Java GUI to that IP on port 4242' -ForegroundColor White
Write-Host ''
Read-Host 'Press ENTER to exit'
"
