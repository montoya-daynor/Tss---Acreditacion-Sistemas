package tss.service;

import java.util.List;

/**
 * Resumen previo a la importación de archivos CSV/Excel (PM-10, PM-12, PM-14).
 * Muestra cuántas filas son válidas, rechazadas, vacías o duplicadas, qué columnas
 * se reconocieron y cuáles no, antes de escribir en la base de datos.
 */
public record ImportPreview(
        boolean puedeImportar,
        int totalFilasLeidas,
        int filasValidas,
        int filasRechazadas,
        int filasVacias,
        int filasDuplicadas,
        List<String> columnasReconocidas,
        List<String> columnasNoReconocidas,
        List<String> columnasObligatoriasFaltantes,
        List<String> codigosDuplicados,
        List<String> errores,
        List<String> advertencias
) {
    public String resumenTexto() {
        return String.format(
                "Válidas nuevas: %d | Duplicadas (omitidas): %d | Rechazadas: %d | Vacías: %d",
                filasValidas, filasDuplicadas, filasRechazadas, filasVacias
        );
    }
}
