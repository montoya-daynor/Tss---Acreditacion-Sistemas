package tss.view.componente.dashboard;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.component.upload.receivers.MemoryBuffer;
import com.vaadin.flow.server.streams.DownloadHandler;
import com.vaadin.flow.server.streams.DownloadResponse;
import tss.service.CsvTituladosImportService;
import tss.service.ImportPreview;
import tss.service.ReporteService;

import java.io.ByteArrayInputStream;

// BOTONES DE DESCARGA ANONIMIZADA (PÚBLICA), AUTORIZADA (ADMIN) Y CARGA CSV CON PREVISUALIZACIÓN (PM-03, PM-13, PM-14)
public class PanelExportacion extends HorizontalLayout {

    public PanelExportacion(ReporteService reporteService) {
        this(reporteService, null, false);
    }

    public PanelExportacion(ReporteService reporteService, CsvTituladosImportService importService) {
        this(reporteService, importService, false);
    }

    public PanelExportacion(ReporteService reporteService, CsvTituladosImportService importService, boolean esAdmin) {
        setAlignItems(FlexComponent.Alignment.CENTER);
        setSpacing(true);
        getStyle().set("flex-wrap", "wrap");

        // Exportaciones públicas SIEMPRE anonimizadas (PM-03)
        DownloadHandler excelHandler = DownloadHandler.fromInputStream(
                e -> new DownloadResponse(reporteService.exportarExcel(), "reporte_anonimizado.xlsx",
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", -1),
                "reporte_anonimizado.xlsx");
        DownloadHandler csvHandler = DownloadHandler.fromInputStream(
                e -> new DownloadResponse(reporteService.exportarCsv(), "reporte_anonimizado.csv", "text/csv", -1),
                "reporte_anonimizado.csv");

        Anchor anchorExcel = new Anchor(excelHandler, "⬇ Exportar Excel (Anonimizado)");
        Anchor anchorCsv = new Anchor(csvHandler, "⬇ Exportar CSV (Anonimizado)");
        estilizarLink(anchorExcel);
        estilizarLink(anchorCsv);

        if (esAdmin) {
            if (importService != null) {
                MemoryBuffer buffer = new MemoryBuffer();
                Upload upload = new Upload(buffer);
                upload.setAcceptedFileTypes(".csv", "text/csv");
                upload.setMaxFileSize(25 * 1024 * 1024);
                upload.setMaxFiles(1);
                upload.setDropAllowed(false);

                Button btnCargar = new Button("⬆ Cargar CSV", new Icon(VaadinIcon.UPLOAD));
                btnCargar.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
                upload.setUploadButton(btnCargar);

                upload.addSucceededListener(event -> {
                    try {
                        byte[] bytes = buffer.getInputStream().readAllBytes();
                        ImportPreview preview = importService.previsualizar(new ByteArrayInputStream(bytes));
                        new DialogoPrevisualizacionImportacion(event.getFileName(), preview, () -> {
                            var result = importService.importar(new ByteArrayInputStream(bytes));
                            Notification notif = Notification.show(result.getMensaje(),
                                    result.isExito() ? 5000 : 7000, Notification.Position.TOP_CENTER);
                            notif.addThemeVariants(result.isExito() ? NotificationVariant.LUMO_SUCCESS : NotificationVariant.LUMO_ERROR);
                            if (result.isExito()) {
                                UI ui = UI.getCurrent();
                                if (ui != null) ui.getPage().reload();
                            }
                        }).open();
                        upload.clearFileList();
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

                add(upload);
            }

            add(anchorExcel, anchorCsv);

            // Exportaciones autorizadas con contactos consentidos (SOLO ROLE_ADMIN - PM-13)
            DownloadHandler excelAuthHandler = DownloadHandler.fromInputStream(
                    e -> new DownloadResponse(reporteService.exportarExcelAutorizado(true), "reporte_autorizado_contactos.xlsx",
                            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", -1),
                    "reporte_autorizado_contactos.xlsx");
            DownloadHandler csvAuthHandler = DownloadHandler.fromInputStream(
                    e -> new DownloadResponse(reporteService.exportarCsvAutorizado(true), "reporte_autorizado_contactos.csv", "text/csv", -1),
                    "reporte_autorizado_contactos.csv");

            Anchor anchorExcelAuth = new Anchor(excelAuthHandler, "Excel (Autorizado)");
            Anchor anchorCsvAuth = new Anchor(csvAuthHandler, "CSV (Autorizado)");
            estilizarLinkAutorizado(anchorExcelAuth);
            estilizarLinkAutorizado(anchorCsvAuth);
            add(anchorExcelAuth, anchorCsvAuth);
        } else {
            add(anchorExcel, anchorCsv);
        }
    }

    private void estilizarLink(Anchor a) {
        a.getStyle()
                .set("padding", "0.4rem 0.75rem")
                .set("background", "#e2e8f0")
                .set("color", "#0f172a")
                .set("border-radius", "6px")
                .set("font-size", "0.85rem")
                .set("font-weight", "600")
                .set("text-decoration", "none");
    }

    private void estilizarLinkAutorizado(Anchor a) {
        a.getStyle()
                .set("padding", "0.4rem 0.75rem")
                .set("background", "#dcfce7")
                .set("color", "#166534")
                .set("border", "1px solid #86efac")
                .set("border-radius", "6px")
                .set("font-size", "0.85rem")
                .set("font-weight", "600")
                .set("text-decoration", "none");
    }
}
