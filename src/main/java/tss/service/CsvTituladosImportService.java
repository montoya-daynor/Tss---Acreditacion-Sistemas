package tss.service;

import com.opencsv.CSVParser;
import com.opencsv.CSVParserBuilder;
import com.opencsv.CSVReader;
import com.opencsv.CSVReaderBuilder;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.function.BiPredicate;

@Service
public class CsvTituladosImportService {

    private final JdbcTemplate jdbcTemplate;
    private final RespuestaTituladoService tituladoService;

    private static final DateTimeFormatter[] DATE_FORMATTERS = {
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"),
            DateTimeFormatter.ofPattern("d/M/yyyy H:m:s"),
            DateTimeFormatter.ofPattern("d/M/yyyy H:m"),
            DateTimeFormatter.ofPattern("d-M-yyyy H:m:s"),
            DateTimeFormatter.ofPattern("d-M-yyyy H:m"),
            DateTimeFormatter.ISO_LOCAL_DATE_TIME
    };

    public CsvTituladosImportService(JdbcTemplate jdbcTemplate, RespuestaTituladoService tituladoService) {
        this.jdbcTemplate = jdbcTemplate;
        this.tituladoService = tituladoService;
    }

    public static class ImportResult {
        private final boolean exito;
        private final int filasImportadas;
        private final String mensaje;
        private final List<String> advertencias;
        private final List<String> errores;
        private final int filasDuplicadas;
        private final int filasRechazadas;
        private final int filasVacias;

        public ImportResult(boolean exito, int filasImportadas, String mensaje, List<String> advertencias) {
            this(exito, filasImportadas, mensaje, advertencias, List.of(), 0, 0, 0);
        }

        public ImportResult(boolean exito, int filasImportadas, String mensaje,
                            List<String> advertencias, List<String> errores,
                            int filasDuplicadas, int filasRechazadas, int filasVacias) {
            this.exito = exito;
            this.filasImportadas = filasImportadas;
            this.mensaje = mensaje;
            this.advertencias = advertencias;
            this.errores = errores;
            this.filasDuplicadas = filasDuplicadas;
            this.filasRechazadas = filasRechazadas;
            this.filasVacias = filasVacias;
        }

        public boolean isExito() { return exito; }
        public int getFilasImportadas() { return filasImportadas; }
        public String getMensaje() { return mensaje; }
        public List<String> getAdvertencias() { return advertencias; }
        public List<String> getErrores() { return errores; }
        public int getFilasDuplicadas() { return filasDuplicadas; }
        public int getFilasRechazadas() { return filasRechazadas; }
        public int getFilasVacias() { return filasVacias; }
    }

    private record ParsedData(
            ImportPreview preview,
            List<Object[]> batchArgs
    ) {}

    /**
     * PM-14: Analiza y valida completamente el CSV sin modificar la base de datos.
     */
    public ImportPreview previsualizar(InputStream inputStream) {
        try {
            byte[] bytes = inputStream.readAllBytes();
            return analizar(bytes).preview();
        } catch (Exception e) {
            return new ImportPreview(
                    false, 0, 0, 0, 0, 0,
                    List.of(), List.of(), List.of(), List.of(),
                    List.of("Error al leer el archivo CSV: " + e.getMessage()),
                    List.of()
            );
        }
    }

