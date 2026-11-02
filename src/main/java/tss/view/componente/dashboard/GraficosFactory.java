package tss.view.componente.dashboard;

import tss.entity.RespuestaTitulado;
import tss.service.MetricaEstadistica;
import tss.service.ReporteService;
import tss.view.EChartsComponent;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.Locale;
import java.util.stream.Collectors;

// FÁBRICA DE GRÁFICOS ECHARTS PARA EL DASHBOARD
public class GraficosFactory {

    private final ReporteService reporteService;

    public GraficosFactory(ReporteService reporteService) {
        this.reporteService = reporteService;
    }

    // GRÁFICO DE BARRAS HORIZONTALES PARA UNA VARIABLE CATEGÓRICA
    public EChartsComponent barras(List<RespuestaTitulado> datos,
            Function<RespuestaTitulado, String> extractor, String titulo) {
        Map<String, Long> freq = reporteService.frecuenciaPor(datos, extractor);
        String cats = freq.keySet().stream()
                .map(k -> "\"" + k.replace("\"", "\\\"") + "\"")
                .collect(Collectors.joining(","));
        String vals = freq.values().stream().map(String::valueOf).collect(Collectors.joining(","));

        String json = """
            {
              "tooltip": {},
              "title": { "text": "%s", "left": "center" },
              "xAxis": { "type": "value" },
              "yAxis": { "type": "category", "data": [%s] },
              "series": [{ "type": "bar", "data": [%s],
                "label": { "show": true, "position": "right" } }]
            }
            """.formatted(titulo, cats, vals);

        EChartsComponent chart = new EChartsComponent();
        chart.setOptions(json);
        return chart;
    }

    // GRÁFICO DE BARRAS HORIZONTALES A PARTIR DE UNA LISTA ORDENADA DE FRECUENCIAS
    public EChartsComponent barrasDesdeFrecuencia(List<Map<String, Object>> filas, String titulo) {
        String cats = filas.stream()
                .map(f -> "\"" + f.get("categoria").toString().replace("\"", "\\\"") + "\"")
                .collect(Collectors.joining(","));
        String vals = filas.stream()
                .map(f -> f.get("cantidad").toString())
                .collect(Collectors.joining(","));

        String json = """
            {
              "tooltip": {},
              "title": { "text": "%s", "left": "center" },
              "xAxis": { "type": "value" },
              "yAxis": { "type": "category", "data": [%s], "inverse": true },
              "series": [{ "type": "bar", "data": [%s],
                "label": { "show": true, "position": "right" } }]
            }
            """.formatted(titulo, cats, vals);

        EChartsComponent chart = new EChartsComponent();
        chart.setOptions(json);
        return chart;
    }

    // GRÁFICO DE TORTA / DONA PARA UNA VARIABLE CATEGÓRICA
    public EChartsComponent torta(List<RespuestaTitulado> datos,
            Function<RespuestaTitulado, String> extractor, String titulo) {
        Map<String, Long> freq = reporteService.frecuenciaPor(datos, extractor);
        StringBuilder data = new StringBuilder();
        for (Map.Entry<String, Long> entry : freq.entrySet()) {
            if (data.length() > 0) data.append(",");
            data.append(String.format("{\"value\": %d, \"name\": \"%s\"}",
                    entry.getValue(), entry.getKey().replace("\"", "\\\"")));
        }

        String json = """
            {
              "tooltip": { "trigger": "item", "formatter": "{b}: {c} ({d}%%)" },
              "legend": { "orient": "horizontal", "bottom": "0%%", "left": "center" },
              "series": [
                {
                  "name": "%s",
                  "type": "pie",
                  "radius": ["35%%", "65%%"],
                  "center": ["50%%", "45%%"],
                  "avoidLabelOverlap": true,
                  "itemStyle": { "borderRadius": 6, "borderColor": "#fff", "borderWidth": 2 },
                  "label": { "show": true, "formatter": "{b}: {d}%%" },
                  "emphasis": { "label": { "show": true, "fontSize": 13, "fontWeight": "bold" } },
                  "data": [%s]
                }
              ]
            }
            """.formatted(titulo, data.toString());

        EChartsComponent chart = new EChartsComponent();
        chart.setOptions(json);
        return chart;
    }

