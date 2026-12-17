@echo off
setlocal
cd /d "%~dp0"
if not exist out mkdir out
powershell -NoProfile -Command "$root = (Get-Location).Path; Get-ChildItem -Recurse -Filter *.java src | ForEach-Object { $_.FullName.Substring($root.Length + 1).Replace('\','/') } | Set-Content -Encoding ascii sources.txt"
javac --release 17 -encoding UTF-8 -d out @sources.txt
set COMPILE=%ERRORLEVEL%
del sources.txt
if not "%COMPILE%"=="0" (
  echo Compile failed.
  pause
  exit /b 1
)
if "%~1"=="" (
  start "JHunt" javaw -cp out jhunt.JHuntApp
) else (
  java -cp out jhunt.JHuntApp %*
)
