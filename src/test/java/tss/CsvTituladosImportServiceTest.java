package tss;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import tss.service.CsvTituladosImportService;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
public class CsvTituladosImportServiceTest {

    static {
        TssRecoleccionApplication.cargarDotEnv();
    }

    @Autowired
    private CsvTituladosImportService importService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void testImportNoDestructivoDuplicadosYErrores() {
        Integer antes = jdbcTemplate.queryForObject("SELECT count(*) FROM respuesta_titulado", Integer.class);
        assertNotNull(antes);

        String csvValido = "codigo_respuesta;edad;genero;situacion_laboral;anios_vida_profesional;anios_desempleo\n"
                + "TEST-PM12-001;27 - 30 años;Mujer;Actualmente me encuentro trabajando en una organización;3;0.5\n"
                + "TEST-PM12-002;23 - 26 años;Hombre;Actualmente NO trabajo;1;0\n";

        // 1. Primera carga: agrega 2 registros nuevos sin borrar los existentes
        var r1 = importService.importar(new ByteArrayInputStream(csvValido.getBytes(StandardCharsets.UTF_8)));
        assertTrue(r1.isExito(), r1.getMensaje());
        assertEquals(2, r1.getFilasImportadas());
        Integer despues1 = jdbcTemplate.queryForObject("SELECT count(*) FROM respuesta_titulado", Integer.class);
        assertEquals(antes + 2, despues1);

        // 2. Recargar el mismo archivo: detecta duplicados, NO borra ni duplica
        var r2 = importService.importar(new ByteArrayInputStream(csvValido.getBytes(StandardCharsets.UTF_8)));
        assertEquals(0, r2.getFilasImportadas());
        assertEquals(2, r2.getFilasDuplicadas());
        Integer despues2 = jdbcTemplate.queryForObject("SELECT count(*) FROM respuesta_titulado", Integer.class);
        assertEquals(antes + 2, despues2);

        // 3. Cargar archivo con errores: rechaza y conserva todos los registros previos
        String csvInvalido = "codigo_respuesta;edad;genero;situacion_laboral;anios_vida_profesional\n"
                + "TEST-PM12-003;27 - 30 años;Mujer;Actualmente me encuentro trabajando en una organización;abc\n";
        var r3 = importService.importar(new ByteArrayInputStream(csvInvalido.getBytes(StandardCharsets.UTF_8)));
        assertFalse(r3.isExito());
        assertEquals(0, r3.getFilasImportadas());
        Integer despues3 = jdbcTemplate.queryForObject("SELECT count(*) FROM respuesta_titulado", Integer.class);
        assertEquals(antes + 2, despues3);
    }

    @Test
    void testPreviewCsvOficial184Filas() throws Exception {
        try (InputStream is = getClass().getResourceAsStream("/encuesta_titulados_184.csv")) {
            assertNotNull(is, "El archivo encuesta_titulados_184.csv debe existir en classpath");
            var preview = importService.previsualizar(is);
            assertEquals(184, preview.totalFilasLeidas(), "Debe leer exactamente 184 filas");
            assertEquals(0, preview.filasRechazadas(), "No debe rechazar filas válidas: " + preview.errores());
            assertTrue(preview.columnasObligatoriasFaltantes().isEmpty());
        }
    }
}
