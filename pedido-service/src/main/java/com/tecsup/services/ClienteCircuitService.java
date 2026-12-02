package com.tecsup.services;

import com.tecsup.client.ClienteClient;
import com.tecsup.dto.ClienteDTO;
import feign.FeignException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalTime;

/**
 * Lab 14: consulta a cliente-service con Retry Pattern + Circuit Breaker.
 * <p>
 * Retry envuelve al Circuit Breaker: cada intento fallido (servicio caído o
 * tiempo de espera vencido) se reintenta hasta 3 veces, esperando 2 s entre
 * intentos. Si todos fallan se ejecuta el fallback.
 */
@Service
public class ClienteCircuitService {

    @Autowired
    private ClienteClient clienteClient;

    @Retry(name = "clienteRetry", fallbackMethod = "clienteFallback")
    @CircuitBreaker(name = "clienteService")
    public ClienteDTO obtenerCliente(Long id) {
        System.out.println(LocalTime.now().withNano(0) + " [Retry] Llamando a cliente-service... (cliente " + id + ")");
        return clienteClient.obtenerCliente(id);
    }

    public ClienteDTO clienteFallback(Long id, Exception ex) {
        // Si el cliente no existe (404) no es una falla del servicio: se propaga el error
        if (ex instanceof FeignException.NotFound notFound) {
            throw notFound;
        }
        System.out.println(LocalTime.now().withNano(0) + " [Retry] Fallback de cliente ejecutado: "
                + ex.getClass().getSimpleName() + " - " + ex.getMessage());

        ClienteDTO dto = new ClienteDTO();
        dto.setId(id);
        dto.setNombre("Cliente temporal no disponible");
        dto.setFallback(true);
        return dto;
    }
}
