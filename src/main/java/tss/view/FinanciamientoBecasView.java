package tss.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import tss.entity.RespuestaTitulado;
import tss.service.ReporteService;
import tss.service.RespuestaTituladoService;
import tss.view.componente.dashboard.GraficosFactory;

import java.util.List;
import java.util.Map;

// FINANCIAMIENTO Y BECAS HU3 + CRUCE GENÉRICO CON CRITERIO DE COCHRAN (PM-08, PM-15)
@Route(value = "financiamiento-becas", layout = MainLayout.class)
@PageTitle("Financiamiento y Becas - Análisis de Mercado UMSS")
@AnonymousAllowed
public class FinanciamientoBecasView extends VerticalLayout {

    private final List<RespuestaTitulado> datos;
    private final ReporteService reporteService;
    private final VerticalLayout contenedorCruce = new VerticalLayout();

    public FinanciamientoBecasView(RespuestaTituladoService tituladoService, ReporteService reporteService) {
        setPadding(true);
        setSpacing(true);
        setWidthFull();

        this.datos = tituladoService.listarTodos();
        this.reporteService = reporteService;
        GraficosFactory graficos = new GraficosFactory(reporteService);

        Map<String, Object> kpis = reporteService.calcularResumenFinanciamiento(datos);
        List<Map<String, Object>> fuentes = reporteService.calcularDistribucionFuentes(datos);

        contenedorCruce.setPadding(false);
        contenedorCruce.setSpacing(true);
        contenedorCruce.setWidthFull();

        add(buildEncabezado());
        add(buildGridKpis(kpis));
        add(buildSeccionDistribucion(datos, fuentes, graficos, reporteService));

        // ─── PM-15: SELECTOR DE PAR DE VARIABLES PARA CRUCE CHI-CUADRADA ──────────
        ComboBox<String> selFila = new ComboBox<>("Variable de filas");
        selFila.setItems(ReporteService.VARIABLES_CRUCE);
        selFila.setValue("Nivel de Posgrado");
        selFila.setWidth("260px");

        ComboBox<String> selCol = new ComboBox<>("Variable de columnas");
        selCol.setItems(ReporteService.VARIABLES_CRUCE);
        selCol.setValue("Fuente de Financiamiento");
        selCol.setWidth("260px");

        Button btnCalcular = new Button("Calcular cruce y χ²");
        btnCalcular.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        Runnable recalcular = () -> {
            String vf = selFila.getValue();
            String vc = selCol.getValue();
            if (vf == null || vc == null) return;
            Map<String, Object> cont = ("Nivel de Posgrado".equals(vf) && "Fuente de Financiamiento".equals(vc))
                    ? reporteService.calcularTablaContingenciaChiCuadrada(datos)
                    : reporteService.calcularContingenciaGenerica(datos, vf, vc);
            contenedorCruce.removeAll();
            contenedorCruce.add(
                    buildSeccionContingencia(cont, vf + " × " + vc),
                    buildSeccionPruebaChi(cont, reporteService)
            );
        };

        btnCalcular.addClickListener(e -> recalcular.run());
        selFila.addValueChangeListener(e -> recalcular.run());
        selCol.addValueChangeListener(e -> recalcular.run());

        HorizontalLayout barraSelector = new HorizontalLayout(selFila, selCol, btnCalcular);
        barraSelector.setAlignItems(FlexComponent.Alignment.END);
        barraSelector.setSpacing(true);
        barraSelector.setWidthFull();
        barraSelector.getStyle()
                .set("background", "#f8fafc")
                .set("border", "1px solid #e2e8f0")
                .set("border-radius", "8px")
                .set("padding", "0.85rem 1rem")
                .set("flex-wrap", "wrap");

        add(barraSelector, contenedorCruce);
        recalcular.run();
    }

    private Div buildEncabezado() {
        Div contenedor = new Div();
        contenedor.getStyle().set("margin-bottom", "0.5rem");

        H2 titulo = new H2("Financiamiento y Becas — Cruces y Prueba Chi-Cuadrada");
        titulo.getStyle()
                .set("margin", "0 0 0.3rem 0")
                .set("color", "#003366")
                .set("font-size", "1.6rem")
                .set("font-weight", "700");

        Span subtitulo = new Span("Análisis de fuentes de financiamiento (incluyendo beca parcial + resto), tablas de contingencia configurables y prueba Chi-Cuadrada (χ²) con verificación automática del criterio de Cochran.");
        subtitulo.getStyle()
                .set("color", "#475569")
                .set("font-size", "0.95rem");

        contenedor.add(titulo, subtitulo);
        return contenedor;
    }

