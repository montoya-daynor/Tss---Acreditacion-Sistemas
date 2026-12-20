package tss.service;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;

import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.*;

// Importador no destructivo y transaccional del Excel de Microsoft Forms de Titulados (PM-10, PM-12)
@Service
public class ExcelTituladosImportService {

    private final JdbcTemplate jdbcTemplate;
    private final RespuestaTituladoService tituladoService;

    public ExcelTituladosImportService(JdbcTemplate jdbcTemplate, RespuestaTituladoService tituladoService) {
        this.jdbcTemplate = jdbcTemplate;
        this.tituladoService = tituladoService;
    }

    public static class ImportResult {
        private final boolean exito;
        private final String mensaje;
        private final int filasImportadas;
        private final int filasDuplicadas;
        private final int filasRechazadas;
        private final List<String> errores;
        private final List<String> advertencias;

        public ImportResult(boolean exito, String mensaje) {
            this(exito, mensaje, 0, 0, 0, List.of(), List.of());
        }

        public ImportResult(boolean exito, String mensaje, int filasImportadas, int filasDuplicadas,
                            int filasRechazadas, List<String> errores, List<String> advertencias) {
            this.exito = exito;
            this.mensaje = mensaje;
            this.filasImportadas = filasImportadas;
            this.filasDuplicadas = filasDuplicadas;
            this.filasRechazadas = filasRechazadas;
            this.errores = errores;
            this.advertencias = advertencias;
        }

        public boolean isExito() { return exito; }
        public String getMensaje() { return mensaje; }
        public int getFilasImportadas() { return filasImportadas; }
        public int getFilasDuplicadas() { return filasDuplicadas; }
        public int getFilasRechazadas() { return filasRechazadas; }
        public List<String> getErrores() { return errores; }
        public List<String> getAdvertencias() { return advertencias; }
    }