    /**
     * PM-10, PM-12, PM-14: Valida todo antes de guardar. Nunca borra ni sobrescribe respuestas existentes.
     * Toda la inserción ocurre en una única transacción atómica.
     */
    @Transactional(rollbackFor = Exception.class)
    public ImportResult importar(InputStream inputStream) {
        try {
            byte[] bytes = inputStream.readAllBytes();
            ParsedData parsed = analizar(bytes);
            ImportPreview prev = parsed.preview();

            if (!prev.columnasObligatoriasFaltantes().isEmpty()) {
                return new ImportResult(false, 0,
                        "Faltan columnas obligatorias: " + String.join(", ", prev.columnasObligatoriasFaltantes()) + ".",
                        prev.advertencias(), prev.errores(),
                        prev.filasDuplicadas(), prev.filasRechazadas(), prev.filasVacias());
            }

            if (prev.filasRechazadas() > 0) {
                String primerError = prev.errores().isEmpty() ? "" : " Primer error: " + prev.errores().get(0);
                return new ImportResult(false, 0,
                        "La carga fue rechazada para proteger la base de datos: " + prev.filasRechazadas() +
                                " fila(s) con errores." + primerError,
                        prev.advertencias(), prev.errores(),
                        prev.filasDuplicadas(), prev.filasRechazadas(), prev.filasVacias());
            }

            if (parsed.batchArgs().isEmpty()) {
                String msg = prev.filasDuplicadas() > 0
                        ? "No se importaron registros nuevos porque los " + prev.filasDuplicadas() +
                          " código(s) del archivo ya existen en la base de datos. No se borró ni duplicó ninguna respuesta."
                        : "No se encontraron filas de datos válidas para importar.";
                return new ImportResult(prev.filasDuplicadas() > 0, 0, msg,
                        prev.advertencias(), prev.errores(),
                        prev.filasDuplicadas(), prev.filasRechazadas(), prev.filasVacias());
            }

            String insertSql = """
                INSERT INTO respuesta_titulado (
                    codigo_respuesta, hora_inicio, hora_fin, correo_registro, rango_edad, genero,
                    tiene_formacion_complementaria, nivel_programa_cursado, institucion_cursada, financiamiento_programa, nombre_programa,
                    interes_posgrado, area_interes_posgrado, institucion_preferida, opinion_posgrado_fcyt,
                    anios_vida_profesional, anios_desempleo, situacion_laboral, empresa, rubro, rubro_otro,
                    sector, departamento, area_organizacion, area_otra, cargo, cargo_otro, pertinencia_labores,
                    antiguedad_trabajo_actual, medio_obtencion_trabajo, rango_remuneracion, origen_emprendimiento,
                    tipo_entregable, financiamiento_negocio, satisfaccion_negocio, importancia_formacion_negocio,
                    es_primer_empleo, razon_no_trabaja, trabajo_previo, tiempo_primer_empleo, cantidad_empleos,
                    satisfaccion_formacion, concordancia_formacion, aspectos_utiles, aspectos_mejorar,
                    asignaturas_ventaja, asignatura_ventaja_otra, asignaturas_poco_utiles, asignatura_poco_util_otra,
                    interes_red_contactos, email_contacto, telefono_contacto, linkedin,
                    meses_vida_profesional, meses_desempleo,
                    anio_egreso, ocupacion, nivel_posgrado_interes, financiamiento_resto,
                    financiamiento_futuro, financiamiento_futuro_resto, autoriza_contacto
                ) VALUES (
                    ?,?,?,?,?,?, ?,?,?,?,?, ?,?,?,?, ?,?,?,?,?,?, ?,?,?,?,?,?,?, ?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,?, ?,?,?,?, ?,?,?,?, ?,?, ?,?,?,?,?,?,?
                )
            """;

            jdbcTemplate.batchUpdate(insertSql, parsed.batchArgs());

            if (tituladoService != null) {
                tituladoService.invalidarCache();
            }

            StringBuilder msg = new StringBuilder();
            msg.append("Importación completada en una sola transacción. Se agregaron ")
               .append(parsed.batchArgs().size()).append(" registro(s) nuevo(s).");
            if (prev.filasDuplicadas() > 0) {
                msg.append(" Se omitieron ").append(prev.filasDuplicadas())
                   .append(" código(s) duplicado(s) sin borrar ni sobrescribir datos existentes.");
            }
            if (prev.filasVacias() > 0) {
                msg.append(" Filas vacías ignoradas: ").append(prev.filasVacias()).append(".");
            }

            return new ImportResult(true, parsed.batchArgs().size(), msg.toString(),
                    prev.advertencias(), prev.errores(),
                    prev.filasDuplicadas(), prev.filasRechazadas(), prev.filasVacias());

        } catch (Exception e) {
            try {
                TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            } catch (Exception ignored) {}
            return new ImportResult(false, 0,
                    "Error al procesar/guardar el archivo CSV. Se conservaron todos los registros anteriores (rollback): " + e.getMessage(),
                    List.of(), List.of(e.getMessage()), 0, 0, 0);
        }
    }

