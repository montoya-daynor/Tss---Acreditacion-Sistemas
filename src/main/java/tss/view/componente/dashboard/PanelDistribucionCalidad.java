package tss.view.componente.dashboard;

import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import tss.entity.RespuestaTitulado;
import tss.service.IntervaloFrecuencia;
import tss.service.MetricaEstadistica;
import tss.service.ReporteService;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Componente visual de distribución de calidad (PM-17):
 * Todos los indicadores, conteos, excluidos, límites de Tukey y textos de diagnóstico
 * se calculan dinámicamente a partir de los datos reales (sin cifras fijas).
 */
public class PanelDistribucionCalidad extends VerticalLayout {

    private static final Locale LOC_ES = Locale.forLanguageTag("es-ES");

    public PanelDistribucionCalidad(List<RespuestaTitulado> datos, ReporteService reporteService, GraficosFactory graficos) {
        setWidthFull();
        setPadding(false);
        setSpacing(true);

        int totalRegistros = datos.size();

        // 1. Extraer serie de meses de desempleo/búsqueda sin redondear
        List<Double> mesesDesemp = datos.stream()
                .map(r -> {
                    if (r.getMesesDesempleo() != null) return r.getMesesDesempleo().doubleValue();
                    if (r.getAniosDesempleoDecimal() != null) return r.getAniosDesempleoDecimal() * 12.0;
                    return null;
                })
                .filter(Objects::nonNull)
                .toList();

        int validos = mesesDesemp.size();
        int excluidos = Math.max(0, totalRegistros - validos);

        MetricaEstadistica metrica = reporteService.calcularMetrica("Tiempo de Búsqueda Laboral (Meses)", mesesDesemp);
        List<IntervaloFrecuencia> intervalos = reporteService.generarTablaIntervalos(mesesDesemp, 0);

        double limiteSupTukey = metrica.q3() + 1.5 * metrica.iqr();
        int cantOutliers = metrica.outliers().size();
        double maxVal = metrica.max();
        double pctPrimerIntervalo = intervalos.isEmpty() ? 0.0 : intervalos.get(0).porcentaje();
        String rangoPrimerIntervalo = intervalos.isEmpty() ? "-" : intervalos.get(0).intervalo();

        // 2. Encabezado de la sección con trazabilidad metodológica (PM-17)
        H3 titulo = new H3("Validación de Calidad y Distribución — Tiempo de Búsqueda Laboral");
        titulo.getStyle()
                .set("color", "#003366")
                .set("margin", "1.5rem 0 0.25rem 0");

        Paragraph descripcion = new Paragraph(String.format(LOC_ES,
                "Unidad: meses. Muestra válida: %d de %d titulados (%d excluido(s) por dato en blanco/no informado). " +
                "Varianza muestral (s², denominador n - 1, corrección de Bessel). " +
                "Regla de Sturges: k = %d intervalos. Atípicos por criterio de Tukey (Q₃ + 1.5·IQR).",
                validos, totalRegistros, excluidos, intervalos.size()));
        descripcion.getStyle()
                .set("color", "#555555")
                .set("font-size", "0.9rem")
                .set("margin-bottom", "1rem");

        // 3. Grid de Gráficos Superiores (2 Columnas Simétricas)
        Div gridSuperior = new Div();
        gridSuperior.getStyle()
                .set("display", "grid")
                .set("grid-template-columns", "repeat(auto-fit, minmax(420px, 1fr))")
                .set("gap", "1.25rem")
                .set("width", "100%")
                .set("margin-bottom", "1.25rem");

        Div cardHistograma = crearCardGrafico(
                "Histograma y Polígono de Tendencia",
                String.format(LOC_ES, "Distribución agrupada en %d clase(s) (Sturges) sobre n = %d respuestas válidas.",
                        intervalos.size(), validos),
                graficos.histogramaPoligono(intervalos, "Distribución de Frecuencias (Sturges)", "Meses de Búsqueda")
        );

        Div cardBoxplot = crearCardGrafico(
                "Diagrama de Caja (Boxplot) y Valores Atípicos",
                String.format(LOC_ES, "Distribución por cuartiles (Q₁=%.2f, Me=%.2f, Q₃=%.2f) y %d valor(es) atípico(s) (> %.2f meses).",
                        metrica.q1(), metrica.mediana(), metrica.q3(), cantOutliers, limiteSupTukey),
                graficos.boxplotConOutliers(metrica, "Búsqueda (Meses)", "Meses")
        );

        gridSuperior.add(cardHistograma, cardBoxplot);

        // Gráfico C: Ojiva Porcentual Acumulada
        Div cardOjiva = crearCardGrafico(
                "Ojiva de Inserción Laboral (% Acumulado)",
                "Curva ascendente acumulada calculada dinámicamente con los mismos registros válidos.",
                graficos.ojivaPorcentual(intervalos, "Curva de Inserción Laboral Acumulada (% Fi)")
        );
        cardOjiva.getStyle().set("margin-bottom", "1.5rem");

        // 4. Tabla por Intervalos de Sturges
        H3 tituloTabla = new H3("Tabla de Distribución de Frecuencias por Intervalos (Regla de Sturges)");
        tituloTabla.getStyle()
                .set("font-size", "1rem")
                .set("color", "#003366")
                .set("margin", "0.5rem 0 0.5rem 0");

        Grid<IntervaloFrecuencia> tabla = new Grid<>(IntervaloFrecuencia.class, false);
        tabla.addColumn(IntervaloFrecuencia::intervalo).setHeader("Intervalo de Clase [Meses)").setAutoWidth(true);
        tabla.addColumn(i -> String.format(LOC_ES, "%.2f", i.marcaDeClase())).setHeader("Marca de Clase (xi)").setAutoWidth(true);
        tabla.addColumn(IntervaloFrecuencia::frecuenciaAbsoluta).setHeader("Frec. Absoluta (fi)").setAutoWidth(true);
        tabla.addColumn(i -> String.format(LOC_ES, "%.4f", i.frecuenciaRelativa())).setHeader("Frec. Relativa (hi)").setAutoWidth(true);
        tabla.addColumn(IntervaloFrecuencia::frecuenciaAcumulada).setHeader("Frec. Acumulada (Fi)").setAutoWidth(true);
        tabla.addColumn(i -> String.format(LOC_ES, "%.2f%%", i.porcentaje())).setHeader("Porcentaje (%fi)").setAutoWidth(true);

        tabla.setItems(intervalos);
        tabla.setAllRowsVisible(true);
        tabla.setWidthFull();

        Div contenedorTabla = new Div(tabla);
        contenedorTabla.getStyle()
                .set("background", "#ffffff")
                .set("border", "1px solid #e2e8f0")
                .set("border-radius", "8px")
                .set("padding", "0.5rem")
                .set("box-shadow", "0 1px 3px rgba(0,0,0,0.06)")
                .set("width", "100%")
                .set("margin-bottom", "1rem");

        // 5. Diagnóstico 100% DINÁMICO (PM-17)
        Div calloutDiagnostico = new Div();
        calloutDiagnostico.getStyle()
                .set("background", "#f0f9ff")
                .set("border-left", "4px solid #0284c7")
                .set("border-radius", "0 8px 8px 0")
                .set("padding", "1rem 1.25rem")
                .set("margin-top", "0.5rem");

        Span titDiag = new Span("Diagnóstico Estadístico Dinámico (consistente con la base cargada):");
        titDiag.getStyle().set("font-weight", "700").set("color", "#0369a1").set("display", "block").set("margin-bottom", "0.3rem");

        String textoDiagnostico = validos == 0
                ? "No hay datos numéricos válidos de tiempo de búsqueda laboral para el segmento seleccionado."
                : String.format(LOC_ES,
                "1. Muestra y unidad: n = %d válidos en meses (%d excluido(s) por falta de dato). " +
                "2. Tendencia central y dispersión: media = %.2f meses, mediana = %.2f meses, varianza muestral s² = %.2f meses² (n - 1), desv. estándar s = %.2f meses (%s). " +
                "3. Concentración: el %.2f%% se ubica en el primer intervalo (%s), y el 75%% (Q₃) registró %.2f meses o menos. " +
                "4. Valores atípicos (Tukey, > %.2f meses): se detectaron %d registro(s) atípico(s), con valor máximo de %.2f meses (%.1f años). " +
                "Todos los cálculos usan precisión completa y se redondean únicamente al mostrar.",
                validos, excluidos,
                metrica.media(), metrica.mediana(), metrica.varianza(), metrica.desviacionEstandar(), metrica.asimetria(),
                pctPrimerIntervalo, rangoPrimerIntervalo, metrica.q3(),
                limiteSupTukey, cantOutliers, maxVal, maxVal / 12.0);

        Paragraph txtDiag = new Paragraph(textoDiagnostico);
        txtDiag.getStyle().set("margin", "0").set("font-size", "0.85rem").set("color", "#334155").set("line-height", "1.5");

        calloutDiagnostico.add(titDiag, txtDiag);

        add(titulo, descripcion, gridSuperior, cardOjiva, tituloTabla, contenedorTabla, calloutDiagnostico);
    }

    private Div crearCardGrafico(String titulo, String subtitulo, com.vaadin.flow.component.Component grafico) {
        Div card = new Div();
        card.getStyle()
                .set("background", "#ffffff")
                .set("border", "1px solid #e2e8f0")
                .set("border-radius", "12px")
                .set("padding", "1.25rem")
                .set("box-shadow", "0 2px 6px rgba(0,0,0,0.04)")
                .set("display", "flex")
                .set("flex-direction", "column");

        Div headerCard = new Div();
        headerCard.getStyle()
                .set("min-height", "3.2rem")
                .set("margin-bottom", "0.75rem");

        H3 h = new H3(titulo);
        h.getStyle()
                .set("margin", "0 0 0.25rem 0")
                .set("font-size", "1rem")
                .set("color", "#003366")
                .set("font-weight", "700");

        Span sub = new Span(subtitulo);
        sub.getStyle()
                .set("font-size", "0.82rem")
                .set("color", "#64748b")
                .set("line-height", "1.4")
                .set("display", "block");

        headerCard.add(h, sub);
        card.add(headerCard, grafico);
        return card;
    }
}
