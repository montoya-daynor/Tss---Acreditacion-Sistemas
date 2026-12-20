package tss;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import static org.junit.jupiter.api.Assertions.*;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import tss.service.RespuestaTituladoService;
import tss.service.ReporteService;
import tss.entity.RespuestaTitulado;
import java.util.*;

@SpringBootTest
class TssRecoleccionApplicationTests {

	static {
		TssRecoleccionApplication.cargarDotEnv();
	}

	@Autowired
	private RespuestaTituladoService tituladoService;

	@Autowired
	private ReporteService reporteService;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Test
	void testCorreccionesEstadisticas() {
		List<RespuestaTitulado> datos = tituladoService.listarTodos();
		assertTrue(datos.size() >= 148, "Debe haber al menos 148 registros en total (actual: " + datos.size() + ")");

		Map<String, Object> resumen = reporteService.calcularResumenAntigüedad(datos);
		double mediaDesemp = ((Number) resumen.get("mediaDesempleo")).doubleValue();
		double medianaDesemp = ((Number) resumen.get("medianaDesempleo")).doubleValue();
		double medianaMeses = ((Number) resumen.get("medianaDesempleoMeses")).doubleValue();
		double desvDesemp = ((Number) resumen.get("desvDesempleo")).doubleValue();

		assertTrue(mediaDesemp > 0, "El promedio de desempleo debe ser positivo");
		assertTrue(medianaDesemp > 0, "La mediana de desempleo debe ser positiva");
		assertTrue(medianaMeses > 0, "La mediana en meses debe ser positiva");
		assertTrue(desvDesemp > 0, "La desviación estándar de desempleo debe ser positiva");

		Locale locEs = Locale.forLanguageTag("es-ES");
		String formatoDesemp = String.format(locEs, "Mediana: %.2f años (%.1f meses)", medianaDesemp, medianaMeses);
		assertTrue(formatoDesemp.contains(","));

		List<Map<String, Object>> freqPrimerEmpleo = reporteService.calcularFrecuenciaRelativa(
				datos, r -> r.getPrimerEmpleo() != null ? (r.getPrimerEmpleo() ? "SÍ" : "NO") : null);

		Map<String, Long> cantidadesPrimer = new HashMap<>();
		for (Map<String, Object> fila : freqPrimerEmpleo) {
			cantidadesPrimer.put((String) fila.get("categoria"), ((Number) fila.get("cantidad")).longValue());
		}
		assertTrue(cantidadesPrimer.getOrDefault("NO", 0L) > 0);
		assertTrue(cantidadesPrimer.getOrDefault("SÍ", 0L) > 0);
		assertFalse(cantidadesPrimer.containsKey("Sin dato"), "No debe haber categoría 'Sin dato'");

		List<Map<String, Object>> freqTiempo = reporteService.calcularFrecuenciaRelativa(
				datos, RespuestaTitulado::getTiempoPrimerEmpleo);

		long totalTiempo = freqTiempo.stream().mapToLong(f -> ((Number) f.get("cantidad")).longValue()).sum();
		assertTrue(totalTiempo >= 101L, "Debe calcularse sobre los que respondieron (n >= 101)");

		// Orden cronológico
		List<String> ordenCronologico = List.of(
				"Ya trabajaba antes de titularse",
				"Menos de 1 mes",
				"Entre 1 - 4 meses",
				"Entre 4 - 8 meses",
				"Entre 8 - 12 meses",
				"Más de 12 meses"
		);
		freqTiempo.sort(Comparator.comparingInt(m -> {
			String cat = m.get("categoria").toString().trim();
			for (int i = 0; i < ordenCronologico.size(); i++) {
				if (cat.equalsIgnoreCase(ordenCronologico.get(i)) ||
					(i == 2 && cat.contains("1 - 4")) ||
					(i == 3 && cat.contains("4 - 8")) ||
					(i == 4 && cat.contains("8 - 12"))) {
					return i;
				}
			}
			return 999;
		}));

		assertEquals("Ya trabajaba antes de titularse", freqTiempo.get(0).get("categoria"));
		assertEquals("Menos de 1 mes", freqTiempo.get(1).get("categoria"));
		assertEquals("Entre 1 - 4 meses", freqTiempo.get(2).get("categoria"));
		assertEquals("Entre 4 - 8 meses", freqTiempo.get(3).get("categoria"));
		assertEquals("Entre 8 - 12 meses", freqTiempo.get(4).get("categoria"));
		assertEquals("Más de 12 meses", freqTiempo.get(5).get("categoria"));

		List<Map<String, Object>> freqRotacion = reporteService.calcularFrecuenciaRelativa(
				datos, RespuestaTitulado::getCantidadEmpleos);
		long totalRotacion = freqRotacion.stream().mapToLong(f -> ((Number) f.get("cantidad")).longValue()).sum();
		assertEquals(totalTiempo, totalRotacion, "La rotación debe coincidir con quienes respondieron tiempo");

		List<String> ordenRotacion = List.of("1", "2", "3", "Más de 3");
		freqRotacion.sort(Comparator.comparingInt(m -> {
			String cat = m.get("categoria").toString().trim();
			for (int i = 0; i < ordenRotacion.size(); i++) {
				if (cat.equalsIgnoreCase(ordenRotacion.get(i))) return i;
			}
			return 999;
		}));
		assertEquals("1", freqRotacion.get(0).get("categoria"));
		assertEquals("2", freqRotacion.get(1).get("categoria"));
		assertEquals("3", freqRotacion.get(2).get("categoria"));
		assertEquals("Más de 3", freqRotacion.get(3).get("categoria"));
	}

