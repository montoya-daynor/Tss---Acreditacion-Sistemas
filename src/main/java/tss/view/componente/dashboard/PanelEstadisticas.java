package tss.view.componente.dashboard;

import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import tss.service.MetricaEstadistica;

import java.util.List;
import java.util.Locale;

// PANEL DE ANÁLISIS ESTADÍSTICO DESCRIPTIVO: MEDIA, MEDIANA Y DESVIACIÓN ESTÁNDAR
public class PanelEstadisticas extends VerticalLayout {

    private static final Locale LOC_ES = Locale.forLanguageTag("es-ES");

    public PanelEstadisticas(List<MetricaEstadistica> metricas, com.vaadin.flow.component.Component graficoEstadistico) {
        setWidthFull();
        setPadding(false);
        setSpacing(true);

        // ENCABEZADO DE LA SECCIÓN
        H3 titulo = new H3("Análisis Estadístico Descriptivo");
        titulo.getStyle()
                .set("color", "#003366")
                .set("margin", "1rem 0 0.25rem 0");

        Paragraph descripcion = new Paragraph(
                "Métricas de tendencia central (Media, Mediana, Moda), dispersión (Desviación estándar s, Varianza muestral s² con denominador n - 1, CV) " +
                "y posición (Q1, Q3, IQR, P90). Todos los cálculos usan precisión completa; el redondeo se aplica únicamente al mostrar los resultados (PM-17).");
        descripcion.getStyle()
                .set("color", "#555555")
                .set("font-size", "0.9rem")
                .set("margin-bottom", "1rem");

        // CONTENEDOR DE TARJETAS KPI RESUMEN (RESPONSIVE GRID SIMÉTRICO)
        Div gridTarjetas = new Div();
        gridTarjetas.getStyle()
                .set("display", "grid")
                .set("grid-template-columns", "repeat(auto-fit, minmax(270px, 1fr))")
                .set("gap", "1.25rem")
                .set("width", "100%")
                .set("margin-bottom", "1.5rem");

        for (MetricaEstadistica m : metricas) {
            gridTarjetas.add(crearTarjetaMetrica(m));
        }

        // TABLA ESTRUCTURADA DE INDICADORES COMPLETOS (ARCUSUR Y CALIDAD)
        Grid<MetricaEstadistica> tabla = new Grid<>(MetricaEstadistica.class, false);
        tabla.addColumn(MetricaEstadistica::variable).setHeader("Variable Evaluada").setFlexGrow(2);
        tabla.addColumn(m -> String.format(LOC_ES, "%.2f", m.media())).setHeader("Media (x̄)").setAutoWidth(true);
        tabla.addColumn(m -> String.format(LOC_ES, "%.2f", m.mediana())).setHeader("Mediana (Me)").setAutoWidth(true);
        tabla.addColumn(m -> String.format(LOC_ES, "%.2f", m.moda())).setHeader("Moda (Mo)").setAutoWidth(true);
        tabla.addColumn(m -> String.format(LOC_ES, "± %.2f", m.desviacionEstandar())).setHeader("Desv. Estándar (s)").setAutoWidth(true);
        tabla.addColumn(m -> String.format(LOC_ES, "%.2f", m.varianza())).setHeader("Varianza (s²)").setAutoWidth(true);
        tabla.addColumn(m -> String.format(LOC_ES, "%.1f%%", m.coeficienteVariacion())).setHeader("CV (%)").setAutoWidth(true);
        tabla.addColumn(m -> String.format(LOC_ES, "[%.1f / %.1f]", m.q1(), m.q3())).setHeader("Cuartiles [Q1 / Q3]").setAutoWidth(true);
        tabla.addColumn(MetricaEstadistica::asimetria).setHeader("Distribución").setAutoWidth(true);
        tabla.addColumn(MetricaEstadistica::muestra).setHeader("N").setAutoWidth(true);

        tabla.setItems(metricas);
        tabla.setAllRowsVisible(true);
        tabla.setWidthFull();

        Div contenedorTabla = new Div(tabla);
        contenedorTabla.getStyle()
                .set("background", "#ffffff")
                .set("border", "1px solid #e2e8f0")
                .set("border-radius", "8px")
                .set("padding", "0.5rem")
                .set("box-shadow", "0 1px 3px rgba(0,0,0,0.06)")
                .set("width", "100%");

        add(titulo, descripcion, gridTarjetas, contenedorTabla);

        if (graficoEstadistico != null) {
            Div contenedorGrafico = new Div();
            contenedorGrafico.getStyle()
                    .set("background", "#ffffff")
                    .set("border", "1px solid #e2e8f0")
                    .set("border-radius", "8px")
                    .set("padding", "1rem")
                    .set("margin-top", "1rem")
                    .set("box-shadow", "0 1px 3px rgba(0,0,0,0.06)")
                    .set("width", "100%");

            H3 tituloGrafico = new H3("Comparativa de Tendencia Central y Dispersión");
            tituloGrafico.getStyle()
                    .set("margin", "0 0 0.5rem 0")
                    .set("font-size", "1rem")
                    .set("color", "#003366");

            contenedorGrafico.add(tituloGrafico, graficoEstadistico);
            add(contenedorGrafico);
        }
    }