    // GRÁFICO RADAR COMPARANDO SATISFACCIÓN VS CONCORDANCIA
    public EChartsComponent radar(List<RespuestaTitulado> datos) {
        String[] cats = {"Totalmente de acuerdo", "De acuerdo",
                         "En desacuerdo", "Totalmente en desacuerdo"};

        Map<String, Long> sat  = reporteService.frecuenciaPor(datos, RespuestaTitulado::getSatisfaccionFormacion);
        Map<String, Long> conc = reporteService.frecuenciaPor(datos, RespuestaTitulado::getConcordanciaMercado);
        long maxVal = Math.max(
            sat.values().stream().mapToLong(Long::longValue).max().orElse(1),
            conc.values().stream().mapToLong(Long::longValue).max().orElse(1)
        ) + 1;

        StringBuilder ind = new StringBuilder(), sv = new StringBuilder(), cv = new StringBuilder();
        for (String cat : cats) {
            if (ind.length() > 0) { ind.append(","); sv.append(","); cv.append(","); }
            ind.append("{\"name\":\"").append(cat).append("\",\"max\":").append(maxVal).append("}");
            sv.append(sat.getOrDefault(cat, 0L));
            cv.append(conc.getOrDefault(cat, 0L));
        }

        String json = """
            {
              "tooltip": {},
              "legend": { "data": ["Satisfacción", "Concordancia"] },
              "radar": { "indicator": [%s] },
              "series": [{ "type": "radar", "data": [
                { "value": [%s], "name": "Satisfacción" },
                { "value": [%s], "name": "Concordancia" }
              ]}]
            }
            """.formatted(ind, sv, cv);

        EChartsComponent chart = new EChartsComponent();
        chart.setOptions(json);
        return chart;
    }

    // MAPA DE CALOR CRUZANDO SATISFACCIÓN VS ÁREA DE INTERÉS (NORMALIZADO n = 123)
    public EChartsComponent mapaCalor(List<RespuestaTitulado> datos) {
        String[] filas    = {"Totalmente en desacuerdo", "En desacuerdo",
                             "De acuerdo", "Totalmente de acuerdo"};
        String[] columnas = {"IA", "Ingeniería de Software", "Redes y Seguridad",
                             "Base de Datos", "Robótica"};

        Map<String, Map<String, Long>> matriz = reporteService.calcularMatrizSatisfaccionVsArea(datos);

        long maxVal = 0;
        StringBuilder puntos = new StringBuilder();
        for (int i = 0; i < filas.length; i++) {
            for (int j = 0; j < columnas.length; j++) {
                long val = matriz.getOrDefault(filas[i], Map.of()).getOrDefault(columnas[j], 0L);
                if (val > maxVal) maxVal = val;
                if (puntos.length() > 0) puntos.append(",");
                puntos.append("[").append(j).append(",").append(i).append(",").append(val).append("]");
            }
        }
        if (maxVal == 0) maxVal = 37;

        String xCats = Arrays.stream(columnas).map(c -> "\"" + c + "\"").collect(Collectors.joining(","));
        String yCats = Arrays.stream(filas).map(f -> "\"" + f + "\"").collect(Collectors.joining(","));

        String json = """
            {
              "tooltip": {
                "position": "top",
                "formatter": "{b}: {c}"
              },
              "grid": { "height": "58%%", "top": "10%%", "bottom": "22%%" },
              "xAxis": {
                "type": "category",
                "data": [%s],
                "splitArea": { "show": true },
                "axisLabel": { "interval": 0, "rotate": 0 }
              },
              "yAxis": {
                "type": "category",
                "data": [%s],
                "splitArea": { "show": true }
              },
              "visualMap": {
                "min": 0,
                "max": %d,
                "calculable": true,
                "orient": "horizontal",
                "left": "center",
                "bottom": "2%%",
                "inRange": {
                  "color": ["#f0fdf4", "#bbf7d0", "#4ade80", "#16a34a", "#0f766e", "#003366"]
                }
              },
              "series": [{
                "type": "heatmap",
                "data": [%s],
                "label": {
                  "show": true,
                  "fontWeight": "bold"
                },
                "emphasis": {
                  "itemStyle": { "shadowBlur": 10, "shadowColor": "rgba(0, 0, 0, 0.5)" }
                }
              }]
            }
            """.formatted(xCats, yCats, maxVal, puntos);

        EChartsComponent chart = new EChartsComponent();
        chart.setOptions(json);
        return chart;
    }

