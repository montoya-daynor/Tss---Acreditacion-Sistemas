package tss.view.componente.dashboard;

import com.vaadin.flow.component.grid.Grid;
import tss.entity.RespuestaTitulado;
import tss.service.EncuestaCatalogos;
import tss.service.PrivacidadService;

import java.util.List;

/**
 * Tabla de respuestas de titulados con control de privacidad (PM-03, PM-06, PM-07, PM-08, PM-09, PM-12, PM-13).
 * - En vista pública (mostrarContactosAutorizados = false): NO expone nombre, correoRegistro,
 *   emailContacto, telefonoContacto ni linkedin, y sanitiza textos libres contra correos/teléfonos.
 * - En vista autorizada (ROLE_ADMIN): muestra contactos únicamente cuando existe consentimiento explícito.
 */
public class TablaRespuestas extends Grid<RespuestaTitulado> {

    public TablaRespuestas(List<RespuestaTitulado> datos) {
        this(datos, false, new PrivacidadService());
    }

    public TablaRespuestas(List<RespuestaTitulado> datos, boolean mostrarContactosAutorizados, PrivacidadService privacidad) {
        super(RespuestaTitulado.class, false);
        PrivacidadService priv = privacidad != null ? privacidad : new PrivacidadService();

        addColumn(RespuestaTitulado::getCodigoRespuestaEfectivo).setHeader("Código").setWidth("110px").setFlexGrow(0).setFrozen(true);
        addColumn(RespuestaTitulado::getHoraInicio).setHeader("Hora Inicio").setWidth("160px").setResizable(true);

        // Datos personales (NO identificables)
        addColumn(RespuestaTitulado::getEdad).setHeader("Edad").setWidth("130px").setResizable(true);
        addColumn(RespuestaTitulado::getGenero).setHeader("Género").setWidth("120px").setResizable(true);

        // Formación complementaria cursada (PM-07, PM-08)
        addColumn(RespuestaTitulado::getTieneFormacionComplementaria).setHeader("¿Realizó Posgrado?").setWidth("130px").setResizable(true);
        addColumn(RespuestaTitulado::getNivelProgramaCursado).setHeader("Posgrado Cursado").setWidth("140px").setResizable(true);
        addColumn(RespuestaTitulado::getInstitucionCursada).setHeader("Institución Cursada").setWidth("200px").setResizable(true);
        addColumn(RespuestaTitulado::getFinanciamientoPrograma).setHeader("Financiamiento Cursado").setWidth("200px").setResizable(true);
        addColumn(RespuestaTitulado::getFinanciamientoResto).setHeader("Resto Beca Parcial (Cursado)").setWidth("180px").setResizable(true);
        addColumn(r -> priv.sanitizarTexto(r.getNombrePrograma())).setHeader("Nombre Programa").setWidth("220px").setResizable(true);

        // Interés futuro de posgrado (PM-07, PM-08)
        addColumn(RespuestaTitulado::getInteresPosgrado).setHeader("¿Interés Posgrado?").setWidth("130px").setResizable(true);
        addColumn(RespuestaTitulado::getNivelPosgradoInteres).setHeader("Posgrado Deseado").setWidth("140px").setResizable(true);
        addColumn(RespuestaTitulado::getAreaInteresPosgrado).setHeader("Área Interés").setWidth("180px").setResizable(true);
        addColumn(RespuestaTitulado::getInstitucionPreferida).setHeader("Institución Preferida").setWidth("200px").setResizable(true);
        addColumn(RespuestaTitulado::getFinanciamientoFuturo).setHeader("Financiamiento Futuro").setWidth("180px").setResizable(true);
        addColumn(RespuestaTitulado::getFinanciamientoFuturoResto).setHeader("Resto Beca Parcial (Futuro)").setWidth("180px").setResizable(true);
        addColumn(r -> formatearLikert(r.getOpinionPosgradoFcyt())).setHeader("Opinión Posgrado FCyT").setWidth("170px").setResizable(true);

        // Trayectoria laboral (PM-06)
        addColumn(RespuestaTitulado::getAnioEgreso).setHeader("Año Egreso").setWidth("110px").setResizable(true);
        addColumn(RespuestaTitulado::getAniosVidaProfesionalDecimalCalculado).setHeader("Años Experiencia").setWidth("130px").setResizable(true);
        addColumn(RespuestaTitulado::getAniosDesempleadoDecimalCalculado).setHeader("Años Desempleo").setWidth("130px").setResizable(true);
        addColumn(RespuestaTitulado::getSituacionLaboral).setHeader("Situación Laboral").setWidth("240px").setResizable(true);
        addColumn(RespuestaTitulado::getOcupacionEfectiva).setHeader("Ocupación / Cargo").setWidth("180px").setResizable(true);
        addColumn(RespuestaTitulado::getSector).setHeader("Sector").setWidth("120px").setResizable(true);
        addColumn(r -> priv.sanitizarTexto(r.getEmpresa())).setHeader("Empresa").setWidth("180px").setResizable(true);
        addColumn(RespuestaTitulado::getRubro).setHeader("Rubro").setWidth("170px").setResizable(true);
        addColumn(RespuestaTitulado::getDepartamento).setHeader("Departamento").setWidth("140px").setResizable(true);
        addColumn(RespuestaTitulado::getPertinenciaLabores).setHeader("Pertinencia Labores").setWidth("170px").setResizable(true);
        addColumn(RespuestaTitulado::getAntiguedadTrabajoActual).setHeader("Antigüedad").setWidth("150px").setResizable(true);
        addColumn(RespuestaTitulado::getRangoRemuneracion).setHeader("Remuneración").setWidth("170px").setResizable(true);

        // Emprendimiento (PM-05)
        addColumn(RespuestaTitulado::getOrigenEmprendimiento).setHeader("Origen Emprendimiento").setWidth("170px").setResizable(true);
        addColumn(RespuestaTitulado::getTipoEntregable).setHeader("Tipo Entregable").setWidth("140px").setResizable(true);
        addColumn(RespuestaTitulado::getFinanciamientoNegocio).setHeader("Financiamiento Negocio").setWidth("180px").setResizable(true);
        addColumn(RespuestaTitulado::getSatisfaccionNegocio).setHeader("Satisfacción Negocio").setWidth("160px").setResizable(true);
        addColumn(RespuestaTitulado::getImportanciaFormacionNegocio).setHeader("Importancia Formación Negocio").setWidth("180px").setResizable(true);

        // Trayectoria empleos y no trabajo (PM-11)
        addColumn(RespuestaTitulado::getEsPrimerEmpleo).setHeader("¿Primer Empleo?").setWidth("130px").setResizable(true);
        addColumn(RespuestaTitulado::getRazonNoTrabaja).setHeader("Motivo No Trabaja").setWidth("200px").setResizable(true);
        addColumn(RespuestaTitulado::getTrabajoPrevio).setHeader("Trabajo Previo").setWidth("130px").setResizable(true);
        addColumn(RespuestaTitulado::getTiempoPrimerEmpleo).setHeader("Tiempo Primer Empleo").setWidth("180px").setResizable(true);
        addColumn(RespuestaTitulado::getCantidadEmpleos).setHeader("Cantidad Empleos").setWidth("140px").setResizable(true);

        // Evaluación curricular (PM-09 + sanitización PM-03)
        addColumn(r -> formatearLikert(r.getSatisfaccionFormacion())).setHeader("Satisfacción Formación").setWidth("180px").setResizable(true);
        addColumn(r -> formatearLikert(r.getConcordanciaFormacion())).setHeader("Concordancia Formación").setWidth("180px").setResizable(true);
        addColumn(r -> priv.sanitizarTexto(r.getAspectosUtilesTexto())).setHeader("Aspectos Útiles").setWidth("220px").setResizable(true);
        addColumn(r -> priv.sanitizarTexto(r.getAspectosMejorarTexto())).setHeader("Aspectos a Mejorar").setWidth("220px").setResizable(true);
        addColumn(r -> priv.sanitizarTexto(r.getAsignaturasVentaja())).setHeader("Asignaturas Ventaja").setWidth("220px").setResizable(true);
        addColumn(r -> priv.sanitizarTexto(r.getAsignaturaVentajaOtra())).setHeader("Otra Asignatura / Comentario").setWidth("200px").setResizable(true);
        addColumn(r -> priv.sanitizarTexto(r.getAsignaturasPocoUtiles())).setHeader("Asignaturas Poco Útiles").setWidth("220px").setResizable(true);

        addColumn(RespuestaTitulado::getInteresRedContactos).setHeader("¿Interés Red?").setWidth("120px").setResizable(true);

        // PM-13: Datos de contacto SOLO visibles para personal autorizado (ROLE_ADMIN) con consentimiento
        if (mostrarContactosAutorizados) {
            addColumn(r -> Boolean.TRUE.equals(r.getAutorizaContacto()) ? "Autorizado" : "Sin consentimiento")
                    .setHeader("Consentimiento").setWidth("150px").setResizable(true);
            addColumn(r -> Boolean.TRUE.equals(r.getAutorizaContacto()) ? safe(r.getEmailContacto()) : "—")
                    .setHeader("Email Contacto").setWidth("200px").setResizable(true);
            addColumn(r -> Boolean.TRUE.equals(r.getAutorizaContacto()) ? safe(r.getTelefonoContacto()) : "—")
                    .setHeader("Teléfono").setWidth("140px").setResizable(true);
            addColumn(r -> Boolean.TRUE.equals(r.getAutorizaContacto()) ? safe(r.getLinkedin()) : "—")
                    .setHeader("LinkedIn").setWidth("200px").setResizable(true);
        }

        setPageSize(25);
        setItems(datos);
        setHeight("500px");
        setWidthFull();
    }

    private String formatearLikert(String val) {
        if (val == null || val.isBlank()) return "";
        Integer code = EncuestaCatalogos.likertCodigo(val);
        String label = EncuestaCatalogos.likertEtiquetaDesdeEntrada(val);
        return code != null ? code + " - " + label : val;
    }

    private String safe(String v) {
        return v == null || v.isBlank() ? "—" : v;
    }
}
