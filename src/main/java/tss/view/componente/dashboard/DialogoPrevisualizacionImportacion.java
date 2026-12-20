package tss.view.componente.dashboard;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.details.Details;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import tss.service.ImportPreview;

/**
 * Diálogo de previsualización y validación previa antes de guardar un archivo CSV/Excel (PM-10, PM-12, PM-14).
 */
public class DialogoPrevisualizacionImportacion extends Dialog {

    public DialogoPrevisualizacionImportacion(String nombreArchivo, ImportPreview preview, Runnable onConfirmar) {
        setHeaderTitle("Previsualización de importación: " + nombreArchivo);
        setWidth("700px");
        setMaxWidth("95vw");

        VerticalLayout body = new VerticalLayout();
        body.setPadding(false);
        body.setSpacing(true);

        // Tarjeta de resumen de conteos
        Div resumen = new Div();
        resumen.getStyle()
                .set("display", "grid")
                .set("grid-template-columns", "repeat(auto-fit, minmax(120px, 1fr))")
                .set("gap", "0.5rem")
                .set("width", "100%");

        resumen.add(
                cajaConteo("Filas válidas", String.valueOf(preview.filasValidas()), "#166534", "#dcfce7"),
                cajaConteo("Duplicadas", String.valueOf(preview.filasDuplicadas()), "#854d0e", "#fef9c3"),
                cajaConteo("Rechazadas", String.valueOf(preview.filasRechazadas()), "#991b1b", "#fee2e2"),
                cajaConteo("Vacías", String.valueOf(preview.filasVacias()), "#475569", "#f1f5f9")
        );
        body.add(resumen);

        // Columnas obligatorias faltantes
        if (!preview.columnasObligatoriasFaltantes().isEmpty()) {
            body.add(seccionAlerta("Columnas obligatorias faltantes",
                    String.join(", ", preview.columnasObligatoriasFaltantes()), "#fee2e2", "#991b1b"));
        }

        // Columnas no reconocidas (PM-14)
        if (!preview.columnasNoReconocidas().isEmpty()) {
            body.add(seccionAlerta(
                    "Columnas no reconocidas — revise sus títulos (" + preview.columnasNoReconocidas().size() + ")",
                    String.join(", ", preview.columnasNoReconocidas()), "#fef3c7", "#92400e"));
        }

        // Columnas reconocidas
        if (!preview.columnasReconocidas().isEmpty()) {
            Details detRec = new Details(
                    "Columnas reconocidas (" + preview.columnasReconocidas().size() + ")",
                    new Span(String.join(", ", preview.columnasReconocidas())));
            detRec.setOpened(false);
            body.add(detRec);
        }

        // Errores detallados por fila (PM-10)
        if (!preview.errores().isEmpty()) {
            UnorderedList ul = new UnorderedList();
            preview.errores().stream().limit(25).forEach(err -> ul.add(new ListItem(err)));
            if (preview.errores().size() > 25) {
                ul.add(new ListItem("... y " + (preview.errores().size() - 25) + " error(es) adicional(es)."));
            }
            Div boxErr = new Div(negrita("Errores detectados (corrija el archivo antes de importar):"), ul);
            boxErr.getStyle()
                    .set("background", "#fef2f2")
                    .set("border-left", "4px solid #dc2626")
                    .set("padding", "0.75rem 1rem")
                    .set("font-size", "0.85rem")
                    .set("color", "#7f1d1d")
                    .set("max-height", "200px")
                    .set("overflow-y", "auto")
                    .set("width", "100%");
            body.add(boxErr);
        }

        // Advertencias (duplicados, etc.)
        if (!preview.advertencias().isEmpty()) {
            UnorderedList ul = new UnorderedList();
            preview.advertencias().stream().limit(20).forEach(adv -> ul.add(new ListItem(adv)));
            if (preview.advertencias().size() > 20) {
                ul.add(new ListItem("... y " + (preview.advertencias().size() - 20) + " aviso(s) adicional(es)."));
            }
            Div boxAdv = new Div(negrita("Avisos:"), ul);
            boxAdv.getStyle()
                    .set("background", "#fffbeb")
                    .set("border-left", "4px solid #d97706")
                    .set("padding", "0.75rem 1rem")
                    .set("font-size", "0.85rem")
                    .set("color", "#78350f")
                    .set("max-height", "160px")
                    .set("overflow-y", "auto")
                    .set("width", "100%");
            body.add(boxAdv);
        }

        add(body);

        Button btnCancelar = new Button("Cancelar", e -> close());
        Button btnConfirmar = new Button("Confirmar e importar (" + preview.filasValidas() + " nuevas)", e -> {
            close();
            onConfirmar.run();
        });
        btnConfirmar.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        btnConfirmar.setEnabled(preview.puedeImportar());

        getFooter().add(btnCancelar, btnConfirmar);
    }

    private Div cajaConteo(String label, String valor, String color, String bg) {
        Div box = new Div();
        box.getStyle()
                .set("background", bg)
                .set("border-radius", "8px")
                .set("padding", "0.6rem")
                .set("text-align", "center");
        Span v = new Span(valor);
        v.getStyle().set("display", "block").set("font-size", "1.4rem").set("font-weight", "800").set("color", color);
        Span l = new Span(label);
        l.getStyle().set("font-size", "0.75rem").set("color", color).set("font-weight", "600");
        box.add(v, l);
        return box;
    }

    private Div seccionAlerta(String titulo, String contenido, String bg, String color) {
        Div d = new Div();
        d.getStyle()
                .set("background", bg)
                .set("color", color)
                .set("padding", "0.65rem 0.9rem")
                .set("border-radius", "6px")
                .set("font-size", "0.85rem")
                .set("width", "100%");
        d.add(negrita(titulo + ": "), new Span(contenido));
        return d;
    }

    private Span negrita(String texto) {
        Span s = new Span(texto);
        s.getStyle().set("font-weight", "700");
        return s;
    }
}
