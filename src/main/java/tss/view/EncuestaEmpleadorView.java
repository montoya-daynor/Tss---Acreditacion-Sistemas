package tss.view;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.radiobutton.RadioButtonGroup;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.Tabs;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.component.upload.receivers.MemoryBuffer;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import tss.entity.RespuestaEmpleador;
import tss.security.SecurityService;
import tss.service.*;
import tss.view.componente.dashboard.DialogoPrevisualizacionImportacion;
import tss.view.componente.dashboard.TablaEmpleadores;

import java.io.ByteArrayInputStream;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

// VISTA ENCUESTA EMPLEADORES — FORMULARIO FORMAL (PM-01, PM-02, PM-04, PM-09) Y CARGA CSV CON PREVISUALIZACIÓN (PM-12, PM-14)
@Route(value = "empleadores", layout = MainLayout.class)
@PageTitle("Encuesta Empleadores - Ingeniería en Sistemas UMSS")
@AnonymousAllowed
public class EncuestaEmpleadorView extends VerticalLayout {

    public EncuestaEmpleadorView(RespuestaEmpleadorService empleadorService,
                                 CsvEmpleadoresImportService importService,
                                 SecurityService securityService,
                                 PrivacidadService privacidadService) {
        setPadding(true);
        setSpacing(true);
        setWidthFull();

        List<RespuestaEmpleador> datos = empleadorService.listarTodos();
        boolean esAdmin = securityService != null && securityService.isAdmin();

        Tab tabRespuestas = new Tab("Empresas registradas (" + datos.size() + ")");
        Tab tabRegistrar = new Tab("Registrar encuesta de empleador");
        Tabs tabs = new Tabs(tabRespuestas, tabRegistrar);
        tabs.setWidthFull();

        VerticalLayout panelRespuestas = construirPanelRespuestas(datos, importService, esAdmin, privacidadService);
        VerticalLayout panelFormulario = construirFormulario(empleadorService, privacidadService);
        panelFormulario.setVisible(false);

        tabs.addSelectedChangeListener(e -> {
            boolean verTabla = e.getSelectedTab() == tabRespuestas;
            panelRespuestas.setVisible(verTabla);
            panelFormulario.setVisible(!verTabla);
        });

        add(
                new H2("Encuesta a Empleadores — Ingeniería en Sistemas UMSS"),
                tabs,
                panelRespuestas,
                panelFormulario
        );
    }

    private VerticalLayout construirPanelRespuestas(List<RespuestaEmpleador> datos,
                                                    CsvEmpleadoresImportService importService,
                                                    boolean esAdmin,
                                                    PrivacidadService privacidadService) {
        VerticalLayout cont = new VerticalLayout();
        cont.setPadding(false);
        cont.setSpacing(true);
        cont.setWidthFull();

        if (esAdmin) {
            HorizontalLayout panelAcciones = new HorizontalLayout();
            panelAcciones.setAlignItems(FlexComponent.Alignment.CENTER);
            panelAcciones.setSpacing(true);

            MemoryBuffer buffer = new MemoryBuffer();
            Upload upload = new Upload(buffer);
            upload.setAcceptedFileTypes(".csv", "text/csv");
            upload.setMaxFileSize(25 * 1024 * 1024);
            upload.setMaxFiles(1);
            upload.setDropAllowed(false);

            Button btnCargar = new Button("⬆ Cargar CSV Empleadores", new Icon(VaadinIcon.UPLOAD));
            btnCargar.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
            upload.setUploadButton(btnCargar);

            upload.addSucceededListener(event -> {
                try {
                    byte[] bytes = buffer.getInputStream().readAllBytes();
                    ImportPreview preview = importService.previsualizar(new ByteArrayInputStream(bytes));
                    new DialogoPrevisualizacionImportacion(event.getFileName(), preview, () -> {
                        var result = importService.importar(new ByteArrayInputStream(bytes));
                        Notification notif = Notification.show(result.getMensaje(),
                                result.isExito() ? 5000 : 7000, Notification.Position.TOP_CENTER);
                        notif.addThemeVariants(result.isExito() ? NotificationVariant.LUMO_SUCCESS : NotificationVariant.LUMO_ERROR);
                        if (result.isExito()) {
                            UI ui = UI.getCurrent();
                            if (ui != null) ui.getPage().reload();
                        }
                    }).open();
                    upload.clearFileList();
                } catch (Exception ex) {
                    Notification notif = Notification.show("Error al importar: " + ex.getMessage(), 5000, Notification.Position.TOP_CENTER);
                    notif.addThemeVariants(NotificationVariant.LUMO_ERROR);
                    upload.clearFileList();
                }
            });

            upload.addFailedListener(event -> {
                Notification notif = Notification.show("Error al subir archivo: " + event.getReason().getMessage(), 4000, Notification.Position.TOP_CENTER);
                notif.addThemeVariants(NotificationVariant.LUMO_ERROR);
                upload.clearFileList();
            });

            panelAcciones.add(upload);
            cont.add(panelAcciones);
        } else {
            Span nota = new Span("Los datos personales de referentes se mantienen ocultos; únicamente se muestra el cargo/área responsable o «Área no informada».");
            nota.getStyle()
                    .set("font-size", "0.85rem")
                    .set("color", "#475569")
                    .set("background", "#f8fafc")
                    .set("padding", "0.6rem 0.9rem")
                    .set("border-radius", "6px")
                    .set("border", "1px solid #e2e8f0");
            cont.add(nota);
        }

        cont.add(
                new H3("Respuestas Recibidas (" + datos.size() + ")"),
                new TablaEmpleadores(datos, privacidadService)
        );
        return cont;
    }

