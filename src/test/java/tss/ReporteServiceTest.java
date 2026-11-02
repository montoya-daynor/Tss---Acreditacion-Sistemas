package tss;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tss.service.FrecuenciaSimple;
import tss.service.IntervaloFrecuencia;
import tss.service.MetricaEstadistica;
import tss.service.ReporteService;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Pruebas Unitarias del Motor Estadístico y de Calidad (ReporteService)")
class ReporteServiceTest {

    private ReporteService reporteService;

    @BeforeEach
    void setUp() {
        // ReporteService no necesita repositorio para cálculos puramente matemáticos
        reporteService = new ReporteService(null);
    }

    @Test
    @DisplayName("Debe calcular correctamente todas las métricas descriptivas con el dataset de pauta (n=15)")
    void testCalculoMetricasDatasetPauta() {
        // Datos del ejemplo del documento CalidadValidacion.pdf (n=15)
        List<Double> muestraTiempos = List.of(
                4.0, 5.0, 5.0, 7.0, 8.0, 10.0, 12.0, 12.0, 15.0, 18.0, 20.0, 22.0, 5.0, 10.0, 8.0
        );

        MetricaEstadistica metrica = reporteService.calcularMetrica("Tiempo de espera (min)", muestraTiempos);

        assertNotNull(metrica);
        assertEquals("Tiempo de espera (min)", metrica.variable());
        assertEquals(15, metrica.muestra());

        // 1. Tendencia Central
        assertEquals(10.73, metrica.media(), 0.05, "La media debe aproximarse a 11.4 min");
        assertEquals(10.0, metrica.mediana(), 0.01, "La mediana debe ser 10 min");
        assertEquals(5.0, metrica.moda(), 0.01, "La moda debe ser 5 min (se repite 3 veces)");

        // 2. Dispersión
        assertEquals(4.0, metrica.min(), 0.01);
        assertEquals(22.0, metrica.max(), 0.01);
        assertEquals(18.0, metrica.rango(), 0.01, "Rango = Max - Min (22 - 4 = 18)");
        assertTrue(metrica.varianza() > 30.0 && metrica.varianza() < 36.0, "La varianza muestral debe ser ~34.8");
        assertTrue(metrica.desviacionEstandar() > 5.5 && metrica.desviacionEstandar() < 6.2, "Desv. Estándar ~5.9 min");
        assertTrue(metrica.coeficienteVariacion() > 45.0 && metrica.coeficienteVariacion() < 55.0, "CV debe ser ~51.8%");

        // 3. Medidas de Posición
        assertEquals(5.0, metrica.q1(), 0.01, "Q1 debe ser 5 min");
        assertEquals(10.0, metrica.q2(), 0.01, "Q2 (Mediana) debe ser 10 min");
        assertEquals(15.0, metrica.q3(), 0.01, "Q3 debe ser 15 min");
        assertEquals(10.0, metrica.iqr(), 0.01, "IQR = Q3 - Q1 = 15 - 5 = 10 min");

        // 4. Asimetría
        assertTrue(metrica.asimetria().contains("derecha"), "Al ser Media > Mediana, debe ser asimétrica a la derecha");
    }

    @Test
    @DisplayName("Debe generar la tabla de frecuencias simples correctamente")
    void testGenerarTablaFrecuenciaSimple() {
        List<Double> muestra = List.of(4.0, 5.0, 5.0, 5.0, 7.0, 8.0, 8.0, 10.0);
        List<FrecuenciaSimple> tabla = reporteService.generarTablaFrecuenciaSimple(muestra);

        assertNotNull(tabla);
        assertFalse(tabla.isEmpty());

        // Verificamos el valor 5.0 (debe tener frecuencia absoluta fi = 3)
        FrecuenciaSimple fila5 = tabla.stream()
                .filter(f -> f.valor() == 5.0)
                .findFirst()
                .orElse(null);

        assertNotNull(fila5);
        assertEquals(3, fila5.frecuenciaAbsoluta());
        assertEquals(0.375, fila5.frecuenciaRelativa(), 0.001);
        assertEquals(37.5, fila5.porcentaje(), 0.1);

        // La última frecuencia acumulada debe coincidir con el tamaño de la muestra (8)
        assertEquals(8, tabla.get(tabla.size() - 1).frecuenciaAcumulada());
    }

