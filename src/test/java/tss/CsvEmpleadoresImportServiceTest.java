package tss;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import tss.service.CsvEmpleadoresImportService;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
public class CsvEmpleadoresImportServiceTest {

    static {
        TssRecoleccionApplication.cargarDotEnv();
    }

    @Autowired
    private CsvEmpleadoresImportService importService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void testImportEmpleadoresNoDestructivoYSanitizado() {
        Integer antes = jdbcTemplate.queryForObject("SELECT count(*) FROM respuesta_empleador", Integer.class);
        assertNotNull(antes);

        String csv = "codigo_empresa;nombre_organizacion;ubicacion;area_referente;estado_encuesta;numero_anexo\n"
                + "EMP-TEST-901;Empresa Prueba SA;Cochabamba;juan@empresa.bo;Invitación recibida;Anexo 9\n"
                + "EMP-TEST-902;;La Paz;Recursos Humanos;Respondida;Anexo 10\n";

        var r1 = importService.importar(new ByteArrayInputStream(csv.getBytes(StandardCharsets.UTF_8)));
        assertTrue(r1.isExito(), r1.getMensaje());
        assertEquals(2, r1.getFilasImportadas());

        String areaGuardada = jdbcTemplate.queryForObject(
                "SELECT area_referente FROM respuesta_empleador WHERE codigo_empresa = 'EMP-TEST-901'", String.class);
        assertEquals("Área no informada", areaGuardada, "Nunca debe guardarse un correo personal como referente");

        String nombreFallback = jdbcTemplate.queryForObject(
                "SELECT nombre_organizacion FROM respuesta_empleador WHERE codigo_empresa = 'EMP-TEST-902'", String.class);
        assertTrue(nombreFallback.contains("EMP-TEST-902"), "Debe asignar nombre de respaldo cuando viene vacío");

        // Recargar el mismo archivo: no borra ni duplica
        var r2 = importService.importar(new ByteArrayInputStream(csv.getBytes(StandardCharsets.UTF_8)));
        assertEquals(0, r2.getFilasImportadas());
        assertEquals(2, r2.getFilasDuplicadas());

        Integer despues = jdbcTemplate.queryForObject("SELECT count(*) FROM respuesta_empleador", Integer.class);
        assertEquals(antes + 2, despues);
    }

    @Test
    void testPreviewEmpleadoresCsvOficial() throws Exception {
        try (InputStream is = getClass().getResourceAsStream("/encuesta_empleadores.csv")) {
            assertNotNull(is, "El archivo encuesta_empleadores.csv debe existir en classpath");
            var preview = importService.previsualizar(is);
            assertEquals(53, preview.totalFilasLeidas());
            assertEquals(0, preview.filasRechazadas(), "Errores: " + preview.errores());
            assertTrue(preview.columnasObligatoriasFaltantes().isEmpty());
        }
    }
}
