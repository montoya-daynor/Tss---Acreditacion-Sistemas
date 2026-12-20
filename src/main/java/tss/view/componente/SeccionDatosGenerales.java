package tss.view.componente;

import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.radiobutton.RadioButtonGroup;
import tss.service.EncuestaCatalogos;

// SECCIÓN 0: CAPTURA EDAD Y GÉNERO DEL TITULADO (PM-10: campos obligatorios sin preselección)
public class SeccionDatosGenerales extends FormLayout {

    private final RadioButtonGroup<String> edad = new RadioButtonGroup<>();
    private final RadioButtonGroup<String> genero = new RadioButtonGroup<>();

    public SeccionDatosGenerales() {
        edad.setLabel("Rango de edad *");
        edad.setItems(EncuestaCatalogos.RANGOS_EDAD);
        edad.setRequiredIndicatorVisible(true);
        edad.setErrorMessage("Seleccione un rango de edad.");

        genero.setLabel("Género *");
        genero.setItems(EncuestaCatalogos.GENEROS);
        genero.setRequiredIndicatorVisible(true);
        genero.setErrorMessage("Seleccione una opción de género.");

        add(edad, genero);
    }

    public boolean validar() {
        boolean ok = true;
        if (edad.getValue() == null) {
            edad.setInvalid(true);
            ok = false;
        } else {
            edad.setInvalid(false);
        }
        if (genero.getValue() == null) {
            genero.setInvalid(true);
            ok = false;
        } else {
            genero.setInvalid(false);
        }
        return ok;
    }

    public String getEdad() { return edad.getValue(); }
    public String getGenero() { return genero.getValue(); }

    public void limpiar() {
        edad.clear();
        edad.setInvalid(false);
        genero.clear();
        genero.setInvalid(false);
    }
}
