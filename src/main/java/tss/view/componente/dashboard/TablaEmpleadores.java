package tss.view.componente.dashboard;

import com.vaadin.flow.component.grid.Grid;
import tss.entity.RespuestaEmpleador;
import tss.service.PrivacidadService;

import java.util.List;

// TABLA CON IDENTIFICACIÓN FORMAL (PM-01), ÁREA REFERENTE SIN DATOS PERSONALES (PM-02),
// PRIVACIDAD (PM-03) Y RESPALDO DE ANEXOS (PM-04)
public class TablaEmpleadores extends Grid<RespuestaEmpleador> {

    public TablaEmpleadores(List<RespuestaEmpleador> datos) {
        this(datos, new PrivacidadService());
    }

    public TablaEmpleadores(List<RespuestaEmpleador> datos, PrivacidadService privacidad) {
        super(RespuestaEmpleador.class, false);
        PrivacidadService priv = privacidad != null ? privacidad : new PrivacidadService();

        addColumn(RespuestaEmpleador::getCodigoEmpresaEfectivo)
                .setHeader("Código").setWidth("100px").setFlexGrow(0).setSortable(true).setFrozen(true);

        addColumn(r -> r.getNombreOrganizacion() != null ? r.getNombreOrganizacion() : "—")
                .setHeader("Organización").setWidth("220px").setSortable(true).setResizable(true);

        addColumn(RespuestaEmpleador::getDatoVerificableResumen)
                .setHeader("NIT / Ubicación / Dominio").setWidth("220px").setResizable(true);

        // PM-02: Solo cargo o área responsable; nunca nombre, teléfono ni correo personal
        addColumn(r -> priv.sanitizarAreaReferente(r.getAreaReferente()))
                .setHeader("Área / Cargo Referente").setWidth("170px").setSortable(true).setResizable(true);

        // PM-04: Distinguir contacto de encuesta respondida y citar anexo
        addColumn(r -> r.getEstadoEncuesta() != null ? r.getEstadoEncuesta() : "Respondida")
                .setHeader("Estado").setWidth("140px").setSortable(true).setResizable(true);

        addColumn(r -> r.getNumeroAnexo() != null && !r.getNumeroAnexo().isBlank() ? r.getNumeroAnexo() : "Sin anexo")
                .setHeader("Anexo").setWidth("110px").setResizable(true);

        addColumn(r -> r.getTipoOrganizacion() != null ? r.getTipoOrganizacion() : "—")
                .setHeader("Tipo").setWidth("110px").setSortable(true).setResizable(true);

        addColumn(r -> r.getTamanoOrganizacion() != null ? r.getTamanoOrganizacion() : "—")
                .setHeader("Tamaño").setWidth("120px").setSortable(true).setResizable(true);

        addColumn(r -> r.getRubro() != null ? r.getRubro() : "—")
                .setHeader("Rubro").setWidth("220px").setSortable(true).setResizable(true);

        addColumn(r -> r.getContratoIngenieros5Anios() != null ? r.getContratoIngenieros5Anios() : "—")
                .setHeader("Contrató Ing. (5 años)").setWidth("150px").setSortable(true).setResizable(true);

        addColumn(r -> r.getPrevisionContratacion() != null ? r.getPrevisionContratacion() : "—")
                .setHeader("Previsión Contratación").setWidth("200px").setSortable(true).setResizable(true);

        addColumn(r -> r.getNivelFormacionExigido() != null ? r.getNivelFormacionExigido() : "—")
                .setHeader("Nivel Exigido").setWidth("140px").setSortable(true).setResizable(true);

        addColumn(r -> r.getMedioConvocatoria() != null ? r.getMedioConvocatoria() : "—")
                .setHeader("Medio Convocatoria").setWidth("200px").setSortable(true).setResizable(true);

        // PM-03: Sanitizar campos abiertos contra correos/teléfonos/enlaces personales
        addColumn(r -> r.getAreasEmergentes() != null ? priv.sanitizarTexto(r.getAreasEmergentes()) : "—")
                .setHeader("Áreas Emergentes").setWidth("250px").setResizable(true);

        addColumn(r -> r.getHerramientasRequeridas() != null ? priv.sanitizarTexto(r.getHerramientasRequeridas()) : "—")
                .setHeader("Herramientas Requeridas").setWidth("250px").setResizable(true);

        addColumn(r -> r.getHabilidadesRequeridas() != null ? priv.sanitizarTexto(r.getHabilidadesRequeridas()) : "—")
                .setHeader("Habilidades Requeridas").setWidth("250px").setResizable(true);

        addColumn(r -> r.getLkConfianzaFormadora() != null ? r.getLkConfianzaFormadora() : "—")
                .setHeader("Confianza Formadora").setWidth("170px").setSortable(true).setResizable(true);

        addColumn(r -> r.getLkTituloConsistente() != null ? r.getLkTituloConsistente() : "—")
                .setHeader("Título Consistente").setWidth("170px").setSortable(true).setResizable(true);

        addColumn(r -> r.getLkCompetenciasLaborales() != null ? r.getLkCompetenciasLaborales() : "—")
                .setHeader("Competencias Laborales").setWidth("170px").setSortable(true).setResizable(true);

        addColumn(r -> r.getLkValoresEtica() != null ? r.getLkValoresEtica() : "—")
                .setHeader("Valores y Ética").setWidth("170px").setSortable(true).setResizable(true);

        setPageSize(25);
        setItems(datos);
        setHeight("550px");
        setWidthFull();
    }
}
