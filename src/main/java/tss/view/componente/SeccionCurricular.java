package tss.view.componente;

import com.vaadin.flow.component.checkbox.CheckboxGroup;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.radiobutton.RadioButtonGroup;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import tss.entity.*;
import tss.service.EncuestaCatalogos;

import java.util.List;
import java.util.stream.Collectors;

// SECCIÓN 4 (HU4): ESCALAS LIKERT 1-4 ESTANDARIZADAS SIN PRESELECCIÓN (PM-09)
public class SeccionCurricular extends VerticalLayout {

    private final RadioButtonGroup<String> satisfaccionFormacion = new RadioButtonGroup<>();
    private final RadioButtonGroup<String> concordanciaMercado = new RadioButtonGroup<>();
    private final CheckboxGroup<String> aspectosUtiles = new CheckboxGroup<>();
    private final CheckboxGroup<String> aspectosMejorar = new CheckboxGroup<>();
    private final CheckboxGroup<String> asignaturasUtiles = new CheckboxGroup<>();
    private final TextField asignaturaVentajaOtra = new TextField("Otra asignatura que brindó ventaja competitiva (opcional)");
    private final CheckboxGroup<String> asignaturasInutiles = new CheckboxGroup<>();
    private final TextField asignaturaPocoUtilOtra = new TextField("Otra asignatura poco útil (opcional)");
    private final TextArea comentarioAdicional = new TextArea("Comentarios u observaciones adicionales (no incluya datos personales)");

    public SeccionCurricular() {
        setPadding(false);
        setSpacing(true);

        // PM-09: Las 4 opciones en orden 1 a 4, sin ninguna marcada inicialmente
        satisfaccionFormacion.setLabel("Grado de satisfacción con la formación recibida (1 = Totalmente en desacuerdo … 4 = Totalmente de acuerdo)");
        satisfaccionFormacion.setItems(EncuestaCatalogos.ESCALA_LIKERT_4_TEXTOS);

        concordanciaMercado.setLabel("Concordancia entre formación y requerimientos del mercado (1 = Totalmente en desacuerdo … 4 = Totalmente de acuerdo)");
        concordanciaMercado.setItems(EncuestaCatalogos.ESCALA_LIKERT_4_TEXTOS);

        aspectosUtiles.setLabel("Aspectos de la carrera que resultaron de bastante utilidad");
        aspectosUtiles.setItems(
                "La aplicación práctica de conceptos teóricos en proyectos reales.",
                "La oportunidad de realizar pasantías o prácticas profesionales.",
                "La distribución de los horarios de clases.",
                "El desarrollo de habilidades analíticas y de resolución de problemas.",
                "La colaboración de equipos multidisciplinarios para resolver problemas complejos.",
                "La enseñanza de herramientas y software específico de la industria.");

        aspectosMejorar.setLabel("Aspectos de la carrera que pueden mejorarse");
        aspectosMejorar.setItems(
                "Mayor integración de la teoría con aplicaciones prácticas en el plan de estudios.",
                "Mayor relacionamiento del estudiante con las empresas por medio de prácticas profesionales.",
                "La distribución de horarios de clases.",
                "Actualización constante del plan de estudios para atender tendencias actuales.",
                "Incremento de actividades extracurriculares.",
                "Ofrecimiento de más opciones de especialización.");

        asignaturasUtiles.setLabel("Indique 5 asignaturas que le brindaron ventaja competitiva");
        asignaturasUtiles.setItems("Introducción", "Base de Datos", "Inteligencia Artificial",
                "Redes de Computadora", "Electivas", "T.I.S.", "Básicas (Física, Cálculo, Álgebras)",
                "Planificación de Proyectos y Gestión", "Tecnología Redes Avanzadas");
        asignaturaVentajaOtra.setWidthFull();

        asignaturasInutiles.setLabel("Asignaturas que no resultaron de mucha utilidad");
        asignaturasInutiles.setItems("Básicas (Física, Cálculo, Álgebras)",
                "Aplic. Interactivas para Televisión Digital", "Telefonía IP", "Web Semánticas",
                "Graficación por Computadora", "Robótica", "Taller de Programación en Bajo Nivel",
                "Teoría de Autómatas y Leng. Formales", "Programación Funcional",
                "Teoría de Grafos", "Contabilidad Básica");
        asignaturaPocoUtilOtra.setWidthFull();

        comentarioAdicional.setWidthFull();
        comentarioAdicional.setPlaceholder("Las consultas y exportaciones públicas ocultan automáticamente correos o teléfonos.");

        add(satisfaccionFormacion, concordanciaMercado,
                aspectosUtiles, aspectosMejorar,
                asignaturasUtiles, asignaturaVentajaOtra,
                asignaturasInutiles, asignaturaPocoUtilOtra,
                comentarioAdicional);
    }

    public String getSatisfaccionFormacion() {
        return EncuestaCatalogos.likertEtiquetaDesdeEntrada(satisfaccionFormacion.getValue());
    }

    public String getConcordanciaMercado() {
        return EncuestaCatalogos.likertEtiquetaDesdeEntrada(concordanciaMercado.getValue());
    }

    public String getAsignaturaVentajaOtra() {
        String v = asignaturaVentajaOtra.getValue();
        return (v == null || v.isBlank()) ? null : v.trim();
    }

    public String getAsignaturaPocoUtilOtra() {
        String v = asignaturaPocoUtilOtra.getValue();
        return (v == null || v.isBlank()) ? null : v.trim();
    }

    public String getComentarioAdicional() {
        String v = comentarioAdicional.getValue();
        return (v == null || v.isBlank()) ? null : v.trim();
    }

    public List<RespuestaTituladoAspectoUtil> getAspectosUtiles() {
        return aspectosUtiles.getSelectedItems().stream()
                .map(a -> { var e = new RespuestaTituladoAspectoUtil(); e.setAspecto(a); return e; })
                .collect(Collectors.toList());
    }

    public List<RespuestaTituladoAspectoMejorar> getAspectosMejorar() {
        return aspectosMejorar.getSelectedItems().stream()
                .map(a -> { var e = new RespuestaTituladoAspectoMejorar(); e.setAspecto(a); return e; })
                .collect(Collectors.toList());
    }

    public List<RespuestaTituladoAsignaturaUtil> getAsignaturasUtiles() {
        return asignaturasUtiles.getSelectedItems().stream()
                .map(a -> { var e = new RespuestaTituladoAsignaturaUtil(); e.setAsignatura(a); return e; })
                .collect(Collectors.toList());
    }

    public List<RespuestaTituladoAsignaturaInutile> getAsignaturasInutiles() {
        return asignaturasInutiles.getSelectedItems().stream()
                .map(a -> { var e = new RespuestaTituladoAsignaturaInutile(); e.setAsignatura(a); return e; })
                .collect(Collectors.toList());
    }

    public void limpiar() {
        satisfaccionFormacion.clear();
        concordanciaMercado.clear();
        aspectosUtiles.clear();
        aspectosMejorar.clear();
        asignaturasUtiles.clear();
        asignaturaVentajaOtra.clear();
        asignaturasInutiles.clear();
        asignaturaPocoUtilOtra.clear();
        comentarioAdicional.clear();
    }
}
