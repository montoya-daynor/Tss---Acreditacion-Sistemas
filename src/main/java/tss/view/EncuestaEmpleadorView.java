package tss.view;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.CheckboxGroup;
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
import tss.entity.RespuestaEmpleadorCargo;
import tss.security.SecurityService;
import tss.service.*;
import tss.view.componente.dashboard.DialogoPrevisualizacionImportacion;
import tss.view.componente.dashboard.TablaEmpleadores;

import java.io.ByteArrayInputStream;
import java.time.LocalDateTime;
import java.util.*;

// VISTA ENCUESTA EMPLEADORES — CUESTIONARIO COMPLETO DEL ANEXO (PREGUNTAS 1-12 + 10 CRITERIOS LIKERT) Y CARGA CSV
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
        VerticalLayout panelFormulario = new VerticalLayout();
        panelFormulario.setPadding(false);
        panelFormulario.setSpacing(true);
        panelFormulario.setWidthFull();
        panelFormulario.setVisible(false);

        final boolean[] formCargado = {false};

        tabs.addSelectedChangeListener(e -> {
            boolean verTabla = e.getSelectedTab() == tabRespuestas;
            if (!verTabla && !formCargado[0]) {
                formCargado[0] = true;
                panelFormulario.add(construirFormulario(empleadorService, privacidadService));
            }
            panelRespuestas.setVisible(verTabla);
            panelFormulario.setVisible(!verTabla);
            AnimacionUI.animarEntrada(verTabla ? panelRespuestas : panelFormulario);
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
        cont.setMaxWidth("960px");
        cont.setWidthFull();

        Div aviso = new Div(new Span("PM-02: En el campo de referente indique solo el cargo o área (ej. «Recursos Humanos»). NO ingrese nombre, correo ni teléfono personal."));
        aviso.getStyle()
                .set("background", "#f0f9ff")
                .set("border-left", "4px solid #0284c7")
                .set("padding", "0.7rem 1rem")
                .set("font-size", "0.85rem")
                .set("color", "#0c4a6e")
                .set("width", "100%");

        // ─── 1. Identificación y perfil de la organización (Preguntas 1-4 + PM-01/02/04) ───
        TextField codigoEmpresa = new TextField("Código de empresa (ej. EMP-054)");
        codigoEmpresa.setHelperText("Mismo código usado en la planilla e informe.");
        TextField nombreOrg = new TextField("1) Nombre de la Empresa o Institución *");
        nombreOrg.setRequiredIndicatorVisible(true);
        TextField nit = new TextField("NIT (dato verificable)");
        TextField ubicacion = new TextField("Ubicación / Ciudad");
        TextField dominioWeb = new TextField("Página web / Dominio oficial");
        TextField areaReferente = new TextField("Área o cargo referente (sin datos personales)");
        areaReferente.setPlaceholder("Ej. Recursos Humanos");
        ComboBox<String> estadoEncuesta = new ComboBox<>("Estado de la encuesta");
        estadoEncuesta.setItems(EncuestaCatalogos.ESTADOS_ENCUESTA_EMPLEADOR);
        estadoEncuesta.setValue("Respondida");
        TextField numeroAnexo = new TextField("Número de anexo de respaldo");
        numeroAnexo.setPlaceholder("Ej. Anexo 2");

        ComboBox<String> tipoOrg = new ComboBox<>("2) Tipo de organización *");
        tipoOrg.setItems("Público", "Privado", "Mixto", "ONG");
        tipoOrg.setRequiredIndicatorVisible(true);

        ComboBox<String> tamanoOrg = new ComboBox<>("3) Tamaño de la organización *");
        tamanoOrg.setItems("Grande", "Mediana", "Pequeña", "Micro");
        tamanoOrg.setHelperText("Grande: ≥100 | Mediana: 31-99 | Pequeña: 11-30 | Micro: ≤10");
        tamanoOrg.setRequiredIndicatorVisible(true);

        ComboBox<String> rubro = new ComboBox<>("4) Rubro o sector principal *");
        rubro.setItems(EncuestaCatalogos.RUBROS_EMPLEADOR);
        rubro.setRequiredIndicatorVisible(true);

        FormLayout formOrg = new FormLayout(codigoEmpresa, nombreOrg, nit, ubicacion, dominioWeb,
                areaReferente, estadoEncuesta, numeroAnexo, tipoOrg, tamanoOrg, rubro);

        // ─── 2. Empleabilidad y requerimientos técnicos (Preguntas 5-12) ───
        RadioButtonGroup<String> contrato5Anios = new RadioButtonGroup<>();
        contrato5Anios.setLabel("5) ¿La organización ha contratado Ingenieros de Sistemas en los últimos 5 años? *");
        contrato5Anios.setItems("SI", "NO");
        contrato5Anios.setRequiredIndicatorVisible(true);

        ComboBox<String> previsionContratacion = new ComboBox<>("6) Posibilidad de incorporar Ingenieros de Sistemas en los próximos años *");
        previsionContratacion.setItems(EncuestaCatalogos.PREVISIONES_CONTRATACION);
        previsionContratacion.setRequiredIndicatorVisible(true);

        ComboBox<String> nivelFormacionExigido = new ComboBox<>("7) Nivel de formación académica o actualización que demanda *");
        nivelFormacionExigido.setItems(EncuestaCatalogos.NIVELES_FORMACION_EMPLEADOR);
        nivelFormacionExigido.setRequiredIndicatorVisible(true);

        ComboBox<String> medioConvocatoria = new ComboBox<>("8) ¿A través de qué medio convoca a profesionales?");
        medioConvocatoria.setItems(EncuestaCatalogos.MEDIOS_CONVOCATORIA_EMPLEADOR);

        FormLayout formEmpleabilidad = new FormLayout(previsionContratacion, nivelFormacionExigido, medioConvocatoria);

        CheckboxGroup<String> cargosGroup = new CheckboxGroup<>();
        cargosGroup.setLabel("9) ¿Qué tipo de cargos desempeñan los titulados en su organización? (Selección múltiple) *");
        cargosGroup.setItems(EncuestaCatalogos.CARGOS_EMPLEADOR);
        TextField otroCargo = new TextField("Otro cargo (opcional)");

        TextArea areasEmergentes = new TextArea("10) Nuevas áreas de conocimiento, tecnologías o tendencias emergentes importantes *");
        areasEmergentes.setWidthFull();
        areasEmergentes.setRequiredIndicatorVisible(true);

        TextArea herramientasRequeridas = new TextArea("11) Nuevas herramientas tecnológicas (software, plataformas o entornos) que debería manejar *");
        herramientasRequeridas.setWidthFull();
        herramientasRequeridas.setRequiredIndicatorVisible(true);

        TextArea habilidadesRequeridas = new TextArea("12) Habilidades, competencias y destrezas fundamentales para su organización *");
        habilidadesRequeridas.setWidthFull();
        habilidadesRequeridas.setRequiredIndicatorVisible(true);

        // ─── 3. Formación y Perfil Profesional (10 criterios Likert sin preselección) ───
        List<String> escalaEmpleador = List.of(
                "Totalmente desacuerdo",
                "Parcialmente de acuerdo",
                "Totalmente de acuerdo",
                "No sabe"
        );

        RadioButtonGroup<String> lkConfianza = crearLikertEmpleador(
                "La Carrera de Ingeniería de Sistemas de la UMSS brinda confianza a nuestra organización como formadora de profesionales del área tecnológica.", escalaEmpleador);
        RadioButtonGroup<String> lkTitulo = crearLikertEmpleador(
                "Considero que el título profesional otorgado por la Carrera es consistente con el nivel de formación y las competencias demostradas por sus titulados.", escalaEmpleador);
        RadioButtonGroup<String> lkAutoridades = crearLikertEmpleador(
                "Las autoridades de la Carrera consultan regularmente nuestra opinión como empleadores respecto al perfil profesional y competencias requeridas.", escalaEmpleador);
        RadioButtonGroup<String> lkConocePerfil = crearLikertEmpleador(
                "Conozco el perfil profesional y las competencias de egreso declaradas por la Carrera de Ingeniería de Sistemas.", escalaEmpleador);
        RadioButtonGroup<String> lkCoherente = crearLikertEmpleador(
                "El perfil profesional declarado por la Carrera es coherente con el desempeño laboral demostrado por sus titulados.", escalaEmpleador);
        RadioButtonGroup<String> lkDestacado = crearLikertEmpleador(
                "La formación proporcionada por la Carrera permite a sus titulados alcanzar un desempeño destacado tanto en el ámbito profesional como integral.", escalaEmpleador);
        RadioButtonGroup<String> lkIncorpora = crearLikertEmpleador(
                "La Carrera considera nuestra opinión como empleadores e incorpora las necesidades del sector laboral en prácticas, pasantías y modalidades de titulación.", escalaEmpleador);
        RadioButtonGroup<String> lkCompetencias = crearLikertEmpleador(
                "El desempeño profesional de los titulados evidencia competencias laborales (comunicación efectiva, análisis, pensamiento crítico, trabajo en equipo, manejo de TI).", escalaEmpleador);
        RadioButtonGroup<String> lkValores = crearLikertEmpleador(
                "Los profesionales titulados demuestran valores y actitudes relacionados con la ética profesional, responsabilidad social, inclusión y respeto.", escalaEmpleador);
        RadioButtonGroup<String> lkRetro = crearLikertEmpleador(
                "He participado en procesos de recopilación de información, evaluación o retroalimentación relacionados con el desempeño laboral de los titulados.", escalaEmpleador);

        Button btnGuardar = new Button("Guardar registro de empresa", new Icon(VaadinIcon.CHECK_CIRCLE));
        btnGuardar.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_LARGE);
        btnGuardar.addClickListener(e -> {
            boolean valido = true;
            if (nombreOrg.getValue() == null || nombreOrg.getValue().isBlank()) {
                nombreOrg.setErrorMessage("El nombre de la organización es obligatorio.");
                nombreOrg.setInvalid(true);
                valido = false;
            } else {
                nombreOrg.setInvalid(false);
            }
            if (tipoOrg.getValue() == null) {
                tipoOrg.setInvalid(true);
                valido = false;
            } else {
                tipoOrg.setInvalid(false);
            }
            if (tamanoOrg.getValue() == null) {
                tamanoOrg.setInvalid(true);
                valido = false;
            } else {
                tamanoOrg.setInvalid(false);
            }
            if (rubro.getValue() == null) {
                rubro.setInvalid(true);
                valido = false;
            } else {
                rubro.setInvalid(false);
            }
            if (contrato5Anios.getValue() == null) {
                contrato5Anios.setInvalid(true);
                valido = false;
            } else {
                contrato5Anios.setInvalid(false);
            }
            if (!valido) {
                Notification err = Notification.show("Complete los campos obligatorios marcados con *.", 4000, Notification.Position.TOP_CENTER);
                err.addThemeVariants(NotificationVariant.LUMO_ERROR);
                return;
            }

            RespuestaEmpleador r = new RespuestaEmpleador();
            String cod = codigoEmpresa.getValue() != null && !codigoEmpresa.getValue().isBlank()
                    ? codigoEmpresa.getValue().trim()
                    : "EMP-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
            r.setCodigoEmpresa(cod);
            r.setNombreOrganizacion(nombreOrg.getValue().trim());
            r.setNit(blankToNull(nit.getValue()));
            r.setUbicacion(blankToNull(ubicacion.getValue()));
            r.setDominioWeb(blankToNull(dominioWeb.getValue()));
            r.setAreaReferente(privacidadService.sanitizarAreaReferente(areaReferente.getValue()));
            r.setEstadoEncuesta(estadoEncuesta.getValue() != null ? estadoEncuesta.getValue() : "Respondida");
            r.setNumeroAnexo(blankToNull(numeroAnexo.getValue()));
            r.setTipoOrganizacion(tipoOrg.getValue());
            r.setTamanoOrganizacion(tamanoOrg.getValue());
            r.setRubro(rubro.getValue());

            r.setContratoIngenieros5Anios(contrato5Anios.getValue());
            r.setPrevisionContratacion(previsionContratacion.getValue());
            r.setNivelFormacionExigido(nivelFormacionExigido.getValue());
            r.setMedioConvocatoria(medioConvocatoria.getValue());

            Set<String> selCargos = cargosGroup.getSelectedItems();
            String joined = String.join(";", selCargos).toLowerCase();
            r.setCargoApoyo(joined.contains("apoyo") ? "SI" : "NO");
            r.setCargoTecnico(joined.contains("técnico") ? "SI" : "NO");
            r.setCargoAnalista(joined.contains("analista") ? "SI" : "NO");
            r.setCargoEspecialista(joined.contains("especialista") ? "SI" : "NO");
            r.setCargoSupervisor(joined.contains("supervisor") ? "SI" : "NO");
            r.setCargoJefatura(joined.contains("jefatura") ? "SI" : "NO");
            r.setCargoConsultor(joined.contains("consultor") ? "SI" : "NO");
            r.setCargoDocente(joined.contains("docente") ? "SI" : "NO");

            List<RespuestaEmpleadorCargo> cargosRel = new ArrayList<>();
            for (String c : selCargos) {
                RespuestaEmpleadorCargo rc = new RespuestaEmpleadorCargo();
                rc.setCargo(c);
                rc.setRespuestaEmpleador(r);
                cargosRel.add(rc);
            }
            if (otroCargo.getValue() != null && !otroCargo.getValue().isBlank()) {
                RespuestaEmpleadorCargo rc = new RespuestaEmpleadorCargo();
                rc.setCargo(otroCargo.getValue().trim());
                rc.setRespuestaEmpleador(r);
                cargosRel.add(rc);
            }
            r.setCargos(cargosRel);

            r.setAreasEmergentes(privacidadService.sanitizarTexto(blankToNull(areasEmergentes.getValue())));
            r.setHerramientasRequeridas(privacidadService.sanitizarTexto(blankToNull(herramientasRequeridas.getValue())));
            r.setHabilidadesRequeridas(privacidadService.sanitizarTexto(blankToNull(habilidadesRequeridas.getValue())));

            r.setLkConfianzaFormadora(lkConfianza.getValue());
            r.setLkTituloConsistente(lkTitulo.getValue());
            r.setLkAutoridadesConsultan(lkAutoridades.getValue());
            r.setLkConocePerfilEgreso(lkConocePerfil.getValue());
            r.setLkPerfilCoherenteDesempeno(lkCoherente.getValue());
            r.setLkFormacionDesempenoDestacado(lkDestacado.getValue());
            r.setLkCarreraIncorporaOpinion(lkIncorpora.getValue());
            r.setLkCompetenciasLaborales(lkCompetencias.getValue());
            r.setLkValoresEtica(lkValores.getValue());
            r.setLkParticipoRetroalimentacion(lkRetro.getValue());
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

        cont.add(
                aviso,
                tarjeta("1. Identificación y datos de la organización", formOrg),
                tarjeta("2. Empleabilidad y requerimientos técnicos",
                        contrato5Anios, formEmpleabilidad, cargosGroup, otroCargo,
                        areasEmergentes, herramientasRequeridas, habilidadesRequeridas),
                tarjeta("3. Formación y perfil profesional (Valoración Likert)",
                        lkConfianza, lkTitulo, lkAutoridades, lkConocePerfil, lkCoherente,
                        lkDestacado, lkIncorpora, lkCompetencias, lkValores, lkRetro),
                btnGuardar
        );
        return cont;
    }

    private RadioButtonGroup<String> crearLikertEmpleador(String label, List<String> opciones) {
        RadioButtonGroup<String> r = new RadioButtonGroup<>(label);
        r.setItems(opciones);
        r.setWidthFull();
        return r;
    }

    private Div tarjeta(String titulo, com.vaadin.flow.component.Component... componentes) {
        Div card = new Div();
        card.getStyle()
                .set("background", "#ffffff")
                .set("border", "1px solid #e2e8f0")
                .set("border-top", "3px solid #003366")
                .set("border-radius", "8px")
                .set("padding", "1.25rem")
                .set("width", "100%")
                .set("display", "flex")
                .set("flex-direction", "column")
                .set("gap", "0.75rem");
        H3 h = new H3(titulo);
        h.getStyle().set("margin", "0").set("color", "#003366").set("font-size", "1.05rem");
        card.add(h);
        card.add(componentes);
        return card;
    }

    private String blankToNull(String v) {
        return (v == null || v.isBlank()) ? null : v.trim();
    }
}
