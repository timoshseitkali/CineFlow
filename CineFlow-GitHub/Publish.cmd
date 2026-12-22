@echo off
setlocal
cd /d "%~dp0"
where git >nul 2>nul
if errorlevel 1 (
 echo Install Git for Windows from https://git-scm.com/download/win and retry.
 pause
 exit /b 1
)
echo Publish the verified CineFlow snapshot to github.com/timoshseitkali/CineFlow on main.
echo No force push. Existing commits will not be overwritten.
choice /m "Continue"
if errorlevel 2 exit /b 0
set "tmpdir=%TEMP%\CineFlow-%RANDOM%-%RANDOM%"
git clone -q -b main "%~dp0CineFlow.bundle" "%tmpdir%" || goto fail
git -C "%tmpdir%" push https://github.com/timoshseitkali/CineFlow.git main:main || goto fail
echo Published successfully.
start "" https://github.com/timoshseitkali/CineFlow
pause
exit /b 0
:fail
echo Publication not confirmed. Check the Git message above.
pause
exit /b 1
