package tss.view;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.Tabs;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.component.upload.receivers.MemoryBuffer;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import tss.entity.RespuestaEmprendedor;
import tss.entity.RespuestaTitulado;
import tss.security.SecurityService;
import tss.service.*;
import tss.view.componente.*;
import tss.view.componente.dashboard.DialogoPrevisualizacionImportacion;
import tss.view.componente.dashboard.TablaRespuestas;

import java.io.ByteArrayInputStream;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Route(value = "", layout = MainLayout.class)
@PageTitle("Encuesta Titulados - Ingeniería en Sistemas UMSS")
@AnonymousAllowed
public class EncuestaTituladoView extends VerticalLayout {

    public EncuestaTituladoView(RespuestaTituladoService service,
                                CsvTituladosImportService csvImportService,
                                ExcelTituladosImportService excelImportService,
                                SecurityService securityService,
                                PrivacidadService privacidadService) {
        setPadding(true);
        setSpacing(true);
        setWidthFull();

        List<RespuestaTitulado> datos = service.listarTodos();
        boolean esAdmin = securityService != null && securityService.isAdmin();

        Tab tabFormulario = new Tab("Responder encuesta en línea");
        Tab tabRespuestas = new Tab("Respuestas registradas (" + datos.size() + ")");
        Tabs tabs = new Tabs(tabFormulario, tabRespuestas);
        tabs.setWidthFull();

        VerticalLayout panelFormulario = construirFormulario(service);
        VerticalLayout panelRespuestas = new VerticalLayout();
        panelRespuestas.setPadding(false);
        panelRespuestas.setSpacing(true);
        panelRespuestas.setWidthFull();
        panelRespuestas.setVisible(false);

        final boolean[] respuestasCargadas = {false};

        tabs.addSelectedChangeListener(e -> {
            boolean verForm = e.getSelectedTab() == tabFormulario;
            if (!verForm && !respuestasCargadas[0]) {
                respuestasCargadas[0] = true;
                panelRespuestas.add(construirPanelRespuestas(datos, csvImportService, excelImportService, esAdmin, privacidadService));
            }
            panelFormulario.setVisible(verForm);
            panelRespuestas.setVisible(!verForm);
            AnimacionUI.animarEntrada(verForm ? panelFormulario : panelRespuestas);
        });

        add(
                new H2("Encuesta a Titulados — Ingeniería en Sistemas UMSS"),
                tabs,
                panelFormulario,
                panelRespuestas
        );
    }

    private VerticalLayout construirFormulario(RespuestaTituladoService service) {
        VerticalLayout cont = new VerticalLayout();
        cont.setPadding(false);
        cont.setSpacing(true);
        cont.setMaxWidth("980px");
        cont.setWidthFull();

        SeccionDatosGenerales secGeneral = new SeccionDatosGenerales();
        SeccionFormacion secFormacion = new SeccionFormacion();
        SeccionIntereses secIntereses = new SeccionIntereses();
        SeccionLaboral secLaboral = new SeccionLaboral();
        SeccionCurricular secCurricular = new SeccionCurricular();
        SeccionContacto secContacto = new SeccionContacto();

        Button btnEnviar = new Button("Enviar encuesta", new Icon(VaadinIcon.CHECK_CIRCLE));
        btnEnviar.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_LARGE);

        Button btnLimpiar = new Button("Limpiar formulario", e -> {
            secGeneral.limpiar();
            secFormacion.limpiar();
            secIntereses.limpiar();
            secLaboral.limpiar();
            secCurricular.limpiar();
            secContacto.limpiar();
        });

