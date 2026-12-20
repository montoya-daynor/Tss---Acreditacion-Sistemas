package tss;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import tss.entity.RespuestaEmpleador;
import tss.entity.RespuestaTitulado;
import tss.service.*;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Verificación de mejoras del Plan de Mejoras (PM-01 a PM-17)")
class PlanMejorasVerificationTest {

    private final PrivacidadService privacidad = new PrivacidadService();

    private RespuestaTituladoService mockServiceConDatos(List<RespuestaTitulado> datos) {
        return new RespuestaTituladoService(null) {
            @Override
            public List<RespuestaTitulado> listarTodos() {
                return datos;
            }
        };
    }

    @Test
    @DisplayName("PM-01, PM-02 y PM-04: Código de empresa, dato verificable, área sin datos personales y anexo")
    void testIdentificacionYReferenteEmpleador() {
        RespuestaEmpleador e1 = new RespuestaEmpleador();
        e1.setId(5L);
        e1.setCodigoEmpresa("EMP-005");
        e1.setNit("1234567019");
        e1.setUbicacion("Cochabamba");
        e1.setDominioWeb("https://empresa.bo");
        e1.setAreaReferente("Recursos Humanos");
        e1.setNumeroAnexo("Anexo 2");
        e1.setEstadoEncuesta("Invitación recibida");

        assertEquals("EMP-005", e1.getCodigoEmpresaEfectivo());
        assertTrue(e1.getDatoVerificableResumen().contains("1234567019"));
        assertTrue(e1.getDatoVerificableResumen().contains("Cochabamba"));
        assertEquals("Recursos Humanos", privacidad.sanitizarAreaReferente(e1.getAreaReferente()));
        assertEquals("Área no informada", privacidad.sanitizarAreaReferente(""));
        assertEquals("Área no informada", privacidad.sanitizarAreaReferente("juan@empresa.bo"));
        assertEquals("Área no informada", privacidad.sanitizarAreaReferente("70712345"));
    }

    @Test
    @DisplayName("PM-03 y PM-13: Correo ficticio en contacto y comentario NO aparece en descarga pública, conserva total y bloquea acceso no autorizado")
    void testConfidencialidadYExportacionAnonimizada() {
        RespuestaTitulado r1 = new RespuestaTitulado();
        r1.setId(1L);
        r1.setCodigoRespuesta("TEST-1");
        r1.setRangoEdad("27 - 30 años");
        r1.setGenero("Mujer");
        r1.setAutorizaContacto(true);
        r1.setEmailContacto("secreto.contacto@ejemplo.com");
        r1.setTelefonoContacto("77799888");
        r1.setAsignaturaVentajaOtra("Me pueden escribir a correo.comentario@ejemplo.com o al 71234567");

        RespuestaTitulado r2 = new RespuestaTitulado();
        r2.setId(2L);
        r2.setCodigoRespuesta("TEST-2");
        r2.setRangoEdad("23 - 26 años");
        r2.setGenero("Hombre");
        r2.setAutorizaContacto(false);

        ReporteService reporte = new ReporteService(mockServiceConDatos(List.of(r1, r2)));

        ByteArrayInputStream csvPublico = reporte.exportarCsv();
        String textoPublico = new String(csvPublico.readAllBytes(), StandardCharsets.UTF_8);

        assertFalse(textoPublico.contains("secreto.contacto@ejemplo.com"), "El correo de contacto no debe aparecer en CSV público");
        assertFalse(textoPublico.contains("correo.comentario@ejemplo.com"), "El correo en comentario no debe aparecer en CSV público");
        assertFalse(textoPublico.contains("77799888"), "El teléfono no debe aparecer en CSV público");
        assertTrue(textoPublico.contains("[correo oculto]"));
        assertTrue(textoPublico.contains("TEST-1"));
        assertTrue(textoPublico.contains("TEST-2"));

        // Exportación no autorizada debe lanzar AccessDeniedException
        assertThrows(AccessDeniedException.class, () -> reporte.exportarCsvAutorizado(false));
        assertThrows(AccessDeniedException.class, () -> reporte.exportarExcelAutorizado(false));

        // Exportación autorizada sí incluye contacto consentido, pero solo para r1
        String textoAuth = new String(reporte.exportarCsvAutorizado(true).readAllBytes(), StandardCharsets.UTF_8);
        assertTrue(textoAuth.contains("secreto.contacto@ejemplo.com"));
        assertTrue(textoAuth.contains("TEST-2"));
    }