    @Transactional(rollbackFor = Exception.class)
    public ImportResult importar(InputStream inputStream) {
        List<String> errores = new ArrayList<>();
        List<String> advertencias = new ArrayList<>();
        int duplicadas = 0;
        int rechazadas = 0;

        try (Workbook wb = new XSSFWorkbook(inputStream)) {
            Sheet sheet = wb.getSheetAt(0);
            int totalFilas = sheet.getLastRowNum();

            if (totalFilas < 1) {
                return new ImportResult(false, "El archivo no contiene datos.");
            }

            Row header = sheet.getRow(0);
            if (header == null || header.getLastCellNum() < 100) {
                return new ImportResult(false,
                        "El archivo no parece ser el Excel de Microsoft Forms de Titulados (faltan columnas obligatorias).");
            }

            Set<String> existentes = cargarCodigosExistentes();
            Set<String> enArchivo = new HashSet<>();
            List<Object[]> batchArgs = new ArrayList<>();

            for (int r = 1; r <= totalFilas; r++) {
                Row row = sheet.getRow(r);
                if (row == null) continue;
                int filaNum = r + 1;

                Long id = getLong(row, 0);
                if (id == null) continue;

                String codigoRespuesta = "XLS-" + id;
                if (existentes.contains(codigoRespuesta) || existentes.contains("CSV-" + id)) {
                    duplicadas++;
                    advertencias.add("Fila " + filaNum + ": el código '" + codigoRespuesta + "' ya existe en la base de datos (omitido).");
                    continue;
                }
                if (!enArchivo.add(codigoRespuesta)) {
                    duplicadas++;
                    advertencias.add("Fila " + filaNum + ": el código '" + codigoRespuesta + "' está duplicado en el archivo.");
                    continue;
                }

                LocalDateTime horaInicio = getFecha(row, 1);
                LocalDateTime horaFin = getFecha(row, 2);
                String correo = getString(row, 3);
                String nombre = getString(row, 4);
                LocalDateTime horaPublicacion = getFecha(row, 7);
                String rangoEdad = getString(row, 8);
                String genero = getString(row, 11);
                String tieneFormacion = getString(row, 14);
                String nivelPosgrado = getString(row, 17);
                String instCursada = getString(row, 20);
                String financiamiento = getString(row, 23);
                String nombrePrograma = getString(row, 26);
                String interesPosgrado = getString(row, 29);
                String areaInteres = getString(row, 32);
                String instPreferida = getString(row, 35);
                String opinionPosgradoFcyt = EncuestaCatalogos.likertEtiquetaDesdeEntrada(getString(row, 40));
                String aniosVidaProfStr = getString(row, 43);
                String aniosDesempleoStr = getString(row, 46);
                String situacionLaboral = getString(row, 49);
                String empresa = getString(row, 52);
                String rubro = getString(row, 55);
                String rubroOtro = getString(row, 58);
                String sector = getString(row, 61);
                String depto = getString(row, 64);
                String areaOrg = getString(row, 67);
                String areaOtra = getString(row, 70);
                String cargo = getString(row, 73);
                String cargoOtro = getString(row, 76);
                String pertinencia = EncuestaCatalogos.likertEtiquetaDesdeEntrada(getString(row, 81));
                String antiguedad = getString(row, 84);
                String medioObtencion = getString(row, 87);
                String rangoRemuneracion = getString(row, 90);
                String origenEmprendimiento = getString(row, 93);
                String tipoEntregable = getString(row, 96);
                String financNegocio = getString(row, 99);
                String satisfNegocio = getString(row, 104);
                String importanciaFormacion = getString(row, 109);
                String esPrimerEmpleo = getString(row, 112);
                String razonNoTrabaja = getString(row, 115);
                String trabajoPrevio = getString(row, 118);
                String tiempoPrimerEmpleo = getString(row, 121);
                String cantidadEmpleos = getString(row, 124);
                String satisfaccionFormacion = EncuestaCatalogos.likertEtiquetaDesdeEntrada(getString(row, 129));
                String concordanciaFormacion = EncuestaCatalogos.likertEtiquetaDesdeEntrada(getString(row, 134));
                String aspectosUtiles = getString(row, 137);
                String aspectosMejorar = getString(row, 140);
                String asignaturasVentaja = getString(row, 143);
                String asignaturaVentajaOtra = getString(row, 146);
                String asignaturasPocoUtiles = getString(row, 149);
                String asignaturaPocoUtilOtra = getString(row, 152);
                String interesRed = getString(row, 155);
                String email = getString(row, 158);
                String telefono = getString(row, 161);
                String linkedin = getString(row, 164);

                List<String> errFila = new ArrayList<>();
                if (rangoEdad == null) errFila.add("Fila " + filaNum + ", edad: campo obligatorio vacío.");
                if (genero == null) errFila.add("Fila " + filaNum + ", género: campo obligatorio vacío.");

                Double aniosVidaProf = parseDouble(aniosVidaProfStr);
                if (aniosVidaProfStr != null && aniosVidaProf == null) {
                    errFila.add("Fila " + filaNum + ", años de vida profesional: escriba un número (recibido: '" + aniosVidaProfStr + "').");
                }
                Double aniosDesempleo = parseDouble(aniosDesempleoStr);
                if (aniosDesempleoStr != null && aniosDesempleo == null) {
                    errFila.add("Fila " + filaNum + ", años de desempleo: escriba un número (recibido: '" + aniosDesempleoStr + "').");
                }

                if (!errFila.isEmpty()) {
                    rechazadas++;
                    errores.addAll(errFila);
                    continue;
                }

                Integer mesesProf = aniosVidaProf != null ? (int) Math.round(aniosVidaProf * 12) : null;
                Integer mesesDesemp = aniosDesempleo != null ? (int) Math.round(aniosDesempleo * 12) : null;

                batchArgs.add(new Object[]{
                        codigoRespuesta, horaInicio, horaFin, correo, nombre, horaPublicacion, rangoEdad, genero,
                        tieneFormacion, nivelPosgrado, instCursada, financiamiento, nombrePrograma,
                        interesPosgrado, areaInteres, instPreferida, opinionPosgradoFcyt,
                        aniosVidaProf, aniosDesempleo, situacionLaboral, empresa, rubro, rubroOtro,
                        sector, depto, areaOrg, areaOtra, cargo, cargoOtro, pertinencia,
                        antiguedad, medioObtencion, rangoRemuneracion, origenEmprendimiento,
                        tipoEntregable, financNegocio, satisfNegocio, importanciaFormacion,
                        esPrimerEmpleo, razonNoTrabaja, trabajoPrevio, tiempoPrimerEmpleo, cantidadEmpleos,
                        satisfaccionFormacion, concordanciaFormacion, aspectosUtiles, aspectosMejorar,
                        asignaturasVentaja, asignaturaVentajaOtra, asignaturasPocoUtiles, asignaturaPocoUtilOtra,
                        interesRed, email, telefono, linkedin,
                        mesesProf, mesesDesemp, false
                });
            }

            if (rechazadas > 0) {
                return new ImportResult(false,
                        "Carga rechazada para proteger los datos existentes: " + rechazadas +
                                " fila(s) con errores. Primer error: " + errores.get(0),
                        0, duplicadas, rechazadas, errores, advertencias);
            }

            if (batchArgs.isEmpty()) {
                if (duplicadas > 0) {
                    return new ImportResult(true,
                            "No se agregaron filas nuevas: " + duplicadas + " código(s) ya existen en la base de datos. No se borró ni duplicó nada.",
                            0, duplicadas, 0, errores, advertencias);
                }
                return new ImportResult(false, "No se encontraron filas de datos válidas.");
            }

            // PM-12: Nunca borrar la tabla antes de insertar. Inserción atómica.
            String sql = """
                INSERT INTO respuesta_titulado (
                    codigo_respuesta, hora_inicio, hora_fin, correo_registro, nombre, hora_publicacion, rango_edad, genero,
                    tiene_formacion_complementaria, nivel_programa_cursado, institucion_cursada,
                    financiamiento_programa, nombre_programa,
                    interes_posgrado, area_interes_posgrado, institucion_preferida, opinion_posgrado_fcyt,
                    anios_vida_profesional, anios_desempleo, situacion_laboral, empresa, rubro, rubro_otro,
                    sector, departamento, area_organizacion, area_otra, cargo, cargo_otro, pertinencia_labores,
                    antiguedad_trabajo_actual, medio_obtencion_trabajo, rango_remuneracion,
                    origen_emprendimiento, tipo_entregable, financiamiento_negocio,
                    satisfaccion_negocio, importancia_formacion_negocio,
                    es_primer_empleo, razon_no_trabaja, trabajo_previo, tiempo_primer_empleo, cantidad_empleos,
                    satisfaccion_formacion, concordancia_formacion, aspectos_utiles, aspectos_mejorar,
                    asignaturas_ventaja, asignatura_ventaja_otra, asignaturas_poco_utiles, asignatura_poco_util_otra,
                    interes_red_contactos, email_contacto, telefono_contacto, linkedin,
                    meses_vida_profesional, meses_desempleo, autoriza_contacto
                ) VALUES (
                    ?,?,?,?,?,?,?,?, ?,?,?,?,?, ?,?,?,?, ?,?,?,?,?,?, ?,?,?,?,?,?,?, ?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,?, ?,?,?,?, ?,?,?,?, ?,?,?
                )
            """;

            jdbcTemplate.batchUpdate(sql, batchArgs);
            tituladoService.invalidarCache();

            String msg = "¡" + batchArgs.size() + " registro(s) nuevo(s) importado(s) desde Excel sin borrar datos previos!";
            if (duplicadas > 0) {
                msg += " Omitidos por duplicado: " + duplicadas + ".";
            }
            return new ImportResult(true, msg, batchArgs.size(), duplicadas, 0, errores, advertencias);

        } catch (Exception e) {
            try {
                TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            } catch (Exception ignored) {}
            return new ImportResult(false, "Error al procesar el Excel (se conservaron los datos anteriores): " + e.getMessage());
        }
    }

