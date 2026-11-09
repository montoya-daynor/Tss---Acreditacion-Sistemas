package tss.service;

import com.opencsv.CSVParser;
import com.opencsv.CSVParserBuilder;
import com.opencsv.CSVReader;
import com.opencsv.CSVReaderBuilder;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

@Service
public class CsvEmpleadoresImportService {

    private final JdbcTemplate jdbcTemplate;
    private final RespuestaEmpleadorService empleadorService;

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

    public CsvEmpleadoresImportService(JdbcTemplate jdbcTemplate, RespuestaEmpleadorService empleadorService) {
        this.jdbcTemplate = jdbcTemplate;
        this.empleadorService = empleadorService;
    }

    public static class ImportResult {
        private final boolean exito;
        private final int filasImportadas;
        private final String mensaje;
        private final List<String> advertencias;

        public ImportResult(boolean exito, int filasImportadas, String mensaje, List<String> advertencias) {
            this.exito = exito;
            this.filasImportadas = filasImportadas;
            this.mensaje = mensaje;
            this.advertencias = advertencias;
        }

        public boolean isExito() { return exito; }
        public int getFilasImportadas() { return filasImportadas; }
        public String getMensaje() { return mensaje; }
        public List<String> getAdvertencias() { return advertencias; }
    }

    @Transactional
    public ImportResult importar(InputStream inputStream) {
        List<String> advertencias = new ArrayList<>();
        List<Object[]> batchArgs = new ArrayList<>();
        List<Object[]> cargoBatchArgs = new ArrayList<>();

        try {
            byte[] bytes = inputStream.readAllBytes();
            String contenido = new String(bytes, StandardCharsets.UTF_8);
            if (contenido.startsWith("\uFEFF")) {
                contenido = contenido.substring(1);
            }

            if (contenido.trim().isEmpty()) {
                return new ImportResult(false, 0, "El archivo CSV está vacío.", advertencias);
            }

            int newlineIdx = contenido.indexOf('\n');
            String primeraLinea = newlineIdx >= 0 ? contenido.substring(0, newlineIdx) : contenido;
            char separador = detectSeparator(primeraLinea);

            CSVParser parser = new CSVParserBuilder().withSeparator(separador).build();
            try (CSVReader csvReader = new CSVReaderBuilder(
                    new InputStreamReader(new ByteArrayInputStream(contenido.getBytes(StandardCharsets.UTF_8)), StandardCharsets.UTF_8))
                    .withCSVParser(parser).build()) {

                String[] header = csvReader.readNext();
                if (header == null || header.length == 0) {
                    return new ImportResult(false, 0, "El archivo CSV no contiene cabeceras.", advertencias);
                }

                // Limpiar BOM en el primer elemento
                if (header[0] != null && header[0].startsWith("\uFEFF")) {
                    header[0] = header[0].substring(1);
                }

                // Mapeo de columnas dinámico o posicional
                HeaderMapping map = resolveMapping(header);

                String[] fila;
                int filaNum = 1;
                long autoId = 1L;

                while ((fila = csvReader.readNext()) != null) {
                    filaNum++;
                    if (fila.length == 0 || (fila.length == 1 && fila[0].trim().isEmpty())) {
                        continue;
                    }

                    Long id = parseLong(getCol(fila, map.colId));
                    if (id == null) {
                        id = autoId;
                    }
                    autoId = Math.max(autoId, id) + 1;

                    LocalDateTime fechaRespuesta = parseFecha(getCol(fila, map.colFecha));
                    if (fechaRespuesta == null) {
                        fechaRespuesta = LocalDateTime.now();
                    }

                    String nombreOrganizacion = cleanString(getCol(fila, map.colNombreOrg));
                    String tipoOrganizacion = cleanString(getCol(fila, map.colTipoOrg));
                    String tamanoOrganizacion = normalizeTamano(cleanString(getCol(fila, map.colTamanoOrg)));
                    String rubro = cleanString(getCol(fila, map.colRubro));
                    String contratoIngenieros = cleanString(getCol(fila, map.colContratoIng));
                    String previsionContratacion = normalizePrevision(cleanString(getCol(fila, map.colPrevision)));
                    String nivelFormacionExigido = cleanString(getCol(fila, map.colNivelForm));
                    String medioConvocatoria = cleanString(getCol(fila, map.colMedioConv));

                    // Manejo de Cargos (columna unificada multi-opción o columnas individuales)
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

                    String areasEmergentes = cleanString(getCol(fila, map.colAreasEmergentes));
                    String herramientasRequeridas = cleanString(getCol(fila, map.colHerramientas));
                    String habilidadesRequeridas = cleanString(getCol(fila, map.colHabilidades));

                    // 18 preguntas Likert
                    String lkConfianzaFormadora = cleanString(getCol(fila, map.colLk1));
                    String lkTituloConsistente = cleanString(getCol(fila, map.colLk2));
                    String lkAutoridadesConsultan = cleanString(getCol(fila, map.colLk3));
                    String lkConocePerfilEgreso = cleanString(getCol(fila, map.colLk4));
                    String lkPerfilCoherenteDesempeno = cleanString(getCol(fila, map.colLk5));
                    String lkFormacionDesempenoDestacado = cleanString(getCol(fila, map.colLk6));
                    String lkCarreraIncorporaOpinion = cleanString(getCol(fila, map.colLk7));
                    String lkCompetenciasLaborales = cleanString(getCol(fila, map.colLk8));
                    String lkValoresEtica = cleanString(getCol(fila, map.colLk9));
                    String lkParticipoRetroalimentacion = cleanString(getCol(fila, map.colLk10));
                    String lkVinculosOportunidades = cleanString(getCol(fila, map.colLk11));
                    String lkParticipoVinculacionEntorno = cleanString(getCol(fila, map.colLk12));
                    String lkParticipoDifusionEmpleo = cleanString(getCol(fila, map.colLk13));
                    String lkParticipoVinculacionProfesionales = cleanString(getCol(fila, map.colLk14));
                    String lkConsultadoDesempeno = cleanString(getCol(fila, map.colLk15));
                    String lkCarreraConsultoPertinencia = cleanString(getCol(fila, map.colLk16));
                    String lkRecurreUmssTalento = cleanString(getCol(fila, map.colLk17));
                    String lkConsultadoAutoevaluacion = cleanString(getCol(fila, map.colLk18));

                    batchArgs.add(new Object[] {
                            id, fechaRespuesta, nombreOrganizacion, tipoOrganizacion, tamanoOrganizacion, rubro,
                            contratoIngenieros, previsionContratacion, nivelFormacionExigido, medioConvocatoria,
                            cargoApoyo, cargoTecnico, cargoAnalista, cargoEspecialista, cargoSupervisor, cargoJefatura, cargoConsultor, cargoDocente,
                            areasEmergentes, herramientasRequeridas, habilidadesRequeridas,
                            lkConfianzaFormadora, lkTituloConsistente, lkAutoridadesConsultan, lkConocePerfilEgreso, lkPerfilCoherenteDesempeno,
                            lkFormacionDesempenoDestacado, lkCarreraIncorporaOpinion, lkCompetenciasLaborales, lkValoresEtica,
                            lkParticipoRetroalimentacion, lkVinculosOportunidades, lkParticipoVinculacionEntorno, lkParticipoDifusionEmpleo,
                            lkParticipoVinculacionProfesionales, lkConsultadoDesempeno, lkCarreraConsultoPertinencia, lkRecurreUmssTalento,
                            lkConsultadoAutoevaluacion
                    });

                    for (String cargo : listaCargos) {
                        cargoBatchArgs.add(new Object[] { id, cargo });
                    }
                }
            }

            if (batchArgs.isEmpty()) {
                return new ImportResult(false, 0, "No se encontraron filas de datos para importar.", advertencias);
            }

            try {
                jdbcTemplate.execute("DELETE FROM respuesta_empleador_cargo;");
            } catch (Exception ignored) {}
            jdbcTemplate.execute("DELETE FROM respuesta_empleador;");

            String insertSql = """
                INSERT INTO respuesta_empleador (
                    id, fecha_respuesta, nombre_organizacion, tipo_organizacion, tamano_organizacion, rubro,
                    contrato_ingenieros_5_anios, prevision_contratacion, nivel_formacion_exigido, medio_convocatoria,
                    cargo_apoyo, cargo_tecnico, cargo_analista, cargo_especialista, cargo_supervisor, cargo_jefatura, cargo_consultor, cargo_docente,
                    areas_emergentes, herramientas_requeridas, habilidades_requeridas,
                    lk_confianza_formadora, lk_titulo_consistente, lk_autoridades_consultan, lk_conoce_perfil_egreso, lk_perfil_coherente_desempeno,
                    lk_formacion_desempeno_destacado, lk_carrera_incorpora_opinion, lk_competencias_laborales, lk_valores_etica,
                    lk_participo_retroalimentacion, lk_vinculos_oportunidades, lk_participo_vinculacion_entorno, lk_participo_difusion_empleo,
                    lk_participo_vinculacion_profesionales, lk_consultado_desempeno, lk_carrera_consulto_pertinencia, lk_recurre_umss_talento,
                    lk_consultado_autoevaluacion
                ) VALUES (
                    ?, ?, ?, ?, ?, ?,
                    ?, ?, ?, ?,
                    ?, ?, ?, ?, ?, ?, ?, ?,
                    ?, ?, ?,
                    ?, ?, ?, ?, ?,
                    ?, ?, ?, ?,
                    ?, ?, ?, ?,
                    ?, ?, ?, ?,
                    ?
                )
            """;

            jdbcTemplate.batchUpdate(insertSql, batchArgs);

            if (!cargoBatchArgs.isEmpty()) {
                String insertCargoSql = "INSERT INTO respuesta_empleador_cargo (respuesta_empleador_id, cargo) VALUES (?, ?);";
                try {
                    jdbcTemplate.batchUpdate(insertCargoSql, cargoBatchArgs);
                } catch (Exception ignored) {}
            }

            try {
                jdbcTemplate.execute("SELECT setval(pg_get_serial_sequence('respuesta_empleador', 'id'), COALESCE(max(id), 1)) FROM respuesta_empleador;");
            } catch (Exception ignored) {}
            try {
                jdbcTemplate.execute("SELECT setval(pg_get_serial_sequence('respuesta_empleador_cargo', 'id'), COALESCE(max(id), 1)) FROM respuesta_empleador_cargo;");
            } catch (Exception ignored) {}

            // Invalidar caché en memoria
            empleadorService.invalidarCache();

            return new ImportResult(true, batchArgs.size(),
                    "Importación completada con éxito. Se importaron " + batchArgs.size() + " registros de empleadores.",
                    advertencias);

        } catch (Exception e) {
            return new ImportResult(false, 0, "Error procesando el archivo CSV: " + e.getMessage(), advertencias);
        }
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
        Integer colFecha;
        Integer colNombreOrg;
        Integer colTipoOrg;
        Integer colTamanoOrg;
        Integer colRubro;
        Integer colContratoIng;
        Integer colPrevision;
        Integer colNivelForm;
        Integer colMedioConv;

        Integer colCargosMulti;
        Integer colCargoApoyo;
        Integer colCargoTecnico;
        Integer colCargoAnalista;
        Integer colCargoEspecialista;
        Integer colCargoSupervisor;
        Integer colCargoJefatura;
        Integer colCargoConsultor;
        Integer colCargoDocente;

        Integer colAreasEmergentes;
        Integer colHerramientas;
        Integer colHabilidades;

        Integer colLk1, colLk2, colLk3, colLk4, colLk5, colLk6, colLk7, colLk8, colLk9;
        Integer colLk10, colLk11, colLk12, colLk13, colLk14, colLk15, colLk16, colLk17, colLk18;
    }

