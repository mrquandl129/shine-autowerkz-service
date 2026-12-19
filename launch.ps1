Add-Type -AssemblyName PresentationFramework

$result = [System.Windows.MessageBox]::Show("Start Shine Autowerkz Server Database?", "Shine Autowerkz Server Launcher", "YesNo", "Question")

if ($result -eq "Yes") {
    if (-not $env:POSTGRES_PASSWORD) {
        [System.Windows.MessageBox]::Show("Set POSTGRES_PASSWORD in the process environment before starting PostgreSQL.", "Missing database password", "OK", "Warning") | Out-Null
        exit 1
    }

    Push-Location $PSScriptRoot
    try {
        docker build -t shine-autowerkz-server-db:local .\database
        if ($LASTEXITCODE -eq 0) {
            $containerName = "shine-autowerkz-server-db"
            $running = docker ps -q -f "name=^$containerName$"
            if (-not $running) {
                docker start $containerName *> $null
                if ($LASTEXITCODE -ne 0) {
                    docker run -d --name $containerName --restart unless-stopped -p 5432:5432 -v alphawash-pgdata:/var/lib/postgresql/data -e "POSTGRES_PASSWORD=$env:POSTGRES_PASSWORD" shine-autowerkz-server-db:local
                }
            }
        }
    }
    finally {
        Pop-Location
    }
}
