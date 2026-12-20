package tss.view.componente;

import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.radiobutton.RadioButtonGroup;
import com.vaadin.flow.component.textfield.TextField;
import tss.service.EncuestaCatalogos;

// SECCIÓN 1: FORMACIÓN COMPLEMENTARIA Y POSGRADO YA CURSADO (PM-07, PM-08)
public class SeccionFormacion extends VerticalLayout {

    private final RadioButtonGroup<String> realizoPosgrado = new RadioButtonGroup<>();
    private final FormLayout panelDetalles = new FormLayout();
    private final ComboBox<String> nivelPosgrado = new ComboBox<>("¿Qué posgrado cursó? (Nivel concluido o en curso)");
    private final ComboBox<String> institucionPosgrado = new ComboBox<>("Institución donde cursó");
    private final ComboBox<String> financiamientoPosgrado = new ComboBox<>("¿Cómo pagó sus estudios de posgrado?");
    private final ComboBox<String> financiamientoResto = new ComboBox<>("Si recibió beca parcial, ¿cómo cubrió el resto?");
    private final TextField nombrePrograma = new TextField("Nombre del programa");

    public SeccionFormacion() {
        setPadding(false);
        setSpacing(true);

        realizoPosgrado.setLabel("¿Ha realizado o cursa algún programa de formación complementaria / posgrado?");
        realizoPosgrado.setItems("SI", "NO");

        nivelPosgrado.setItems(EncuestaCatalogos.NIVELES_POSGRADO);
        institucionPosgrado.setItems(EncuestaCatalogos.INSTITUCIONES_POSGRADO);
        financiamientoPosgrado.setItems(EncuestaCatalogos.FUENTES_FINANCIAMIENTO);
        financiamientoResto.setItems(EncuestaCatalogos.FUENTES_RESTO_BECA_PARCIAL);
        financiamientoResto.setVisible(false);

        panelDetalles.add(nivelPosgrado, institucionPosgrado, financiamientoPosgrado, financiamientoResto, nombrePrograma);
        panelDetalles.setVisible(false);

        realizoPosgrado.addValueChangeListener(e -> {
            boolean si = "SI".equals(e.getValue());
            panelDetalles.setVisible(si);
            if (si) {
                tss.view.AnimacionUI.animarEntrada(panelDetalles);
            } else {
                nivelPosgrado.clear();
                institucionPosgrado.clear();
                financiamientoPosgrado.clear();
                financiamientoResto.clear();
                financiamientoResto.setVisible(false);
                nombrePrograma.clear();
            }
        });

        // PM-08: Mostrar cómo cubrió el resto cuando la beca es parcial
        financiamientoPosgrado.addValueChangeListener(e -> {
            boolean parcial = EncuestaCatalogos.esBecaParcial(e.getValue());
            financiamientoResto.setVisible(parcial);
            if (parcial) {
                tss.view.AnimacionUI.animarEntrada(financiamientoResto);
            } else {
                financiamientoResto.clear();
                financiamientoResto.setInvalid(false);
            }
        });

        add(realizoPosgrado, panelDetalles);
    }

    public boolean validar() {
        if ("SI".equals(realizoPosgrado.getValue())
                && EncuestaCatalogos.esBecaParcial(financiamientoPosgrado.getValue())
                && financiamientoResto.getValue() == null) {
            financiamientoResto.setErrorMessage("Indique cómo cubrió el resto del costo.");
            financiamientoResto.setInvalid(true);
            return false;
        }
        financiamientoResto.setInvalid(false);
        return true;
    }

    public Boolean getRealizoPosgrado() {
        if (realizoPosgrado.getValue() == null) return null;
        return "SI".equals(realizoPosgrado.getValue());
    }
    public String getNivelPosgrado() { return "SI".equals(realizoPosgrado.getValue()) ? nivelPosgrado.getValue() : null; }
    public String getInstitucionPosgrado() { return "SI".equals(realizoPosgrado.getValue()) ? institucionPosgrado.getValue() : null; }
    public String getFinanciamientoPosgrado() { return "SI".equals(realizoPosgrado.getValue()) ? financiamientoPosgrado.getValue() : null; }
    public String getFinanciamientoResto() {
        return ("SI".equals(realizoPosgrado.getValue()) && EncuestaCatalogos.esBecaParcial(financiamientoPosgrado.getValue()))
                ? financiamientoResto.getValue() : null;
    }
    public String getNombrePrograma() { return "SI".equals(realizoPosgrado.getValue()) ? nombrePrograma.getValue() : null; }

    public void limpiar() {
        realizoPosgrado.clear();
        nivelPosgrado.clear();
        institucionPosgrado.clear();
        financiamientoPosgrado.clear();
        financiamientoResto.clear();
        financiamientoResto.setVisible(false);
        financiamientoResto.setInvalid(false);
        nombrePrograma.clear();
        panelDetalles.setVisible(false);
    }
}
