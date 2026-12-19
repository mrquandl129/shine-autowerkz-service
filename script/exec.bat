@echo off
echo Starting Shine Autowerkz Server Database...
echo --------------------------------------------------

:: Return to the repository root.
cd /d "%~dp0.."

if not defined POSTGRES_PASSWORD (
    echo Set POSTGRES_PASSWORD in the process environment before starting PostgreSQL.
    pause
    exit /b 1
)

docker build -t shine-autowerkz-server-db:local .\database
if errorlevel 1 (
    pause
    exit /b 1
)

for /f %%i in ('docker ps -q -f "name=^shine-autowerkz-server-db$"') do set "DB_RUNNING=%%i"
if defined DB_RUNNING goto :done

docker start shine-autowerkz-server-db >nul 2>&1
if not errorlevel 1 goto :done

docker run -d --name shine-autowerkz-server-db --restart unless-stopped -p 5432:5432 -v alphawash-pgdata:/var/lib/postgresql/data -e "POSTGRES_PASSWORD=%POSTGRES_PASSWORD%" shine-autowerkz-server-db:local
if errorlevel 1 (
    pause
    exit /b 1
)

:done
echo Database container is running independently from the Java backend.

pause