    private HeaderMapping resolveMapping(String[] header) {
        HeaderMapping m = new HeaderMapping();
        String[] norm = new String[header.length];
        for (int i = 0; i < header.length; i++) {
            norm[i] = normalize(header[i]);
        }

        m.colId = findHeader(norm, s -> s.equals("id") || s.equals("identificador") || s.equals("nro") || s.equals("numero"));
        m.colFecha = findHeader(norm, s -> s.contains("fecha") || s.contains("marcatemporal") || s.contains("timestamp"));
        m.colNombreOrg = findHeader(norm, s -> (s.contains("nombre") && (s.contains("empresa") || s.contains("organizacion") || s.contains("institucion"))) || s.equals("nombreorganizacion"));
        m.colTipoOrg = findHeader(norm, s -> (s.contains("tipo") && (s.contains("organizacion") || s.contains("empresa"))) || s.equals("tipoorganizacion"));
        m.colTamanoOrg = findHeader(norm, s -> s.contains("tamano") || s.contains("tamanio"));
        m.colRubro = findHeader(norm, s -> s.contains("rubro") || s.contains("sectorprincipal"));
        m.colContratoIng = findHeader(norm, s -> (s.contains("contrato") && s.contains("ingenieros")) || s.contains("ultimos5"));
        m.colPrevision = findHeader(norm, s -> s.contains("prevision") || s.contains("posibilidad") || s.contains("incorporar"));
        m.colNivelForm = findHeader(norm, s -> s.contains("nivel") && s.contains("formacion"));
        m.colMedioConv = findHeader(norm, s -> s.contains("medio") && s.contains("convoca"));

        m.colCargosMulti = findHeader(norm, s -> s.contains("tipodecargos") || s.contains("cargosdesempenan") || (s.contains("cargos") && !s.contains("cargo")));
        m.colCargoApoyo = findHeader(norm, s -> s.contains("cargoapoyo"));
        m.colCargoTecnico = findHeader(norm, s -> s.contains("cargotecnico"));
        m.colCargoAnalista = findHeader(norm, s -> s.contains("cargoanalista"));
        m.colCargoEspecialista = findHeader(norm, s -> s.contains("cargoespecialista"));
        m.colCargoSupervisor = findHeader(norm, s -> s.contains("cargosupervisor"));
        m.colCargoJefatura = findHeader(norm, s -> s.contains("cargojefatura") || s.contains("cargogerencial"));
        m.colCargoConsultor = findHeader(norm, s -> s.contains("cargoconsultor"));
        m.colCargoDocente = findHeader(norm, s -> s.contains("cargodocente"));

        m.colAreasEmergentes = findHeader(norm, s -> s.contains("areasemergentes") || s.contains("nuevasareas") || (s.contains("areas") && s.contains("conocimiento")));
        m.colHerramientas = findHeader(norm, s -> s.contains("herramientas"));
        m.colHabilidades = findHeader(norm, s -> s.contains("habilidades"));

        m.colLk1 = findHeader(norm, s -> s.contains("confianza"));
        m.colLk2 = findHeader(norm, s -> s.contains("tituloconsistente") || (s.contains("titulo") && s.contains("consistente")));
        m.colLk3 = findHeader(norm, s -> s.contains("autoridades") && s.contains("consultan"));
        m.colLk4 = findHeader(norm, s -> (s.contains("conoce") || s.contains("conozco")) && s.contains("perfil"));
        m.colLk5 = findHeader(norm, s -> s.contains("perfil") && s.contains("coherente"));
        m.colLk6 = findHeader(norm, s -> s.contains("desempenodestacado") || (s.contains("formacion") && s.contains("destacado")));
        m.colLk7 = findHeader(norm, s -> s.contains("incorporanuestraopinion") || s.contains("carreraincorporaopinion") || (s.contains("incorpora") && s.contains("opinion")));
        m.colLk8 = findHeader(norm, s -> s.contains("competenciaslaborales") || (s.contains("competencias") && s.contains("laborales")));
        m.colLk9 = findHeader(norm, s -> s.contains("valores") && s.contains("etica"));
        m.colLk10 = findHeader(norm, s -> s.contains("retroalimentacion"));
        m.colLk11 = findHeader(norm, s -> s.contains("vinculos") && s.contains("oportunidades"));
        m.colLk12 = findHeader(norm, s -> s.contains("vinculacion") && s.contains("entorno"));
        m.colLk13 = findHeader(norm, s -> s.contains("difusion") && (s.contains("empleo") || s.contains("oportunidades")));
        m.colLk14 = findHeader(norm, s -> s.contains("vinculacion") && (s.contains("profesionales") || s.contains("entreprofesionales")));
        m.colLk15 = findHeader(norm, s -> s.contains("consultado") && (s.contains("desempeno") || s.contains("retroalimentar")));
        m.colLk16 = findHeader(norm, s -> (s.contains("carreraconsulto") && s.contains("pertinencia")) || (s.contains("consultado") && s.contains("pertinenciadelaformacion")));
        m.colLk17 = findHeader(norm, s -> s.contains("recurre") || s.contains("recurrimos"));
        m.colLk18 = findHeader(norm, s -> s.contains("autoevaluacion"));

        // Fallback posicional si es el formato de 39 columnas y no se mapeó por nombres
        int countMapped = (m.colNombreOrg != null ? 1 : 0) + (m.colRubro != null ? 1 : 0) + (m.colLk1 != null ? 1 : 0);
        if (countMapped < 2 && header.length == 39) {
            m.colId = 0;
            m.colFecha = 1;
            m.colNombreOrg = 2;
            m.colTipoOrg = 3;
            m.colTamanoOrg = 4;
            m.colRubro = 5;
            m.colContratoIng = 6;
            m.colPrevision = 7;
            m.colNivelForm = 8;
            m.colMedioConv = 9;
            m.colCargoApoyo = 10;
            m.colCargoTecnico = 11;
            m.colCargoAnalista = 12;
            m.colCargoEspecialista = 13;
            m.colCargoSupervisor = 14;
            m.colCargoJefatura = 15;
            m.colCargoConsultor = 16;
            m.colCargoDocente = 17;
            m.colAreasEmergentes = 18;
            m.colHerramientas = 19;
            m.colHabilidades = 20;
            m.colLk1 = 21;  m.colLk2 = 22;  m.colLk3 = 23;  m.colLk4 = 24;
            m.colLk5 = 25;  m.colLk6 = 26;  m.colLk7 = 27;  m.colLk8 = 28;
            m.colLk9 = 29;  m.colLk10 = 30; m.colLk11 = 31; m.colLk12 = 32;
            m.colLk13 = 33; m.colLk14 = 34; m.colLk15 = 35; m.colLk16 = 36;
            m.colLk17 = 37; m.colLk18 = 38;
        }

        return m;
    }

    private Integer findHeader(String[] headers, Predicate<String> predicate) {
        for (int i = 0; i < headers.length; i++) {
            if (headers[i] != null && predicate.test(headers[i])) {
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
        String val = fila[colIdx];
        return cleanString(val);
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
        try {
            return Long.parseLong(val.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private LocalDateTime parseFecha(String val) {
        if (val == null || val.trim().isEmpty()) return null;
        String s = val.trim();
        for (DateTimeFormatter fmt : DATE_FORMATTERS) {
            try {
                return LocalDateTime.parse(s, fmt);
            } catch (DateTimeParseException ignored) {}
        }
        return null;
    }
}
