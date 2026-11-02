package tss.service;

/**
 * Registro para representar una fila en una tabla de distribución de frecuencias agrupada por intervalos.
 */
public record IntervaloFrecuencia(
    String intervalo,
    double limiteInferior,
    double limiteSuperior,
    double marcaDeClase,
    long frecuenciaAbsoluta,
    double frecuenciaRelativa,
    long frecuenciaAcumulada,
    double porcentaje
) {}

