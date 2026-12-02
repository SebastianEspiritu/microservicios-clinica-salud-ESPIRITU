package com.tecsup.services;

import com.tecsup.client.CategoriaClient;
import com.tecsup.dto.CategoriaDTO;
import feign.FeignException;
import io.github.resilience4j.bulkhead.annotation.Bulkhead;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalTime;

/**
 * Lab 14: llamada a categoria-service protegida con Resilience4j.
 * <p>
 * Orden de ejecucion: Retry -> CircuitBreaker -> Bulkhead -> llamada Feign.
 * El fallback se declara solo en la anotacion externa (Retry): si se pusiera tambien
 * en CircuitBreaker o Bulkhead, ellos responderian primero con el fallback y
 * Retry nunca veria el error, por lo que no reintentaria.
 */
@Service
public class CategoriaCircuitService {

    @Autowired
    private CategoriaClient categoriaClient;

    @Bulkhead(name = "categoriaBulkhead")
    @Retry(name = "categoriaRetry", fallbackMethod = "categoriaFallback")
    @CircuitBreaker(name = "categoriaService")
    public CategoriaDTO obtenerCategoria(Long id) {
        System.out.println(LocalTime.now().withNano(0) + " Llamando a categoria-service...");
        return categoriaClient.obtenerCategoria(id);
    }

    public CategoriaDTO categoriaFallback(Long id, Exception ex) {
        // Si la categoria no existe (404) no es una falla del servicio: se propaga el error
        if (ex instanceof FeignException.NotFound notFound) {
            throw notFound;
        }
        System.out.println(LocalTime.now().withNano(0) + " Fallback ejecutado (Circuit Breaker activado): "
                + ex.getClass().getSimpleName() + " - " + ex.getMessage());

        CategoriaDTO dto = new CategoriaDTO();
        dto.setId(id);
        dto.setNombre("Categoría temporal no disponible");
        dto.setFallback(true);
        return dto;
    }
}