    // TARJETA INDIVIDUAL DE MÉTRICA CON DISEÑO PROFESIONAL Y SIMÉTRICO
    private Div crearTarjetaMetrica(MetricaEstadistica m) {
        Div card = new Div();
        card.getStyle()
                .set("background", "#ffffff")
                .set("border-radius", "12px")
                .set("padding", "1.25rem")
                .set("border", "1px solid #e2e8f0")
                .set("border-top", "4px solid #003366")
                .set("box-shadow", "0 4px 6px -1px rgba(0, 0, 0, 0.05), 0 2px 4px -2px rgba(0, 0, 0, 0.05)")
                .set("display", "flex")
                .set("flex-direction", "column")
                .set("justify-content", "space-between")
                .set("min-height", "230px")
                .set("box-sizing", "border-box");

        // 1. FILA SUPERIOR: TÍTULO UNIFORME Y BADGE DE MUESTRA N
        Div cabecera = new Div();
        cabecera.getStyle()
                .set("display", "flex")
                .set("justify-content", "space-between")
                .set("align-items", "flex-start")
                .set("gap", "0.75rem")
                .set("margin-bottom", "0.75rem");

        Span titulo = new Span(m.variable());
        titulo.getStyle()
                .set("font-weight", "600")
                .set("font-size", "0.95rem")
                .set("color", "#0f172a")
                .set("line-height", "1.35")
                .set("min-height", "2.7rem")
                .set("display", "flex")
                .set("align-items", "center");

        Span badgeN = new Span("N = " + m.muestra());
        badgeN.getStyle()
                .set("font-size", "0.72rem")
                .set("font-weight", "600")
                .set("color", "#475569")
                .set("background", "#f1f5f9")
                .set("padding", "0.2rem 0.55rem")
                .set("border-radius", "9999px")
                .set("border", "1px solid #e2e8f0")
                .set("white-space", "nowrap");

        cabecera.add(titulo, badgeN);

        // 2. BLOQUE CENTRAL: MEDIA DESTACADA CON ETIQUETA SUPERIOR
        Div bloqueMedia = new Div();
        bloqueMedia.getStyle()
                .set("display", "flex")
                .set("justify-content", "space-between")
                .set("align-items", "flex-end")
                .set("margin-bottom", "0.85rem");

        Div grupoMedia = new Div();
        Span etiquetaMedia = new Span("PROMEDIO (MEDIA)");
        etiquetaMedia.getStyle()
                .set("display", "block")
                .set("font-size", "0.68rem")
                .set("font-weight", "700")
                .set("letter-spacing", "0.5px")
                .set("color", "#64748b")
                .set("text-transform", "uppercase")
                .set("margin-bottom", "0.2rem");

        Span valMedia = new Span(String.format(LOC_ES, "%.2f", m.media()));
        valMedia.getStyle()
                .set("font-size", "1.9rem")
                .set("font-weight", "800")
                .set("color", "#003366")
                .set("line-height", "1");

        grupoMedia.add(etiquetaMedia, valMedia);

        Span badgeForma = new Span(m.asimetria().contains("derecha") ? "Asimétrica (+)" : (m.asimetria().contains("izquierda") ? "Asimétrica (-)" : "Simétrica"));
        badgeForma.getStyle()
                .set("font-size", "0.68rem")
                .set("font-weight", "600")
                .set("color", "#0369a1")
                .set("background", "#e0f2fe")
                .set("padding", "0.2rem 0.5rem")
                .set("border-radius", "4px")
                .set("white-space", "nowrap");

        bloqueMedia.add(grupoMedia, badgeForma);

        // 3. MICRO-GRID SIMÉTRICO: 3 COLUMNAS PARA MEDIANA, DESVIACIÓN Y CV
        Div microGrid = new Div();
        microGrid.getStyle()
                .set("display", "grid")
                .set("grid-template-columns", "1fr 1fr 1fr")
                .set("gap", "0.5rem")
                .set("background", "#f8fafc")
                .set("border", "1px solid #e2e8f0")
                .set("border-radius", "8px")
                .set("padding", "0.55rem 0.4rem")
                .set("margin-bottom", "0.75rem")
                .set("text-align", "center");

        microGrid.add(
                crearCeldaMicroGrid("MEDIANA", String.format(LOC_ES, "%.2f", m.mediana()), "#1e293b"),
                crearCeldaMicroGrid("DESV. (s)", String.format(LOC_ES, "±%.2f", m.desviacionEstandar()), "#d97706"),
                crearCeldaMicroGrid("CV (%)", String.format(LOC_ES, "%.1f%%", m.coeficienteVariacion()), "#0284c7")
        );

        // 4. PIE DE TARJETA: CUARTILES Y RANGO
        Div filaPie = new Div();
        filaPie.getStyle()
                .set("display", "flex")
                .set("justify-content", "space-between")
                .set("align-items", "center")
                .set("border-top", "1px solid #f1f5f9")
                .set("padding-top", "0.5rem")
                .set("font-size", "0.75rem")
                .set("color", "#64748b");

        Span spanCuartiles = new Span("Q1-Q3: [" + String.format(LOC_ES, "%.1f", m.q1()) + " - " + String.format(LOC_ES, "%.1f", m.q3()) + "]");
        spanCuartiles.getStyle().set("font-weight", "500");

        Span spanRango = new Span("Rango: [" + String.format(LOC_ES, "%.1f", m.min()) + " - " + String.format(LOC_ES, "%.1f", m.max()) + "]");
        spanRango.getStyle().set("font-weight", "500");

        filaPie.add(spanCuartiles, spanRango);

        // ENSAMBLAR TARJETA
        Div parteSuperior = new Div(cabecera, bloqueMedia, microGrid);
        card.add(parteSuperior, filaPie);

        return card;
    }

    // CELDA INDIVIDUAL DEL MICRO-GRID PARA ALINEACIÓN PERFECTA
    private Div crearCeldaMicroGrid(String etiqueta, String valor, String colorValor) {
        Div col = new Div();
        col.getStyle()
                .set("display", "flex")
                .set("flex-direction", "column")
                .set("align-items", "center")
                .set("justify-content", "center");

        Span lbl = new Span(etiqueta);
        lbl.getStyle()
                .set("font-size", "0.65rem")
                .set("font-weight", "700")
                .set("color", "#64748b")
                .set("letter-spacing", "0.3px")
                .set("margin-bottom", "0.15rem")
                .set("text-transform", "uppercase");

        Span val = new Span(valor);
        val.getStyle()
                .set("font-size", "0.92rem")
                .set("font-weight", "700")
                .set("color", colorValor)
                .set("white-space", "nowrap");

        col.add(lbl, val);
        return col;
    }
}
