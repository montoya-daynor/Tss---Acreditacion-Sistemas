package tss.view.componente;

import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.radiobutton.RadioButtonGroup;
import com.vaadin.flow.component.textfield.EmailField;
import com.vaadin.flow.component.textfield.TextField;

// SECCIÓN 5: PRIVACIDAD, CONSENTIMIENTO OPCIONAL Y DATOS DE CONTACTO (PM-03, PM-13)
public class SeccionContacto extends VerticalLayout {

    private final Checkbox autorizaContacto = new Checkbox(
            "Autorizo voluntariamente que la carrera almacene mi correo, teléfono y/o LinkedIn únicamente para fines de seguimiento institucional y red de graduados.");
    private final RadioButtonGroup<String> interesadoRed = new RadioButtonGroup<>();
    private final EmailField email = new EmailField("Email de contacto (opcional)");
    private final TextField telefono = new TextField("Teléfono / WhatsApp (opcional)");
    private final TextField linkedin = new TextField("LinkedIn (opcional)");
    private final FormLayout camposContacto = new FormLayout();

    public SeccionContacto() {
        setPadding(false);
        setSpacing(true);

        Div aviso = new Div();
        aviso.getStyle()
                .set("background", "#f0f9ff")
                .set("border-left", "4px solid #0284c7")
                .set("padding", "0.75rem 1rem")
                .set("border-radius", "0 6px 6px 0")
                .set("width", "100%");

        Span titulo = new Span("Aviso de privacidad y confidencialidad");
        titulo.getStyle().set("font-weight", "700").set("color", "#0369a1").set("display", "block");

        Paragraph texto = new Paragraph(
                "Sus datos de contacto (correo electrónico, teléfono y LinkedIn) son completamente opcionales y se utilizarán únicamente para invitaciones a actividades de seguimiento y red de graduados. " +
                "Puede enviar la encuesta sin marcar la casilla de autorización: en ese caso NO se guardarán sus datos de contacto. " +
                "Las consultas y descargas públicas nunca muestran datos personales y solo el personal autorizado puede consultar contactos consentidos.");
        texto.getStyle().set("margin", "0.25rem 0 0 0").set("font-size", "0.85rem").set("color", "#334155");
        aviso.add(titulo, texto);

        // PM-13: Casilla DESMARCADA por defecto
        autorizaContacto.setValue(false);

        interesadoRed.setLabel("¿Le interesaría formar parte de la red oficial de graduados?");
        interesadoRed.setItems("SI", "NO");

        camposContacto.add(email, telefono, linkedin);
        camposContacto.setEnabled(false);

        autorizaContacto.addValueChangeListener(e -> {
            boolean autorizado = Boolean.TRUE.equals(e.getValue());
            camposContacto.setEnabled(autorizado);
            if (!autorizado) {
                email.clear();
                telefono.clear();
                linkedin.clear();
            }
        });

        add(aviso, interesadoRed, autorizaContacto, camposContacto);
    }

    public boolean isAutorizaContacto() { return Boolean.TRUE.equals(autorizaContacto.getValue()); }
    public Boolean getInteresadoRed() {
        if (interesadoRed.getValue() == null) return null;
        return "SI".equals(interesadoRed.getValue());
    }

    // PM-13: Guardar datos de contacto SOLO si existe permiso explícito
    public String getEmail() {
        if (!isAutorizaContacto()) return null;
        String v = email.getValue();
        return (v == null || v.isBlank()) ? null : v.trim();
    }

    public String getTelefono() {
        if (!isAutorizaContacto()) return null;
        String v = telefono.getValue();
        return (v == null || v.isBlank()) ? null : v.trim();
    }

    public String getLinkedin() {
        if (!isAutorizaContacto()) return null;
        String v = linkedin.getValue();
        return (v == null || v.isBlank()) ? null : v.trim();
    }

    public void limpiar() {
        autorizaContacto.setValue(false);
        interesadoRed.clear();
        email.clear();
        telefono.clear();
        linkedin.clear();
        camposContacto.setEnabled(false);
    }
}
