package tss.view;

import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import tss.entity.RespuestaTitulado;
import tss.service.ReporteService;
import tss.service.RespuestaTituladoService;
import tss.view.componente.dashboard.GraficosFactory;
import tss.view.componente.dashboard.PanelInsercionLaboral;
import tss.view.componente.dashboard.PanelKpiEmpleabilidad;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

// VISTA DE PERFIL, EMPLEABILIDAD (HU1) Y CARACTERIZACIÓN DE EMPRENDIMIENTOS (PM-05)
@Route(value = "perfil-empleabilidad", layout = MainLayout.class)
@PageTitle("Perfil y Empleabilidad - Análisis de Mercado UMSS")
@AnonymousAllowed
public class PerfilEmpleabilidadView extends VerticalLayout {

    private static final Locale LOC_ES = Locale.forLanguageTag("es-ES");

    public PerfilEmpleabilidadView(RespuestaTituladoService tituladoService, ReporteService reporteService) {
        setPadding(true);
        setSpacing(true);
        setWidthFull();

        List<RespuestaTitulado> datos = tituladoService.listarTodos();
        GraficosFactory graficos = new GraficosFactory(reporteService);

        add(buildEncabezado());

        // ─── BLOQUE 1: ESTADÍSTICAS DE ANTIGÜEDAD Y DESEMPLEO ────────────────────
        add(seccionTitulo("Estadísticas de Antigüedad Profesional y Período de Desempleo"));
        Map<String, Object> resumenStats = reporteService.calcularResumenAntigüedad(datos);
        add(new PanelKpiEmpleabilidad(resumenStats));

        // ─── BLOQUE 2: SEGMENTACIÓN, INSERCIÓN Y FRECUENCIAS ─────────────────────
        Map<String, Object> madurez = reporteService.calcularSegmentacionMadurez(datos);
        double tasaInsercion = reporteService.calcularTasaInsercionActiva(datos);

        List<Map<String, Object>> freqSituacion = reporteService.calcularFrecuenciaRelativa(
                datos, RespuestaTitulado::getSituacionLaboral);
        List<Map<String, Object>> freqTiempoEmpleo = reporteService.calcularFrecuenciaRelativa(
                datos, RespuestaTitulado::getTiempoPrimerEmpleo);
        List<Map<String, Object>> freqPrimerEmpleo = reporteService.calcularFrecuenciaRelativa(
                datos, r -> r.getPrimerEmpleo() != null ? (r.getPrimerEmpleo() ? "SÍ" : "NO") : null);
        List<Map<String, Object>> freqCantidadEmpleos = reporteService.calcularFrecuenciaRelativa(
                datos, RespuestaTitulado::getCantidadEmpleos);

        List<String> ordenCronologico = List.of(
                "Ya trabajaba antes de titularse",
                "Menos de 1 mes",
                "Entre 1 - 4 meses",
                "Entre 4 - 8 meses",
                "Entre 8 - 12 meses",
                "Más de 12 meses"
        );
        freqTiempoEmpleo.sort(Comparator.comparingInt(m -> {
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

        List<String> ordenRotacion = List.of("1", "2", "3", "Más de 3");
        freqCantidadEmpleos.sort(Comparator.comparingInt(m -> {
            String cat = m.get("categoria").toString().trim();
            for (int i = 0; i < ordenRotacion.size(); i++) {
                if (cat.equalsIgnoreCase(ordenRotacion.get(i))) return i;
            }
            return 999;
        }));

        add(new PanelInsercionLaboral(
                madurez, tasaInsercion,
                freqSituacion, freqTiempoEmpleo, freqPrimerEmpleo, freqCantidadEmpleos));

        // ─── BLOQUE 3: CARACTERIZACIÓN DE LOS EMPRENDIMIENTOS (PM-05) ────────────
        Map<String, Object> empStats = reporteService.calcularCaracterizacionEmprendimientos(datos);
        add(seccionTitulo("Caracterización de los Emprendimientos (PM-05)"));
        add(buildSeccionEmprendimientos(empStats));

        // ─── BLOQUE 4: GRÁFICOS DE DISTRIBUCIÓN ──────────────────────────────────
        add(seccionTitulo("Distribución Gráfica de Indicadores de Empleabilidad"));

        long nTiempo = freqTiempoEmpleo.stream().mapToLong(f -> ((Number) f.get("cantidad")).longValue()).sum();
        long nRotacion = freqCantidadEmpleos.stream().mapToLong(f -> ((Number) f.get("cantidad")).longValue()).sum();

        Div gridBarras = gridResponsivo();
        gridBarras.add(
                seccionGrafico("Situación Laboral Actual",
                        graficos.barras(datos, RespuestaTitulado::getSituacionLaboral, "Situación Laboral")),
                seccionGrafico("Tiempo para Conseguir Primer Empleo (n = " + nTiempo + ")",
                        graficos.barrasDesdeFrecuencia(freqTiempoEmpleo, "Tiempo de Inserción")),
                seccionGrafico("Rotación Laboral (Cantidad de Empleos) (n = " + nRotacion + ")",
                        graficos.barrasDesdeFrecuencia(freqCantidadEmpleos, "Cantidad de Empleos"))
        );
        add(gridBarras);
    }

    @SuppressWarnings("unchecked")
    private Div buildSeccionEmprendimientos(Map<String, Object> empStats) {
        Div cont = new Div();
        cont.getStyle()
                .set("background", "#f8f9fa")
                .set("border", "1px solid #e2e8f0")
                .set("border-radius", "8px")
                .set("padding", "1.25rem")
                .set("width", "100%");

        int totalEmp = ((Number) empStats.get("totalEmprendedores")).intValue();
        int totalEnc = ((Number) empStats.get("totalEncuestados")).intValue();
        int noAplica = ((Number) empStats.get("noAplica")).intValue();

        Paragraph nota = new Paragraph(String.format(LOC_ES,
                "Total de titulados con emprendimiento propio: %d de %d encuestados (%d no aplica). " +
                "Los porcentajes de cada pregunta se calculan únicamente sobre las respuestas válidas; " +
                "en cada bloque se verifica que Válidos + En blanco = %d emprendedores.",
                totalEmp, totalEnc, noAplica, totalEmp));
        nota.getStyle().set("margin", "0 0 1rem 0").set("font-size", "0.88rem").set("color", "#475569");
        cont.add(nota);

        Div grid = gridResponsivo();
        grid.add(
                tarjetaVariableEmprendedor("Origen del emprendimiento", (Map<String, Object>) empStats.get("origen")),
                tarjetaVariableEmprendedor("Tipo de entregable (producto/servicio)", (Map<String, Object>) empStats.get("entregable")),
                tarjetaVariableEmprendedor("Satisfacción con el negocio", (Map<String, Object>) empStats.get("satisfaccion"))
        );
        cont.add(grid);
        return cont;
    }

    @SuppressWarnings("unchecked")
    private Div tarjetaVariableEmprendedor(String titulo, Map<String, Object> info) {
        Div card = new Div();
        card.getStyle()
                .set("background", "#ffffff")
                .set("border", "1px solid #cbd5e1")
                .set("border-radius", "8px")
                .set("padding", "1rem");

        H4 h = new H4(titulo);
        h.getStyle().set("margin", "0 0 0.5rem 0").set("color", "#003366");
        card.add(h);

        int validos = ((Number) info.get("validos")).intValue();
        int enBlanco = ((Number) info.get("enBlanco")).intValue();
        int noAplica = ((Number) info.get("noAplica")).intValue();
        int totalEmp = ((Number) info.get("totalEmprendedores")).intValue();

        List<Map<String, Object>> cats = (List<Map<String, Object>>) info.get("categorias");
        for (Map<String, Object> row : cats) {
            Div line = new Div(
                    new Span(String.valueOf(row.get("categoria"))),
                    new Span(String.format(LOC_ES, "%d (%.1f%%)",
                            ((Number) row.get("cantidad")).longValue(),
                            ((Number) row.get("porcentaje")).doubleValue()))
            );
            line.getStyle()
                    .set("display", "flex")
                    .set("justify-content", "space-between")
                    .set("padding", "0.25rem 0")
                    .set("border-bottom", "1px solid #f1f5f9")
                    .set("font-size", "0.86rem");
            card.add(line);
        }

        Div resumen = new Div(new Span(String.format(LOC_ES,
                "Válidos: %d | En blanco: %d | Total emp.: %d | No aplica: %d",
                validos, enBlanco, totalEmp, noAplica)));
        resumen.getStyle()
                .set("margin-top", "0.6rem")
                .set("padding-top", "0.4rem")
                .set("border-top", "1px solid #e2e8f0")
                .set("font-size", "0.78rem")
                .set("color", "#475569")
                .set("font-weight", "600");
        card.add(resumen);
        return card;
    }

    private Div buildEncabezado() {
        Div contenedor = new Div();
        contenedor.getStyle().set("margin-bottom", "0.5rem");

        H2 titulo = new H2("Perfil y Empleabilidad — Historia de Usuario 1");
        titulo.getStyle().set("margin", "0 0 0.3rem 0").set("color", "#003366").set("font-size", "1.6rem").set("font-weight", "700");

        Span subtitulo = new Span("Estudio analítico sobre inserción en el mercado, antigüedad laboral, emprendimientos y tiempo de búsqueda de los graduados.");
        subtitulo.getStyle().set("color", "#475569").set("font-size", "0.95rem");

        contenedor.add(titulo, subtitulo);
        return contenedor;
    }

    private H3 seccionTitulo(String texto) {
        H3 h = new H3(texto);
        h.getStyle().set("color", "#003366").set("margin", "1.25rem 0 0.5rem 0").set("font-size", "1.15rem").set("font-weight", "700");
        return h;
    }

    private Div gridResponsivo() {
        Div div = new Div();
        div.getStyle()
                .set("display", "grid")
                .set("grid-template-columns", "repeat(auto-fit, minmax(300px, 1fr))")
                .set("gap", "1rem")
                .set("width", "100%")
                .set("margin-bottom", "0.5rem");
        return div;
    }

    private Div seccionGrafico(String titulo, com.vaadin.flow.component.Component grafico) {
        Div card = new Div();
        card.getStyle()
                .set("background", "#f8f9fa")
                .set("border", "1px solid #e2e8f0")
                .set("border-radius", "8px")
                .set("padding", "1.25rem")
                .set("box-shadow", "0 1px 4px rgba(0,0,0,0.06)");

        H3 h = new H3(titulo);
        h.getStyle().set("margin", "0 0 0.75rem 0").set("font-size", "1rem").set("font-weight", "700").set("color", "#003366");

        card.add(h, grafico);
        return card;
    }
}