    private ParsedData analizar(byte[] bytes) throws Exception {
        List<String> errores = new ArrayList<>();
        List<String> advertencias = new ArrayList<>();
        List<String> columnasReconocidas = new ArrayList<>();
        List<String> columnasNoReconocidas = new ArrayList<>();
        List<String> columnasFaltantes = new ArrayList<>();
        List<String> codigosDuplicados = new ArrayList<>();
        List<Object[]> batchArgs = new ArrayList<>();

        String contenido = new String(bytes, StandardCharsets.UTF_8);
        if (contenido.startsWith("\uFEFF")) {
            contenido = contenido.substring(1);
        }

        if (contenido.trim().isEmpty()) {
            errores.add("El archivo CSV está vacío.");
            return new ParsedData(new ImportPreview(false, 0, 0, 1, 0, 0,
                    columnasReconocidas, columnasNoReconocidas, columnasFaltantes, codigosDuplicados, errores, advertencias), batchArgs);
        }

        int newlineIdx = contenido.indexOf('\n');
        String primeraLinea = newlineIdx >= 0 ? contenido.substring(0, newlineIdx) : contenido;
        char separador = detectSeparator(primeraLinea);

        Set<String> codigosExistentes = cargarCodigosExistentes();
        Set<String> codigosEnArchivo = new HashSet<>();

        int totalLeidas = 0;
        int filasVacias = 0;
        int filasRechazadas = 0;
        int filasDuplicadas = 0;

        CSVParser parser = new CSVParserBuilder().withSeparator(separador).build();
        try (CSVReader csvReader = new CSVReaderBuilder(
                new InputStreamReader(new ByteArrayInputStream(contenido.getBytes(StandardCharsets.UTF_8)), StandardCharsets.UTF_8))
                .withCSVParser(parser).build()) {

            String[] header = csvReader.readNext();
            if (header == null || header.length == 0) {
                errores.add("El archivo CSV no contiene fila de encabezados.");
                return new ParsedData(new ImportPreview(false, 0, 0, 1, 0, 0,
                        columnasReconocidas, columnasNoReconocidas, columnasFaltantes, codigosDuplicados, errores, advertencias), batchArgs);
            }

            if (header[0] != null && header[0].startsWith("\uFEFF")) {
                header[0] = header[0].substring(1);
            }

            HeaderMapping map = resolveMapping(header, columnasReconocidas, columnasNoReconocidas);

            // PM-10: Validar columnas obligatorias antes de guardar
            if (map.colRangoEdad == null) columnasFaltantes.add("Edad");
            if (map.colGenero == null) columnasFaltantes.add("Género");
            if (map.colSituacionLaboral == null) columnasFaltantes.add("Situación laboral");

            if (!columnasNoReconocidas.isEmpty()) {
                advertencias.add("Columnas no reconocidas (revise sus títulos): " + String.join(", ", columnasNoReconocidas));
            }
            if (!columnasFaltantes.isEmpty()) {
                errores.add("Faltan columnas obligatorias en el encabezado: " + String.join(", ", columnasFaltantes) + ".");
                return new ParsedData(new ImportPreview(false, 0, 0, 0, 0, 0,
                        columnasReconocidas, columnasNoReconocidas, columnasFaltantes, codigosDuplicados, errores, advertencias), batchArgs);
            }

            String[] fila;
            int filaNum = 1;
            long autoSeq = 1L;

            while ((fila = csvReader.readNext()) != null) {
                filaNum++;
                if (esFilaVacia(fila)) {
                    filasVacias++;
                    continue;
                }
                totalLeidas++;

                List<String> erroresFila = new ArrayList<>();

                // PM-12: Código único de respuesta
                String rawCodigo = cleanString(getCol(fila, map.colCodigo));
                Long idCsv = parseLongEstricto(getCol(fila, map.colId));
                String codigoRespuesta;
                if (rawCodigo != null) {
                    codigoRespuesta = rawCodigo;
                } else if (idCsv != null) {
                    codigoRespuesta = "CSV-" + idCsv;
                } else {
                    codigoRespuesta = null;
                }

                // Verificar si el código ya existe en BD o está repetido dentro del mismo archivo
                if (codigoRespuesta != null) {
                    if (codigosExistentes.contains(codigoRespuesta)) {
                        filasDuplicadas++;
                        codigosDuplicados.add(codigoRespuesta);
                        advertencias.add("Fila " + filaNum + ": el código '" + codigoRespuesta + "' ya existe en la base de datos. Revise la coincidencia (no se borró ni duplicó).");
                        continue;
                    }
                    if (!codigosEnArchivo.add(codigoRespuesta)) {
                        filasDuplicadas++;
                        codigosDuplicados.add(codigoRespuesta);
                        advertencias.add("Fila " + filaNum + ": el código '" + codigoRespuesta + "' está duplicado dentro del mismo archivo.");
                        continue;
                    }
                } else {
                    codigoRespuesta = "IMP-" + System.currentTimeMillis() + "-" + (autoSeq++);
                }

                // Campos obligatorios (PM-10)
                String rangoEdad = cleanString(getCol(fila, map.colRangoEdad));
                String genero = cleanString(getCol(fila, map.colGenero));
                String situacionLaboral = cleanString(getCol(fila, map.colSituacionLaboral));

                if (rangoEdad == null) {
                    erroresFila.add("Fila " + filaNum + ", edad: campo obligatorio vacío.");
                }
                if (genero == null) {
                    erroresFila.add("Fila " + filaNum + ", género: campo obligatorio vacío.");
                }
                if (situacionLaboral == null) {
                    erroresFila.add("Fila " + filaNum + ", situación laboral: campo obligatorio vacío.");
                }

                // Campos numéricos con validación estricta (PM-10)
                String rawAniosProf = cleanString(getCol(fila, map.colAniosVidaProf));
                String errAniosProf = EncuestaCatalogos.validarAniosProfesionales(rawAniosProf, filaNum);
                Double aniosVidaProf = null;
                if (errAniosProf != null) {
                    erroresFila.add(errAniosProf);
                } else {
                    aniosVidaProf = parseDecimal(rawAniosProf);
                }

                String rawAniosDesemp = cleanString(getCol(fila, map.colAniosDesemp));
                String errAniosDesemp = EncuestaCatalogos.validarAniosDesempleo(rawAniosDesemp, aniosVidaProf, filaNum);
                Double aniosDesemp = null;
                if (errAniosDesemp != null) {
                    erroresFila.add(errAniosDesemp);
                } else {
                    aniosDesemp = parseDecimal(rawAniosDesemp);
                }

                String rawMesesProf = cleanString(getCol(fila, map.colMesesVidaProf));
                Integer mesesVidaProf = null;
                if (rawMesesProf != null) {
                    mesesVidaProf = parseEntero(rawMesesProf);
                    if (mesesVidaProf == null || mesesVidaProf < 0) {
                        erroresFila.add("Fila " + filaNum + ", meses de vida profesional: escriba un número entero válido (recibido: '" + rawMesesProf + "').");
                    }
                } else if (aniosVidaProf != null) {
                    mesesVidaProf = (int) Math.round(aniosVidaProf * 12);
                }

                String rawMesesDesemp = cleanString(getCol(fila, map.colMesesDesemp));
                Integer mesesDesemp = null;
                if (rawMesesDesemp != null) {
                    mesesDesemp = parseEntero(rawMesesDesemp);
                    if (mesesDesemp == null || mesesDesemp < 0) {
                        erroresFila.add("Fila " + filaNum + ", meses de desempleo: escriba un número entero válido (recibido: '" + rawMesesDesemp + "').");
                    }
                } else if (aniosDesemp != null) {
                    mesesDesemp = (int) Math.round(aniosDesemp * 12);
                }

                String rawAnioEgreso = cleanString(getCol(fila, map.colAnioEgreso));
                Integer anioEgreso = null;
                if (rawAnioEgreso != null) {
                    anioEgreso = parseEntero(rawAnioEgreso);
                    if (anioEgreso == null) {
                        erroresFila.add("Fila " + filaNum + ", año de egreso: escriba un número entero válido (recibido: '" + rawAnioEgreso + "').");
                    } else {
                        String errEgreso = EncuestaCatalogos.validarAnioEgreso(anioEgreso, filaNum);
                        if (errEgreso != null) erroresFila.add(errEgreso);
                    }
                }

                if (!erroresFila.isEmpty()) {
                    filasRechazadas++;
                    errores.addAll(erroresFila);
                    continue;
                }

                LocalDateTime horaInicio = parseFecha(getCol(fila, map.colHoraInicio));
                LocalDateTime horaFin = parseFecha(getCol(fila, map.colHoraFin));

                String emailContacto = cleanString(getCol(fila, map.colEmailContacto));
                String correoRegistro = cleanString(getCol(fila, map.colCorreoRegistro));
                if (correoRegistro == null) {
                    correoRegistro = "anonymous";
                }

                String tieneFormacion = cleanString(getCol(fila, map.colTieneFormacion));
                String nivelCursado = cleanString(getCol(fila, map.colNivelCursado));
                String instCursada = cleanString(getCol(fila, map.colInstCursada));
                String financiamientoProg = cleanString(getCol(fila, map.colFinanciamientoProg));
                String financiamientoResto = cleanString(getCol(fila, map.colFinanciamientoResto));
                String nombreProg = cleanString(getCol(fila, map.colNombreProg));

                String interesPosgrado = cleanString(getCol(fila, map.colInteresPosgrado));
                if (interesPosgrado == null) interesPosgrado = "NO";

                String nivelPosgradoInteres = cleanString(getCol(fila, map.colNivelPosgradoInteres));
                String areaInteresPosgrado = cleanString(getCol(fila, map.colAreaInteresPosgrado));
                String instPreferida = cleanString(getCol(fila, map.colInstPreferida));
                String financiamientoFuturo = cleanString(getCol(fila, map.colFinanciamientoFuturo));
                String financiamientoFuturoResto = cleanString(getCol(fila, map.colFinanciamientoFuturoResto));
                String opinionPosgrado = normalizarLikertSiCorresponde(cleanString(getCol(fila, map.colOpinionPosgrado)));

                String empresa = cleanString(getCol(fila, map.colEmpresa));
                String rubro = cleanString(getCol(fila, map.colRubro));
                String rubroOtro = cleanString(getCol(fila, map.colRubroOtro));
                String sector = cleanString(getCol(fila, map.colSector));
                String depto = cleanString(getCol(fila, map.colDepto));
                String areaOrg = cleanString(getCol(fila, map.colAreaOrg));
                String areaOtra = cleanString(getCol(fila, map.colAreaOtra));
                String cargo = cleanString(getCol(fila, map.colCargo));
                String cargoOtro = cleanString(getCol(fila, map.colCargoOtro));
                String ocupacion = cleanString(getCol(fila, map.colOcupacion));
                String pertinenciaLabores = normalizarLikertSiCorresponde(cleanString(getCol(fila, map.colPertinenciaLabores)));
                String antiguedadActual = cleanString(getCol(fila, map.colAntiguedadActual));
                String medioObtencion = cleanString(getCol(fila, map.colMedioObtencion));
                String rangoRemuneracion = cleanString(getCol(fila, map.colRangoRemuneracion));
                String origenEmprendimiento = cleanString(getCol(fila, map.colOrigenEmprendimiento));
                String tipoEntregable = cleanString(getCol(fila, map.colTipoEntregable));
                String financiamientoNegocio = cleanString(getCol(fila, map.colFinanciamientoNegocio));
                String satisfaccionNegocio = cleanString(getCol(fila, map.colSatisfaccionNegocio));
                String importanciaFormacion = cleanString(getCol(fila, map.colImportanciaFormacion));
                String esPrimerEmpleo = cleanString(getCol(fila, map.colEsPrimerEmpleo));
                String razonNoTrabaja = cleanString(getCol(fila, map.colRazonNoTrabaja));
                String trabajoPrevio = cleanString(getCol(fila, map.colTrabajoPrevio));
                String tiempoPrimerEmpleo = cleanString(getCol(fila, map.colTiempoPrimerEmpleo));
                String cantidadEmpleos = cleanString(getCol(fila, map.colCantidadEmpleos));
                String satisfaccionFormacion = normalizarLikertSiCorresponde(cleanString(getCol(fila, map.colSatisfaccionFormacion)));
                String concordanciaFormacion = normalizarLikertSiCorresponde(cleanString(getCol(fila, map.colConcordanciaFormacion)));
                String aspectosUtiles = cleanString(getCol(fila, map.colAspectosUtiles));
                String aspectosMejorar = cleanString(getCol(fila, map.colAspectosMejorar));
                String asignaturasVentaja = cleanString(getCol(fila, map.colAsignaturasVentaja));
                String asigVentajaOtra = cleanString(getCol(fila, map.colAsigVentajaOtra));
                String asignaturasPocoUtil = cleanString(getCol(fila, map.colAsignaturasPocoUtil));
                String asigPocoUtilOtra = cleanString(getCol(fila, map.colAsigPocoUtilOtra));
                String interesRedContactos = cleanString(getCol(fila, map.colInteresRedContactos));
                String telefonoContacto = cleanString(getCol(fila, map.colTelefonoContacto));
                String linkedin = cleanString(getCol(fila, map.colLinkedin));

                String rawConsentimiento = cleanString(getCol(fila, map.colAutorizaContacto));
                boolean autorizaContacto = rawConsentimiento != null &&
                        ("SI".equalsIgnoreCase(rawConsentimiento) || "SÍ".equalsIgnoreCase(rawConsentimiento)
                                || "TRUE".equalsIgnoreCase(rawConsentimiento) || "1".equals(rawConsentimiento));

                if (map.colAutorizaContacto != null && !autorizaContacto) {
                    emailContacto = null;
                    telefonoContacto = null;
                    linkedin = null;
                }

                batchArgs.add(new Object[]{
                        codigoRespuesta, horaInicio, horaFin, correoRegistro, rangoEdad, genero,
                        tieneFormacion, nivelCursado, instCursada, financiamientoProg, nombreProg,
                        interesPosgrado, areaInteresPosgrado, instPreferida, opinionPosgrado,
                        aniosVidaProf, aniosDesemp, situacionLaboral, empresa, rubro, rubroOtro,
                        sector, depto, areaOrg, areaOtra, cargo, cargoOtro, pertinenciaLabores,
                        antiguedadActual, medioObtencion, rangoRemuneracion, origenEmprendimiento,
                        tipoEntregable, financiamientoNegocio, satisfaccionNegocio, importanciaFormacion,
                        esPrimerEmpleo, razonNoTrabaja, trabajoPrevio, tiempoPrimerEmpleo, cantidadEmpleos,
                        satisfaccionFormacion, concordanciaFormacion, aspectosUtiles, aspectosMejorar,
                        asignaturasVentaja, asigVentajaOtra, asignaturasPocoUtil, asigPocoUtilOtra,
                        interesRedContactos, emailContacto, telefonoContacto, linkedin,
                        mesesVidaProf, mesesDesemp,
                        anioEgreso, ocupacion, nivelPosgradoInteres, financiamientoResto,
                        financiamientoFuturo, financiamientoFuturoResto, autorizaContacto
                });
            }
        }

        boolean puedeImportar = columnasFaltantes.isEmpty() && filasRechazadas == 0 && !batchArgs.isEmpty();
        ImportPreview preview = new ImportPreview(
                puedeImportar, totalLeidas, batchArgs.size(), filasRechazadas, filasVacias, filasDuplicadas,
                columnasReconocidas, columnasNoReconocidas, columnasFaltantes, codigosDuplicados, errores, advertencias
        );
        return new ParsedData(preview, batchArgs);
    }