    private Set<String> cargarCodigosExistentes() {
        Set<String> existentes = new HashSet<>();
        try {
            existentes.addAll(jdbcTemplate.queryForList(
                    "SELECT codigo_respuesta FROM respuesta_titulado WHERE codigo_respuesta IS NOT NULL", String.class));
            for (Long id : jdbcTemplate.queryForList(
                    "SELECT id FROM respuesta_titulado WHERE codigo_respuesta IS NULL", Long.class)) {
                existentes.add("CSV-" + id);
                existentes.add("XLS-" + id);
            }
        } catch (Exception ignored) {}
        return existentes;
    }

    private String getString(Row row, int col) {
        Cell cell = row.getCell(col, Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);
        if (cell == null) return null;
        String val = switch (cell.getCellType()) {
            case STRING -> cell.getStringCellValue().trim();
            case NUMERIC -> DateUtil.isCellDateFormatted(cell)
                    ? cell.getLocalDateTimeCellValue().toString()
                    : String.valueOf((long) cell.getNumericCellValue());
            case BOOLEAN -> String.valueOf(cell.getBooleanCellValue());
            default -> null;
        };
        return (val == null || val.isBlank()) ? null : val;
    }

    private Double parseDouble(String valor) {
        if (valor == null) return null;
        String limpio = valor.trim().replace(",", ".");
        if (limpio.matches("^-?\\d+(\\.\\d+)?$")) {
            return Double.parseDouble(limpio);
        }
        return null;
    }

    private Long getLong(Row row, int col) {
        Cell cell = row.getCell(col, Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);
        if (cell == null) return null;
        return switch (cell.getCellType()) {
            case NUMERIC -> (long) cell.getNumericCellValue();
            case STRING -> {
                try { yield Long.parseLong(cell.getStringCellValue().trim()); }
                catch (Exception e) { yield null; }
            }
            default -> null;
        };
    }

    private LocalDateTime getFecha(Row row, int col) {
        Cell cell = row.getCell(col, Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);
        if (cell == null) return null;
        try {
            if (cell.getCellType() == CellType.NUMERIC && DateUtil.isCellDateFormatted(cell))
                return cell.getLocalDateTimeCellValue();
        } catch (Exception ignored) {}
        return null;
    }
}