    private VerticalLayout construirFormulario(RespuestaEmpleadorService service, PrivacidadService privacidadService) {
        VerticalLayout cont = new VerticalLayout();
        cont.setPadding(false);
        cont.setSpacing(true);
        cont.setMaxWidth("920px");
        cont.setWidthFull();

        Div aviso = new Div(new Span("PM-02: En el campo de referente indique solo el cargo o área (ej. «Recursos Humanos»). NO ingrese nombre, correo ni teléfono personal."));
        aviso.getStyle()
                .set("background", "#f0f9ff")
                .set("border-left", "4px solid #0284c7")
                .set("padding", "0.7rem 1rem")
                .set("font-size", "0.85rem")
                .set("color", "#0c4a6e")
                .set("width", "100%");

        TextField codigoEmpresa = new TextField("Código de empresa (ej. EMP-054)");
        codigoEmpresa.setHelperText("Mismo código usado en la planilla e informe.");
        TextField nombreOrg = new TextField("Nombre / Razón social *");
        nombreOrg.setRequiredIndicatorVisible(true);
        TextField nit = new TextField("NIT (opcional)");
        TextField ubicacion = new TextField("Ubicación / Ciudad");
        TextField dominioWeb = new TextField("Página web / Dominio oficial");
        TextField areaReferente = new TextField("Área o cargo referente (sin datos personales)");
        areaReferente.setPlaceholder("Ej. Recursos Humanos");
        ComboBox<String> estadoEncuesta = new ComboBox<>("Estado de la encuesta");
        estadoEncuesta.setItems(EncuestaCatalogos.ESTADOS_ENCUESTA_EMPLEADOR);
        estadoEncuesta.setValue("Respondida");
        TextField numeroAnexo = new TextField("Número de anexo de respaldo");
        numeroAnexo.setPlaceholder("Ej. Anexo 2");

        ComboBox<String> tipoOrg = new ComboBox<>("Tipo de organización");
        tipoOrg.setItems("Público", "Privado", "Mixto", "ONG");
        ComboBox<String> tamanoOrg = new ComboBox<>("Tamaño");
        tamanoOrg.setItems("Micro", "Pequeña", "Mediana", "Grande");
        TextField rubro = new TextField("Rubro principal");

        RadioButtonGroup<String> lkConfianza = new RadioButtonGroup<>("Confianza en la UMSS como formadora (1 a 4)");
        lkConfianza.setItems(EncuestaCatalogos.ESCALA_LIKERT_4_TEXTOS);
        RadioButtonGroup<String> lkCompetencias = new RadioButtonGroup<>("Competencias laborales de titulados (1 a 4)");
        lkCompetencias.setItems(EncuestaCatalogos.ESCALA_LIKERT_4_TEXTOS);
        RadioButtonGroup<String> lkValores = new RadioButtonGroup<>("Valores y ética profesional (1 a 4)");
        lkValores.setItems(EncuestaCatalogos.ESCALA_LIKERT_4_TEXTOS);

        TextArea areasEmergentes = new TextArea("Áreas emergentes requeridas (sin datos personales)");
        areasEmergentes.setWidthFull();

        FormLayout form = new FormLayout(codigoEmpresa, nombreOrg, nit, ubicacion, dominioWeb,
                areaReferente, estadoEncuesta, numeroAnexo, tipoOrg, tamanoOrg, rubro);

        Button btnGuardar = new Button("Guardar registro de empresa", new Icon(VaadinIcon.CHECK_CIRCLE));
        btnGuardar.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        btnGuardar.addClickListener(e -> {
            if (nombreOrg.getValue() == null || nombreOrg.getValue().isBlank()) {
                nombreOrg.setErrorMessage("El nombre de la organización es obligatorio.");
                nombreOrg.setInvalid(true);
                return;
            }
            nombreOrg.setInvalid(false);

            RespuestaEmpleador r = new RespuestaEmpleador();
            String cod = codigoEmpresa.getValue() != null && !codigoEmpresa.getValue().isBlank()
                    ? codigoEmpresa.getValue().trim()
                    : "EMP-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
            r.setCodigoEmpresa(cod);
            r.setNombreOrganizacion(nombreOrg.getValue().trim());
            r.setNit(blankToNull(nit.getValue()));
            r.setUbicacion(blankToNull(ubicacion.getValue()));
            r.setDominioWeb(blankToNull(dominioWeb.getValue()));
            // PM-02: Sanitizar referente para impedir publicación de datos personales
            r.setAreaReferente(privacidadService.sanitizarAreaReferente(areaReferente.getValue()));
            r.setEstadoEncuesta(estadoEncuesta.getValue() != null ? estadoEncuesta.getValue() : "Respondida");
            r.setNumeroAnexo(blankToNull(numeroAnexo.getValue()));
            r.setTipoOrganizacion(tipoOrg.getValue());
            r.setTamanoOrganizacion(tamanoOrg.getValue());
            r.setRubro(blankToNull(rubro.getValue()));
            r.setAreasEmergentes(privacidadService.sanitizarTexto(blankToNull(areasEmergentes.getValue())));
            r.setLkConfianzaFormadora(EncuestaCatalogos.likertEtiquetaDesdeEntrada(lkConfianza.getValue()));
            r.setLkCompetenciasLaborales(EncuestaCatalogos.likertEtiquetaDesdeEntrada(lkCompetencias.getValue()));
            r.setLkValoresEtica(EncuestaCatalogos.likertEtiquetaDesdeEntrada(lkValores.getValue()));
            r.setFechaRespuesta(LocalDateTime.now());

            try {
                service.guardar(r);
                Notification ok = Notification.show("Organización registrada con código " + cod + ".", 4000, Notification.Position.TOP_CENTER);
                ok.addThemeVariants(NotificationVariant.LUMO_SUCCESS);
                UI ui = UI.getCurrent();
                if (ui != null) ui.getPage().reload();
            } catch (Exception ex) {
                Notification err = Notification.show("No se pudo guardar (verifique que el código de empresa no esté duplicado): " + ex.getMessage(),
                        6000, Notification.Position.TOP_CENTER);
                err.addThemeVariants(NotificationVariant.LUMO_ERROR);
            }
        });

        cont.add(aviso, form, lkConfianza, lkCompetencias, lkValores, areasEmergentes, btnGuardar);
        return cont;
    }

    private String blankToNull(String v) {
        return (v == null || v.isBlank()) ? null : v.trim();
    }
}