    private Set<String> cargarCodigosExistentes() {
        Set<String> existentes = new HashSet<>();
        try {
            List<String> codigos = jdbcTemplate.queryForList(
                    "SELECT codigo_respuesta FROM respuesta_titulado WHERE codigo_respuesta IS NOT NULL", String.class);
            existentes.addAll(codigos);
            List<Long> ids = jdbcTemplate.queryForList(
                    "SELECT id FROM respuesta_titulado WHERE codigo_respuesta IS NULL", Long.class);
            for (Long id : ids) {
                existentes.add("CSV-" + id);
            }
        } catch (Exception ignored) {
        }
        return existentes;
    }

    private boolean esFilaVacia(String[] fila) {
        if (fila == null || fila.length == 0) return true;
        for (String cell : fila) {
            if (cell != null && !cell.trim().isEmpty()) return false;
        }
        return true;
    }

    private String normalizarLikertSiCorresponde(String valor) {
        if (valor == null) return null;
        return EncuestaCatalogos.likertEtiquetaDesdeEntrada(valor);
    }

    private char detectSeparator(String line) {
        if (line == null) return ',';
        long commas = line.chars().filter(c -> c == ',').count();
        long semicolons = line.chars().filter(c -> c == ';').count();
        long tabs = line.chars().filter(c -> c == '\t').count();
        long pipes = line.chars().filter(c -> c == '|').count();

        if (semicolons > commas && semicolons >= tabs && semicolons >= pipes) return ';';
        if (tabs > commas && tabs > semicolons && tabs >= pipes) return '\t';
        if (pipes > commas && pipes > semicolons && pipes > tabs) return '|';
        return ',';
    }

