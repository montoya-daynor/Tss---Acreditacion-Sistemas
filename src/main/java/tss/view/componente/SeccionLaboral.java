package tss.view.componente;

import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.html.H4;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.radiobutton.RadioButtonGroup;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.NumberField;
import com.vaadin.flow.component.textfield.TextField;
import tss.service.EncuestaCatalogos;

// SECCIÓN 3: EXPERIENCIA LABORAL (PM-06) Y RAMIFICACIÓN CONDICIONAL (PM-11)
public class SeccionLaboral extends VerticalLayout {

    // PM-06: Campos numéricos y listas cerradas compartidas con el importador CSV
    private final IntegerField anioEgreso = new IntegerField("Año de egreso");
    private final NumberField aniosVidaProfesional = new NumberField("Años de vida profesional / experiencia");
    private final NumberField aniosDesempleado = new NumberField("Años desempleado / búsqueda laboral");
    private final RadioButtonGroup<String> situacionLaboral = new RadioButtonGroup<>();

    // Bloque A: Empleado en organización
    private final VerticalLayout panelEmpleado = new VerticalLayout();
    private final TextField empresa = new TextField("Nombre de la empresa u organización");
    private final ComboBox<String> rubro = new ComboBox<>("Rubro de la organización");
    private final TextField rubroOtro = new TextField("Otro rubro (especifique)");
    private final ComboBox<String> ocupacion = new ComboBox<>("Ocupación / Cargo");
    private final ComboBox<String> sector = new ComboBox<>("Sector laboral");
    private final ComboBox<String> departamento = new ComboBox<>("Departamento donde trabaja");
    private final TextField areaOrganizacion = new TextField("Área dentro de la organización (ej. Desarrollo, Redes)");
    private final RadioButtonGroup<String> pertinenciaLabores = new RadioButtonGroup<>();
    private final ComboBox<String> antiguedadTrabajoActual = new ComboBox<>("Antigüedad en su actual trabajo");
    private final ComboBox<String> medioObtencionTrabajo = new ComboBox<>("Medio por el que obtuvo su trabajo actual");
    private final ComboBox<String> rangoRemuneracion = new ComboBox<>("Remuneración promedio mensual");
    private final RadioButtonGroup<String> primerEmpleo = new RadioButtonGroup<>();
    private final ComboBox<String> tiempoPrimerEmpleo = new ComboBox<>("Tiempo para conseguir primer empleo");
    private final ComboBox<String> cantidadEmpleos = new ComboBox<>("Cantidad de empleos desde titulación");

    // Bloque B: Emprendimiento propio (PM-05, PM-11)
    private final VerticalLayout panelEmprendimiento = new VerticalLayout();
    private final ComboBox<String> origenEmprendimiento = new ComboBox<>("¿Cómo surgió su emprendimiento? (Origen)");
    private final ComboBox<String> tipoEntregable = new ComboBox<>("Tipo de entregable que ofrece");
    private final ComboBox<String> financiamientoNegocio = new ComboBox<>("¿Requirió financiamiento externo?");
    private final RadioButtonGroup<String> satisfaccionNegocio = new RadioButtonGroup<>();
    private final RadioButtonGroup<String> importanciaFormacionNegocio = new RadioButtonGroup<>();

    // Bloque C: No trabaja actualmente (PM-11)
    private final VerticalLayout panelNoTrabaja = new VerticalLayout();
    private final ComboBox<String> razonNoTrabaja = new ComboBox<>("Motivo por el que actualmente no trabaja *");
    private final RadioButtonGroup<String> trabajoPrevio = new RadioButtonGroup<>();

