package tss.view.componente;

import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.radiobutton.RadioButtonGroup;
import tss.service.EncuestaCatalogos;

import java.util.List;

// SECCIÓN 2: INTERESES FUTUROS DE POSGRADO JERÁRQUICOS (PM-07), FINANCIAMIENTO FUTURO (PM-08) Y LIKERT (PM-09)
public class SeccionIntereses extends VerticalLayout {

    private final RadioButtonGroup<String> interesadoPosgrado = new RadioButtonGroup<>();
    private final FormLayout panelInteres = new FormLayout();
    private final ComboBox<String> nivelPosgradoInteres = new ComboBox<>("¿Qué posgrado le gustaría cursar? (Nivel deseado)");
    private final ComboBox<String> areaInteresPosgrado = new ComboBox<>("Área temática disponible para el nivel elegido");
    private final Span avisoCambioArea = new Span();
    private final ComboBox<String> institucionInteresPosgrado = new ComboBox<>("Organización educativa preferida");
    private final ComboBox<String> financiamientoFuturo = new ComboBox<>("¿Cómo piensa pagar un futuro posgrado?");
    private final ComboBox<String> financiamientoFuturoResto = new ComboBox<>("Si proyecta beca parcial, ¿cómo cubrirá el resto?");
    private final RadioButtonGroup<String> opinionPosgradoFcyt = new RadioButtonGroup<>();

    public SeccionIntereses() {
        setPadding(false);
        setSpacing(true);

        interesadoPosgrado.setLabel("¿Estaría interesado en realizar estudios de posgrado?");
        interesadoPosgrado.setItems("SI", "NO");

        nivelPosgradoInteres.setItems(EncuestaCatalogos.NIVELES_POSGRADO);
        areaInteresPosgrado.setEnabled(false);
        areaInteresPosgrado.setHelperText("Primero seleccione el nivel deseado.");

        avisoCambioArea.setVisible(false);
        avisoCambioArea.getStyle()
                .set("color", "#b45309")
                .set("font-size", "0.82rem")
                .set("font-weight", "600");

        // PM-07: Cascada jerárquica nivel -> áreas disponibles; si cambia el nivel y el área no existe, limpiar y avisar
        nivelPosgradoInteres.addValueChangeListener(e -> {
            String nivel = e.getValue();
            if (nivel == null || nivel.isBlank()) {
                areaInteresPosgrado.clear();
                areaInteresPosgrado.setItems(List.of());
                areaInteresPosgrado.setEnabled(false);
                avisoCambioArea.setVisible(false);
                return;
            }
            List<String> disponibles = EncuestaCatalogos.areasDisponiblesParaNivel(nivel);
            String areaPrevia = areaInteresPosgrado.getValue();
            areaInteresPosgrado.setItems(disponibles);
            areaInteresPosgrado.setEnabled(true);
            if (areaPrevia != null && !disponibles.contains(areaPrevia)) {
                areaInteresPosgrado.clear();
                avisoCambioArea.setText("El área '" + areaPrevia + "' no está disponible para " + nivel + ". Por favor elija otra área.");
                avisoCambioArea.setVisible(true);
                areaInteresPosgrado.setInvalid(true);
                areaInteresPosgrado.setErrorMessage("Seleccione un área disponible para " + nivel + ".");
            } else {
                avisoCambioArea.setVisible(false);
                areaInteresPosgrado.setInvalid(false);
            }
        });

        areaInteresPosgrado.addValueChangeListener(e -> {
            if (e.getValue() != null) {
                avisoCambioArea.setVisible(false);
                areaInteresPosgrado.setInvalid(false);
            }
        });

        institucionInteresPosgrado.setItems(EncuestaCatalogos.INSTITUCIONES_POSGRADO);

        // PM-08: Financiamiento futuro separado del pasado
        financiamientoFuturo.setItems(EncuestaCatalogos.FUENTES_FINANCIAMIENTO);
        financiamientoFuturoResto.setItems(EncuestaCatalogos.FUENTES_RESTO_BECA_PARCIAL);
        financiamientoFuturoResto.setVisible(false);

        financiamientoFuturo.addValueChangeListener(e -> {
            boolean parcial = EncuestaCatalogos.esBecaParcial(e.getValue());
            financiamientoFuturoResto.setVisible(parcial);
            if (!parcial) {
                financiamientoFuturoResto.clear();
                financiamientoFuturoResto.setInvalid(false);
            }
        });

        panelInteres.add(nivelPosgradoInteres, areaInteresPosgrado, institucionInteresPosgrado,
                financiamientoFuturo, financiamientoFuturoResto);
        panelInteres.setVisible(false);

        interesadoPosgrado.addValueChangeListener(e -> {
            boolean si = "SI".equals(e.getValue());
            panelInteres.setVisible(si);
            if (si) {
                tss.view.AnimacionUI.animarEntrada(panelInteres);
            } else {
                nivelPosgradoInteres.clear();
                areaInteresPosgrado.clear();
                areaInteresPosgrado.setEnabled(false);
                institucionInteresPosgrado.clear();
                financiamientoFuturo.clear();
                financiamientoFuturoResto.clear();
                financiamientoFuturoResto.setVisible(false);
                avisoCambioArea.setVisible(false);
            }
        });

        // PM-09: Escala Likert 1–4 ordenada y sin preselección
        opinionPosgradoFcyt.setLabel("¿Existen programas de posgrado en FCyT afines a Ingeniería en Sistemas? (Escala 1 a 4)");
        opinionPosgradoFcyt.setItems(EncuestaCatalogos.ESCALA_LIKERT_4_TEXTOS);

        add(interesadoPosgrado, panelInteres, avisoCambioArea, opinionPosgradoFcyt);
    }

