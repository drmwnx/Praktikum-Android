@echo off
setlocal
cd /d "%~dp0"

rem Cari Android SDK
if not defined ANDROID_HOME set "ANDROID_HOME=%LOCALAPPDATA%\Android\Sdk"
set "ADB=%ANDROID_HOME%\platform-tools\adb.exe"
set "EMU=%ANDROID_HOME%\emulator\emulator.exe"
if not exist "%ADB%" goto no_sdk

rem Pakai Java bawaan Android Studio
if exist "%ProgramFiles%\Android\Android Studio\jbr\bin\java.exe" set "JAVA_HOME=%ProgramFiles%\Android\Android Studio\jbr"

set "SERIAL="
call :find_emulator
if defined SERIAL goto wait_boot

set "AVD="
for /f "delims=" %%a in ('""%EMU%" -list-avds 2^>nul ^| findstr /v /b "INFO""') do if not defined AVD set "AVD=%%a"
if not defined AVD goto no_avd
echo Menyalakan emulator %AVD% ...
start "Emulator" "%EMU%" -avd "%AVD%"

set /a TRIES=0
:wait_device
timeout /t 3 /nobreak >nul
call :find_emulator
if defined SERIAL goto wait_boot
set /a TRIES+=1
if %TRIES% lss 60 goto wait_device
goto emu_timeout

:wait_boot
echo Menunggu %SERIAL% selesai booting ...
set /a TRIES=0
:boot_loop
set "BOOT="
for /f %%b in ('""%ADB%" -s %SERIAL% shell getprop sys.boot_completed 2^>nul"') do set "BOOT=%%b"
if "%BOOT%"=="1" goto install
set /a TRIES+=1
if %TRIES% geq 100 goto emu_timeout
timeout /t 3 /nobreak >nul
goto boot_loop

:install
echo Membangun dan memasang aplikasi (pertama kali bisa lama, butuh internet) ...
set "ANDROID_SERIAL=%SERIAL%"
call gradlew.bat installDebug
if errorlevel 1 goto build_failed
"%ADB%" -s %SERIAL% shell am start -n com.moneytrack/.MainActivity
echo.
echo BERHASIL: MoneyTrack sudah terpasang di emulator.
goto end

:find_emulator
for /f "skip=1 tokens=1,2" %%a in ('""%ADB%" devices"') do (
    if "%%b"=="device" echo %%a| findstr /b "emulator-" >nul && set "SERIAL=%%a"
)
exit /b 0

:no_sdk
echo Android SDK tidak ditemukan di "%ANDROID_HOME%".
echo Buka Android Studio ^> Settings ^> Android SDK untuk melihat lokasinya.
goto end
:no_avd
echo Belum ada emulator. Buat dulu di Android Studio ^> Device Manager ^> Create Virtual Device.
goto end
:emu_timeout
echo Emulator tidak merespons. Coba nyalakan manual dari Device Manager, lalu jalankan lagi.
goto end
:build_failed
echo.
echo GAGAL membangun atau memasang. Salin pesan error di atas.
:end
pause
