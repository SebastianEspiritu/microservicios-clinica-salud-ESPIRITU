# Lab 15 - Genera trafico en los microservicios para ver las metricas en Prometheus y Grafana
# Uso (desde la carpeta del proyecto):  powershell -ExecutionPolicy Bypass -File pruebas\lab15-trafico.ps1
# Detener con Ctrl + C

$urls = @(
    "http://localhost:8081/api/clientes",
    "http://localhost:8082/api/categorias",
    "http://localhost:8080/api/clientes",
    "http://localhost:8080/api/categorias"
)
$i = 0
while ($true) {
    foreach ($u in $urls) {
        try { Invoke-RestMethod -Uri $u -TimeoutSec 10 | Out-Null } catch { }
    }
    $i++
    Write-Host "Ronda $i completada ($(Get-Date -Format HH:mm:ss))"
    Start-Sleep -Milliseconds 500
}