    public boolean validar() {
        boolean ok = true;
        if ("SI".equals(interesadoPosgrado.getValue())) {
            if (nivelPosgradoInteres.getValue() != null && areaInteresPosgrado.getValue() == null) {
                areaInteresPosgrado.setErrorMessage("Seleccione un área temática para el nivel elegido.");
                areaInteresPosgrado.setInvalid(true);
                ok = false;
            }
            if (EncuestaCatalogos.esBecaParcial(financiamientoFuturo.getValue())
                    && financiamientoFuturoResto.getValue() == null) {
                financiamientoFuturoResto.setErrorMessage("Indique cómo cubrirá el resto del futuro posgrado.");
                financiamientoFuturoResto.setInvalid(true);
                ok = false;
            }
        }
        return ok;
    }

    public Boolean getInteresadoPosgrado() {
        if (interesadoPosgrado.getValue() == null) return null;
        return "SI".equals(interesadoPosgrado.getValue());
    }
    public String getNivelPosgradoInteres() { return "SI".equals(interesadoPosgrado.getValue()) ? nivelPosgradoInteres.getValue() : null; }
    public String getAreaInteresPosgrado() { return "SI".equals(interesadoPosgrado.getValue()) ? areaInteresPosgrado.getValue() : null; }
    public String getInstitucionInteresPosgrado() { return "SI".equals(interesadoPosgrado.getValue()) ? institucionInteresPosgrado.getValue() : null; }
    public String getFinanciamientoFuturo() { return "SI".equals(interesadoPosgrado.getValue()) ? financiamientoFuturo.getValue() : null; }
    public String getFinanciamientoFuturoResto() {
        return ("SI".equals(interesadoPosgrado.getValue()) && EncuestaCatalogos.esBecaParcial(financiamientoFuturo.getValue()))
                ? financiamientoFuturoResto.getValue() : null;
    }
    public String getOpinionPosgradoFcyt() {
        return EncuestaCatalogos.likertEtiquetaDesdeEntrada(opinionPosgradoFcyt.getValue());
    }

    public void limpiar() {
        interesadoPosgrado.clear();
        nivelPosgradoInteres.clear();
        areaInteresPosgrado.clear();
        areaInteresPosgrado.setEnabled(false);
        areaInteresPosgrado.setInvalid(false);
        avisoCambioArea.setVisible(false);
        institucionInteresPosgrado.clear();
        financiamientoFuturo.clear();
        financiamientoFuturoResto.clear();
        financiamientoFuturoResto.setVisible(false);
        financiamientoFuturoResto.setInvalid(false);
        opinionPosgradoFcyt.clear();
        panelInteres.setVisible(false);
    }
}
