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
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.Tabs;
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

// DASHBOARD HU5: CARGA RÁPIDA POR PESTAÑAS CON RENDERIZADO BAJO DEMANDA + FILTRADO POR SEGMENTO (PM-16)
@Route(value = "dashboard", layout = MainLayout.class)
@PageTitle("Dashboard - Análisis de Mercado UMSS")
@AnonymousAllowed
public class DashboardView extends VerticalLayout {

    private final List<RespuestaTitulado> todosLosDatos;
    private final ReporteService reporteService;
    private final GraficosFactory graficos;
    private final boolean esAdmin;
    private final PrivacidadService privacidadService;

    private List<RespuestaTitulado> datosActuales;

    private final Span badgeConteo = new Span();
    private final Tab tabResumen = new Tab("Estadísticas y Calidad");
    private final Tab tabGraficos = new Tab("Gráficos de Distribución");
    private final Tab tabTabla = new Tab("Respuestas (Tabla)");
    private final Tabs tabsContenido = new Tabs(tabResumen, tabGraficos, tabTabla);

    private final VerticalLayout panelResumen = new VerticalLayout();
    private final VerticalLayout panelGraficos = new VerticalLayout();
    private final VerticalLayout panelTabla = new VerticalLayout();

    private boolean resumenRenderizado = false;
    private boolean graficosRenderizados = false;
    private boolean tablaRenderizada = false;

    public DashboardView(RespuestaTituladoService tituladoService,
                         ReporteService reporteService,
                         CsvTituladosImportService importService,
                         SecurityService securityService,
                         PrivacidadService privacidadService) {
        setPadding(true);
        setSpacing(true);
        setWidthFull();

        this.todosLosDatos = tituladoService.listarTodos();
        this.datosActuales = todosLosDatos;
        this.reporteService = reporteService;
        this.graficos = new GraficosFactory(reporteService);
        this.esAdmin = securityService != null && securityService.isAdmin();
        this.privacidadService = privacidadService;

        configurarPanel(panelResumen);
        configurarPanel(panelGraficos);
        configurarPanel(panelTabla);
        panelGraficos.setVisible(false);
        panelTabla.setVisible(false);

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

        Runnable actualizarFiltro = () -> {
            this.datosActuales = reporteService.filtrarPorSegmento(
                    todosLosDatos,
                    filtroSituacion.getValue(),
                    filtroExperiencia.getValue());
            badgeConteo.setText("Mostrando " + datosActuales.size() + " de " + todosLosDatos.size() + " titulados");
            resumenRenderizado = false;
            graficosRenderizados = false;
            tablaRenderizada = false;
            renderizarTabActiva();
        };

        filtroSituacion.addValueChangeListener(e -> actualizarFiltro.run());
        filtroExperiencia.addValueChangeListener(e -> actualizarFiltro.run());
        btnQuitarFiltros.addClickListener(e -> {
            filtroSituacion.setValue("Todas");
            filtroExperiencia.setValue("Todos");
            actualizarFiltro.run();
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

        tabsContenido.setWidthFull();
        tabsContenido.addSelectedChangeListener(e -> renderizarTabActiva());

        add(
                new H2("Dashboard — Análisis de Mercado e Indicadores Estadísticos"),
                new PanelExportacion(reporteService, importService, esAdmin),
                barraFiltros,
                tabsContenido,
                panelResumen,
                panelGraficos,
                panelTabla
        );

        badgeConteo.setText("Mostrando " + datosActuales.size() + " de " + todosLosDatos.size() + " titulados");
        renderizarTabActiva();
    }

    private void renderizarTabActiva() {
        Tab sel = tabsContenido.getSelectedTab();
        panelResumen.setVisible(sel == tabResumen);
        panelGraficos.setVisible(sel == tabGraficos);
        panelTabla.setVisible(sel == tabTabla);

        if (sel == tabResumen) {
            if (!resumenRenderizado) {
                panelResumen.removeAll();
                List<tss.service.MetricaEstadistica> metricas = reporteService.calcularEstadisticasDescriptivas(datosActuales);
                panelResumen.add(
                        new PanelEstadisticas(metricas, graficos.metricasEstadisticas(metricas)),
                        new PanelDistribucionCalidad(datosActuales, reporteService, graficos)
                );
                resumenRenderizado = true;
            }
            AnimacionUI.animarEntrada(panelResumen);
        } else if (sel == tabGraficos) {
            if (!graficosRenderizados) {
                panelGraficos.removeAll();
                Div gridBarras = gridResponsivo();
                gridBarras.add(
                        seccion("Satisfacción con la Formación",
                                graficos.barras(datosActuales, RespuestaTitulado::getSatisfaccionFormacion, "Satisfacción")),
                        seccion("Área de Interés de Posgrado",
                                graficos.barras(datosActuales, RespuestaTitulado::getAreaInteresPosgrado, "Área de Interés")),
                        seccion("Fuente de Financiamiento",
                                graficos.barras(datosActuales, RespuestaTitulado::getFinanciamientoPosgrado, "Financiamiento")),
                        seccion("Concordancia Formación vs. Mercado",
                                graficos.barras(datosActuales, RespuestaTitulado::getConcordanciaMercado, "Concordancia"))
                );
                panelGraficos.add(
                        gridBarras,
                        new H3("Radar: Satisfacción vs. Concordancia"),
                        graficos.radar(datosActuales),
                        new H3("Mapa de Calor: Satisfacción vs. Área de Interés"),
                        graficos.mapaCalor(datosActuales)
                );
                graficosRenderizados = true;
            }
            AnimacionUI.animarEntrada(panelGraficos);
        } else if (sel == tabTabla) {
            if (!tablaRenderizada) {
                panelTabla.removeAll();
                panelTabla.add(
                        new H3("Respuestas Recibidas (" + datosActuales.size() + " de " + todosLosDatos.size() + ")"),
                        new TablaRespuestas(datosActuales, esAdmin, privacidadService)
                );
                tablaRenderizada = true;
            }
            AnimacionUI.animarEntrada(panelTabla);
        }
    }

    private void configurarPanel(VerticalLayout p) {
        p.setPadding(false);
        p.setSpacing(true);
        p.setWidthFull();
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
