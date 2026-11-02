package tss.service;

import java.util.Collections;
import java.util.List;

/**
 * Modelo de datos completo para métricas estadísticas descriptivas,
 * medidas de tendencia central, dispersión, posición y detección de valores atípicos.
 */
public record MetricaEstadistica(
    String variable,
    double media,
    double mediana,
    double moda,
    double varianza,
    double desviacionEstandar,
    double coeficienteVariacion,
    double min,
    double max,
    double rango,
    double q1,
    double q2,
    double q3,
    double iqr,
    double percentil90,
    List<Double> outliers,
    String asimetria,
    int muestra
) {
    /**
     * Constructor retrocompatible de 7 parámetros.
     */
    public MetricaEstadistica(
        String variable,
        double media,
        double mediana,
        double desviacionEstandar,
        double min,
        double max,
        int muestra
    ) {
        this(
            variable,
            media,
            mediana,
            0.0,
            Math.round(Math.pow(desviacionEstandar, 2) * 100.0) / 100.0,
            desviacionEstandar,
            media != 0 ? Math.round((desviacionEstandar / media * 100.0) * 100.0) / 100.0 : 0.0,
            min,
            max,
            Math.round((max - min) * 100.0) / 100.0,
            0.0,
            mediana,
            0.0,
            0.0,
            0.0,
            Collections.emptyList(),
            media > mediana ? "Asimétrica a la derecha" : (media < mediana ? "Asimétrica a la izquierda" : "Simétrica"),
            muestra
        );
    }
}