    private Div buildGridKpis(Map<String, Object> kpis) {
        Div grid = new Div();
        grid.getStyle()
                .set("display", "grid")
                .set("grid-template-columns", "repeat(auto-fit, minmax(240px, 1fr))")
                .set("gap", "1rem")
                .set("width", "100%")
                .set("margin-bottom", "1rem");

        long total = ((Number) kpis.get("total")).longValue();
        long autofinanciados = ((Number) kpis.get("autofinanciados")).longValue();
        double pctAuto = ((Number) kpis.get("pctAutofinanciamiento")).doubleValue();
        boolean alertaAuto = Boolean.TRUE.equals(kpis.get("alertaAutofinanciamiento"));

        long conBeca = ((Number) kpis.get("conBeca")).longValue();
        double pctBeca = ((Number) kpis.get("pctCoberturaBeca")).doubleValue();

        double chi2 = ((Number) kpis.get("chiCuadrada")).doubleValue();
        int gl = ((Number) kpis.get("gradosLibertad")).intValue();
        double pVal = ((Number) kpis.get("pValor")).doubleValue();
        boolean cochranIncumplido = Boolean.TRUE.equals(kpis.get("cochranIncumplido"));
        boolean dep = Boolean.TRUE.equals(kpis.get("existeDependencia"));

        grid.add(crearCardKpi(
                "% Autofinanciamiento (Recursos Propios)",
                String.format("%.1f%%", pctAuto),
                String.format("%d de %d participantes", autofinanciados, total),
                alertaAuto ? "Alerta: Alta dependencia de recursos propios" : "Financiado con recursos propios",
                alertaAuto
        ));

        grid.add(crearCardKpi(
                "% Cobertura de Becas",
                String.format("%.1f%%", pctBeca),
                String.format("%d de %d participantes", conBeca, total),
                "Beca total o parcial (un participante se cuenta una sola vez)",
                false
        ));

        grid.add(crearCardKpi(
                "Valor Chi-Cuadrada (χ²)",
                String.format("χ² = %.2f", chi2),
                String.format("gl = %d grados de libertad", gl),
                "Cruce Posgrado × Financiamiento",
                false
        ));

        grid.add(crearCardKpi(
                "Resultado de la Prueba",
                cochranIncumplido ? "No concluyente" : (dep ? "Existe Dependencia" : "Son Independientes"),
                String.format("p-valor = %.4f (α = 0.05)", pVal),
                cochranIncumplido ? "Incumple criterio de Cochran (ver aviso abajo)" : String.valueOf(kpis.get("conclusionPrueba")),
                cochranIncumplido
        ));

        return grid;
    }

    private Div crearCardKpi(String titulo, String valorPrincipal, String valorSecundario, String descripcion, boolean resaltarAlerta) {
        Div card = new Div();
        card.getStyle()
                .set("background", "#f8f9fa")
                .set("border", "1px solid #e2e8f0")
                .set("border-left", resaltarAlerta ? "4px solid #b45309" : "4px solid #003366")
                .set("border-radius", "8px")
                .set("padding", "1.2rem")
                .set("box-shadow", "0 1px 4px rgba(0,0,0,0.06)")
                .set("display", "flex")
                .set("flex-direction", "column")
                .set("gap", "0.35rem");

        Span tit = new Span(titulo);
        tit.getStyle().set("font-size", "0.8rem").set("font-weight", "600").set("color", "#475569").set("text-transform", "uppercase");

        Span val = new Span(valorPrincipal);
        val.getStyle().set("font-size", "1.55rem").set("font-weight", "800").set("color", resaltarAlerta ? "#92400e" : "#003366");

        Span sub = new Span(valorSecundario);
        sub.getStyle().set("font-size", "0.85rem").set("font-weight", "600").set("color", "#1e293b");

        Span desc = new Span(descripcion);
        desc.getStyle().set("font-size", "0.75rem").set("color", resaltarAlerta ? "#b45309" : "#64748b");

        card.add(tit, val, sub, desc);
        return card;
    }