	@Test
	void testMapaCalorSatisfaccionVsArea() {
		List<RespuestaTitulado> datos = tituladoService.listarTodos();
		Map<String, Map<String, Long>> matriz = reporteService.calcularMatrizSatisfaccionVsArea(datos);

		System.out.println("=== MATRIZ CALCULADA ===");
		long total = 0;
		long maxVal = 0;
		for (Map.Entry<String, Map<String, Long>> e : matriz.entrySet()) {
			System.out.println(e.getKey() + ": " + e.getValue());
			for (long v : e.getValue().values()) {
				total += v;
				if (v > maxVal) maxVal = v;
			}
		}
		System.out.println("TOTAL CELDAS: " + total + ", MAX VALOR: " + maxVal);

		Map<String, Long> mTotAcuerdo = matriz.getOrDefault("Totalmente de acuerdo", Map.of());
		assertTrue(mTotAcuerdo.getOrDefault("IA", 0L) >= 5L);

		Map<String, Long> mAcuerdo = matriz.getOrDefault("De acuerdo", Map.of());
		assertTrue(mAcuerdo.getOrDefault("IA", 0L) >= 37L);

		Map<String, Long> mDesacuerdo = matriz.getOrDefault("En desacuerdo", Map.of());
		assertTrue(mDesacuerdo.getOrDefault("IA", 0L) >= 10L);

		Map<String, Long> mTotDesacuerdo = matriz.getOrDefault("Totalmente en desacuerdo", Map.of());
		assertTrue(mTotDesacuerdo.getOrDefault("IA", 0L) >= 2L);

		assertTrue(total >= 123L, "Total de celdas debe ser al menos 123 (actual: " + total + ")");
		assertTrue(maxVal >= 37L, "El valor máximo real debe ser al menos 37 (actual: " + maxVal + ")");
	}

