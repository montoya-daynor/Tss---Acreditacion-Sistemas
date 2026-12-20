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

        addColumn(RespuestaTitulado::getCodigoRespuestaEfectivo).setHeader("Código").setAutoWidth(true).setFrozen(true);
        addColumn(RespuestaTitulado::getHoraInicio).setHeader("Hora Inicio").setAutoWidth(true);

        // Datos personales (NO identificables)
        addColumn(RespuestaTitulado::getEdad).setHeader("Edad").setAutoWidth(true);
        addColumn(RespuestaTitulado::getGenero).setHeader("Género").setAutoWidth(true);

        // Formación complementaria cursada (PM-07, PM-08)
        addColumn(RespuestaTitulado::getTieneFormacionComplementaria).setHeader("¿Realizó Posgrado?").setAutoWidth(true);
        addColumn(RespuestaTitulado::getNivelProgramaCursado).setHeader("Posgrado Cursado").setAutoWidth(true);
        addColumn(RespuestaTitulado::getInstitucionCursada).setHeader("Institución Cursada").setAutoWidth(true);
        addColumn(RespuestaTitulado::getFinanciamientoPrograma).setHeader("Financiamiento Cursado").setAutoWidth(true);
        addColumn(RespuestaTitulado::getFinanciamientoResto).setHeader("Resto Beca Parcial (Cursado)").setAutoWidth(true);
        addColumn(r -> priv.sanitizarTexto(r.getNombrePrograma())).setHeader("Nombre Programa").setAutoWidth(true);

        // Interés futuro de posgrado (PM-07, PM-08)
        addColumn(RespuestaTitulado::getInteresPosgrado).setHeader("¿Interés Posgrado?").setAutoWidth(true);
        addColumn(RespuestaTitulado::getNivelPosgradoInteres).setHeader("Posgrado Deseado").setAutoWidth(true);
        addColumn(RespuestaTitulado::getAreaInteresPosgrado).setHeader("Área Interés").setAutoWidth(true);
        addColumn(RespuestaTitulado::getInstitucionPreferida).setHeader("Institución Preferida").setAutoWidth(true);
        addColumn(RespuestaTitulado::getFinanciamientoFuturo).setHeader("Financiamiento Futuro").setAutoWidth(true);
        addColumn(RespuestaTitulado::getFinanciamientoFuturoResto).setHeader("Resto Beca Parcial (Futuro)").setAutoWidth(true);
        addColumn(r -> formatearLikert(r.getOpinionPosgradoFcyt())).setHeader("Opinión Posgrado FCyT").setAutoWidth(true);

        // Trayectoria laboral (PM-06)
        addColumn(RespuestaTitulado::getAnioEgreso).setHeader("Año Egreso").setAutoWidth(true);
        addColumn(RespuestaTitulado::getAniosVidaProfesionalDecimalCalculado).setHeader("Años Experiencia").setAutoWidth(true);
        addColumn(RespuestaTitulado::getAniosDesempleadoDecimalCalculado).setHeader("Años Desempleo").setAutoWidth(true);
        addColumn(RespuestaTitulado::getSituacionLaboral).setHeader("Situación Laboral").setAutoWidth(true);
        addColumn(RespuestaTitulado::getOcupacionEfectiva).setHeader("Ocupación / Cargo").setAutoWidth(true);
        addColumn(RespuestaTitulado::getSector).setHeader("Sector").setAutoWidth(true);
        addColumn(r -> priv.sanitizarTexto(r.getEmpresa())).setHeader("Empresa").setAutoWidth(true);
        addColumn(RespuestaTitulado::getRubro).setHeader("Rubro").setAutoWidth(true);
        addColumn(RespuestaTitulado::getDepartamento).setHeader("Departamento").setAutoWidth(true);
        addColumn(RespuestaTitulado::getPertinenciaLabores).setHeader("Pertinencia Labores").setAutoWidth(true);
        addColumn(RespuestaTitulado::getAntiguedadTrabajoActual).setHeader("Antigüedad").setAutoWidth(true);
        addColumn(RespuestaTitulado::getRangoRemuneracion).setHeader("Remuneración").setAutoWidth(true);

        // Emprendimiento (PM-05)
        addColumn(RespuestaTitulado::getOrigenEmprendimiento).setHeader("Origen Emprendimiento").setAutoWidth(true);
        addColumn(RespuestaTitulado::getTipoEntregable).setHeader("Tipo Entregable").setAutoWidth(true);
        addColumn(RespuestaTitulado::getFinanciamientoNegocio).setHeader("Financiamiento Negocio").setAutoWidth(true);
        addColumn(RespuestaTitulado::getSatisfaccionNegocio).setHeader("Satisfacción Negocio").setAutoWidth(true);
        addColumn(RespuestaTitulado::getImportanciaFormacionNegocio).setHeader("Importancia Formación Negocio").setAutoWidth(true);

        // Trayectoria empleos y no trabajo (PM-11)
        addColumn(RespuestaTitulado::getEsPrimerEmpleo).setHeader("¿Primer Empleo?").setAutoWidth(true);
        addColumn(RespuestaTitulado::getRazonNoTrabaja).setHeader("Motivo No Trabaja").setAutoWidth(true);
        addColumn(RespuestaTitulado::getTrabajoPrevio).setHeader("Trabajo Previo").setAutoWidth(true);
        addColumn(RespuestaTitulado::getTiempoPrimerEmpleo).setHeader("Tiempo Primer Empleo").setAutoWidth(true);
        addColumn(RespuestaTitulado::getCantidadEmpleos).setHeader("Cantidad Empleos").setAutoWidth(true);

        // Evaluación curricular (PM-09 + sanitización PM-03)
        addColumn(r -> formatearLikert(r.getSatisfaccionFormacion())).setHeader("Satisfacción Formación").setAutoWidth(true);
        addColumn(r -> formatearLikert(r.getConcordanciaFormacion())).setHeader("Concordancia Formación").setAutoWidth(true);
        addColumn(r -> priv.sanitizarTexto(r.getAspectosUtilesTexto())).setHeader("Aspectos Útiles").setAutoWidth(true);
        addColumn(r -> priv.sanitizarTexto(r.getAspectosMejorarTexto())).setHeader("Aspectos a Mejorar").setAutoWidth(true);
        addColumn(r -> priv.sanitizarTexto(r.getAsignaturasVentaja())).setHeader("Asignaturas Ventaja").setAutoWidth(true);
        addColumn(r -> priv.sanitizarTexto(r.getAsignaturaVentajaOtra())).setHeader("Otra Asignatura / Comentario").setAutoWidth(true);
        addColumn(r -> priv.sanitizarTexto(r.getAsignaturasPocoUtiles())).setHeader("Asignaturas Poco Útiles").setAutoWidth(true);

        addColumn(RespuestaTitulado::getInteresRedContactos).setHeader("¿Interés Red?").setAutoWidth(true);

        // PM-13: Datos de contacto SOLO visibles para personal autorizado (ROLE_ADMIN) con consentimiento
        if (mostrarContactosAutorizados) {
            addColumn(r -> Boolean.TRUE.equals(r.getAutorizaContacto()) ? "Autorizado" : "Sin consentimiento")
                    .setHeader("Consentimiento").setAutoWidth(true);
            addColumn(r -> Boolean.TRUE.equals(r.getAutorizaContacto()) ? safe(r.getEmailContacto()) : "—")
                    .setHeader("Email Contacto").setAutoWidth(true);
            addColumn(r -> Boolean.TRUE.equals(r.getAutorizaContacto()) ? safe(r.getTelefonoContacto()) : "—")
                    .setHeader("Teléfono").setAutoWidth(true);
            addColumn(r -> Boolean.TRUE.equals(r.getAutorizaContacto()) ? safe(r.getLinkedin()) : "—")
                    .setHeader("LinkedIn").setAutoWidth(true);
        }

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