    private Div buildSeccionDistribucion(List<RespuestaTitulado> datos, List<Map<String, Object>> fuentes,
                                         GraficosFactory graficos, ReporteService reporteService) {
        Div contenedor = new Div();
        contenedor.getStyle()
                .set("background", "#f8f9fa")
                .set("border", "1px solid #e2e8f0")
                .set("border-radius", "8px")
                .set("padding", "1.25rem")
                .set("width", "100%");

        H3 titulo = new H3("Distribución de Fuentes de Financiamiento (Frecuencias)");
        titulo.getStyle().set("margin", "0 0 0.25rem 0").set("color", "#003366");
        Span desc = new Span("Nota (PM-08): si un titulado declaró beca parcial y otra fuente para cubrir el resto, figuran ambas fuentes pero el total de participantes solo aumenta en uno.");
        desc.getStyle().set("color", "#64748b").set("font-size", "0.84rem").set("display", "block").set("margin-bottom", "1rem");

        Div grid = new Div();
        grid.getStyle()
                .set("display", "grid")
                .set("grid-template-columns", "repeat(auto-fit, minmax(320px, 1fr))")
                .set("gap", "1.5rem")
                .set("align-items", "center");

        Div boxGrafico = new Div(graficos.torta(datos,
                r -> r.getFinanciamientoPosgrado() != null ? reporteService.normalizarFuenteFinanciamiento(r.getFinanciamientoPosgrado()) : null,
                "Fuentes de Financiamiento"));
        boxGrafico.getStyle().set("background", "#ffffff").set("border", "1px solid #e2e8f0").set("border-radius", "8px").set("padding", "0.75rem");

        Div boxFrecuencias = new Div();
        boxFrecuencias.getStyle().set("display", "flex").set("flex-direction", "column").set("gap", "0.8rem");
        for (Map<String, Object> item : fuentes) {
            String cat = (String) item.get("categoria");
            long cant = ((Number) item.get("cantidad")).longValue();
            double pct = ((Number) item.get("porcentaje")).doubleValue();

            Div itemDiv = new Div();
            itemDiv.getStyle().set("background", "#ffffff").set("border", "1px solid #e2e8f0").set("border-radius", "6px").set("padding", "0.7rem 1rem");
            Div rowTit = new Div(new Span(cat), new Span(String.format("%d (%s%%)", cant, String.format("%.1f", pct))));
            rowTit.getStyle().set("display", "flex").set("justify-content", "space-between").set("font-weight", "600").set("color", "#003366");
            Div track = new Div();
            track.getStyle().set("height", "7px").set("background", "#e2e8f0").set("border-radius", "4px").set("margin-top", "0.4rem");
            Div fill = new Div();
            fill.getStyle().set("width", Math.min(pct, 100.0) + "%").set("height", "100%").set("background", "#003366").set("border-radius", "4px");
            track.add(fill);
            itemDiv.add(rowTit, track);
            boxFrecuencias.add(itemDiv);
        }

        grid.add(boxGrafico, boxFrecuencias);
        contenedor.add(titulo, desc, grid);
        return contenedor;
    }