	@Test
	void imprimirAuditoriaFase2() {
		List<RespuestaTitulado> datos = tituladoService.listarTodos();
		System.out.println("=================================================================");
		System.out.println("AUDITORÍA DE DATOS REALES (FASE 2) — SISTEMA SEGUIMIENTO TITULADOS");
		System.out.println("=================================================================");
		System.out.println("Total registros en base de datos: " + datos.size());

		// 1. Variable Principal: Meses de Desempleo / Búsqueda
		List<Double> mesesDesemp = datos.stream()
				.map(r -> {
					if (r.getMesesDesempleo() != null) return r.getMesesDesempleo().doubleValue();
					if (r.getAniosDesempleoDecimal() != null) return r.getAniosDesempleoDecimal() * 12.0;
					return null;
				})
				.filter(Objects::nonNull)
				.toList();

		tss.service.MetricaEstadistica metricaMeses = reporteService.calcularMetrica("Tiempo de Búsqueda Laboral (Meses)", mesesDesemp);
		System.out.println("\n--- MÉTRICAS: " + metricaMeses.variable() + " ---");
		System.out.println("Muestra (N): " + metricaMeses.muestra());
		System.out.println("Media: " + metricaMeses.media());
		System.out.println("Mediana: " + metricaMeses.mediana());
		System.out.println("Moda: " + metricaMeses.moda());
		System.out.println("Varianza: " + metricaMeses.varianza());
		System.out.println("Desv. Estándar: " + metricaMeses.desviacionEstandar());
		System.out.println("CV (%): " + metricaMeses.coeficienteVariacion() + "%");
		System.out.println("Mínimo: " + metricaMeses.min() + " | Máximo: " + metricaMeses.max() + " | Rango: " + metricaMeses.rango());
		System.out.println("Q1: " + metricaMeses.q1() + " | Q2 (Mediana): " + metricaMeses.q2() + " | Q3: " + metricaMeses.q3() + " | IQR: " + metricaMeses.iqr());
		System.out.println("P90: " + metricaMeses.percentil90());
		System.out.println("Forma: " + metricaMeses.asimetria());
		System.out.println("Outliers detectados (" + metricaMeses.outliers().size() + "): " + metricaMeses.outliers());

		// Tabla por Intervalos de Sturges (Meses de Búsqueda)
		List<tss.service.IntervaloFrecuencia> tablaIntMeses = reporteService.generarTablaIntervalos(mesesDesemp, 0);
		System.out.println("\n--- TABLA POR INTERVALOS (STURGES) - MESES DE BÚSQUEDA ---");
		for (tss.service.IntervaloFrecuencia row : tablaIntMeses) {
			System.out.printf("%-15s | MC: %-6.2f | fi: %-3d | hi: %-7.4f | Fi: %-3d | %%: %.2f%%%n",
					row.intervalo(), row.marcaDeClase(), row.frecuenciaAbsoluta(), row.frecuenciaRelativa(), row.frecuenciaAcumulada(), row.porcentaje());
		}

		// 2. Variable Secundaria: Años de Vida Profesional
		List<Double> aniosProf = datos.stream()
				.map(RespuestaTitulado::getAniosVidaProfesionalDecimalCalculado)
				.filter(Objects::nonNull)
				.toList();

		tss.service.MetricaEstadistica metricaProf = reporteService.calcularMetrica("Años de Vida Profesional", aniosProf);
		System.out.println("\n--- MÉTRICAS: " + metricaProf.variable() + " ---");
		System.out.println("Muestra (N): " + metricaProf.muestra());
		System.out.println("Media: " + metricaProf.media());
		System.out.println("Mediana: " + metricaProf.mediana());
		System.out.println("Moda: " + metricaProf.moda());
		System.out.println("Varianza: " + metricaProf.varianza());
		System.out.println("Desv. Estándar: " + metricaProf.desviacionEstandar());
		System.out.println("CV (%): " + metricaProf.coeficienteVariacion() + "%");
		System.out.println("Mínimo: " + metricaProf.min() + " | Máximo: " + metricaProf.max() + " | Rango: " + metricaProf.rango());
		System.out.println("Q1: " + metricaProf.q1() + " | Q2: " + metricaProf.q2() + " | Q3: " + metricaProf.q3() + " | IQR: " + metricaProf.iqr());
		System.out.println("P90: " + metricaProf.percentil90());
		System.out.println("Forma: " + metricaProf.asimetria());
		System.out.println("Outliers (" + metricaProf.outliers().size() + "): " + metricaProf.outliers());

		// Tabla por Intervalos (Años de Vida Profesional)
		List<tss.service.IntervaloFrecuencia> tablaIntProf = reporteService.generarTablaIntervalos(aniosProf, 0);
		System.out.println("\n--- TABLA POR INTERVALOS (STURGES) - AÑOS VIDA PROFESIONAL ---");
		for (tss.service.IntervaloFrecuencia row : tablaIntProf) {
			System.out.printf("%-15s | MC: %-6.2f | fi: %-3d | hi: %-7.4f | Fi: %-3d | %%: %.2f%%%n",
					row.intervalo(), row.marcaDeClase(), row.frecuenciaAbsoluta(), row.frecuenciaRelativa(), row.frecuenciaAcumulada(), row.porcentaje());
		}
	}

}
