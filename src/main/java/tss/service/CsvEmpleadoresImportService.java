package tss.service;

import com.opencsv.CSVParser;
import com.opencsv.CSVParserBuilder;
import com.opencsv.CSVReader;
import com.opencsv.CSVReaderBuilder;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.text.Normalizer;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.function.Predicate;

@Service
public class CsvEmpleadoresImportService {

    private final JdbcTemplate jdbcTemplate;
    private final RespuestaEmpleadorService empleadorService;
    private final PrivacidadService privacidadService;

    private static final DateTimeFormatter[] DATE_FORMATTERS = new DateTimeFormatter[] {
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"),
            DateTimeFormatter.ofPattern("d/M/yyyy H:m:s"),
            DateTimeFormatter.ofPattern("d/M/yyyy H:m"),
            DateTimeFormatter.ofPattern("d-M-yyyy H:m:s"),
            DateTimeFormatter.ofPattern("d-M-yyyy H:m"),
            DateTimeFormatter.ISO_LOCAL_DATE_TIME
    };

    public CsvEmpleadoresImportService(JdbcTemplate jdbcTemplate,
                                       RespuestaEmpleadorService empleadorService,
                                       PrivacidadService privacidadService) {
        this.jdbcTemplate = jdbcTemplate;
        this.empleadorService = empleadorService;
        this.privacidadService = privacidadService;
    }

    public static class ImportResult {
        private final boolean exito;
        private final int filasImportadas;
        private final String mensaje;
        private final List<String> advertencias;
        private final List<String> errores;
        private final int filasDuplicadas;
        private final int filasRechazadas;

        public ImportResult(boolean exito, int filasImportadas, String mensaje, List<String> advertencias) {
            this(exito, filasImportadas, mensaje, advertencias, List.of(), 0, 0);
        }

        public ImportResult(boolean exito, int filasImportadas, String mensaje,
                            List<String> advertencias, List<String> errores,
                            int filasDuplicadas, int filasRechazadas) {
            this.exito = exito;
            this.filasImportadas = filasImportadas;
            this.mensaje = mensaje;
            this.advertencias = advertencias;
            this.errores = errores;
            this.filasDuplicadas = filasDuplicadas;
            this.filasRechazadas = filasRechazadas;
        }

        public boolean isExito() { return exito; }
        public int getFilasImportadas() { return filasImportadas; }
        public String getMensaje() { return mensaje; }
        public List<String> getAdvertencias() { return advertencias; }
        public List<String> getErrores() { return errores; }
        public int getFilasDuplicadas() { return filasDuplicadas; }
        public int getFilasRechazadas() { return filasRechazadas; }
    }

    private record RowPayload(Object[] values, List<String> cargos) {}
    private record ParsedData(ImportPreview preview, List<RowPayload> rows) {}

    public ImportPreview previsualizar(InputStream inputStream) {
        try {
            return analizar(inputStream.readAllBytes()).preview();
        } catch (Exception e) {
            return new ImportPreview(false, 0, 0, 0, 0, 0,
                    List.of(), List.of(), List.of(), List.of(),
                    List.of("Error al leer CSV de empleadores: " + e.getMessage()), List.of());
        }
    }