    private static class HeaderMapping {
        Integer colId;
        Integer colCodigo;
        Integer colHoraInicio;
        Integer colHoraFin;
        Integer colCorreoRegistro;
        Integer colRangoEdad;
        Integer colGenero;
        Integer colTieneFormacion;
        Integer colNivelCursado;
        Integer colInstCursada;
        Integer colFinanciamientoProg;
        Integer colFinanciamientoResto;
        Integer colNombreProg;
        Integer colInteresPosgrado;
        Integer colNivelPosgradoInteres;
        Integer colAreaInteresPosgrado;
        Integer colInstPreferida;
        Integer colFinanciamientoFuturo;
        Integer colFinanciamientoFuturoResto;
        Integer colOpinionPosgrado;
        Integer colAnioEgreso;
        Integer colAniosVidaProf;
        Integer colAniosDesemp;
        Integer colSituacionLaboral;
        Integer colEmpresa;
        Integer colRubro;
        Integer colRubroOtro;
        Integer colSector;
        Integer colDepto;
        Integer colAreaOrg;
        Integer colAreaOtra;
        Integer colCargo;
        Integer colCargoOtro;
        Integer colOcupacion;
        Integer colPertinenciaLabores;
        Integer colAntiguedadActual;
        Integer colMedioObtencion;
        Integer colRangoRemuneracion;
        Integer colOrigenEmprendimiento;
        Integer colTipoEntregable;
        Integer colFinanciamientoNegocio;
        Integer colSatisfaccionNegocio;
        Integer colImportanciaFormacion;
        Integer colEsPrimerEmpleo;
        Integer colRazonNoTrabaja;
        Integer colTrabajoPrevio;
        Integer colTiempoPrimerEmpleo;
        Integer colCantidadEmpleos;
        Integer colSatisfaccionFormacion;
        Integer colConcordanciaFormacion;
        Integer colAspectosUtiles;
        Integer colAspectosMejorar;
        Integer colAsignaturasVentaja;
        Integer colAsigVentajaOtra;
        Integer colAsignaturasPocoUtil;
        Integer colAsigPocoUtilOtra;
        Integer colInteresRedContactos;
        Integer colEmailContacto;
        Integer colTelefonoContacto;
        Integer colLinkedin;
        Integer colAutorizaContacto;
        Integer colMesesVidaProf;
        Integer colMesesDesemp;
    }

