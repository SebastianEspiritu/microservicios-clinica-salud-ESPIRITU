package com.tecsup.services;

import com.tecsup.client.ProductoClient;
import com.tecsup.dto.ProductoDTO;
import feign.FeignException;
import io.github.resilience4j.bulkhead.annotation.Bulkhead;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalTime;

/**
 * Lab 14: consulta a producto-service con Bulkhead Pattern + Circuit Breaker.
 * <p>
 * El Bulkhead permite como máximo 2 llamadas simultáneas a producto-service.
 * Una tercera petición espera hasta 1 s; si no se libera un espacio, recibe
 * el fallback en lugar de quedarse bloqueada.
 */
@Service
public class ProductoCircuitService {

    @Autowired
    private ProductoClient productoClient;

    @CircuitBreaker(name = "productoService", fallbackMethod = "productoFallback")
    @Bulkhead(name = "productoBulkhead")
    public ProductoDTO obtenerProducto(Long id) {
        System.out.println(LocalTime.now().withNano(0) + " [Bulkhead] Llamando a producto-service... (producto " + id
                + ", hilo " + Thread.currentThread().getName() + ")");
        ProductoDTO producto = productoClient.obtenerProducto(id);
        System.out.println(LocalTime.now().withNano(0) + " [Bulkhead] Respuesta de producto-service recibida (producto " + id + ")");
        return producto;
    }

    public ProductoDTO productoFallback(Long id, Exception ex) {
        // Si el producto no existe (404) no es una falla del servicio: se propaga el error
        if (ex instanceof FeignException.NotFound notFound) {
            throw notFound;
        }
        System.out.println(LocalTime.now().withNano(0) + " [Bulkhead] Fallback de producto ejecutado: "
                + ex.getClass().getSimpleName() + " - " + ex.getMessage());

        ProductoDTO dto = new ProductoDTO();
        dto.setId(id);
        dto.setNombre("Producto temporal no disponible");
        dto.setFallback(true);
        return dto;
    }
}