    @SuppressWarnings("unchecked")
    private Div buildSeccionContingencia(Map<String, Object> contingencia, String tituloCruce) {
        Div contenedor = new Div();
        contenedor.getStyle()
                .set("background", "#f8f9fa")
                .set("border", "1px solid #e2e8f0")
                .set("border-radius", "8px")
                .set("padding", "1.25rem")
                .set("width", "100%");

        H3 titulo = new H3("Tabla de Contingencia Cruzada: " + tituloCruce);
        titulo.getStyle().set("margin", "0 0 0.25rem 0").set("color", "#003366");

        Span nota = new Span("Cada celda muestra la frecuencia observada (O) y la frecuencia esperada teórica bajo independencia (E).");
        nota.getStyle().set("color", "#64748b").set("font-size", "0.85rem").set("display", "block").set("margin-bottom", "1rem");

        List<String> filas = (List<String>) contingencia.get("filas");
        List<String> columnas = (List<String>) contingencia.get("columnas");
        Map<String, Map<String, Long>> observados = (Map<String, Map<String, Long>>) contingencia.get("observados");
        Map<String, Map<String, Double>> esperados = (Map<String, Map<String, Double>>) contingencia.get("esperados");
        Map<String, Long> totalFila = (Map<String, Long>) contingencia.get("totalFila");
        Map<String, Long> totalColumna = (Map<String, Long>) contingencia.get("totalColumna");
        long totalGeneral = ((Number) contingencia.get("totalGeneral")).longValue();

        if (filas.isEmpty() || columnas.isEmpty()) {
            contenedor.add(titulo, new Paragraph("No hay suficientes datos para generar este cruce."));
            return contenedor;
        }

        Div tabla = new Div();
        tabla.getStyle().set("border", "1px solid #cbd5e1").set("border-radius", "6px").set("overflow-x", "auto");

        String gridCols = "minmax(180px, 1.8fr) repeat(" + columnas.size() + ", minmax(95px, 1fr)) minmax(95px, 1fr)";

        Div header = new Div();
        header.getStyle().set("display", "grid").set("grid-template-columns", gridCols)
                .set("background", "#e9ecef").set("padding", "0.7rem 0.9rem").set("gap", "0.5rem")
                .set("font-weight", "700").set("font-size", "0.82rem").set("color", "#003366");
        header.add(new Span("Fila \\ Columna"));
        for (String c : columnas) {
            Span cs = new Span(c);
            cs.getStyle().set("text-align", "center");
            header.add(cs);
        }
        Span tfh = new Span("Total Fila");
        tfh.getStyle().set("text-align", "center");
        header.add(tfh);
        tabla.add(header);

        int idx = 0;
        for (String f : filas) {
            Div row = new Div();
            row.getStyle().set("display", "grid").set("grid-template-columns", gridCols)
                    .set("padding", "0.65rem 0.9rem").set("gap", "0.5rem")
                    .set("background", idx % 2 == 0 ? "#ffffff" : "#f8fafc")
                    .set("border-bottom", "1px solid #e2e8f0").set("align-items", "center").set("font-size", "0.86rem");

            Span fs = new Span(f);
            fs.getStyle().set("font-weight", "600").set("color", "#1e293b");
            row.add(fs);

            for (String c : columnas) {
                long o = observados.getOrDefault(f, Map.of()).getOrDefault(c, 0L);
                double e = esperados.getOrDefault(f, Map.of()).getOrDefault(c, 0.0);
                Div celda = new Div();
                celda.getStyle().set("display", "flex").set("flex-direction", "column").set("align-items", "center");
                Span oSpan = new Span(String.valueOf(o));
                oSpan.getStyle().set("font-weight", "700").set("color", o > 0 ? "#003366" : "#94a3b8");
                Span eSpan = new Span(String.format("E: %.2f", e));
                eSpan.getStyle().set("font-size", "0.72rem").set("color", e < 5.0 ? "#b45309" : "#64748b");
                celda.add(oSpan, eSpan);
                row.add(celda);
            }
            Span tfs = new Span(String.valueOf(totalFila.getOrDefault(f, 0L)));
            tfs.getStyle().set("font-weight", "800").set("text-align", "center").set("color", "#003366");
            row.add(tfs);
            tabla.add(row);
            idx++;
        }

        Div totalRow = new Div();
        totalRow.getStyle().set("display", "grid").set("grid-template-columns", gridCols)
                .set("padding", "0.7rem 0.9rem").set("gap", "0.5rem").set("background", "#e9ecef")
                .set("font-weight", "800").set("font-size", "0.86rem").set("color", "#003366");
        totalRow.add(new Span("Total Columna"));
        for (String c : columnas) {
            Span tcs = new Span(String.valueOf(totalColumna.getOrDefault(c, 0L)));
            tcs.getStyle().set("text-align", "center");
            totalRow.add(tcs);
        }
        Span ns = new Span(String.valueOf(totalGeneral));
        ns.getStyle().set("text-align", "center");
        totalRow.add(ns);
        tabla.add(totalRow);

        contenedor.add(titulo, nota, tabla);
        return contenedor;
    }

