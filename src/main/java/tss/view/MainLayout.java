package tss.view;

import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.Scroller;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.sidenav.SideNav;
import com.vaadin.flow.component.sidenav.SideNavItem;
import com.vaadin.flow.router.AfterNavigationEvent;
import com.vaadin.flow.router.AfterNavigationObserver;
import com.vaadin.flow.router.RouterLayout;
import com.vaadin.flow.router.RouterLink;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import tss.security.SecurityService;

// LAYOUT PRINCIPAL CON SIDEBAR DE NAVEGACIÓN INSTITUCIONAL
@AnonymousAllowed
public class MainLayout extends AppLayout implements RouterLayout, AfterNavigationObserver {

    private final SecurityService securityService;

    public MainLayout(SecurityService securityService) {
        this.securityService = securityService;
        setPrimarySection(Section.DRAWER);
        addToDrawer(buildSidebar());
        addToNavbar(buildNavbar());
    }

    @Override
    protected void onAttach(AttachEvent attachEvent) {
        super.onAttach(attachEvent);
        AnimacionUI.instalarEstilosGlobales(this);
    }

    @Override
    public void afterNavigation(AfterNavigationEvent event) {
        if (getContent() != null) {
            AnimacionUI.animarEntrada(getContent());
        }
    }

    // BARRA SUPERIOR CON TOGGLE Y NOMBRE DE LA APP
    private HorizontalLayout buildNavbar() {
        DrawerToggle toggle = new DrawerToggle();
        toggle.setAriaLabel("Menú de navegación");

        Span appName = new Span("Análisis de Mercado — UMSS");
        appName.getStyle()
            .set("font-weight", "600")
            .set("font-size", "1rem")
            .set("color", "#003366");

        HorizontalLayout left = new HorizontalLayout(toggle, appName);
        left.setAlignItems(FlexComponent.Alignment.CENTER);
        left.setSpacing(true);

        HorizontalLayout right = new HorizontalLayout();
        right.setAlignItems(FlexComponent.Alignment.CENTER);
        right.setSpacing(true);

        if (securityService != null && securityService.isAuthenticated()) {
            Span badge = new Span("Autorizado: " + securityService.getAuthenticatedUsername());
            badge.getStyle()
                .set("font-size", "0.8rem")
                .set("font-weight", "600")
                .set("color", "#0f5132")
                .set("background", "#d1e7dd")
                .set("padding", "0.2rem 0.6rem")
                .set("border-radius", "999px");

            Button btnLogout = new Button("Cerrar sesión", new Icon(VaadinIcon.SIGN_OUT),
                    e -> securityService.logout());
            btnLogout.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_TERTIARY);
            right.add(badge, btnLogout);
        } else {
            Span badgePublico = new Span("Vista pública (anonimizada)");
            badgePublico.getStyle()
                .set("font-size", "0.78rem")
                .set("color", "#475569")
                .set("background", "#f1f5f9")
                .set("padding", "0.2rem 0.6rem")
                .set("border-radius", "999px");

            RouterLink loginLink = new RouterLink("Acceso autorizado", LoginView.class);
            loginLink.getStyle()
                .set("font-size", "0.85rem")
                .set("font-weight", "600")
                .set("color", "#003366")
                .set("text-decoration", "none")
                .set("border", "1px solid #cbd5e1")
                .set("padding", "0.25rem 0.65rem")
                .set("border-radius", "6px");

            right.add(badgePublico, loginLink);
        }

