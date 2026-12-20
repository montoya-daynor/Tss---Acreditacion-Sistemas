package tss.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import tss.entity.RespuestaTitulado;
import tss.security.SecurityService;
import tss.service.CsvTituladosImportService;
import tss.service.PrivacidadService;
import tss.service.ReporteService;
import tss.service.RespuestaTituladoService;
import tss.view.componente.dashboard.*;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

// DASHBOARD HU5: FILTRADO POR SEGMENTO / ESCENARIOS (PM-16), PRIVACIDAD (PM-03, PM-13) Y CONSISTENCIA (PM-17)
@Route(value = "dashboard", layout = MainLayout.class)
@PageTitle("Dashboard - Análisis de Mercado UMSS")
@AnonymousAllowed
public class DashboardView extends VerticalLayout {

    private final List<RespuestaTitulado> todosLosDatos;
    private final ReporteService reporteService;
    private final GraficosFactory graficos;
    private final boolean esAdmin;
    private final PrivacidadService privacidadService;

    private final VerticalLayout contenedorDinamico = new VerticalLayout();
    private final Span badgeConteo = new Span();

    public DashboardView(RespuestaTituladoService tituladoService,
                         ReporteService reporteService,
                         CsvTituladosImportService importService,
                         SecurityService securityService,
                         PrivacidadService privacidadService) {
        setPadding(true);
        setSpacing(true);
        setWidthFull();

        this.todosLosDatos = tituladoService.listarTodos();
        this.reporteService = reporteService;
        this.graficos = new GraficosFactory(reporteService);
        this.esAdmin = securityService != null && securityService.isAdmin();
        this.privacidadService = privacidadService;

        contenedorDinamico.setPadding(false);
        contenedorDinamico.setSpacing(true);
        contenedorDinamico.setWidthFull();

        // Construir opciones reales de situación laboral presentes en los datos
        Set<String> situacionesSet = new LinkedHashSet<>();
        situacionesSet.add("Todas");
        for (RespuestaTitulado r : todosLosDatos) {
            if (r.getSituacionLaboral() != null && !r.getSituacionLaboral().isBlank()) {
                situacionesSet.add(r.getSituacionLaboral());
            }
        }

        // ─── PM-16: BARRA DE FILTROS POR SEGMENTO ─────────────────────────────────
        ComboBox<String> filtroSituacion = new ComboBox<>("Situación laboral");
        filtroSituacion.setItems(new ArrayList<>(situacionesSet));
        filtroSituacion.setValue("Todas");
        filtroSituacion.setWidth("340px");

        ComboBox<String> filtroExperiencia = new ComboBox<>("Años de experiencia");
        filtroExperiencia.setItems(ReporteService.RANGOS_EXPERIENCIA_FILTRO);
        filtroExperiencia.setValue("Todos");
        filtroExperiencia.setWidth("240px");

        Button btnQuitarFiltros = new Button("Quitar filtros", new Icon(VaadinIcon.CLOSE_SMALL));
        btnQuitarFiltros.addThemeVariants(ButtonVariant.LUMO_CONTRAST);

        badgeConteo.getStyle()
                .set("padding", "0.4rem 0.8rem")
                .set("border-radius", "999px")
                .set("background", "#e0f2fe")
                .set("color", "#0369a1")
                .set("font-weight", "700")
                .set("font-size", "0.88rem");

        Runnable actualizar = () -> renderizarContenido(
                reporteService.filtrarPorSegmento(
                        todosLosDatos,
                        filtroSituacion.getValue(),
                        filtroExperiencia.getValue()));

        filtroSituacion.addValueChangeListener(e -> actualizar.run());
        filtroExperiencia.addValueChangeListener(e -> actualizar.run());
        btnQuitarFiltros.addClickListener(e -> {
            filtroSituacion.setValue("Todas");
            filtroExperiencia.setValue("Todos");
            actualizar.run();
        });

        HorizontalLayout barraFiltros = new HorizontalLayout(filtroSituacion, filtroExperiencia, btnQuitarFiltros, badgeConteo);
        barraFiltros.setAlignItems(FlexComponent.Alignment.END);
        barraFiltros.setSpacing(true);
        barraFiltros.setWidthFull();
        barraFiltros.getStyle()
                .set("background", "#f8fafc")
                .set("border", "1px solid #e2e8f0")
                .set("border-radius", "8px")
                .set("padding", "0.85rem 1rem")
                .set("flex-wrap", "wrap");

        add(
                new H2("Dashboard — Análisis de Mercado e Indicadores Estadísticos"),
                new PanelExportacion(reporteService, importService, esAdmin),
                barraFiltros,
                contenedorDinamico
        );

        renderizarContenido(todosLosDatos);
    }

    private void renderizarContenido(List<RespuestaTitulado> datos) {
        contenedorDinamico.removeAll();
        badgeConteo.setText("Mostrando " + datos.size() + " de " + todosLosDatos.size() + " titulados");

        List<tss.service.MetricaEstadistica> metricas = reporteService.calcularEstadisticasDescriptivas(datos);

        contenedorDinamico.add(
                new PanelEstadisticas(metricas, graficos.metricasEstadisticas(metricas)),
                new PanelDistribucionCalidad(datos, reporteService, graficos),
                new H3("Respuestas Recibidas (" + datos.size() + " de " + todosLosDatos.size() + ")"),
                new TablaRespuestas(datos, esAdmin, privacidadService)
        );

        Div gridBarras = gridResponsivo();
        gridBarras.add(
                seccion("Satisfacción con la Formación",
                        graficos.barras(datos, RespuestaTitulado::getSatisfaccionFormacion, "Satisfacción")),
                seccion("Área de Interés de Posgrado",
                        graficos.barras(datos, RespuestaTitulado::getAreaInteresPosgrado, "Área de Interés")),
                seccion("Fuente de Financiamiento",
                        graficos.barras(datos, RespuestaTitulado::getFinanciamientoPosgrado, "Financiamiento")),
                seccion("Concordancia Formación vs. Mercado",
                        graficos.barras(datos, RespuestaTitulado::getConcordanciaMercado, "Concordancia"))
        );
        contenedorDinamico.add(gridBarras);

        contenedorDinamico.add(
                new H3("Radar: Satisfacción vs. Concordancia"),
                graficos.radar(datos),
                new H3("Mapa de Calor: Satisfacción vs. Área de Interés"),
                graficos.mapaCalor(datos)
        );
    }

    private Div gridResponsivo() {
        Div div = new Div();
        div.getStyle()
                .set("display", "grid")
                .set("grid-template-columns", "repeat(auto-fit, minmax(320px, 1fr))")
                .set("gap", "1rem")
                .set("width", "100%");
        return div;
    }

    private Div seccion(String titulo, com.vaadin.flow.component.Component grafico) {
        Div card = new Div();
        card.getStyle()
                .set("background", "#f8f9fa")
                .set("border-radius", "8px")
                .set("padding", "1rem")
                .set("box-shadow", "0 1px 4px rgba(0,0,0,0.1)");
        H3 h = new H3(titulo);
        h.getStyle().set("margin", "0 0 0.5rem 0").set("font-size", "1rem").set("color", "#003366");
        card.add(h, grafico);
        return card;
    }
}