    public SeccionLaboral() {
        setPadding(false);
        setSpacing(true);

        anioEgreso.setMin(1975);
        anioEgreso.setMax(2026);
        anioEgreso.setStepButtonsVisible(true);
        anioEgreso.setPlaceholder("Ej. 2023");

        aniosVidaProfesional.setMin(0);
        aniosVidaProfesional.setMax(60);
        aniosVidaProfesional.setStep(0.5);
        aniosVidaProfesional.setPlaceholder("Ej. 3");

        aniosDesempleado.setMin(0);
        aniosDesempleado.setMax(60);
        aniosDesempleado.setStep(0.5);
        aniosDesempleado.setPlaceholder("Ej. 0.5");

        FormLayout formBase = new FormLayout(anioEgreso, aniosVidaProfesional, aniosDesempleado);

        situacionLaboral.setLabel("Situación laboral actual *");
        situacionLaboral.setItems(EncuestaCatalogos.SITUACIONES_LABORALES);
        situacionLaboral.setRequiredIndicatorVisible(true);
        situacionLaboral.setErrorMessage("Seleccione su situación laboral actual.");

        // Bloque A: Empleado
        rubro.setItems(EncuestaCatalogos.RUBROS_TITULADO);
        rubroOtro.setVisible(false);
        rubro.addValueChangeListener(e -> {
            boolean otro = "Otro".equals(e.getValue());
            rubroOtro.setVisible(otro);
            if (!otro) rubroOtro.clear();
        });
        ocupacion.setItems(EncuestaCatalogos.OCUPACIONES);
        sector.setItems(EncuestaCatalogos.SECTORES);
        departamento.setItems(EncuestaCatalogos.DEPARTAMENTOS_BOLIVIA);
        pertinenciaLabores.setLabel("¿Sus labores actuales son pertinentes a su formación en Ingeniería en Sistemas? (1 a 4)");
        pertinenciaLabores.setItems(EncuestaCatalogos.ESCALA_LIKERT_4_TEXTOS);
        antiguedadTrabajoActual.setItems(EncuestaCatalogos.ANTIGUEDADES_TRABAJO);
        medioObtencionTrabajo.setItems(EncuestaCatalogos.MEDIOS_OBTENCION_TRABAJO);
        rangoRemuneracion.setItems(EncuestaCatalogos.RANGOS_REMUNERACION);
        primerEmpleo.setLabel("¿El trabajo actual es su primer empleo?");
        primerEmpleo.setItems("SI", "NO");
        tiempoPrimerEmpleo.setItems(EncuestaCatalogos.TIEMPOS_PRIMER_EMPLEO);
        cantidadEmpleos.setItems(EncuestaCatalogos.CANTIDADES_EMPLEOS);
        FormLayout formEmp = new FormLayout(empresa, rubro, rubroOtro, ocupacion, sector, departamento,
                areaOrganizacion, antiguedadTrabajoActual, medioObtencionTrabajo, rangoRemuneracion,
                primerEmpleo, tiempoPrimerEmpleo, cantidadEmpleos);
        panelEmpleado.setPadding(false);
        panelEmpleado.add(new H4("Datos de empleo en organización"), formEmp, pertinenciaLabores);
        panelEmpleado.setVisible(false);

        // Bloque B: Emprendimiento
        origenEmprendimiento.setItems(EncuestaCatalogos.ORIGENES_EMPRENDIMIENTO);
        tipoEntregable.setItems(EncuestaCatalogos.TIPOS_ENTREGABLE);
        financiamientoNegocio.setItems("No, financiamiento propio.", "Sí, préstamo bancario", "Sí, inversión / capital semilla", "Sí, apoyo familiar");
        satisfaccionNegocio.setLabel("Satisfacción con el rendimiento actual del negocio");
        satisfaccionNegocio.setItems(EncuestaCatalogos.SATISFACCION_NEGOCIO);
        importanciaFormacionNegocio.setLabel("Importancia de la formación en Sistemas para el negocio");
        importanciaFormacionNegocio.setItems(EncuestaCatalogos.IMPORTANCIA_FORMACION_NEGOCIO);
        FormLayout formEmpr = new FormLayout(origenEmprendimiento, tipoEntregable, financiamientoNegocio,
                satisfaccionNegocio, importanciaFormacionNegocio);
        panelEmprendimiento.setPadding(false);
        panelEmprendimiento.add(new H4("Caracterización de su emprendimiento propio"), formEmpr);
        panelEmprendimiento.setVisible(false);

        // Bloque C: No trabaja
        razonNoTrabaja.setItems(EncuestaCatalogos.MOTIVOS_NO_TRABAJA);
        razonNoTrabaja.setRequiredIndicatorVisible(true);
        trabajoPrevio.setLabel("¿Ha tenido algún trabajo antes?");
        trabajoPrevio.setItems("SI", "NO");
        FormLayout formNo = new FormLayout(razonNoTrabaja, trabajoPrevio);
        panelNoTrabaja.setPadding(false);
        panelNoTrabaja.add(new H4("Motivo de situación actual"), formNo);
        panelNoTrabaja.setVisible(false);

        // PM-11: Al cambiar situación laboral, ocultar bloques no aplicables y LIMPIAR solo sus respuestas
        situacionLaboral.addValueChangeListener(e -> aplicarRamificacion(e.getValue()));

        add(formBase, situacionLaboral, panelEmpleado, panelEmprendimiento, panelNoTrabaja);
    }