    /**
     * PM-01, PM-02, PM-04, PM-10, PM-12, PM-14:
     * Validación previa, detección de duplicados por codigo_empresa sin borrar datos,
     * sanitización de área referente y transacción atómica.
     */
    @Transactional(rollbackFor = Exception.class)
    public ImportResult importar(InputStream inputStream) {
        try {
            ParsedData parsed = analizar(inputStream.readAllBytes());
            ImportPreview prev = parsed.preview();

            if (!prev.columnasObligatoriasFaltantes().isEmpty()) {
                return new ImportResult(false, 0,
                        "Faltan columnas obligatorias: " + String.join(", ", prev.columnasObligatoriasFaltantes()) + ".",
                        prev.advertencias(), prev.errores(), prev.filasDuplicadas(), prev.filasRechazadas());
            }

            if (prev.filasRechazadas() > 0) {
                String primerErr = prev.errores().isEmpty() ? "" : " Primer error: " + prev.errores().get(0);
                return new ImportResult(false, 0,
                        "Carga rechazada para proteger los datos existentes: " + prev.filasRechazadas() +
                                " fila(s) con errores." + primerErr,
                        prev.advertencias(), prev.errores(), prev.filasDuplicadas(), prev.filasRechazadas());
            }

            if (parsed.rows().isEmpty()) {
                String msg = prev.filasDuplicadas() > 0
                        ? "No se agregaron registros nuevos: los " + prev.filasDuplicadas() +
                          " código(s) de empresa ya existen en la base de datos. No se borró ni duplicó nada."
                        : "No se encontraron filas de datos para importar.";
                return new ImportResult(prev.filasDuplicadas() > 0, 0, msg,
                        prev.advertencias(), prev.errores(), prev.filasDuplicadas(), prev.filasRechazadas());
            }

            String insertSql = """
                INSERT INTO respuesta_empleador (
                    codigo_empresa, nit, ubicacion, dominio_web, area_referente, numero_anexo, estado_encuesta, observacion_respaldo,
                    fecha_respuesta, nombre_organizacion, tipo_organizacion, tamano_organizacion, rubro,
                    contrato_ingenieros_5_anios, prevision_contratacion, nivel_formacion_exigido, medio_convocatoria,
                    cargo_apoyo, cargo_tecnico, cargo_analista, cargo_especialista, cargo_supervisor, cargo_jefatura, cargo_consultor, cargo_docente,
                    areas_emergentes, herramientas_requeridas, habilidades_requeridas,
                    lk_confianza_formadora, lk_titulo_consistente, lk_autoridades_consultan, lk_conoce_perfil_egreso, lk_perfil_coherente_desempeno,
                    lk_formacion_desempeno_destacado, lk_carrera_incorpora_opinion, lk_competencias_laborales, lk_valores_etica,
                    lk_participo_retroalimentacion, lk_vinculos_oportunidades, lk_participo_vinculacion_entorno, lk_participo_difusion_empleo,
                    lk_participo_vinculacion_profesionales, lk_consultado_desempeno, lk_carrera_consulto_pertinencia, lk_recurre_umss_talento,
                    lk_consultado_autoevaluacion
                ) VALUES (
                    ?,?,?,?,?,?,?,?,
                    ?,?,?,?,?,
                    ?,?,?,?,
                    ?,?,?,?,?,?,?,?,
                    ?,?,?,
                    ?,?,?,?,?,
                    ?,?,?,?,
                    ?,?,?,?,
                    ?,?,?,?,
                    ?
                )
            """;

            String insertCargoSql = "INSERT INTO respuesta_empleador_cargo (respuesta_empleador_id, cargo) VALUES (?, ?)";

            for (RowPayload row : parsed.rows()) {
                KeyHolder keyHolder = new GeneratedKeyHolder();
                Object[] v = row.values();
                jdbcTemplate.update(con -> {
                    PreparedStatement ps = con.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS);
                    for (int i = 0; i < v.length; i++) {
                        if (v[i] instanceof LocalDateTime dt) {
                            ps.setTimestamp(i + 1, Timestamp.valueOf(dt));
                        } else {
                            ps.setObject(i + 1, v[i]);
                        }
                    }
                    return ps;
                }, keyHolder);

                Number key = keyHolder.getKeys() != null && keyHolder.getKeys().containsKey("id")
                        ? (Number) keyHolder.getKeys().get("id")
                        : keyHolder.getKey();
                if (key != null && !row.cargos().isEmpty()) {
                    long empId = key.longValue();
                    for (String cargo : row.cargos()) {
                        jdbcTemplate.update(insertCargoSql, empId, cargo);
                    }
                }
            }

            empleadorService.invalidarCache();

            String msg = "Importación completada en una sola transacción. Se agregaron " +
                    parsed.rows().size() + " registro(s) nuevo(s) de empleadores.";
            if (prev.filasDuplicadas() > 0) {
                msg += " Omitidos por código duplicado: " + prev.filasDuplicadas() + ".";
            }
            return new ImportResult(true, parsed.rows().size(), msg,
                    prev.advertencias(), prev.errores(), prev.filasDuplicadas(), prev.filasRechazadas());

        } catch (Exception e) {
            try {
                TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            } catch (Exception ignored) {}
            return new ImportResult(false, 0,
                    "Error procesando el archivo CSV (se conservaron los registros anteriores): " + e.getMessage(),
                    List.of(), List.of(e.getMessage()), 0, 0);
        }
    }

    private ParsedData analizar(byte[] bytes) throws Exception {
        List<String> errores = new ArrayList<>();
        List<String> advertencias = new ArrayList<>();
        List<String> reconocidas = new ArrayList<>();
        List<String> noReconocidas = new ArrayList<>();
        List<String> faltantes = new ArrayList<>();
        List<String> duplicados = new ArrayList<>();
        List<RowPayload> rows = new ArrayList<>();

        String contenido = new String(bytes, StandardCharsets.UTF_8);
        if (contenido.startsWith("\uFEFF")) contenido = contenido.substring(1);

        if (contenido.trim().isEmpty()) {
            errores.add("El archivo CSV está vacío.");
            return new ParsedData(new ImportPreview(false, 0, 0, 1, 0, 0,
                    reconocidas, noReconocidas, faltantes, duplicados, errores, advertencias), rows);
        }

        int newlineIdx = contenido.indexOf('\n');
        String primeraLinea = newlineIdx >= 0 ? contenido.substring(0, newlineIdx) : contenido;
        char separador = detectSeparator(primeraLinea);

        Set<String> existentes = cargarCodigosExistentes();
        Set<String> enArchivo = new HashSet<>();
        int totalLeidas = 0, vacias = 0, rechazadas = 0, numDup = 0;

        CSVParser parser = new CSVParserBuilder().withSeparator(separador).build();
        try (CSVReader csvReader = new CSVReaderBuilder(
                new InputStreamReader(new ByteArrayInputStream(contenido.getBytes(StandardCharsets.UTF_8)), StandardCharsets.UTF_8))
                .withCSVParser(parser).build()) {

            String[] header = csvReader.readNext();
            if (header == null || header.length == 0) {
                errores.add("El archivo CSV no contiene cabeceras.");
                return new ParsedData(new ImportPreview(false, 0, 0, 1, 0, 0,
                        reconocidas, noReconocidas, faltantes, duplicados, errores, advertencias), rows);
            }
            if (header[0] != null && header[0].startsWith("\uFEFF")) header[0] = header[0].substring(1);

            HeaderMapping map = resolveMapping(header, reconocidas, noReconocidas);

            if (map.colNombreOrg == null) faltantes.add("Nombre de la organización");
            if (!noReconocidas.isEmpty()) {
                advertencias.add("Columnas no reconocidas (revise sus títulos): " + String.join(", ", noReconocidas));
            }
            if (!faltantes.isEmpty()) {
                errores.add("Faltan columnas obligatorias: " + String.join(", ", faltantes) + ".");
                return new ParsedData(new ImportPreview(false, 0, 0, 0, 0, 0,
                        reconocidas, noReconocidas, faltantes, duplicados, errores, advertencias), rows);
            }

            String[] fila;
            int filaNum = 1;
            long autoSeq = 1L;

            while ((fila = csvReader.readNext()) != null) {
                filaNum++;
                if (esFilaVacia(fila)) {
                    vacias++;
                    continue;
                }
                totalLeidas++;

                String rawCod = cleanString(getCol(fila, map.colCodigoEmpresa));
                Long idCsv = parseLong(getCol(fila, map.colId));
                String codigoEmpresa;
                if (rawCod != null) {
                    codigoEmpresa = rawCod;
                } else if (idCsv != null) {
                    codigoEmpresa = String.format("EMP-%03d", idCsv);
                } else {
                    codigoEmpresa = null;
                }

                if (codigoEmpresa != null) {
                    if (existentes.contains(codigoEmpresa)) {
                        numDup++;
                        duplicados.add(codigoEmpresa);
                        advertencias.add("Fila " + filaNum + ": la empresa '" + codigoEmpresa + "' ya existe en la base de datos (omitida).");
                        continue;
                    }
                    if (!enArchivo.add(codigoEmpresa)) {
                        numDup++;
                        duplicados.add(codigoEmpresa);
                        advertencias.add("Fila " + filaNum + ": código de empresa '" + codigoEmpresa + "' duplicado en el archivo.");
                        continue;
                    }
                } else {
                    codigoEmpresa = "EMP-IMP-" + System.currentTimeMillis() + "-" + (autoSeq++);
                }

                String nombreOrganizacion = cleanString(getCol(fila, map.colNombreOrg));
                if (nombreOrganizacion == null) {
                    nombreOrganizacion = "Organización sin nombre (" + codigoEmpresa + ")";
                    advertencias.add("Fila " + filaNum + ": nombre de organización vacío; se asignó '" + nombreOrganizacion + "' para conservar el registro.");
                }

                String nit = cleanString(getCol(fila, map.colNit));
                String ubicacion = cleanString(getCol(fila, map.colUbicacion));
                String dominioWeb = cleanString(getCol(fila, map.colDominioWeb));
                // PM-02: nunca almacenar ni exponer datos personales en el referente
                String areaReferente = privacidadService.sanitizarAreaReferente(cleanString(getCol(fila, map.colAreaReferente)));
                String numeroAnexo = cleanString(getCol(fila, map.colNumeroAnexo));
                String estadoEncuesta = cleanString(getCol(fila, map.colEstadoEncuesta));
                if (estadoEncuesta == null) estadoEncuesta = "Respondida";
                String obsRespaldo = cleanString(getCol(fila, map.colObservacionRespaldo));

                LocalDateTime fechaRespuesta = parseFecha(getCol(fila, map.colFecha));
                if (fechaRespuesta == null) fechaRespuesta = LocalDateTime.now();

                String tipoOrganizacion = cleanString(getCol(fila, map.colTipoOrg));
                String tamanoOrganizacion = normalizeTamano(cleanString(getCol(fila, map.colTamanoOrg)));
                String rubro = cleanString(getCol(fila, map.colRubro));
                String contratoIngenieros = cleanString(getCol(fila, map.colContratoIng));
                String previsionContratacion = normalizePrevision(cleanString(getCol(fila, map.colPrevision)));
                String nivelFormacionExigido = cleanString(getCol(fila, map.colNivelForm));
                String medioConvocatoria = cleanString(getCol(fila, map.colMedioConv));

                String cargoApoyo, cargoTecnico, cargoAnalista, cargoEspecialista, cargoSupervisor, cargoJefatura, cargoConsultor, cargoDocente;
                List<String> listaCargos = new ArrayList<>();

                if (map.colCargosMulti != null) {
                    String rawCargos = getCol(fila, map.colCargosMulti);
                    String lower = rawCargos != null ? rawCargos.toLowerCase() : "";
                    cargoApoyo = lower.contains("apoyo") ? "SI" : "NO";
                    cargoTecnico = (lower.contains("tecnico") || lower.contains("técnico")) ? "SI" : "NO";
                    cargoAnalista = lower.contains("analista") ? "SI" : "NO";
                    cargoEspecialista = lower.contains("especialista") ? "SI" : "NO";
                    cargoSupervisor = lower.contains("supervisor") ? "SI" : "NO";
                    cargoJefatura = (lower.contains("jefatura") || lower.contains("gerencial")) ? "SI" : "NO";
                    cargoConsultor = lower.contains("consultor") ? "SI" : "NO";
                    cargoDocente = lower.contains("docente") ? "SI" : "NO";
                    if (rawCargos != null) {
                        for (String c : rawCargos.split(";")) {
                            String clean = c.trim();
                            if (!clean.isEmpty()) listaCargos.add(clean);
                        }
                    }
                } else {
                    cargoApoyo = normalizeSiNo(getCol(fila, map.colCargoApoyo));
                    cargoTecnico = normalizeSiNo(getCol(fila, map.colCargoTecnico));
                    cargoAnalista = normalizeSiNo(getCol(fila, map.colCargoAnalista));
                    cargoEspecialista = normalizeSiNo(getCol(fila, map.colCargoEspecialista));
                    cargoSupervisor = normalizeSiNo(getCol(fila, map.colCargoSupervisor));
                    cargoJefatura = normalizeSiNo(getCol(fila, map.colCargoJefatura));
                    cargoConsultor = normalizeSiNo(getCol(fila, map.colCargoConsultor));
                    cargoDocente = normalizeSiNo(getCol(fila, map.colCargoDocente));
                    if ("SI".equalsIgnoreCase(cargoApoyo)) listaCargos.add("Apoyo");
                    if ("SI".equalsIgnoreCase(cargoTecnico)) listaCargos.add("Técnico");
                    if ("SI".equalsIgnoreCase(cargoAnalista)) listaCargos.add("Analista");
                    if ("SI".equalsIgnoreCase(cargoEspecialista)) listaCargos.add("Especialista");
                    if ("SI".equalsIgnoreCase(cargoSupervisor)) listaCargos.add("Supervisor");
                    if ("SI".equalsIgnoreCase(cargoJefatura)) listaCargos.add("Jefatura");
                    if ("SI".equalsIgnoreCase(cargoConsultor)) listaCargos.add("Consultor");
                    if ("SI".equalsIgnoreCase(cargoDocente)) listaCargos.add("Docente");
                }

                Object[] vals = new Object[] {
                        codigoEmpresa, nit, ubicacion, dominioWeb, areaReferente, numeroAnexo, estadoEncuesta, obsRespaldo,
                        fechaRespuesta, nombreOrganizacion, tipoOrganizacion, tamanoOrganizacion, rubro,
                        contratoIngenieros, previsionContratacion, nivelFormacionExigido, medioConvocatoria,
                        cargoApoyo, cargoTecnico, cargoAnalista, cargoEspecialista, cargoSupervisor, cargoJefatura, cargoConsultor, cargoDocente,
                        cleanString(getCol(fila, map.colAreasEmergentes)),
                        cleanString(getCol(fila, map.colHerramientas)),
                        cleanString(getCol(fila, map.colHabilidades)),
                        cleanString(getCol(fila, map.colLk1)),
                        cleanString(getCol(fila, map.colLk2)),
                        cleanString(getCol(fila, map.colLk3)),
                        cleanString(getCol(fila, map.colLk4)),
                        cleanString(getCol(fila, map.colLk5)),
                        cleanString(getCol(fila, map.colLk6)),
                        cleanString(getCol(fila, map.colLk7)),
                        cleanString(getCol(fila, map.colLk8)),
                        cleanString(getCol(fila, map.colLk9)),
                        cleanString(getCol(fila, map.colLk10)),
                        cleanString(getCol(fila, map.colLk11)),
                        cleanString(getCol(fila, map.colLk12)),
                        cleanString(getCol(fila, map.colLk13)),
                        cleanString(getCol(fila, map.colLk14)),
                        cleanString(getCol(fila, map.colLk15)),
                        cleanString(getCol(fila, map.colLk16)),
                        cleanString(getCol(fila, map.colLk17)),
                        cleanString(getCol(fila, map.colLk18))
                };

                rows.add(new RowPayload(vals, listaCargos));
            }
        }

        boolean ok = faltantes.isEmpty() && rechazadas == 0 && !rows.isEmpty();
        return new ParsedData(new ImportPreview(ok, totalLeidas, rows.size(), rechazadas, vacias, numDup,
                reconocidas, noReconocidas, faltantes, duplicados, errores, advertencias), rows);
    }

    private Set<String> cargarCodigosExistentes() {
        Set<String> set = new HashSet<>();
        try {
            set.addAll(jdbcTemplate.queryForList(
                    "SELECT codigo_empresa FROM respuesta_empleador WHERE codigo_empresa IS NOT NULL", String.class));
            for (Long id : jdbcTemplate.queryForList(
                    "SELECT id FROM respuesta_empleador WHERE codigo_empresa IS NULL", Long.class)) {
                set.add(String.format("EMP-%03d", id));
            }
        } catch (Exception ignored) {}
        return set;
    }

    private boolean esFilaVacia(String[] fila) {
        if (fila == null || fila.length == 0) return true;
        for (String c : fila) {
            if (c != null && !c.trim().isEmpty()) return false;
        }
        return true;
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
        Integer colId, colCodigoEmpresa, colNit, colUbicacion, colDominioWeb, colAreaReferente, colNumeroAnexo, colEstadoEncuesta, colObservacionRespaldo;
        Integer colFecha, colNombreOrg, colTipoOrg, colTamanoOrg, colRubro, colContratoIng, colPrevision, colNivelForm, colMedioConv;
        Integer colCargosMulti, colCargoApoyo, colCargoTecnico, colCargoAnalista, colCargoEspecialista, colCargoSupervisor, colCargoJefatura, colCargoConsultor, colCargoDocente;
        Integer colAreasEmergentes, colHerramientas, colHabilidades;
        Integer colLk1, colLk2, colLk3, colLk4, colLk5, colLk6, colLk7, colLk8, colLk9;
        Integer colLk10, colLk11, colLk12, colLk13, colLk14, colLk15, colLk16, colLk17, colLk18;
    }

    private HeaderMapping resolveMapping(String[] header, List<String> reconocidas, List<String> noReconocidas) {
        HeaderMapping m = new HeaderMapping();
        String[] norm = new String[header.length];
        for (int i = 0; i < header.length; i++) norm[i] = normalize(header[i]);
        Set<Integer> matched = new HashSet<>();

        m.colCodigoEmpresa = findHeader(norm, matched, s -> s.equals("codigoempresa") || s.equals("codigo"));
        m.colNit = findHeader(norm, matched, s -> s.equals("nit"));
        m.colUbicacion = findHeader(norm, matched, s -> s.contains("ubicacion") || s.equals("ciudad") || s.equals("direccion"));
        m.colDominioWeb = findHeader(norm, matched, s -> s.contains("dominio") || s.contains("sitioweb") || s.contains("paginaweb") || s.equals("web"));
        m.colAreaReferente = findHeader(norm, matched, s -> s.contains("areareferente") || s.contains("cargoreferente") || s.contains("arearesponsable"));
        m.colNumeroAnexo = findHeader(norm, matched, s -> s.contains("anexo") || s.contains("respaldo"));
        m.colEstadoEncuesta = findHeader(norm, matched, s -> s.contains("estadoencuesta") || s.equals("estado"));
        m.colObservacionRespaldo = findHeader(norm, matched, s -> s.contains("observacionrespaldo"));

        m.colId = findHeader(norm, matched, s -> s.equals("id") || s.equals("identificador") || s.equals("nro") || s.equals("numero"));
        m.colFecha = findHeader(norm, matched, s -> s.contains("fecha") || s.contains("marcatemporal") || s.contains("timestamp"));
        // Reconocer columna de correo del formulario para no reportarla como desconocida, sin almacenarla ni exponerla (PM-02/PM-03)
        findHeader(norm, matched, s -> s.contains("direcciondecorreo") || s.equals("correo") || s.equals("correoelectronico"));
        m.colNombreOrg = findHeader(norm, matched, s -> (s.contains("nombre") && (s.contains("empresa") || s.contains("organizacion") || s.contains("institucion"))) || s.equals("nombreorganizacion"));
        m.colTipoOrg = findHeader(norm, matched, s -> (s.contains("tipo") && (s.contains("organizacion") || s.contains("empresa"))) || s.equals("tipoorganizacion"));
        m.colTamanoOrg = findHeader(norm, matched, s -> s.contains("tamano") || s.contains("tamanio"));
        m.colRubro = findHeader(norm, matched, s -> s.contains("rubro") || s.contains("sectorprincipal"));
        m.colContratoIng = findHeader(norm, matched, s -> (s.contains("contrato") && s.contains("ingenieros")) || s.contains("ultimos5"));
        m.colPrevision = findHeader(norm, matched, s -> s.contains("prevision") || s.contains("posibilidad") || s.contains("incorporar"));
        m.colNivelForm = findHeader(norm, matched, s -> s.contains("nivel") && s.contains("formacion"));
        m.colMedioConv = findHeader(norm, matched, s -> s.contains("medio") && s.contains("convoca"));

        m.colCargosMulti = findHeader(norm, matched, s -> s.contains("tipodecargos") || s.contains("cargosdesempenan") || (s.contains("cargos") && !s.contains("cargo")));
        m.colCargoApoyo = findHeader(norm, matched, s -> s.contains("cargoapoyo"));
        m.colCargoTecnico = findHeader(norm, matched, s -> s.contains("cargotecnico"));
        m.colCargoAnalista = findHeader(norm, matched, s -> s.contains("cargoanalista"));
        m.colCargoEspecialista = findHeader(norm, matched, s -> s.contains("cargoespecialista"));
        m.colCargoSupervisor = findHeader(norm, matched, s -> s.contains("cargosupervisor"));
        m.colCargoJefatura = findHeader(norm, matched, s -> s.contains("cargojefatura") || s.contains("cargogerencial"));
        m.colCargoConsultor = findHeader(norm, matched, s -> s.contains("cargoconsultor"));
        m.colCargoDocente = findHeader(norm, matched, s -> s.contains("cargodocente"));

        m.colAreasEmergentes = findHeader(norm, matched, s -> s.contains("areasemergentes") || s.contains("nuevasareas") || (s.contains("areas") && s.contains("conocimiento")));
        m.colHerramientas = findHeader(norm, matched, s -> s.contains("herramientas"));
        m.colHabilidades = findHeader(norm, matched, s -> s.contains("habilidades"));

        m.colLk1 = findHeader(norm, matched, s -> s.contains("confianza"));
        m.colLk2 = findHeader(norm, matched, s -> s.contains("tituloconsistente") || (s.contains("titulo") && s.contains("consistente")));
        m.colLk3 = findHeader(norm, matched, s -> s.contains("autoridades") && s.contains("consultan"));
        m.colLk4 = findHeader(norm, matched, s -> (s.contains("conoce") || s.contains("conozco")) && s.contains("perfil"));
        m.colLk5 = findHeader(norm, matched, s -> s.contains("perfil") && s.contains("coherente"));
        m.colLk6 = findHeader(norm, matched, s -> s.contains("desempenodestacado") || (s.contains("formacion") && s.contains("destacado")));
        m.colLk7 = findHeader(norm, matched, s -> s.contains("incorporanuestraopinion") || s.contains("carreraincorporaopinion") || (s.contains("incorpora") && s.contains("opinion")));
        m.colLk8 = findHeader(norm, matched, s -> s.contains("competenciaslaborales") || (s.contains("competencias") && s.contains("laborales")));
        m.colLk9 = findHeader(norm, matched, s -> s.contains("valores") && s.contains("etica"));
        m.colLk10 = findHeader(norm, matched, s -> s.contains("retroalimentacion"));
        m.colLk11 = findHeader(norm, matched, s -> s.contains("vinculos") && s.contains("oportunidades"));
        m.colLk12 = findHeader(norm, matched, s -> s.contains("vinculacion") && s.contains("entorno"));
        m.colLk13 = findHeader(norm, matched, s -> s.contains("difusion") && (s.contains("empleo") || s.contains("oportunidades")));
        m.colLk14 = findHeader(norm, matched, s -> s.contains("vinculacion") && (s.contains("profesionales") || s.contains("entreprofesionales")));
        m.colLk15 = findHeader(norm, matched, s -> s.contains("consultado") && (s.contains("desempeno") || s.contains("retroalimentar")));
        m.colLk16 = findHeader(norm, matched, s -> (s.contains("carreraconsulto") && s.contains("pertinencia")) || (s.contains("consultado") && s.contains("pertinenciadelaformacion")));
        m.colLk17 = findHeader(norm, matched, s -> s.contains("recurre") || s.contains("recurrimos"));
        m.colLk18 = findHeader(norm, matched, s -> s.contains("autoevaluacion"));

        int countMapped = (m.colNombreOrg != null ? 1 : 0) + (m.colRubro != null ? 1 : 0) + (m.colLk1 != null ? 1 : 0);
        if (countMapped < 2 && header.length == 39) {
            m.colId = 0; m.colFecha = 1; m.colNombreOrg = 2; m.colTipoOrg = 3; m.colTamanoOrg = 4; m.colRubro = 5;
            m.colContratoIng = 6; m.colPrevision = 7; m.colNivelForm = 8; m.colMedioConv = 9;
            m.colCargoApoyo = 10; m.colCargoTecnico = 11; m.colCargoAnalista = 12; m.colCargoEspecialista = 13;
            m.colCargoSupervisor = 14; m.colCargoJefatura = 15; m.colCargoConsultor = 16; m.colCargoDocente = 17;
            m.colAreasEmergentes = 18; m.colHerramientas = 19; m.colHabilidades = 20;
            m.colLk1 = 21; m.colLk2 = 22; m.colLk3 = 23; m.colLk4 = 24; m.colLk5 = 25; m.colLk6 = 26;
            m.colLk7 = 27; m.colLk8 = 28; m.colLk9 = 29; m.colLk10 = 30; m.colLk11 = 31; m.colLk12 = 32;
            m.colLk13 = 33; m.colLk14 = 34; m.colLk15 = 35; m.colLk16 = 36; m.colLk17 = 37; m.colLk18 = 38;
            for (int i = 0; i < 39; i++) matched.add(i);
        }

        for (int i = 0; i < header.length; i++) {
            String t = header[i] != null ? header[i].trim() : "";
            if (t.isEmpty()) continue;
            if (matched.contains(i)) reconocidas.add(t);
            else noReconocidas.add(t);
        }
        return m;
    }

    private Integer findHeader(String[] headers, Set<Integer> matched, Predicate<String> predicate) {
        for (int i = 0; i < headers.length; i++) {
            if (headers[i] != null && predicate.test(headers[i])) {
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

    private String normalizeTamano(String val) {
        if (val == null) return null;
        String lower = val.toLowerCase();
        if (lower.startsWith("grande")) return "Grande";
        if (lower.startsWith("mediana")) return "Mediana";
        if (lower.startsWith("peque")) return "Pequeña";
        if (lower.startsWith("micro")) return "Micro";
        return val;
    }

    private String normalizePrevision(String val) {
        if (val == null) return null;
        String lower = val.toLowerCase();
        if (lower.contains("alta probabilidad")) return "Sí, alta probabilidad";
        if (lower.contains("crecimiento") || lower.contains("proyectos")) return "Sí, según crecimiento o proyectos";
        if (lower.contains("no") && lower.contains("prevista")) return "No prevista";
        return val;
    }

    private String normalizeSiNo(String val) {
        if (val == null) return "NO";
        String s = val.trim().toUpperCase();
        return (s.equals("SI") || s.equals("SÍ") || s.equals("TRUE") || s.equals("1")) ? "SI" : "NO";
    }

    private String cleanString(String val) {
        if (val == null) return null;
        String trimmed = val.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private Long parseLong(String val) {
        if (val == null || val.trim().isEmpty()) return null;
        try { return Long.parseLong(val.trim()); }
        catch (NumberFormatException e) { return null; }
    }

    private LocalDateTime parseFecha(String val) {
        if (val == null || val.trim().isEmpty()) return null;
        String s = val.trim();
        for (DateTimeFormatter fmt : DATE_FORMATTERS) {
            try { return LocalDateTime.parse(s, fmt); }
            catch (DateTimeParseException ignored) {}
        }
        return null;
    }
}