    // GRÁFICO COMPARATIVO DE MÉTRICAS ESTADÍSTICAS: MEDIA VS MEDIANA Y DESVIACIÓN
    public EChartsComponent metricasEstadisticas(List<MetricaEstadistica> metricas) {
        String categorias = metricas.stream()
                .map(m -> "\"" + m.variable().replace("\"", "\\\"") + "\"")
                .collect(Collectors.joining(","));
        String medias = metricas.stream()
                .map(m -> String.valueOf(m.media()))
                .collect(Collectors.joining(","));
        String medianas = metricas.stream()
                .map(m -> String.valueOf(m.mediana()))
                .collect(Collectors.joining(","));
        String desviaciones = metricas.stream()
                .map(m -> String.valueOf(m.desviacionEstandar()))
                .collect(Collectors.joining(","));

        String json = """
            {
              "tooltip": { "trigger": "axis" },
              "legend": { "data": ["Media (x̄)", "Mediana (Me)", "Desv. Estándar (s)"] },
              "grid": { "bottom": "20%%" },
              "xAxis": {
                "type": "category",
                "data": [%s],
                "axisLabel": { "interval": 0, "rotate": 15 }
              },
              "yAxis": { "type": "value" },
              "series": [
                {
                  "name": "Media (x̄)",
                  "type": "bar",
                  "data": [%s],
                  "itemStyle": { "color": "#003366" },
                  "label": { "show": true, "position": "top" }
                },
                {
                  "name": "Mediana (Me)",
                  "type": "bar",
                  "data": [%s],
                  "itemStyle": { "color": "#007acc" },
                  "label": { "show": true, "position": "top" }
                },
                {
                  "name": "Desv. Estándar (s)",
                  "type": "line",
                  "data": [%s],
                  "itemStyle": { "color": "#d97706" },
                  "label": { "show": true, "position": "top" }
                }
              ]
            }
            """.formatted(categorias, medias, medianas, desviaciones);

        EChartsComponent chart = new EChartsComponent();
        chart.setOptions(json);
        return chart;
    }

    // ─── GRÁFICOS DE CALIDAD Y VALIDACIÓN (FASE 3 - NORMA METODOLÓGICA) ──────────

