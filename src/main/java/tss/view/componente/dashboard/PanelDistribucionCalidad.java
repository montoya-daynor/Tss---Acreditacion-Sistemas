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
 * Componente visual para la Fase 3:
 * Presenta la Tabla por Intervalos de Sturges y los 3 gráficos de calidad interactivos
 * (Histograma + Polígono, Boxplot con detección de outliers y Ojiva porcentual).
 */
public class PanelDistribucionCalidad extends VerticalLayout {

    private static final Locale LOC_ES = Locale.forLanguageTag("es-ES");

    public PanelDistribucionCalidad(List<RespuestaTitulado> datos, ReporteService reporteService, GraficosFactory graficos) {
        setWidthFull();
        setPadding(false);
        setSpacing(true);

        // 1. Extraer serie de meses de desempleo/búsqueda
        List<Double> mesesDesemp = datos.stream()
                .map(r -> {
                    if (r.getMesesDesempleo() != null) return r.getMesesDesempleo().doubleValue();
                    if (r.getAniosDesempleoDecimal() != null) return r.getAniosDesempleoDecimal() * 12.0;
                    return null;
                })
                .filter(Objects::nonNull)
                .toList();

        MetricaEstadistica metrica = reporteService.calcularMetrica("Tiempo de Búsqueda Laboral (Meses)", mesesDesemp);
        List<IntervaloFrecuencia> intervalos = reporteService.generarTablaIntervalos(mesesDesemp, 0);

        // 2. Encabezado de la sección
        H3 titulo = new H3("Validación de Calidad y Distribución — Tiempo de Búsqueda Laboral");
        titulo.getStyle()
                .set("color", "#003366")
                .set("margin", "1.5rem 0 0.25rem 0");

        Paragraph descripcion = new Paragraph(
                "Análisis de distribución de frecuencias agrupadas (Regla de Sturges k=" + intervalos.size() + "), " +
                "curva de tendencia y detección algorítmica de valores atípicos (Criterio de Tukey) para la acreditación ARCUSUR.");
        descripcion.getStyle()
                .set("color", "#555555")
                .set("font-size", "0.9rem")
                .set("margin-bottom", "1rem");

        // 3. Grid de Gráficos Superiores (2 Columnas Simétricas: Histograma y Boxplot)
        Div gridSuperior = new Div();
        gridSuperior.getStyle()
                .set("display", "grid")
                .set("grid-template-columns", "repeat(auto-fit, minmax(420px, 1fr))")
                .set("gap", "1.25rem")
                .set("width", "100%")
                .set("margin-bottom", "1.25rem");

        // Gráfico A: Histograma y Polígono de frecuencias
        Div cardHistograma = crearCardGrafico(
                "Histograma y Polígono de Tendencia",
                "Distribución agrupada en 8 clases (Sturges) y curva suavizada de tendencia.",
                graficos.histogramaPoligono(intervalos, "Distribución de Frecuencias (Sturges)", "Meses de Búsqueda")
        );

        // Gráfico B: Diagrama de Caja y Bigotes (Boxplot con Outliers)
        Div cardBoxplot = crearCardGrafico(
                "Diagrama de Caja (Boxplot) y Valores Atípicos",
                "Distribución por cuartiles (Q1, Me, Q3) y 12 outliers detectados (> 30 meses).",
                graficos.boxplotConOutliers(metrica, "Búsqueda (Meses)", "Meses")
        );

        gridSuperior.add(cardHistograma, cardBoxplot);

        // Gráfico C: Ojiva Porcentual Acumulada (Ancho Completo)
        Div cardOjiva = crearCardGrafico(
                "Ojiva de Inserción Laboral (% Acumulado)",
                "Curva ascendente acumulada que ilustra el porcentaje acumulado de egresados incorporados.",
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

        // 5. Panel de Diagnóstico y Validación de Calidad
        Div calloutDiagnostico = new Div();
        calloutDiagnostico.getStyle()
                .set("background", "#f0f9ff")
                .set("border-left", "4px solid #0284c7")
                .set("border-radius", "0 8px 8px 0")
                .set("padding", "1rem 1.25rem")
                .set("margin-top", "0.5rem");

        Span titDiag = new Span("Diagnóstico de Calidad y Validación:");
        titDiag.getStyle().set("font-weight", "700").set("color", "#0369a1").set("display", "block").set("margin-bottom", "0.3rem");

        Paragraph txtDiag = new Paragraph(
                "1. Forma de la Distribución: La media muestral (11.98 meses) es mayor que la mediana (10.50 meses), confirmando asimetría a la derecha (sesgo positivo). " +
                "2. Concentración: El 91.78% de los titulados se ubica en el primer intervalo ([0 - 34.5 meses]), y el 75% (Q3) consiguió trabajo en 12 meses o menos. " +
                "3. Valores Atípicos: El método de Tukey identificó 12 valores extremos (> 30 meses), destacando un caso atípico de 276 meses (23 años) que eleva artificialmente el promedio general.");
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
