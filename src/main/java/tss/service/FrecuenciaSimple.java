package tss.service;

/**
 * Registro para representar una fila en una tabla de distribución de frecuencia simple.
 */
public record FrecuenciaSimple(
    double valor,
    long frecuenciaAbsoluta,
    double frecuenciaRelativa,
    long frecuenciaAcumulada,
    double porcentaje
) {}