    @Test
    @DisplayName("PM-05: Caracterización de emprendimientos distingue válidos, en blanco y no aplica")
    void testCaracterizacionEmprendimientos() {
        RespuestaTitulado e1 = new RespuestaTitulado();
        e1.setSituacionLaboral(EncuestaCatalogos.SITUACION_EMPRENDEDOR);
        e1.setOrigenEmprendimiento("Startup");
        e1.setTipoEntregable("Producto");
        e1.setSatisfaccionNegocio("Satisfecho");

        RespuestaTitulado e2 = new RespuestaTitulado();
        e2.setSituacionLaboral(EncuestaCatalogos.SITUACION_EMPRENDEDOR);
        e2.setOrigenEmprendimiento("Idea propia");
        e2.setTipoEntregable(""); // en blanco
        e2.setSatisfaccionNegocio("Muy satisfecho");

        RespuestaTitulado emp = new RespuestaTitulado();
        emp.setSituacionLaboral(EncuestaCatalogos.SITUACION_EMPLEADO);

        ReporteService reporte = new ReporteService(null);
        Map<String, Object> res = reporte.calcularCaracterizacionEmprendimientos(List.of(e1, e2, emp));

        assertEquals(3, res.get("totalEncuestados"));
        assertEquals(2, res.get("totalEmprendedores"));
        assertEquals(1, res.get("noAplica"));

        @SuppressWarnings("unchecked")
        Map<String, Object> entregable = (Map<String, Object>) res.get("entregable");
        assertEquals(1, entregable.get("validos"));
        assertEquals(1, entregable.get("enBlanco"));
        assertEquals(1, entregable.get("noAplica"));
    }

    @Test
    @DisplayName("PM-07, PM-08 y PM-09: Cascada posgrado, beca parcial + recursos propios (1 participante) y Likert 1-4")
    void testPosgradoFinanciamientoYLikert() {
        assertTrue(EncuestaCatalogos.areasDisponiblesParaNivel("MAESTRIA").contains("Ciencia de Datos"));
        assertFalse(EncuestaCatalogos.areasDisponiblesParaNivel("DOCTORADO").contains("Gestión de Proyectos TI"));

        // Beca parcial + recursos propios -> ambas fuentes figuran, total participantes = 1
        RespuestaTitulado r = new RespuestaTitulado();
        r.setNivelProgramaCursado("MAESTRIA");
        r.setFinanciamientoPrograma(EncuestaCatalogos.FIN_BECA_PARCIAL);
        r.setFinanciamientoResto(EncuestaCatalogos.FIN_RECURSOS_PROPIOS);

        ReporteService reporte = new ReporteService(null);
        List<Map<String, Object>> dist = reporte.calcularDistribucionFuentes(List.of(r));
        long becaParcial = dist.stream().filter(m -> "Beca Parcial".equals(m.get("categoria"))).mapToLong(m -> ((Number) m.get("cantidad")).longValue()).sum();
        long propios = dist.stream().filter(m -> "Recursos Propios".equals(m.get("categoria"))).mapToLong(m -> ((Number) m.get("cantidad")).longValue()).sum();
        assertEquals(1L, becaParcial);
        assertEquals(1L, propios);

        // Likert 1-4
        assertEquals(1, EncuestaCatalogos.likertCodigo("1 - Totalmente en desacuerdo"));
        assertEquals(4, EncuestaCatalogos.likertCodigo("4 - Totalmente de acuerdo"));
        assertEquals("En desacuerdo", EncuestaCatalogos.likertEtiquetaDesdeEntrada("2"));
    }