    // 1. DIAGRAMA DE CAJA Y BIGOTES (BOXPLOT) CON VALORES ATÍPICOS (OUTLIERS)
    public EChartsComponent boxplotConOutliers(MetricaEstadistica m, String etiquetaVariable, String unidad) {
        double iqr = m.iqr() > 0 ? m.iqr() : (m.q3() - m.q1());
        double limSup = m.q3() + 1.5 * iqr;
        double bigoteSup = m.outliers().isEmpty() ? m.max() : limSup;
        double bigoteInf = m.min();

        // Outliers con formato JSON estrictamente válido y nombres para tooltips amigables
        String outliersJson = m.outliers().stream()
                .map(v -> String.format(Locale.US,
                        "{\"name\": \"Outlier: %.0f %s\", \"value\": [0, %.2f]}",
                        v, unidad, v))
                .collect(Collectors.joining(","));

        String boxData = String.format(Locale.US, "[%.2f, %.2f, %.2f, %.2f, %.2f]",
                bigoteInf, m.q1(), m.mediana(), m.q3(), bigoteSup);

        String json = """
            {
              "tooltip": {
                "trigger": "item",
                "axisPointer": { "type": "shadow" }
              },
              "toolbox": {
                "top": 5,
                "right": 15,
                "feature": {
                  "saveAsImage": { "title": "Descargar PNG" }
                }
              },
              "legend": {
                "top": 5,
                "left": "center",
                "icon": "roundRect",
                "data": ["Distribución", "Outliers"],
                "textStyle": { "fontSize": 12, "color": "#475569" }
              },
              "grid": {
                "top": 45,
                "left": 50,
                "right": 30,
                "bottom": 55,
                "containLabel": true
              },
              "xAxis": {
                "type": "category",
                "data": ["%s"],
                "axisLabel": {
                  "fontSize": 12,
                  "fontWeight": "600",
                  "color": "#1e293b",
                  "margin": 14
                }
              },
              "yAxis": {
                "type": "value",
                "name": "%s",
                "nameTextStyle": { "color": "#64748b", "fontSize": 11, "padding": [0, 0, 0, 8] },
                "splitLine": { "lineStyle": { "type": "dashed", "color": "#e2e8f0" } }
              },
              "series": [
                {
                  "name": "Distribución",
                  "type": "boxplot",
                  "boxWidth": [36, 56],
                  "data": [
                    %s
                  ],
                  "itemStyle": {
                    "borderColor": "#0284c7",
                    "borderWidth": 2,
                    "color": "#e0f2fe"
                  }
                },
                {
                  "name": "Outliers",
                  "type": "scatter",
                  "data": [%s],
                  "itemStyle": {
                    "color": "#ef4444",
                    "borderColor": "#ffffff",
                    "borderWidth": 2,
                    "shadowBlur": 4,
                    "shadowColor": "rgba(239, 68, 68, 0.4)"
                  },
                  "symbolSize": 10
                }
              ]
            }
            """.formatted(etiquetaVariable, unidad, boxData, outliersJson);

        EChartsComponent chart = new EChartsComponent();
        chart.setOptions(json);
        return chart;
    }

    // 2. HISTOGRAMA Y POLÍGONO DE FRECUENCIAS (REGLA DE STURGES)
    public EChartsComponent histogramaPoligono(List<tss.service.IntervaloFrecuencia> intervalos, String titulo, String unidadX) {
        String categorias = intervalos.stream()
                .map(i -> "\"" + i.intervalo().replace("\"", "\\\"") + "\"")
                .collect(Collectors.joining(","));

        String frecuencias = intervalos.stream()
                .map(i -> String.valueOf(i.frecuenciaAbsoluta()))
                .collect(Collectors.joining(","));

        String json = """
            {
              "tooltip": {
                "trigger": "axis",
                "axisPointer": { "type": "shadow" }
              },
              "toolbox": {
                "top": 5,
                "right": 15,
                "feature": {
                  "saveAsImage": { "title": "Descargar PNG" }
                }
              },
              "legend": {
                "top": 5,
                "left": "center",
                "icon": "roundRect",
                "data": ["Frecuencia Absoluta (fi)", "Polígono de Tendencia"],
                "textStyle": { "fontSize": 12, "color": "#475569" }
              },
              "grid": {
                "top": 45,
                "left": 50,
                "right": 30,
                "bottom": 55,
                "containLabel": true
              },
              "xAxis": {
                "type": "category",
                "data": [%s],
                "axisLabel": {
                  "interval": 0,
                  "rotate": 25,
                  "fontSize": 10,
                  "color": "#475569",
                  "margin": 14
                }
              },
              "yAxis": {
                "type": "value",
                "name": "Graduados (fi)",
                "nameTextStyle": { "color": "#64748b", "fontSize": 11, "padding": [0, 0, 0, 8] },
                "splitLine": { "lineStyle": { "type": "dashed", "color": "#e2e8f0" } }
              },
              "series": [
                {
                  "name": "Frecuencia Absoluta (fi)",
                  "type": "bar",
                  "barWidth": "80%%",
                  "data": [%s],
                  "itemStyle": {
                    "color": "#0284c7",
                    "borderRadius": [4, 4, 0, 0]
                  },
                  "label": {
                    "show": true,
                    "position": "top",
                    "fontSize": 11,
                    "color": "#0369a1",
                    "fontWeight": "bold"
                  }
                },
                {
                  "name": "Polígono de Tendencia",
                  "type": "line",
                  "smooth": true,
                  "data": [%s],
                  "itemStyle": { "color": "#d97706" },
                  "lineStyle": { "width": 3 }
                }
              ]
            }
            """.formatted(categorias, frecuencias, frecuencias);

        EChartsComponent chart = new EChartsComponent();
        chart.setOptions(json);
        return chart;
    }

