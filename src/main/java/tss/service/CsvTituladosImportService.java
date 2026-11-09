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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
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

                if (header[0] != null && header[0].startsWith("\uFEFF")) {
                    header[0] = header[0].substring(1);
                }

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

                    LocalDateTime horaInicio = parseFecha(getCol(fila, map.colHoraInicio));
                    LocalDateTime horaFin    = parseFecha(getCol(fila, map.colHoraFin));

                    String emailContacto     = cleanString(getCol(fila, map.colEmailContacto));
                    String correoRegistro    = cleanString(getCol(fila, map.colCorreoRegistro));
                    if (correoRegistro == null) {
                        correoRegistro = emailContacto != null ? emailContacto : "anonymous";
                    }

                    String rangoEdad         = cleanString(getCol(fila, map.colRangoEdad));
                    String genero            = cleanString(getCol(fila, map.colGenero));
                    if (rangoEdad == null) {
                        rangoEdad = "Sin especificar";
                    }
                    if (genero == null) {
                        genero = "Otro";
                    }

                    String tieneFormacion    = cleanString(getCol(fila, map.colTieneFormacion));
                    String nivelCursado      = cleanString(getCol(fila, map.colNivelCursado));
                    String instCursada       = cleanString(getCol(fila, map.colInstCursada));
                    String financiamientoProg = cleanString(getCol(fila, map.colFinanciamientoProg));
                    String nombreProg        = cleanString(getCol(fila, map.colNombreProg));

                    String interesPosgrado   = cleanString(getCol(fila, map.colInteresPosgrado));
                    if (interesPosgrado == null) interesPosgrado = "NO";

                    String areaInteresPosgrado = cleanString(getCol(fila, map.colAreaInteresPosgrado));
                    String instPreferida     = cleanString(getCol(fila, map.colInstPreferida));
                    String opinionPosgrado   = cleanString(getCol(fila, map.colOpinionPosgrado));

                    Double aniosVidaProf     = parseDecimal(getCol(fila, map.colAniosVidaProf));
                    Double aniosDesemp       = parseDecimal(getCol(fila, map.colAniosDesemp));

                    Integer mesesVidaProf    = parseEntero(getCol(fila, map.colMesesVidaProf));
                    if (mesesVidaProf == null && aniosVidaProf != null) {
                        mesesVidaProf = (int) Math.round(aniosVidaProf * 12);
                    }

                    Integer mesesDesemp      = parseEntero(getCol(fila, map.colMesesDesemp));
                    if (mesesDesemp == null && aniosDesemp != null) {
                        mesesDesemp = (int) Math.round(aniosDesemp * 12);
                    }

                    String situacionLaboral  = cleanString(getCol(fila, map.colSituacionLaboral));
                    if (situacionLaboral == null) situacionLaboral = "No trabaja actualmente";

                    String empresa           = cleanString(getCol(fila, map.colEmpresa));
                    String rubro             = cleanString(getCol(fila, map.colRubro));
                    String rubroOtro         = cleanString(getCol(fila, map.colRubroOtro));
                    String sector            = cleanString(getCol(fila, map.colSector));
                    String depto             = cleanString(getCol(fila, map.colDepto));
                    String areaOrg           = cleanString(getCol(fila, map.colAreaOrg));
                    String areaOtra          = cleanString(getCol(fila, map.colAreaOtra));
                    String cargo             = cleanString(getCol(fila, map.colCargo));
                    String cargoOtro         = cleanString(getCol(fila, map.colCargoOtro));
                    String pertinenciaLabores = cleanString(getCol(fila, map.colPertinenciaLabores));
                    String antiguedadActual  = cleanString(getCol(fila, map.colAntiguedadActual));
                    String medioObtencion    = cleanString(getCol(fila, map.colMedioObtencion));
                    String rangoRemuneracion = cleanString(getCol(fila, map.colRangoRemuneracion));
                    String origenEmprendimiento = cleanString(getCol(fila, map.colOrigenEmprendimiento));
                    String tipoEntregable    = cleanString(getCol(fila, map.colTipoEntregable));
                    String financiamientoNegocio = cleanString(getCol(fila, map.colFinanciamientoNegocio));
                    String satisfaccionNegocio = cleanString(getCol(fila, map.colSatisfaccionNegocio));
                    String importanciaFormacion = cleanString(getCol(fila, map.colImportanciaFormacion));
                    String esPrimerEmpleo    = cleanString(getCol(fila, map.colEsPrimerEmpleo));
                    String razonNoTrabaja    = cleanString(getCol(fila, map.colRazonNoTrabaja));
                    String trabajoPrevio     = cleanString(getCol(fila, map.colTrabajoPrevio));
                    String tiempoPrimerEmpleo = cleanString(getCol(fila, map.colTiempoPrimerEmpleo));
                    String cantidadEmpleos   = cleanString(getCol(fila, map.colCantidadEmpleos));
                    String satisfaccionFormacion = cleanString(getCol(fila, map.colSatisfaccionFormacion));
                    String concordanciaFormacion = cleanString(getCol(fila, map.colConcordanciaFormacion));
                    String aspectosUtiles    = cleanString(getCol(fila, map.colAspectosUtiles));
                    String aspectosMejorar   = cleanString(getCol(fila, map.colAspectosMejorar));
                    String asignaturasVentaja = cleanString(getCol(fila, map.colAsignaturasVentaja));
                    String asigVentajaOtra   = cleanString(getCol(fila, map.colAsigVentajaOtra));
                    String asignaturasPocoUtil = cleanString(getCol(fila, map.colAsignaturasPocoUtil));
                    String asigPocoUtilOtra  = cleanString(getCol(fila, map.colAsigPocoUtilOtra));
                    String interesRedContactos = cleanString(getCol(fila, map.colInteresRedContactos));
                    String telefonoContacto  = cleanString(getCol(fila, map.colTelefonoContacto));
                    String linkedin          = cleanString(getCol(fila, map.colLinkedin));

                    batchArgs.add(new Object[]{
                            id, horaInicio, horaFin, correoRegistro, rangoEdad, genero,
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
                            mesesVidaProf, mesesDesemp
                    });
                }
            }

            if (batchArgs.isEmpty()) {
                return new ImportResult(false, 0, "No se encontraron filas de datos para importar.", advertencias);
            }

            try { jdbcTemplate.execute("DELETE FROM respuesta_emprendedor;"); } catch (Exception ignored) {}
            try { jdbcTemplate.execute("DELETE FROM respuesta_titulado_asignatura_inutile;"); } catch (Exception ignored) {}
            try { jdbcTemplate.execute("DELETE FROM respuesta_titulado_asignatura_util;"); } catch (Exception ignored) {}
            try { jdbcTemplate.execute("DELETE FROM respuesta_titulado_aspecto_mejorar;"); } catch (Exception ignored) {}
            try { jdbcTemplate.execute("DELETE FROM respuesta_titulado_aspecto_util;"); } catch (Exception ignored) {}
            jdbcTemplate.execute("DELETE FROM respuesta_titulado;");

            String insertSql = """
                INSERT INTO respuesta_titulado (
                    id, hora_inicio, hora_fin, correo_registro, rango_edad, genero,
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
                    meses_vida_profesional, meses_desempleo
                ) VALUES (
                    ?,?,?,?,?,?, ?,?,?,?,?, ?,?,?,?, ?,?,?,?,?,?, ?,?,?,?,?,?,?, ?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,?, ?,?,?,?, ?,?,?,?, ?,?
                )
            """;

            jdbcTemplate.batchUpdate(insertSql, batchArgs);

            try {
                jdbcTemplate.execute("SELECT setval(pg_get_serial_sequence('respuesta_titulado', 'id'), COALESCE(max(id), 1)) FROM respuesta_titulado;");
            } catch (Exception ignored) {}

            if (tituladoService != null) {
                tituladoService.invalidarCache();
            }

            return new ImportResult(true, batchArgs.size(),
                    "Importación completada con éxito. Se importaron " + batchArgs.size() + " registros de titulados.",
                    advertencias);

        } catch (Exception e) {
            return new ImportResult(false, 0, "Error al procesar el archivo CSV: " + e.getMessage(), advertencias);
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
        Integer colHoraInicio;
        Integer colHoraFin;
        Integer colCorreoRegistro;
        Integer colRangoEdad;
        Integer colGenero;
        Integer colTieneFormacion;
        Integer colNivelCursado;
        Integer colInstCursada;
        Integer colFinanciamientoProg;
        Integer colNombreProg;
        Integer colInteresPosgrado;
        Integer colAreaInteresPosgrado;
        Integer colInstPreferida;
        Integer colOpinionPosgrado;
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
        Integer colMesesVidaProf;
        Integer colMesesDesemp;
    }

    private HeaderMapping resolveMapping(String[] header) {
        HeaderMapping m = new HeaderMapping();
        String[] norm = new String[header.length];
        for (int i = 0; i < header.length; i++) {
            norm[i] = normalize(header[i]);
        }

        m.colId = findHeader(norm, header, (s, orig) -> s.equals("id") || s.equals("identificador") || s.equals("nro"));
        m.colHoraInicio = findHeader(norm, header, (s, orig) -> s.contains("horadeinicio") || s.contains("horainicio"));
        m.colHoraFin = findHeader(norm, header, (s, orig) -> s.contains("horadefinalizacion") || s.contains("horafin"));
        m.colCorreoRegistro = findHeader(norm, header, (s, orig) -> s.equals("correoelectronico") || s.contains("correoderegistro"));
        m.colRangoEdad = findHeader(norm, header, (s, orig) -> s.contains("edad"));
        m.colGenero = findHeader(norm, header, (s, orig) -> s.contains("genero"));
        m.colTieneFormacion = findHeader(norm, header, (s, orig) -> s.contains("posteriorasusestudios") || s.contains("tieneformacion"));
        m.colNivelCursado = findHeader(norm, header, (s, orig) -> s.contains("programadeformacioncomplementariademayornivel") || s.contains("nivelprogramacursado"));
        m.colInstCursada = findHeader(norm, header, (s, orig) -> s.contains("dondehacursado") || s.contains("institucioncursada"));
        m.colFinanciamientoProg = findHeader(norm, header, (s, orig) -> s.contains("fuentedefinanciamiento") || s.contains("financiamientoprograma"));
        m.colNombreProg = findHeader(norm, header, (s, orig) -> s.contains("nombredelprograma") || s.contains("nombreprograma"));
        m.colInteresPosgrado = findHeader(norm, header, (s, orig) -> s.contains("interesadoenrealizar") || s.contains("interesposgrado"));
        m.colAreaInteresPosgrado = findHeader(norm, header, (s, orig) -> s.contains("areasleinteresaria") || s.contains("areainteresposgrado"));
        m.colInstPreferida = findHeader(norm, header, (s, orig) -> s.contains("organizacioneducativapreferida") || s.contains("institucionpreferida") || s.contains("enqueorganizac"));
        m.colOpinionPosgrado = findHeader(norm, header, (s, orig) -> s.contains("opinionpersonalrespectoalposgradodelafcyt") || s.contains("opinionposgradofcyt") || s.contains("posgradodelafcyt"));
        m.colAniosVidaProf = findHeader(norm, header, (s, orig) -> (s.contains("anosdevidaprofesional") || s.contains("aniosdevidaprofesional")) && !orig.startsWith("[MESES]"));
        m.colAniosDesemp = findHeader(norm, header, (s, orig) -> (s.contains("cantidaddetiemporespondida") || s.contains("aniosdesempleo") || s.contains("anosdesempleo")) && !orig.startsWith("[MESES]"));
        m.colSituacionLaboral = findHeader(norm, header, (s, orig) -> s.contains("describesusituacion") || s.contains("situacionlaboral"));
        m.colEmpresa = findHeader(norm, header, (s, orig) -> s.contains("nombredelaempresauorganizacion") || s.equals("empresa"));
        m.colRubro = findHeader(norm, header, (s, orig) -> (s.contains("rubrodelaorganizacion") || s.equals("rubro")) && !s.contains("otro"));
        m.colRubroOtro = findHeader(norm, header, (s, orig) -> s.contains("otrorubro") || s.contains("rubrootro"));
        m.colSector = findHeader(norm, header, (s, orig) -> s.contains("aquesectorcorresponde") || s.equals("sector"));
        m.colDepto = findHeader(norm, header, (s, orig) -> s.contains("departamentodebolivia") || s.equals("departamento"));
        m.colAreaOrg = findHeader(norm, header, (s, orig) -> (s.contains("areadentro") || s.equals("areaorganizacion")) && !s.contains("otr"));
        m.colAreaOtra = findHeader(norm, header, (s, orig) -> s.contains("otrarea") || s.contains("otraarea") || s.contains("areaotra") || s.equals("otracual"));
        m.colCargo = findHeader(norm, header, (s, orig) -> (s.contains("cargoquedesempena") || s.equals("cargo")) && !s.contains("otr"));
        m.colCargoOtro = findHeader(norm, header, (s, orig) -> s.contains("otrcargo") || s.contains("otrocargo") || s.contains("cargrootro") || s.contains("cargootro"));
        m.colPertinenciaLabores = findHeader(norm, header, (s, orig) -> s.contains("laboresqueseencuentra") || s.contains("pertinencialabores"));
        m.colAntiguedadActual = findHeader(norm, header, (s, orig) -> s.contains("antiguedadtiene") || s.contains("antiguedadtrabajoactual"));
        m.colMedioObtencion = findHeader(norm, header, (s, orig) -> s.contains("medioobtuvo") || s.contains("medioobtencion"));
        m.colRangoRemuneracion = findHeader(norm, header, (s, orig) -> s.contains("remuneracionpromedio") || s.contains("rangoremuneracion"));
        m.colOrigenEmprendimiento = findHeader(norm, header, (s, orig) -> s.contains("origendeldesarrollo") || s.contains("origenemprendimiento"));
        m.colTipoEntregable = findHeader(norm, header, (s, orig) -> s.contains("tipoentregable") || s.contains("entregablegenera"));
        m.colFinanciamientoNegocio = findHeader(norm, header, (s, orig) -> s.contains("financiamientoexterno") || s.contains("financiamientonegocio"));
        m.colSatisfaccionNegocio = findHeader(norm, header, (s, orig) -> s.contains("rendimientoactualdesunegocio") || s.contains("satisfaccionnegocio"));
        m.colImportanciaFormacion = findHeader(norm, header, (s, orig) -> s.contains("importanteconsidera") || s.contains("importanciaformacion"));
        m.colEsPrimerEmpleo = findHeader(norm, header, (s, orig) -> s.contains("primerempleo") && !s.contains("tiempo") && !s.contains("demoro"));
        m.colRazonNoTrabaja = findHeader(norm, header, (s, orig) -> s.contains("razonporlaque") || s.contains("razonnotrabaja"));
        m.colTrabajoPrevio = findHeader(norm, header, (s, orig) -> s.contains("tenidoalguntrabajo") || s.contains("trabajoprevio"));
        m.colTiempoPrimerEmpleo = findHeader(norm, header, (s, orig) -> s.contains("demoroenconseguir") || s.contains("tiempoprimerempleo"));
        m.colCantidadEmpleos = findHeader(norm, header, (s, orig) -> s.contains("cuantosempleos") || s.contains("cantidadempleos"));
        m.colSatisfaccionFormacion = findHeader(norm, header, (s, orig) -> s.contains("gradodesatisfaccion") || s.contains("satisfaccionquehadejado") || s.contains("satisfaccionformacion"));
        m.colConcordanciaFormacion = findHeader(norm, header, (s, orig) -> s.contains("concordanciaentrelaformacion") || s.contains("concordanciaformacion"));
        m.colAspectosUtiles = findHeader(norm, header, (s, orig) -> s.contains("bastanteutili") || s.contains("aspectosutiles"));
        m.colAspectosMejorar = findHeader(norm, header, (s, orig) -> s.contains("puedenmejorarse") || s.contains("aspectosmejorar"));
        m.colAsignaturasVentaja = findHeader(norm, header, (s, orig) -> (s.contains("5asignaturas") && (s.contains("ventaja") || s.contains("utiles") || s.contains("favor") || s.contains("consideraquele")) && !s.contains("no")) || s.equals("asignaturasventaja"));
        m.colAsigVentajaOtra = findHeader(norm, header, (s, orig) -> (s.contains("otraasignatura") && !s.contains("1")) || s.equals("asignaturaventajaotra"));
        m.colAsignaturasPocoUtil = findHeader(norm, header, (s, orig) -> (s.contains("5asignaturas") && (s.contains("pocoutil") || s.contains("noleresult") || s.contains("noresult"))) || s.equals("asignaturaspocoutiles"));
        m.colAsigPocoUtilOtra = findHeader(norm, header, (s, orig) -> s.contains("otraasignatura1") || s.equals("asignaturapocoutilotra"));
        m.colInteresRedContactos = findHeader(norm, header, (s, orig) -> s.contains("reddecontactos") || s.contains("interesredcontactos"));
        m.colEmailContacto = findHeader(norm, header, (s, orig) -> s.contains("emaildecontacto") || s.contains("emailcontacto"));
        m.colTelefonoContacto = findHeader(norm, header, (s, orig) -> s.contains("telefonicodecontacto") || s.contains("telefonocontacto"));
        m.colLinkedin = findHeader(norm, header, (s, orig) -> s.contains("linkedin"));
        m.colMesesVidaProf = findHeader(norm, header, (s, orig) -> orig.startsWith("[MESES]") && (s.contains("anosdevidaprofesional") || s.contains("aniosdevidaprofesional")));
        m.colMesesDesemp = findHeader(norm, header, (s, orig) -> orig.startsWith("[MESES]") && (s.contains("cantidaddetiemporespondida") || s.contains("aniosdesempleo") || s.contains("anosdesempleo")));

        // Fallback posicional si es el formato de 55 columnas legacy y no se mapearon los nombres
        int countMapped = (m.colRangoEdad != null ? 1 : 0) + (m.colGenero != null ? 1 : 0) + (m.colSituacionLaboral != null ? 1 : 0);
        if (countMapped < 2 && header.length == 55) {
            m.colId = 0;
            m.colHoraInicio = 1;
            m.colHoraFin = 2;
            m.colCorreoRegistro = 3;
            m.colRangoEdad = 4;
            m.colGenero = 5;
            m.colTieneFormacion = 6;
            m.colNivelCursado = 7;
            m.colInstCursada = 8;
            m.colFinanciamientoProg = 9;
            m.colNombreProg = 10;
            m.colInteresPosgrado = 11;
            m.colAreaInteresPosgrado = 12;
            m.colInstPreferida = 13;
            m.colOpinionPosgrado = 14;
            m.colAniosVidaProf = 15;
            m.colAniosDesemp = 16;
            m.colSituacionLaboral = 17;
            m.colEmpresa = 18;
            m.colRubro = 19;
            m.colRubroOtro = 20;
            m.colSector = 21;
            m.colDepto = 22;
            m.colAreaOrg = 23;
            m.colAreaOtra = 24;
            m.colCargo = 25;
            m.colCargoOtro = 26;
            m.colPertinenciaLabores = 27;
            m.colAntiguedadActual = 28;
            m.colMedioObtencion = 29;
            m.colRangoRemuneracion = 30;
            m.colOrigenEmprendimiento = 31;
            m.colTipoEntregable = 32;
            m.colFinanciamientoNegocio = 33;
            m.colSatisfaccionNegocio = 34;
            m.colImportanciaFormacion = 35;
            m.colEsPrimerEmpleo = 36;
            m.colRazonNoTrabaja = 37;
            m.colTrabajoPrevio = 38;
            m.colTiempoPrimerEmpleo = 39;
            m.colCantidadEmpleos = 40;
            m.colSatisfaccionFormacion = 41;
            m.colConcordanciaFormacion = 42;
            m.colAspectosUtiles = 43;
            m.colAspectosMejorar = 44;
            m.colAsignaturasVentaja = 45;
            m.colAsigVentajaOtra = 46;
            m.colAsignaturasPocoUtil = 47;
            m.colAsigPocoUtilOtra = 48;
            m.colInteresRedContactos = 49;
            m.colEmailContacto = 50;
            m.colTelefonoContacto = 51;
            m.colLinkedin = 52;
            m.colMesesVidaProf = 53;
            m.colMesesDesemp = 54;
        }

        return m;
    }

    private Integer findHeader(String[] normHeaders, String[] origHeaders, BiPredicate<String, String> predicate) {
        for (int i = 0; i < normHeaders.length; i++) {
            if (normHeaders[i] != null && predicate.test(normHeaders[i], origHeaders[i])) {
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

    private LocalDateTime parseFecha(String valor) {
        if (valor == null || valor.trim().isEmpty()) return null;
        String clean = valor.trim();
        for (DateTimeFormatter fmt : DATE_FORMATTERS) {
            try { return LocalDateTime.parse(clean, fmt); } catch (DateTimeParseException ignored) {}
        }
        try {
            return LocalDate.parse(clean, DateTimeFormatter.ofPattern("d/M/yyyy")).atStartOfDay();
        } catch (Exception ignored) {}
        try {
            return LocalDate.parse(clean, DateTimeFormatter.ofPattern("yyyy-MM-dd")).atStartOfDay();
        } catch (Exception ignored) {}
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
        catch (NumberFormatException e) {
            try { return (int) Math.round(Double.parseDouble(valor.trim().replace(",", "."))); }
            catch (Exception ex) { return null; }
        }
    }

    private Long parseLong(String valor) {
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