    private void aplicarRamificacion(String situacion) {
        boolean esEmpleado = EncuestaCatalogos.esSituacionEmpleado(situacion);
        boolean esEmprendedor = EncuestaCatalogos.esSituacionEmprendedor(situacion);
        boolean esNoTrabaja = EncuestaCatalogos.esSituacionNoTrabaja(situacion);

        panelEmpleado.setVisible(esEmpleado);
        if (esEmpleado) tss.view.AnimacionUI.animarEntrada(panelEmpleado);
        else limpiarEmpleado();

        panelEmprendimiento.setVisible(esEmprendedor);
        if (esEmprendedor) tss.view.AnimacionUI.animarEntrada(panelEmprendimiento);
        else limpiarEmprendimiento();

        panelNoTrabaja.setVisible(esNoTrabaja);
        if (esNoTrabaja) tss.view.AnimacionUI.animarEntrada(panelNoTrabaja);
        else limpiarNoTrabaja();
    }

    private void limpiarEmpleado() {
        empresa.clear();
        rubro.clear();
        rubroOtro.clear();
        rubroOtro.setVisible(false);
        ocupacion.clear();
        sector.clear();
        departamento.clear();
        areaOrganizacion.clear();
        pertinenciaLabores.clear();
        antiguedadTrabajoActual.clear();
        medioObtencionTrabajo.clear();
        rangoRemuneracion.clear();
        primerEmpleo.clear();
        tiempoPrimerEmpleo.clear();
        cantidadEmpleos.clear();
    }

    private void limpiarEmprendimiento() {
        origenEmprendimiento.clear();
        tipoEntregable.clear();
        financiamientoNegocio.clear();
        satisfaccionNegocio.clear();
        importanciaFormacionNegocio.clear();
    }

    private void limpiarNoTrabaja() {
        razonNoTrabaja.clear();
        razonNoTrabaja.setInvalid(false);
        trabajoPrevio.clear();
    }

    public boolean validar() {
        boolean ok = true;
        if (anioEgreso.getValue() != null) {
            String err = EncuestaCatalogos.validarAnioEgreso(anioEgreso.getValue(), 1);
            if (err != null) {
                anioEgreso.setErrorMessage("Ingrese un año entre 1975 y 2026.");
                anioEgreso.setInvalid(true);
                ok = false;
            } else {
                anioEgreso.setInvalid(false);
            }
        }
        if (aniosVidaProfesional.getValue() != null && (aniosVidaProfesional.getValue() < 0 || aniosVidaProfesional.getValue() > 60)) {
            aniosVidaProfesional.setErrorMessage("Ingrese un número entre 0 y 60.");
            aniosVidaProfesional.setInvalid(true);
            ok = false;
        } else {
            aniosVidaProfesional.setInvalid(false);
        }
        if (aniosDesempleado.getValue() != null) {
            if (aniosDesempleado.getValue() < 0 || aniosDesempleado.getValue() > 60) {
                aniosDesempleado.setErrorMessage("Ingrese un número entre 0 y 60.");
                aniosDesempleado.setInvalid(true);
                ok = false;
            } else if (aniosVidaProfesional.getValue() != null && aniosDesempleado.getValue() > aniosVidaProfesional.getValue()) {
                aniosDesempleado.setErrorMessage("No puede superar los años de vida profesional.");
                aniosDesempleado.setInvalid(true);
                ok = false;
            } else {
                aniosDesempleado.setInvalid(false);
            }
        }
        if (situacionLaboral.getValue() == null) {
            situacionLaboral.setInvalid(true);
            ok = false;
        } else {
            situacionLaboral.setInvalid(false);
        }
        if (EncuestaCatalogos.esSituacionNoTrabaja(situacionLaboral.getValue()) && razonNoTrabaja.getValue() == null) {
            razonNoTrabaja.setErrorMessage("Indique el motivo por el que no trabaja actualmente.");
            razonNoTrabaja.setInvalid(true);
            ok = false;
        } else {
            razonNoTrabaja.setInvalid(false);
        }
        return ok;
    }

    public Integer getAnioEgreso() { return anioEgreso.getValue(); }
    public Double getAniosVidaProfesionalDecimal() { return aniosVidaProfesional.getValue(); }
    public Double getAniosDesempleadoDecimal() { return aniosDesempleado.getValue(); }
    public String getSituacionLaboral() { return situacionLaboral.getValue(); }