    private HeaderMapping resolveMapping(String[] header,
                                         List<String> columnasReconocidas,
                                         List<String> columnasNoReconocidas) {
        HeaderMapping m = new HeaderMapping();
        String[] norm = new String[header.length];
        for (int i = 0; i < header.length; i++) {
            norm[i] = normalize(header[i]);
        }

        Set<Integer> matched = new HashSet<>();

        m.colCodigo = findHeader(norm, header, matched, (s, orig) -> s.equals("codigorespuesta") || s.equals("codigo"));
        m.colId = findHeader(norm, header, matched, (s, orig) -> s.equals("id") || s.equals("identificador") || s.equals("nro"));
        m.colHoraInicio = findHeader(norm, header, matched, (s, orig) -> s.contains("horadeinicio") || s.contains("horainicio"));
        m.colHoraFin = findHeader(norm, header, matched, (s, orig) -> s.contains("horadefinalizacion") || s.contains("horafin"));
        m.colCorreoRegistro = findHeader(norm, header, matched, (s, orig) -> s.equals("correoelectronico") || s.contains("correoderegistro"));
        m.colRangoEdad = findHeader(norm, header, matched, (s, orig) -> s.contains("edad"));
        m.colGenero = findHeader(norm, header, matched, (s, orig) -> s.contains("genero"));
        m.colTieneFormacion = findHeader(norm, header, matched, (s, orig) -> s.contains("posteriorasusestudios") || s.contains("tieneformacion") || s.contains("realizoposgrado"));
        m.colNivelCursado = findHeader(norm, header, matched, (s, orig) -> s.contains("programadeformacioncomplementariademayornivel") || s.contains("nivelprogramacursado") || s.equals("nivelposgrado") || s.contains("posgradocurso"));
        m.colInstCursada = findHeader(norm, header, matched, (s, orig) -> s.contains("dondehacursado") || s.contains("institucioncursada") || s.contains("institucionposgrado"));
        m.colFinanciamientoProg = findHeader(norm, header, matched, (s, orig) -> (s.contains("fuentedefinanciamiento") || s.contains("financiamientoprograma") || s.equals("financiamiento") || s.equals("financiamientoposgrado")) && !s.contains("futuro") && !s.contains("resto"));
        m.colFinanciamientoResto = findHeader(norm, header, matched, (s, orig) -> s.contains("financiamientoresto") || s.contains("cubrioelresto"));
        m.colNombreProg = findHeader(norm, header, matched, (s, orig) -> s.contains("nombredelprograma") || s.contains("nombreprograma"));
        m.colInteresPosgrado = findHeader(norm, header, matched, (s, orig) -> s.contains("interesadoenrealizar") || s.contains("interesposgrado") || s.contains("interesadoposgrado"));
        m.colNivelPosgradoInteres = findHeader(norm, header, matched, (s, orig) -> s.contains("nivelposgradointeres") || s.contains("posgradolegustariacursar") || s.contains("niveldeseado"));
        m.colAreaInteresPosgrado = findHeader(norm, header, matched, (s, orig) -> s.contains("areasleinteresaria") || s.contains("areainteresposgrado") || s.equals("areainteres"));
        m.colInstPreferida = findHeader(norm, header, matched, (s, orig) -> s.contains("organizacioneducativapreferida") || s.contains("institucionpreferida") || s.contains("enqueorganizac"));
        m.colFinanciamientoFuturo = findHeader(norm, header, matched, (s, orig) -> s.contains("financiamientofuturo") && !s.contains("resto"));
        m.colFinanciamientoFuturoResto = findHeader(norm, header, matched, (s, orig) -> s.contains("financiamientofuturoresto"));
        m.colOpinionPosgrado = findHeader(norm, header, matched, (s, orig) -> s.contains("opinionpersonalrespectoalposgradodelafcyt") || s.contains("opinionposgradofcyt") || s.contains("posgradodelafcyt"));
        m.colAnioEgreso = findHeader(norm, header, matched, (s, orig) -> s.equals("anioegreso") || s.equals("anoegreso") || s.contains("anodeegreso") || s.contains("aniodeegreso"));
        m.colAniosVidaProf = findHeader(norm, header, matched, (s, orig) -> (s.contains("anosdevidaprofesional") || s.contains("aniosdevidaprofesional") || s.contains("anosvidaprofesional") || s.contains("aniosvidaprofesional") || s.contains("anosdeexperiencia") || s.contains("aniosdeexperiencia") || s.equals("experiencia")) && !orig.toUpperCase().contains("[MESES]"));
        m.colAniosDesemp = findHeader(norm, header, matched, (s, orig) -> (s.contains("cantidaddetiemporespondida") || s.contains("aniosdesempleo") || s.contains("anosdesempleo")) && !orig.toUpperCase().contains("[MESES]"));
        m.colSituacionLaboral = findHeader(norm, header, matched, (s, orig) -> s.contains("describesusituacion") || s.contains("situacionlaboral"));
        m.colEmpresa = findHeader(norm, header, matched, (s, orig) -> s.contains("nombredelaempresauorganizacion") || s.equals("empresa"));
        m.colRubro = findHeader(norm, header, matched, (s, orig) -> (s.contains("rubrodelaorganizacion") || s.equals("rubro")) && !s.contains("otro"));
        m.colRubroOtro = findHeader(norm, header, matched, (s, orig) -> s.contains("otrorubro") || s.contains("rubrootro"));
        m.colSector = findHeader(norm, header, matched, (s, orig) -> s.contains("aquesectorcorresponde") || s.equals("sector") || s.equals("sectorlaboral"));
        m.colDepto = findHeader(norm, header, matched, (s, orig) -> s.contains("departamentodebolivia") || s.equals("departamento"));
        m.colAreaOrg = findHeader(norm, header, matched, (s, orig) -> (s.contains("areadentro") || s.equals("areaorganizacion")) && !s.contains("otr"));
        m.colAreaOtra = findHeader(norm, header, matched, (s, orig) -> s.contains("otrarea") || s.contains("otraarea") || s.contains("areaotra") || s.equals("otracual"));
        m.colOcupacion = findHeader(norm, header, matched, (s, orig) -> s.equals("ocupacion"));
        m.colCargo = findHeader(norm, header, matched, (s, orig) -> (s.contains("cargoquedesempena") || s.equals("cargo")) && !s.contains("otr"));
        m.colCargoOtro = findHeader(norm, header, matched, (s, orig) -> s.contains("otrcargo") || s.contains("otrocargo") || s.contains("cargrootro") || s.contains("cargootro"));
        m.colPertinenciaLabores = findHeader(norm, header, matched, (s, orig) -> s.contains("laboresqueseencuentra") || s.contains("pertinencialabores"));
        m.colAntiguedadActual = findHeader(norm, header, matched, (s, orig) -> s.contains("antiguedadtiene") || s.contains("antiguedadtrabajoactual"));
        m.colMedioObtencion = findHeader(norm, header, matched, (s, orig) -> s.contains("medioobtuvo") || s.contains("medioobtencion"));
        m.colRangoRemuneracion = findHeader(norm, header, matched, (s, orig) -> s.contains("remuneracionpromedio") || s.contains("rangoremuneracion"));
        m.colOrigenEmprendimiento = findHeader(norm, header, matched, (s, orig) -> s.contains("origendeldesarrollo") || s.contains("origenemprendimiento"));
        m.colTipoEntregable = findHeader(norm, header, matched, (s, orig) -> s.contains("tipoentregable") || s.contains("entregablegenera"));
        m.colFinanciamientoNegocio = findHeader(norm, header, matched, (s, orig) -> s.contains("financiamientoexterno") || s.contains("financiamientonegocio"));
        m.colSatisfaccionNegocio = findHeader(norm, header, matched, (s, orig) -> s.contains("rendimientoactualdesunegocio") || s.contains("satisfaccionnegocio"));
        m.colImportanciaFormacion = findHeader(norm, header, matched, (s, orig) -> s.contains("importanteconsidera") || s.contains("importanciaformacion"));
        m.colEsPrimerEmpleo = findHeader(norm, header, matched, (s, orig) -> s.contains("primerempleo") && !s.contains("tiempo") && !s.contains("demoro"));
        m.colRazonNoTrabaja = findHeader(norm, header, matched, (s, orig) -> s.contains("razonporlaque") || s.contains("razonnotrabaja") || s.contains("motivonotrabaja"));
        m.colTrabajoPrevio = findHeader(norm, header, matched, (s, orig) -> s.contains("tenidoalguntrabajo") || s.contains("trabajoprevio"));
        m.colTiempoPrimerEmpleo = findHeader(norm, header, matched, (s, orig) -> s.contains("demoroenconseguir") || s.contains("tiempoprimerempleo"));
        m.colCantidadEmpleos = findHeader(norm, header, matched, (s, orig) -> s.contains("cuantosempleos") || s.contains("cantidadempleos"));
        m.colSatisfaccionFormacion = findHeader(norm, header, matched, (s, orig) -> s.contains("gradodesatisfaccion") || s.contains("satisfaccionquehadejado") || s.contains("satisfaccionformacion"));
        m.colConcordanciaFormacion = findHeader(norm, header, matched, (s, orig) -> s.contains("concordanciaentrelaformacion") || s.contains("concordanciaformacion") || s.equals("concordanciamercado"));
        m.colAspectosUtiles = findHeader(norm, header, matched, (s, orig) -> s.contains("bastanteutili") || s.contains("aspectosutiles"));
        m.colAspectosMejorar = findHeader(norm, header, matched, (s, orig) -> s.contains("puedenmejorarse") || s.contains("aspectosmejorar"));
        m.colAsignaturasVentaja = findHeader(norm, header, matched, (s, orig) -> (s.contains("5asignaturas") && (s.contains("ventaja") || s.contains("utiles") || s.contains("favor") || s.contains("consideraquele")) && !s.contains("no")) || s.equals("asignaturasventaja"));
        m.colAsigVentajaOtra = findHeader(norm, header, matched, (s, orig) -> (s.contains("otraasignatura") && !s.contains("1")) || s.equals("asignaturaventajaotra"));
        m.colAsignaturasPocoUtil = findHeader(norm, header, matched, (s, orig) -> (s.contains("5asignaturas") && (s.contains("pocoutil") || s.contains("noleresult") || s.contains("noresult"))) || s.equals("asignaturaspocoutiles"));
        m.colAsigPocoUtilOtra = findHeader(norm, header, matched, (s, orig) -> s.contains("otraasignatura1") || s.equals("asignaturapocoutilotra"));
        m.colInteresRedContactos = findHeader(norm, header, matched, (s, orig) -> s.contains("reddecontactos") || s.contains("interesredcontactos"));
        m.colEmailContacto = findHeader(norm, header, matched, (s, orig) -> s.contains("emaildecontacto") || s.contains("emailcontacto"));
        m.colTelefonoContacto = findHeader(norm, header, matched, (s, orig) -> s.contains("telefonicodecontacto") || s.contains("telefonocontacto") || s.equals("telefono"));
        m.colLinkedin = findHeader(norm, header, matched, (s, orig) -> s.contains("linkedin"));
        m.colAutorizaContacto = findHeader(norm, header, matched, (s, orig) -> s.contains("autorizacontacto") || s.contains("consentimiento"));
        m.colMesesVidaProf = findHeader(norm, header, matched, (s, orig) -> orig.toUpperCase().contains("[MESES]") && (s.contains("anosdevidaprofesional") || s.contains("aniosdevidaprofesional")));
        m.colMesesDesemp = findHeader(norm, header, matched, (s, orig) -> orig.toUpperCase().contains("[MESES]") && (s.contains("cantidaddetiemporespondida") || s.contains("aniosdesempleo") || s.contains("anosdesempleo")));

        int countMapped = (m.colRangoEdad != null ? 1 : 0) + (m.colGenero != null ? 1 : 0) + (m.colSituacionLaboral != null ? 1 : 0);
        if (countMapped < 2 && header.length == 55) {
            m.colId = 0; m.colHoraInicio = 1; m.colHoraFin = 2; m.colCorreoRegistro = 3;
            m.colRangoEdad = 4; m.colGenero = 5; m.colTieneFormacion = 6; m.colNivelCursado = 7;
            m.colInstCursada = 8; m.colFinanciamientoProg = 9; m.colNombreProg = 10; m.colInteresPosgrado = 11;
            m.colAreaInteresPosgrado = 12; m.colInstPreferida = 13; m.colOpinionPosgrado = 14;
            m.colAniosVidaProf = 15; m.colAniosDesemp = 16; m.colSituacionLaboral = 17; m.colEmpresa = 18;
            m.colRubro = 19; m.colRubroOtro = 20; m.colSector = 21; m.colDepto = 22;
            m.colAreaOrg = 23; m.colAreaOtra = 24; m.colCargo = 25; m.colCargoOtro = 26;
            m.colPertinenciaLabores = 27; m.colAntiguedadActual = 28; m.colMedioObtencion = 29;
            m.colRangoRemuneracion = 30; m.colOrigenEmprendimiento = 31; m.colTipoEntregable = 32;
            m.colFinanciamientoNegocio = 33; m.colSatisfaccionNegocio = 34; m.colImportanciaFormacion = 35;
            m.colEsPrimerEmpleo = 36; m.colRazonNoTrabaja = 37; m.colTrabajoPrevio = 38;
            m.colTiempoPrimerEmpleo = 39; m.colCantidadEmpleos = 40; m.colSatisfaccionFormacion = 41;
            m.colConcordanciaFormacion = 42; m.colAspectosUtiles = 43; m.colAspectosMejorar = 44;
            m.colAsignaturasVentaja = 45; m.colAsigVentajaOtra = 46; m.colAsignaturasPocoUtil = 47;
            m.colAsigPocoUtilOtra = 48; m.colInteresRedContactos = 49; m.colEmailContacto = 50;
            m.colTelefonoContacto = 51; m.colLinkedin = 52; m.colMesesVidaProf = 53; m.colMesesDesemp = 54;
            for (int i = 0; i < 55; i++) matched.add(i);
        }

        for (int i = 0; i < header.length; i++) {
            String title = header[i] != null ? header[i].trim() : "";
            if (title.isEmpty()) continue;
            if (matched.contains(i)) {
                columnasReconocidas.add(title);
            } else {
                columnasNoReconocidas.add(title);
            }
        }

        return m;
    }

