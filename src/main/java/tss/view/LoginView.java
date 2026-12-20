package tss.view;

import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.login.LoginForm;
import com.vaadin.flow.component.login.LoginI18n;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;
import com.vaadin.flow.server.auth.AnonymousAllowed;

/**
 * Vista de inicio de sesión para personal autorizado (PM-03, PM-13).
 * Solo usuarios con rol ADMIN pueden ver/descargar contactos consentidos e importar archivos.
 */
@Route("login")
@PageTitle("Acceso Autorizado - UMSS")
@AnonymousAllowed
public class LoginView extends VerticalLayout implements BeforeEnterObserver {

    private final LoginForm login = new LoginForm();

    public LoginView() {
        setSizeFull();
        setAlignItems(FlexComponent.Alignment.CENTER);
        setJustifyContentMode(FlexComponent.JustifyContentMode.CENTER);
        getStyle().set("background", "#f1f5f9");

        LoginI18n i18n = LoginI18n.createDefault();
        LoginI18n.Form form = i18n.getForm();
        form.setTitle("Personal Autorizado");
        form.setUsername("Usuario");
        form.setPassword("Contraseña");
        form.setSubmit("Iniciar sesión");
        form.setForgotPassword("");
        i18n.setForm(form);
        i18n.getErrorMessage().setTitle("Credenciales inválidas");
        i18n.getErrorMessage().setMessage("Verifique su usuario y contraseña.");

        login.setI18n(i18n);
        login.setAction("login");
        login.setForgotPasswordButtonVisible(false);

        H1 titulo = new H1("Análisis de Mercado — UMSS");
        titulo.getStyle().set("color", "#003366").set("margin", "0");

        Paragraph desc = new Paragraph(
                "Inicie sesión únicamente si es personal autorizado para acceder a datos de contacto consentidos o importar archivos CSV/Excel.");
        desc.getStyle()
                .set("max-width", "420px")
                .set("text-align", "center")
                .set("color", "#475569")
                .set("font-size", "0.9rem");

        RouterLink volver = new RouterLink("← Volver a la vista pública (anonimizada)", DashboardView.class);
        volver.getStyle().set("color", "#005599").set("font-size", "0.88rem");

        add(titulo, desc, login, volver);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (event.getLocation().getQueryParameters().getParameters().containsKey("error")) {
            login.setError(true);
        }
    }
}