    // 3. OJIVA (CURVA DE FRECUENCIA ACUMULADA PORCENTUAL)
    public EChartsComponent ojivaPorcentual(List<tss.service.IntervaloFrecuencia> intervalos, String titulo) {
        StringBuilder cats = new StringBuilder();
        if (!intervalos.isEmpty()) {
            cats.append("\"").append(String.format(Locale.US, "%.1f", intervalos.get(0).limiteInferior())).append("\"");
        }
        for (tss.service.IntervaloFrecuencia inv : intervalos) {
            cats.append(",\"").append(String.format(Locale.US, "%.1f", inv.limiteSuperior())).append("\"");
        }

        long totalN = intervalos.isEmpty() ? 1 : intervalos.get(intervalos.size() - 1).frecuenciaAcumulada();
        StringBuilder valsAcum = new StringBuilder("0.0");
        for (tss.service.IntervaloFrecuencia inv : intervalos) {
            double pctAcum = Math.round((inv.frecuenciaAcumulada() * 100.0 / totalN) * 100.0) / 100.0;
            valsAcum.append(",").append(String.format(Locale.US, "%.2f", pctAcum));
        }

        String json = """
            {
              "tooltip": {
                "trigger": "axis",
                "formatter": "{b} meses: {c}%% acumulado"
              },
              "toolbox": {
                "top": 5,
                "right": 15,
                "feature": {
                  "saveAsImage": { "title": "Descargar PNG" }
                }
              },
              "legend": {
                "top": 5,
                "left": "center",
                "icon": "roundRect",
                "data": ["Ojiva (%% Acumulado)"],
                "textStyle": { "fontSize": 12, "color": "#475569" }
              },
              "grid": {
                "top": 45,
                "left": 50,
                "right": 40,
                "bottom": 45,
                "containLabel": true
              },
              "xAxis": {
                "type": "category",
                "name": "Meses",
                "nameLocation": "end",
                "nameTextStyle": { "color": "#64748b", "fontSize": 11, "padding": [0, 0, 0, 8] },
                "data": [%s],
                "axisLabel": { "fontSize": 11, "color": "#475569", "margin": 10 }
              },
              "yAxis": {
                "type": "value",
                "name": "%% Acumulado",
                "nameTextStyle": { "color": "#64748b", "fontSize": 11, "padding": [0, 0, 0, 8] },
                "max": 100,
                "axisLabel": { "formatter": "{value}%%", "fontSize": 11 },
                "splitLine": { "lineStyle": { "type": "dashed", "color": "#e2e8f0" } }
              },
              "series": [
                {
                  "name": "Ojiva (%% Acumulado)",
                  "type": "line",
                  "smooth": true,
                  "data": [%s],
                  "areaStyle": { "color": "rgba(2, 132, 199, 0.12)" },
                  "itemStyle": { "color": "#0284c7" },
                  "lineStyle": { "width": 3 },
                  "label": {
                    "show": true,
                    "position": "top",
                    "formatter": "{c}%%",
                    "fontSize": 10,
                    "color": "#0369a1",
                    "fontWeight": "bold"
                  }
                }
              ]
            }
            """.formatted(cats.toString(), valsAcum.toString());

        EChartsComponent chart = new EChartsComponent();
        chart.setOptions(json);
        return chart;
    }
}