    private Integer findHeader(String[] normHeaders, String[] origHeaders, Set<Integer> matched,
                               BiPredicate<String, String> predicate) {
        for (int i = 0; i < normHeaders.length; i++) {
            if (normHeaders[i] != null && predicate.test(normHeaders[i], origHeaders[i])) {
                matched.add(i);
                return i;
            }
        }
        return null;
    }

    private String normalize(String s) {
        if (s == null) return "";
        String n = Normalizer.normalize(s, Normalizer.Form.NFD);
        n = n.replaceAll("\\p{M}", "");
        return n.replaceAll("[^a-zA-Z0-9]", "").toLowerCase();
    }

    private String getCol(String[] fila, Integer colIdx) {
        if (colIdx == null || colIdx < 0 || colIdx >= fila.length) return null;
        return cleanString(fila[colIdx]);
    }

    private LocalDateTime parseFecha(String valor) {
        if (valor == null || valor.trim().isEmpty()) return null;
        String clean = valor.trim();
        for (DateTimeFormatter fmt : DATE_FORMATTERS) {
            try { return LocalDateTime.parse(clean, fmt); } catch (DateTimeParseException ignored) {}
        }
        try { return LocalDate.parse(clean, DateTimeFormatter.ofPattern("d/M/yyyy")).atStartOfDay(); } catch (Exception ignored) {}
        try { return LocalDate.parse(clean, DateTimeFormatter.ofPattern("yyyy-MM-dd")).atStartOfDay(); } catch (Exception ignored) {}
        return null;
    }

    private Double parseDecimal(String valor) {
        if (valor == null || valor.trim().isEmpty()) return null;
        try { return Double.parseDouble(valor.trim().replace(",", ".")); }
        catch (NumberFormatException e) { return null; }
    }

    private Integer parseEntero(String valor) {
        if (valor == null || valor.trim().isEmpty()) return null;
        try { return Integer.parseInt(valor.trim()); }
        catch (NumberFormatException e) { return null; }
    }

    private Long parseLongEstricto(String valor) {
        if (valor == null || valor.trim().isEmpty()) return null;
        try { return Long.parseLong(valor.trim()); }
        catch (NumberFormatException e) { return null; }
    }

    private String cleanString(String valor) {
        if (valor == null) return null;
        String clean = valor.trim();
        return clean.isEmpty() ? null : clean;
    }
}