        btnEnviar.addClickListener(e -> {
            boolean okGeneral = secGeneral.validar();
            boolean okForm = secFormacion.validar();
            boolean okInt = secIntereses.validar();
            boolean okLab = secLaboral.validar();

            if (!okGeneral || !okForm || !okInt || !okLab) {
                Notification n = Notification.show(
                        "Revise los campos obligatorios o inválidos marcados en rojo antes de enviar.",
                        5000, Notification.Position.TOP_CENTER);
                n.addThemeVariants(NotificationVariant.LUMO_ERROR);
                return;
            }

            RespuestaTitulado r = new RespuestaTitulado();
            r.setCodigoRespuesta("WEB-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
            r.setHoraInicio(LocalDateTime.now());
            r.setHoraFin(LocalDateTime.now());
            r.setCorreoRegistro("anonymous");

            // Datos generales
            r.setRangoEdad(secGeneral.getEdad());
            r.setGenero(secGeneral.getGenero());

            // Formación complementaria cursada (PM-07, PM-08)
            Boolean realizo = secFormacion.getRealizoPosgrado();
            r.setTieneFormacionComplementaria(realizo == null ? null : (realizo ? "SI" : "NO"));
            r.setNivelProgramaCursado(secFormacion.getNivelPosgrado());
            r.setInstitucionCursada(secFormacion.getInstitucionPosgrado());
            r.setFinanciamientoPrograma(secFormacion.getFinanciamientoPosgrado());
            r.setFinanciamientoResto(secFormacion.getFinanciamientoResto());
            r.setNombrePrograma(secFormacion.getNombrePrograma());

            // Intereses futuros de posgrado (PM-07, PM-08, PM-09)
            Boolean interesado = secIntereses.getInteresadoPosgrado();
            r.setInteresPosgrado(interesado == null ? null : (interesado ? "SI" : "NO"));
            r.setNivelPosgradoInteres(secIntereses.getNivelPosgradoInteres());
            r.setAreaInteresPosgrado(secIntereses.getAreaInteresPosgrado());
            r.setInstitucionPreferida(secIntereses.getInstitucionInteresPosgrado());
            r.setFinanciamientoFuturo(secIntereses.getFinanciamientoFuturo());
            r.setFinanciamientoFuturoResto(secIntereses.getFinanciamientoFuturoResto());
            r.setOpinionPosgradoFcyt(secIntereses.getOpinionPosgradoFcyt());

            // Trayectoria laboral y ramificación (PM-06, PM-11)
            r.setAnioEgreso(secLaboral.getAnioEgreso());
            Double aniosProf = secLaboral.getAniosVidaProfesionalDecimal();
            Double aniosDesemp = secLaboral.getAniosDesempleadoDecimal();
            r.setAniosVidaProfesional(aniosProf);
            r.setMesesVidaProfesional(aniosProf != null ? (int) Math.round(aniosProf * 12) : null);
            r.setAniosDesempleo(aniosDesemp);
            r.setMesesDesempleo(aniosDesemp != null ? (int) Math.round(aniosDesemp * 12) : null);
            r.setSituacionLaboral(secLaboral.getSituacionLaboral());

            // Solo guardar campos aplicables a la última situación laboral elegida (PM-11)
            r.setEmpresa(secLaboral.getEmpresa());
            r.setRubro(secLaboral.getRubro());
            r.setRubroOtro(secLaboral.getRubroOtro());
            r.setOcupacion(secLaboral.getOcupacion());
            r.setCargo(secLaboral.getOcupacion());
            r.setSector(secLaboral.getSector());
            r.setDepartamento(secLaboral.getDepartamento());
            r.setAreaOrganizacion(secLaboral.getAreaOrganizacion());
            r.setPertinenciaLabores(secLaboral.getPertinenciaLabores());
            r.setAntiguedadTrabajoActual(secLaboral.getAntiguedadTrabajoActual());
            r.setMedioObtencionTrabajo(secLaboral.getMedioObtencionTrabajo());
            r.setRangoRemuneracion(secLaboral.getRangoRemuneracion());
            r.setEsPrimerEmpleo(secLaboral.getPrimerEmpleoTexto());
            r.setTiempoPrimerEmpleo(secLaboral.getTiempoPrimerEmpleo());
            r.setCantidadEmpleos(secLaboral.getCantidadEmpleos());

            if (secLaboral.esEmprendedor()) {
                r.setOrigenEmprendimiento(secLaboral.getOrigenEmprendimiento());
                r.setTipoEntregable(secLaboral.getTipoEntregable());
                r.setFinanciamientoNegocio(secLaboral.getFinanciamientoNegocio());
                r.setSatisfaccionNegocio(secLaboral.getSatisfaccionNegocio());
                r.setImportanciaFormacionNegocio(secLaboral.getImportanciaFormacionNegocio());

                RespuestaEmprendedor emp = new RespuestaEmprendedor();
                emp.setOrigenEmprendimiento(secLaboral.getOrigenEmprendimiento());
                emp.setTipoEntregable(secLaboral.getTipoEntregable());
                emp.setFinanciamientoExterno(secLaboral.getFinanciamientoNegocio());
                emp.setSatisfaccionNegocio(secLaboral.getSatisfaccionNegocio());
                emp.setImportanciaFormacion(secLaboral.getImportanciaFormacionNegocio());
                r.setEmprendedor(emp);
            } else {
                r.setOrigenEmprendimiento(null);
                r.setTipoEntregable(null);
                r.setFinanciamientoNegocio(null);
                r.setSatisfaccionNegocio(null);
                r.setImportanciaFormacionNegocio(null);
                r.setEmprendedor(null);
            }

            r.setRazonNoTrabaja(secLaboral.getRazonNoTrabaja());
            r.setTrabajoPrevio(secLaboral.getTrabajoPrevio());

            // Evaluación curricular (PM-09)
            r.setSatisfaccionFormacion(secCurricular.getSatisfaccionFormacion());
            r.setConcordanciaFormacion(secCurricular.getConcordanciaMercado());
            r.setAspectosUtiles(secCurricular.getAspectosUtiles());
            r.setAspectosMejorar(secCurricular.getAspectosMejorar());
            r.setAsignaturasUtiles(secCurricular.getAsignaturasUtiles());
            r.setAsignaturasInutiles(secCurricular.getAsignaturasInutiles());
            r.setAsignaturaVentajaOtra(secCurricular.getAsignaturaVentajaOtra() != null
                    ? secCurricular.getAsignaturaVentajaOtra()
                    : secCurricular.getComentarioAdicional());
            r.setAsignaturaPocoUtilOtra(secCurricular.getAsignaturaPocoUtilOtra());

            // Privacidad y consentimiento (PM-13)
            Boolean intRed = secContacto.getInteresadoRed();
            r.setInteresRedContactos(intRed == null ? null : (intRed ? "SI" : "NO"));
            boolean autorizado = secContacto.isAutorizaContacto();
            r.setAutorizaContacto(autorizado);
            r.setEmailContacto(autorizado ? secContacto.getEmail() : null);
            r.setTelefonoContacto(autorizado ? secContacto.getTelefono() : null);
            r.setLinkedin(autorizado ? secContacto.getLinkedin() : null);

            RespuestaTitulado guardado = service.guardar(r);

            Notification ok = Notification.show(
                    "¡Gracias! Su respuesta fue registrada con código " + guardado.getCodigoRespuestaEfectivo() + ".",
                    5000, Notification.Position.TOP_CENTER);
            ok.addThemeVariants(NotificationVariant.LUMO_SUCCESS);

            UI ui = UI.getCurrent();
            if (ui != null) ui.getPage().reload();
        });

        HorizontalLayout acciones = new HorizontalLayout(btnEnviar, btnLimpiar);
        acciones.setAlignItems(FlexComponent.Alignment.CENTER);
        acciones.setSpacing(true);

        cont.add(
                tarjetaSeccion("1. Datos generales", secGeneral),
                tarjetaSeccion("2. Formación complementaria y posgrado cursado", secFormacion),
                tarjetaSeccion("3. Interés en futuros estudios de posgrado", secIntereses),
                tarjetaSeccion("4. Trayectoria y situación laboral", secLaboral),
                tarjetaSeccion("5. Evaluación curricular (Escala Likert 1–4)", secCurricular),
                tarjetaSeccion("6. Privacidad, consentimiento y contacto opcional", secContacto),
                acciones
        );
        return cont;
    }

