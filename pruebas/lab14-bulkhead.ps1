# Lab 14 - Prueba del Bulkhead Pattern
# Lanza varias peticiones AL MISMO TIEMPO a pedido-service.
# El Bulkhead solo deja 2 llamadas simultaneas a producto-service:
# las demas reciben "Producto temporal no disponible" (fallback).
#
# Uso (desde la carpeta del proyecto):  powershell -ExecutionPolicy Bypass -File pruebas\lab14-bulkhead.ps1

param(
    [int]$Peticiones = 4,
    [string]$Url = "http://localhost:8084/api/pedidos/1"
)

Write-Host "Enviando $Peticiones peticiones simultaneas a $Url ..."
$jobs = 1..$Peticiones | ForEach-Object {
    Start-Job -ArgumentList $_, $Url -ScriptBlock {
        param($n, $u)
        $sw = [Diagnostics.Stopwatch]::StartNew()
        try {
            $r = Invoke-RestMethod -Uri $u -TimeoutSec 120
            "Peticion $n -> producto: $($r.producto.nombre) | cliente: $($r.cliente.nombre) | $([int]$sw.Elapsed.TotalSeconds) s"
        } catch {
            "Peticion $n -> ERROR: $($_.Exception.Message) | $([int]$sw.Elapsed.TotalSeconds) s"
        }
    }
}
$jobs | Wait-Job | Receive-Job
$jobs | Remove-Job