    // Empleado (solo si corresponde)
    public String getEmpresa() { return EncuestaCatalogos.esSituacionEmpleado(situacionLaboral.getValue()) ? empresa.getValue() : null; }
    public String getRubro() { return EncuestaCatalogos.esSituacionEmpleado(situacionLaboral.getValue()) ? rubro.getValue() : null; }
    public String getRubroOtro() { return EncuestaCatalogos.esSituacionEmpleado(situacionLaboral.getValue()) ? rubroOtro.getValue() : null; }
    public String getOcupacion() { return EncuestaCatalogos.esSituacionEmpleado(situacionLaboral.getValue()) ? ocupacion.getValue() : null; }
    public String getSector() { return EncuestaCatalogos.esSituacionEmpleado(situacionLaboral.getValue()) ? sector.getValue() : null; }
    public String getDepartamento() { return EncuestaCatalogos.esSituacionEmpleado(situacionLaboral.getValue()) ? departamento.getValue() : null; }
    public String getAreaOrganizacion() { return EncuestaCatalogos.esSituacionEmpleado(situacionLaboral.getValue()) ? areaOrganizacion.getValue() : null; }
    public String getPertinenciaLabores() {
        return EncuestaCatalogos.esSituacionEmpleado(situacionLaboral.getValue())
                ? EncuestaCatalogos.likertEtiquetaDesdeEntrada(pertinenciaLabores.getValue()) : null;
    }
    public String getAntiguedadTrabajoActual() { return EncuestaCatalogos.esSituacionEmpleado(situacionLaboral.getValue()) ? antiguedadTrabajoActual.getValue() : null; }
    public String getMedioObtencionTrabajo() { return EncuestaCatalogos.esSituacionEmpleado(situacionLaboral.getValue()) ? medioObtencionTrabajo.getValue() : null; }
    public String getRangoRemuneracion() { return EncuestaCatalogos.esSituacionEmpleado(situacionLaboral.getValue()) ? rangoRemuneracion.getValue() : null; }
    public String getPrimerEmpleoTexto() { return EncuestaCatalogos.esSituacionEmpleado(situacionLaboral.getValue()) ? primerEmpleo.getValue() : null; }
    public String getTiempoPrimerEmpleo() { return EncuestaCatalogos.esSituacionEmpleado(situacionLaboral.getValue()) ? tiempoPrimerEmpleo.getValue() : null; }
    public String getCantidadEmpleos() { return EncuestaCatalogos.esSituacionEmpleado(situacionLaboral.getValue()) ? cantidadEmpleos.getValue() : null; }

    // Emprendimiento (solo si corresponde)
    public boolean esEmprendedor() { return EncuestaCatalogos.esSituacionEmprendedor(situacionLaboral.getValue()); }
    public String getOrigenEmprendimiento() { return esEmprendedor() ? origenEmprendimiento.getValue() : null; }
    public String getTipoEntregable() { return esEmprendedor() ? tipoEntregable.getValue() : null; }
    public String getFinanciamientoNegocio() { return esEmprendedor() ? financiamientoNegocio.getValue() : null; }
    public String getSatisfaccionNegocio() { return esEmprendedor() ? satisfaccionNegocio.getValue() : null; }
    public String getImportanciaFormacionNegocio() { return esEmprendedor() ? importanciaFormacionNegocio.getValue() : null; }

    // No trabaja (solo si corresponde)
    public String getRazonNoTrabaja() { return EncuestaCatalogos.esSituacionNoTrabaja(situacionLaboral.getValue()) ? razonNoTrabaja.getValue() : null; }
    public String getTrabajoPrevio() { return EncuestaCatalogos.esSituacionNoTrabaja(situacionLaboral.getValue()) ? trabajoPrevio.getValue() : null; }

    public void limpiar() {
        anioEgreso.clear();
        anioEgreso.setInvalid(false);
        aniosVidaProfesional.clear();
        aniosVidaProfesional.setInvalid(false);
        aniosDesempleado.clear();
        aniosDesempleado.setInvalid(false);
        situacionLaboral.clear();
        situacionLaboral.setInvalid(false);
        limpiarEmpleado();
        limpiarEmprendimiento();
        limpiarNoTrabaja();
        panelEmpleado.setVisible(false);
        panelEmprendimiento.setVisible(false);
        panelNoTrabaja.setVisible(false);
    }
}