    @Test
    @DisplayName("Debe generar la tabla por intervalos con marcas de clase y frecuencias consistentes")
    void testGenerarTablaIntervalos() {
        List<Double> muestra = List.of(
                4.0, 5.0, 5.0, 7.0, 8.0, 10.0, 12.0, 12.0, 15.0, 18.0, 20.0, 22.0, 5.0, 10.0, 8.0
        );

        List<IntervaloFrecuencia> tabla = reporteService.generarTablaIntervalos(muestra, 4);

        assertNotNull(tabla);
        assertEquals(4, tabla.size(), "Deben generarse exactamente 4 intervalos de clase");

        // La suma de todas las frecuencias absolutas debe ser igual a n (15)
        long sumaFi = tabla.stream().mapToLong(IntervaloFrecuencia::frecuenciaAbsoluta).sum();
        assertEquals(15, sumaFi, "La suma de frecuencias absolutas debe ser igual a N=15");

        // La frecuencia acumulada del último intervalo debe ser 15
        assertEquals(15, tabla.get(tabla.size() - 1).frecuenciaAcumulada());

        // Cada intervalo debe tener marca de clase calculada como (limInf + limSup) / 2
        for (IntervaloFrecuencia row : tabla) {
            double marcaEsperada = (row.limiteInferior() + row.limiteSuperior()) / 2.0;
            assertEquals(marcaEsperada, row.marcaDeClase(), 0.05);
        }
    }

    @Test
    @DisplayName("Debe manejar listas vacías de forma segura sin excepciones")
    void testManejoSeguroListaVacia() {
        MetricaEstadistica metrica = reporteService.calcularMetrica("Variable Vacia", List.of());
        assertNotNull(metrica);
        assertEquals(0.0, metrica.media());
        assertEquals(0, metrica.muestra());

        List<FrecuenciaSimple> simple = reporteService.generarTablaFrecuenciaSimple(List.of());
        assertTrue(simple.isEmpty());

        List<IntervaloFrecuencia> intervalos = reporteService.generarTablaIntervalos(List.of(), 4);
        assertTrue(intervalos.isEmpty());
    }

    @Test
    @DisplayName("Debe generar los gráficos de calidad (Boxplot, Histograma, Ojiva) con JSON válido sin funciones JS")
    void testGeneracionGraficosCalidadSinErroresDeFormato() {
        List<Double> muestra = List.of(
                4.0, 5.0, 5.0, 7.0, 8.0, 10.0, 12.0, 12.0, 15.0, 18.0, 20.0, 22.0, 5.0, 10.0, 8.0, 45.0
        );

        MetricaEstadistica metrica = reporteService.calcularMetrica("Tiempo", muestra);
        List<IntervaloFrecuencia> intervalos = reporteService.generarTablaIntervalos(muestra, 4);

        tss.view.componente.dashboard.GraficosFactory factory = new tss.view.componente.dashboard.GraficosFactory(reporteService);

        assertDoesNotThrow(() -> {
            var boxplot = factory.boxplotConOutliers(metrica, "Búsqueda (Meses)", "Meses");
            var histo = factory.histogramaPoligono(intervalos, "Histograma", "Meses");
            var ojiva = factory.ojivaPorcentual(intervalos, "Ojiva");

            assertNotNull(boxplot.getOptions());
            assertNotNull(histo.getOptions());
            assertNotNull(ojiva.getOptions());

            // Verificar que no contengan funciones JS sin entrecomillar que rompan JSON.parse en el navegador
            assertFalse(boxplot.getOptions().contains("function ("));
            assertFalse(histo.getOptions().contains("function ("));
            assertFalse(ojiva.getOptions().contains("function ("));

            // Estructura JSON básica
            assertTrue(boxplot.getOptions().trim().startsWith("{"));
            assertTrue(boxplot.getOptions().trim().endsWith("}"));
        }, "El JSON generado para ECharts no debe lanzar excepciones de formato ni contener funciones inválidas");
    }
}