        HorizontalLayout navbar = new HorizontalLayout(left, right);
        navbar.setAlignItems(FlexComponent.Alignment.CENTER);
        navbar.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);
        navbar.setWidthFull();
        navbar.getStyle().set("padding", "0 1rem");
        return navbar;
    }

    // SIDEBAR CON LOGO, NAVEGACIÓN Y PIE INSTITUCIONAL
    private VerticalLayout buildSidebar() {
        VerticalLayout sidebar = new VerticalLayout();
        sidebar.setSizeFull();
        sidebar.setPadding(false);
        sidebar.setSpacing(false);
        sidebar.getStyle()
            .set("background", "linear-gradient(180deg, #003366 0%, #005599 100%)")
            .set("min-height", "100vh");

        sidebar.add(buildLogo(), buildNav(), buildFooter());
        return sidebar;
    }

    // LOGO E IDENTIDAD INSTITUCIONAL
    private Div buildLogo() {
        Div logo = new Div();
        logo.getStyle()
            .set("padding", "1.5rem 1rem 1rem 1rem")
            .set("border-bottom", "1px solid rgba(255,255,255,0.15)")
            .set("text-align", "center");

        Span sigla = new Span("UMSS");
        sigla.getStyle()
            .set("display", "block")
            .set("font-size", "2rem")
            .set("font-weight", "800")
            .set("color", "#ffffff")
            .set("letter-spacing", "4px");

        Span facultad = new Span("Facultad de Ciencias y Tecnología");
        facultad.getStyle()
            .set("display", "block")
            .set("font-size", "0.7rem")
            .set("color", "rgba(255,255,255,0.75)")
            .set("margin-top", "0.25rem");

        Span carrera = new Span("Ingeniería en Sistemas");
        carrera.getStyle()
            .set("display", "block")
            .set("font-size", "0.75rem")
            .set("font-weight", "600")
            .set("color", "rgba(255,255,255,0.9)")
            .set("margin-top", "0.15rem");

        logo.add(sigla, facultad, carrera);
        return logo;
    }

    // MENÚ DE NAVEGACIÓN CON SECCIONES
    private Scroller buildNav() {
        SideNav nav = new SideNav();
        nav.getStyle()
            .set("--vaadin-side-nav-item-padding", "0.6rem 1rem")
            .set("--vaadin-side-nav-item-color", "rgba(255,255,255,0.85)")
            .set("--vaadin-side-nav-item-hover-background", "rgba(255,255,255,0.12)")
            .set("--vaadin-side-nav-item-active-background", "rgba(255,255,255,0.2)")
            .set("--vaadin-side-nav-item-active-color", "#ffffff")
            .set("width", "100%");

        // SECCIÓN ENCUESTAS
        Span lblEncuestas = etiquetaSeccion("ENCUESTAS");

        SideNavItem encuestaTitulados = new SideNavItem(
            "Titulados", EncuestaTituladoView.class, crearIcono(VaadinIcon.CLIPBOARD_TEXT));
        estilizarItem(encuestaTitulados);

        SideNavItem encuestaEmpleadores = new SideNavItem(
            "Empleadores", EncuestaEmpleadorView.class, crearIcono(VaadinIcon.BUILDING));
        estilizarItem(encuestaEmpleadores);

        // SECCIÓN ANÁLISIS
        Span lblAnalisis = etiquetaSeccion("ANÁLISIS");

        SideNavItem dashboard = new SideNavItem(
            "Dashboard", DashboardView.class, crearIcono(VaadinIcon.BAR_CHART));
        estilizarItem(dashboard);

        SideNavItem perfilEmpleabilidad = new SideNavItem(
            "Perfil y Empleabilidad", PerfilEmpleabilidadView.class, crearIcono(VaadinIcon.BRIEFCASE));
        estilizarItem(perfilEmpleabilidad);

        SideNavItem demandaPosgrado = new SideNavItem(
            "Demanda de Posgrado", DemandaPosgradoView.class, crearIcono(VaadinIcon.ACADEMY_CAP));
        estilizarItem(demandaPosgrado);

        SideNavItem financiamientoBecas = new SideNavItem(
            "Financiamiento y Becas", FinanciamientoBecasView.class, crearIcono(VaadinIcon.WALLET));
        estilizarItem(financiamientoBecas);

        nav.addItem(encuestaTitulados, encuestaEmpleadores, dashboard, perfilEmpleabilidad, demandaPosgrado, financiamientoBecas);

        VerticalLayout navContainer = new VerticalLayout(lblEncuestas, encuestaTitulados,
                encuestaEmpleadores, lblAnalisis, dashboard, perfilEmpleabilidad, demandaPosgrado, financiamientoBecas);
        navContainer.setPadding(false);
        navContainer.setSpacing(false);
        navContainer.getStyle().set("padding", "0.5rem 0");

        Scroller scroller = new Scroller(navContainer);
        scroller.getStyle().set("flex", "1");
        return scroller;
    }

    // PIE DEL SIDEBAR CON VERSIÓN
    private Div buildFooter() {
        Div footer = new Div();
        footer.getStyle()
            .set("padding", "1rem")
            .set("border-top", "1px solid rgba(255,255,255,0.15)")
            .set("text-align", "center");

        Span version = new Span("ARCUSUR · v1.0");
        version.getStyle()
            .set("font-size", "0.7rem")
            .set("color", "rgba(255,255,255,0.5)");

        Span anio = new Span("© 2025 FCyT - UMSS");
        anio.getStyle()
            .set("display", "block")
            .set("font-size", "0.65rem")
            .set("color", "rgba(255,255,255,0.4)")
            .set("margin-top", "0.2rem");

        footer.add(version, anio);
        return footer;
    }

    // ETIQUETA DE SECCIÓN EN EL MENÚ
    private Span etiquetaSeccion(String texto) {
        Span lbl = new Span(texto);
        lbl.getStyle()
            .set("display", "block")
            .set("font-size", "0.65rem")
            .set("font-weight", "700")
            .set("letter-spacing", "1.5px")
            .set("color", "rgba(255,255,255,0.45)")
            .set("padding", "1rem 1rem 0.25rem 1rem");
        return lbl;
    }

    // CREA UN ÍCONO VECTORIAL UNIFORME PARA EL MENÚ LATERAL
    private Icon crearIcono(VaadinIcon vaadinIcon) {
        Icon icono = vaadinIcon.create();
        icono.setSize("16px");
        return icono;
    }

    // APLICA ESTILO BASE A CADA ITEM DE NAVEGACIÓN
    private void estilizarItem(SideNavItem item) {
        item.getStyle()
            .set("border-radius", "6px")
            .set("margin", "0.1rem 0.5rem")
            .set("font-size", "0.9rem");
    }
}