    private Div buildSeccionPruebaChi(Map<String, Object> resultado, ReporteService reporteService) {
        Div card = new Div();
        boolean cochranIncumplido = Boolean.TRUE.equals(resultado.get("cochranIncumplido"));

        card.getStyle()
                .set("background", "#f8f9fa")
                .set("border", "1px solid #e2e8f0")
                .set("border-left", cochranIncumplido ? "5px solid #d97706" : "5px solid #003366")
                .set("border-radius", "6px")
                .set("padding", "1.25rem 1.5rem")
                .set("width", "100%");

        H3 tit = new H3("Prueba de Independencia Chi-Cuadrada (χ²) y Criterio de Cochran");
        tit.getStyle().set("margin", "0 0 0.75rem 0").set("color", "#003366");

        Div gridMath = new Div();
        gridMath.getStyle()
                .set("display", "grid")
                .set("grid-template-columns", "repeat(auto-fit, minmax(190px, 1fr))")
                .set("gap", "1rem")
                .set("margin-bottom", "1rem");

        double chi2 = ((Number) resultado.get("chiCuadrada")).doubleValue();
        int gl = ((Number) resultado.get("gradosLibertad")).intValue();
        double pVal = ((Number) resultado.get("pValor")).doubleValue();
        int menor1 = ((Number) resultado.getOrDefault("celdasMenor1", 0)).intValue();
        int menor5 = ((Number) resultado.getOrDefault("celdasMenor5", 0)).intValue();
        int totCeldas = ((Number) resultado.getOrDefault("totalCeldasActivas", 0)).intValue();
        double pctMenor5 = ((Number) resultado.getOrDefault("pctMenor5", 0.0)).doubleValue();

        gridMath.add(
                crearCajaDatoMatematico("Estadístico χ²", String.format("%.2f", chi2), "Σ[(O - E)² / E]"),
                crearCajaDatoMatematico("Grados de Libertad (gl)", String.valueOf(gl), "(Filas - 1) × (Columnas - 1)"),
                crearCajaDatoMatematico("Valor p", String.format("%.4f", pVal), "Nivel α = 0.05"),
                crearCajaDatoMatematico("Criterio de Cochran",
                        cochranIncumplido ? "NO CUMPLE" : "CUMPLE",
                        String.format("E<1: %d | E<5: %d/%d (%.1f%%)", menor1, menor5, totCeldas, pctMenor5))
        );

        card.add(tit, gridMath);

        if (cochranIncumplido) {
            Span prefijo = new Span("Aviso de fiabilidad (Criterio de Cochran): ");
            prefijo.getStyle().set("font-weight", "700");
            Div alerta = new Div(prefijo, new Span(String.valueOf(resultado.get("advertenciaCochran"))));
            alerta.getStyle()
                    .set("background", "#fffbeb")
                    .set("border", "1px solid #fcd34d")
                    .set("border-left", "4px solid #d97706")
                    .set("border-radius", "6px")
                    .set("padding", "0.85rem 1rem")
                    .set("color", "#78350f")
                    .set("font-size", "0.9rem");
            card.add(alerta);
        } else {
            Paragraph interp = new Paragraph(String.valueOf(resultado.get("conclusionPrueba")));
            interp.getStyle().set("font-weight", "600").set("color", "#003366").set("margin", "0");
            card.add(interp);
        }
        return card;
    }

    private Div crearCajaDatoMatematico(String titulo, String valor, String subtitulo) {
        Div box = new Div();
        box.getStyle()
                .set("background", "#ffffff")
                .set("border", "1px solid #cbd5e1")
                .set("border-radius", "6px")
                .set("padding", "0.8rem 1rem")
                .set("display", "flex")
                .set("flex-direction", "column");
        Span t = new Span(titulo);
        t.getStyle().set("font-size", "0.76rem").set("font-weight", "600").set("color", "#475569");
        Span v = new Span(valor);
        v.getStyle().set("font-size", "1.35rem").set("font-weight", "800").set("color", "#003366");
        Span s = new Span(subtitulo);
        s.getStyle().set("font-size", "0.74rem").set("color", "#64748b");
        box.add(t, v, s);
        return box;
    }
}
