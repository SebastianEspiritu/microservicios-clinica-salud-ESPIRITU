# Lab 14 - Agrega productos de prueba a producto-service (puerto 8083)
# Cada registro tarda unos 10 s porque producto-service valida la categoria
# en categoria-service, que tiene una demora simulada de 10 s.
#
# Uso (desde la carpeta del proyecto):  powershell -ExecutionPolicy Bypass -File pruebas\lab14-agregar-productos.ps1

$url = "http://localhost:8083/api/productos"
$productos = @(
    @{ nombre = "Laptop Gamer";             precio = 4800; stock = 5;  categoriaId = 1 },
    @{ nombre = "Mouse inalámbrico";        precio = 60;   stock = 40; categoriaId = 2 },
    @{ nombre = "Teclado mecánico";         precio = 220;  stock = 25; categoriaId = 2 },
    @{ nombre = "Impresora multifuncional"; precio = 750;  stock = 8;  categoriaId = 3 },
    @{ nombre = "Monitor 24 pulgadas";      precio = 680;  stock = 12; categoriaId = 4 }
)

foreach ($p in $productos) {
    Write-Host "Registrando $($p.nombre) ..."
    try {
        $json = $p | ConvertTo-Json
        $r = Invoke-RestMethod -Uri $url -Method Post -ContentType "application/json; charset=utf-8" `
             -Body ([System.Text.Encoding]::UTF8.GetBytes($json)) -TimeoutSec 120
        Write-Host "  OK -> id $($r.id), categoria: $($r.categoria.nombre)"
    } catch {
        Write-Host "  ERROR: $($_.Exception.Message)"
    }
}