    @Test
    @DisplayName("PM-10: Validación compartida produce mensajes accionables con número de fila")
    void testValidacionNumerica() {
        String err = EncuestaCatalogos.validarAniosProfesionales("abc", 8);
        assertNotNull(err);
        assertTrue(err.contains("Fila 8"));
        assertTrue(err.toLowerCase().contains("número"));

        String errMayor = EncuestaCatalogos.validarAniosDesempleo("5", 3.0, 4);
        assertNotNull(errMayor);
        assertTrue(errMayor.contains("Fila 4"));
    }

    @Test
    @DisplayName("PM-15: Cruce genérico aplica criterio de Cochran y no da conclusión automática cuando falla")
    void testCochranYCruceGenerico() {
        RespuestaTitulado r1 = new RespuestaTitulado();
        r1.setOcupacion("Desarrollador / Ingeniero de Software");
        r1.setSector("PRIVADO");
        RespuestaTitulado r2 = new RespuestaTitulado();
        r2.setOcupacion("Docente / Investigador");
        r2.setSector("PÚBLICO");

        ReporteService reporte = new ReporteService(null);
        Map<String, Object> cruce = reporte.calcularContingenciaGenerica(List.of(r1, r2), "Ocupación / Cargo", "Sector Laboral");
        assertTrue(Boolean.TRUE.equals(cruce.get("cochranIncumplido")));
        assertTrue(String.valueOf(cruce.get("conclusionPrueba")).contains("Cochran"));
        assertFalse(String.valueOf(cruce.get("advertenciaCochran")).isBlank());
    }

    @Test
    @DisplayName("PM-16: Filtrado por segmento y restauración del total")
    void testFiltroSegmentos() {
        RespuestaTitulado r1 = new RespuestaTitulado();
        r1.setSituacionLaboral(EncuestaCatalogos.SITUACION_EMPLEADO);
        r1.setAniosVidaProfesional(2.0);
        RespuestaTitulado r2 = new RespuestaTitulado();
        r2.setSituacionLaboral(EncuestaCatalogos.SITUACION_EMPRENDEDOR);
        r2.setAniosVidaProfesional(6.0);

        ReporteService reporte = new ReporteService(null);
        List<RespuestaTitulado> todos = List.of(r1, r2);

        assertEquals(1, reporte.filtrarPorSegmento(todos, EncuestaCatalogos.SITUACION_EMPLEADO, "Todos").size());
        assertEquals(1, reporte.filtrarPorSegmento(todos, "Todas", "Más de 5 a 10 años").size());
        assertEquals(2, reporte.filtrarPorSegmento(todos, "Todas", "Todos").size());
    }

    @Test
    @DisplayName("PM-14 y PM-12: CsvTituladosImportService normaliza encabezados, reporta columnas desconocidas y rechaza errores sin escribir en BD")
    void testPreviewNormalizacionYValidacionCsv() {
        CsvTituladosImportService svc = new CsvTituladosImportService(null, null);

        String csvConDesconocida = "id;edad;género;situación laboral;OCUPACIÓN;columna_inventada;años de vida profesional\n"
                + "1;23 - 26 años;Hombre;Actualmente me encuentro trabajando en una organización;QA / Tester;dato;tres\n";

        ImportPreview preview = svc.previsualizar(new ByteArrayInputStream(csvConDesconocida.getBytes(StandardCharsets.UTF_8)));
        assertFalse(preview.puedeImportar());
        assertEquals(1, preview.filasRechazadas());
        assertTrue(preview.columnasNoReconocidas().contains("columna_inventada"));
        assertTrue(preview.columnasReconocidas().contains("OCUPACIÓN"));
        assertTrue(preview.errores().get(0).contains("Fila 2"));
        assertTrue(preview.errores().get(0).toLowerCase().contains("número"));

        // Sin columna obligatoria
        String csvSinCol = "id;edad\n1;23 - 26 años\n";
        ImportPreview prevSin = svc.previsualizar(new ByteArrayInputStream(csvSinCol.getBytes(StandardCharsets.UTF_8)));
        assertFalse(prevSin.puedeImportar());
        assertTrue(prevSin.columnasObligatoriasFaltantes().contains("Género"));
        assertTrue(prevSin.columnasObligatoriasFaltantes().contains("Situación laboral"));
    }
}