    private VerticalLayout construirPanelRespuestas(List<RespuestaTitulado> datos,
                                                    CsvTituladosImportService csvImportService,
                                                    ExcelTituladosImportService excelImportService,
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
            upload.setAcceptedFileTypes(".csv", "text/csv", ".xlsx",
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            upload.setMaxFileSize(25 * 1024 * 1024);
            upload.setMaxFiles(1);
            upload.setDropAllowed(false);

            Button btnCargar = new Button("⬆ Cargar Excel / CSV Titulados", new Icon(VaadinIcon.UPLOAD));
            btnCargar.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
            upload.setUploadButton(btnCargar);

            upload.addSucceededListener(event -> {
                try {
                    byte[] bytes = buffer.getInputStream().readAllBytes();
                    boolean esExcel = event.getFileName().toLowerCase().endsWith(".xlsx");
                    if (esExcel) {
                        var result = excelImportService.importar(new ByteArrayInputStream(bytes));
                        mostrarResultado(result.isExito(), result.getMensaje(), upload);
                    } else {
                        // PM-14: Previsualizar columnas, válidas, rechazadas, vacías y duplicadas ANTES de guardar
                        ImportPreview preview = csvImportService.previsualizar(new ByteArrayInputStream(bytes));
                        new DialogoPrevisualizacionImportacion(event.getFileName(), preview, () -> {
                            var result = csvImportService.importar(new ByteArrayInputStream(bytes));
                            mostrarResultado(result.isExito(), result.getMensaje(), upload);
                        }).open();
                        upload.clearFileList();
                    }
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
            Span nota = new Span("Vista pública anonimizada: los datos de contacto están ocultos y la importación masiva está restringida al personal autorizado.");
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
                new TablaRespuestas(datos, esAdmin, privacidadService)
        );
        return cont;
    }

    private void mostrarResultado(boolean exito, String mensaje, Upload upload) {
        Notification notif = Notification.show(mensaje, exito ? 5000 : 7000, Notification.Position.TOP_CENTER);
        notif.addThemeVariants(exito ? NotificationVariant.LUMO_SUCCESS : NotificationVariant.LUMO_ERROR);
        if (exito) {
            UI ui = UI.getCurrent();
            if (ui != null) ui.getPage().reload();
        } else {
            upload.clearFileList();
        }
    }

    private Div tarjetaSeccion(String titulo, com.vaadin.flow.component.Component contenido) {
        Div card = new Div();
        card.getStyle()
                .set("background", "#ffffff")
                .set("border", "1px solid #e2e8f0")
                .set("border-top", "3px solid #003366")
                .set("border-radius", "8px")
                .set("padding", "1.25rem")
                .set("width", "100%")
                .set("box-shadow", "0 1px 3px rgba(0,0,0,0.05)");
        H3 h = new H3(titulo);
        h.getStyle().set("margin", "0 0 0.75rem 0").set("color", "#003366").set("font-size", "1.05rem");
        card.add(h, contenido);
        return card;
    }
}
