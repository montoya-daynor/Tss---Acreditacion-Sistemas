package tss.service;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.*;
import org.springframework.stereotype.Service;
import tss.entity.RespuestaTitulado;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ReporteService {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final RespuestaTituladoService tituladoService;
    private final PrivacidadService privacidadService = new PrivacidadService();

    public ReporteService(RespuestaTituladoService tituladoService) {
        this.tituladoService = tituladoService;
    }

    // CALCULA FRECUENCIA ABSOLUTA DE UN CAMPO CATEGÓRICO
    public Map<String, Long> frecuenciaPor(List<RespuestaTitulado> datos,
            Function<RespuestaTitulado, String> extractor) {
        return datos.stream()
                .filter(r -> extractor.apply(r) != null)
                .collect(Collectors.groupingBy(extractor, LinkedHashMap::new, Collectors.counting()));
    }

    // GENERA MATRIZ DE FRECUENCIA CRUZADA ENTRE DOS VARIABLES
    public Map<String, Map<String, Long>> matrizCruzada(List<RespuestaTitulado> datos,
            Function<RespuestaTitulado, String> filaFn,
            Function<RespuestaTitulado, String> columnaFn) {
        Map<String, Map<String, Long>> matriz = new LinkedHashMap<>();
        datos.stream()
                .filter(r -> filaFn.apply(r) != null && columnaFn.apply(r) != null)
                .forEach(r -> matriz
                        .computeIfAbsent(filaFn.apply(r), k -> new LinkedHashMap<>())
                        .merge(columnaFn.apply(r), 1L, Long::sum));
        return matriz;
    }

    // NORMALIZACIÓN BÁSICA DE TEXTO: TRIM, MINÚSCULAS Y SIN TILDES
    public static String normalizarTextoBasico(String s) {
        if (s == null) return null;
        String t = s.trim().toLowerCase();
        t = java.text.Normalizer.normalize(t, java.text.Normalizer.Form.NFD);
        t = t.replaceAll("\\p{M}", "");
        return t.replaceAll("\\s+", " ");
    }

    // NORMALIZACIÓN DE SATISFACCIÓN SEGÚN REGLA
    public String normalizarSatisfaccionFormacion(String s) {
        String t = normalizarTextoBasico(s);
        if (t == null || t.isEmpty() || t.equals("-") || t.equals("n/a")) return null;
        if (t.contains("totalmente") && t.contains("desacuerdo")) {
            return "Totalmente en desacuerdo";
        }
        if (t.contains("totalmente") && t.contains("acuerdo")) {
            return "Totalmente de acuerdo";
        }
        if (t.contains("desacuerdo")) {
            return "En desacuerdo";
        }
        if (t.contains("acuerdo") || t.contains("satisfecho")) {
            return "De acuerdo";
        }
        return null;
    }

    // NORMALIZACIÓN DE ÁREAS SEGÚN REGLA
    public String normalizarAreaInteresPosgrado(String s) {
        String t = normalizarTextoBasico(s);
        if (t == null || t.isEmpty() || t.equals("-") || t.equals("n/a")) return null;
        if (t.equals("ia") || t.contains("inteligencia artificial")) {
            return "IA";
        }
        if (t.contains("software")) {
            return "Ingeniería de Software";
        }
        if (t.contains("red") || t.contains("seguridad")) {
            return "Redes y Seguridad";
        }
        if (t.contains("base") || t.contains("dato")) {
            return "Base de Datos";
        }
        if (t.contains("robotica")) {
            return "Robótica";
        }
        return null;
    }

    // MATRIZ CRUZADA NORMALIZADA: SATISFACCIÓN VS ÁREA DE INTERÉS (n = 123)
    public Map<String, Map<String, Long>> calcularMatrizSatisfaccionVsArea(List<RespuestaTitulado> datos) {
        Map<String, Map<String, Long>> matriz = new LinkedHashMap<>();
        for (RespuestaTitulado r : datos) {
            String sat = normalizarSatisfaccionFormacion(r.getSatisfaccionFormacion());
            String area = normalizarAreaInteresPosgrado(r.getAreaInteresPosgrado());
            if (sat != null && area != null) {
                matriz.computeIfAbsent(sat, k -> new LinkedHashMap<>())
                      .merge(area, 1L, Long::sum);
            }
        }
        return matriz;
    }

    // CÁLCULO DE MÉTRICAS ESTADÍSTICAS COMPLETAS (TENDENCIA CENTRAL, DISPERSIÓN, POSICIÓN Y CALIDAD)
    public MetricaEstadistica calcularMetrica(String nombreVariable, List<Double> valores) {
        if (valores == null || valores.isEmpty()) {
            return new MetricaEstadistica(nombreVariable, 0.0, 0.0, 0.0, 0.0, 0.0, 0);
        }
        List<Double> ordenados = valores.stream().filter(Objects::nonNull).sorted().toList();
        if (ordenados.isEmpty()) {
            return new MetricaEstadistica(nombreVariable, 0.0, 0.0, 0.0, 0.0, 0.0, 0);
        }
        int n = ordenados.size();

        double suma = ordenados.stream().mapToDouble(Double::doubleValue).sum();
        double media = suma / n;

        double mediana = calcularMediana(ordenados);
        double moda = calcularModa(ordenados);

        double varianza = 0.0;
        if (n > 1) {
            double sumCuadrados = 0.0;
            for (double v : ordenados) {
                sumCuadrados += Math.pow(v - media, 2);
            }
            varianza = sumCuadrados / (n - 1);
        }
        double desvEstandar = Math.sqrt(varianza);
        double cv = media != 0.0 ? (desvEstandar / media) * 100.0 : 0.0;

        double min = ordenados.get(0);
        double max = ordenados.get(n - 1);
        double rango = max - min;

        double[] cuartiles = calcularCuartiles(ordenados);
        double q1Raw = cuartiles[0];
        double q2Raw = cuartiles[1];
        double q3Raw = cuartiles[2];
        double iqrRaw = Math.max(0.0, q3Raw - q1Raw);

        double p90 = calcularPercentil(ordenados, 90.0);
        // PM-17: Detectar outliers con cuartiles e IQR sin redondeo intermedio
        List<Double> outliers = detectarOutliers(ordenados, q1Raw, q3Raw);
        String asimetria = determinarAsimetria(media, mediana);

        return new MetricaEstadistica(
                nombreVariable,
                redondear(media, 2),
                redondear(mediana, 2),
                redondear(moda, 2),
                redondear(varianza, 2),
                redondear(desvEstandar, 2),
                redondear(cv, 2),
                redondear(min, 2),
                redondear(max, 2),
                redondear(rango, 2),
                redondear(q1Raw, 2),
                redondear(q2Raw, 2),
                redondear(q3Raw, 2),
                redondear(iqrRaw, 2),
                redondear(p90, 2),
                outliers,
                asimetria,
                n
        );
    }

    // GENERA EL CONJUNTO DE MÉTRICAS ESTADÍSTICAS DEL ESTUDIO
    public List<MetricaEstadistica> calcularEstadisticasDescriptivas(List<RespuestaTitulado> datos) {
        List<MetricaEstadistica> metricas = new ArrayList<>();

        // 1. Años de Vida Profesional
        List<Double> aniosProf = datos.stream()
                .map(RespuestaTitulado::getAniosVidaProfesionalDecimalCalculado)
                .filter(Objects::nonNull)
                .toList();
        metricas.add(calcularMetrica("Años de Vida Profesional", aniosProf));

        // 2. Años Desempleado / Búsqueda
        List<Double> aniosDesemp = datos.stream()
                .map(RespuestaTitulado::getAniosDesempleadoDecimalCalculado)
                .filter(Objects::nonNull)
                .toList();
        metricas.add(calcularMetrica("Años de Búsqueda Laboral", aniosDesemp));

        // 3. Grado de Satisfacción con la Formación (Escala 1 a 4)
        List<Double> satisfaccion = datos.stream()
                .map(RespuestaTitulado::getSatisfaccionFormacion)
                .filter(Objects::nonNull)
                .map(this::convertirLikertANumero)
                .filter(Objects::nonNull)
                .toList();
        metricas.add(calcularMetrica("Satisfacción con Formación (1-4)", satisfaccion));

        // 4. Concordancia Formación vs. Mercado (Escala 1 a 4)
        List<Double> concordancia = datos.stream()
                .map(RespuestaTitulado::getConcordanciaMercado)
                .filter(Objects::nonNull)
                .map(this::convertirLikertANumero)
                .filter(Objects::nonNull)
                .toList();
        metricas.add(calcularMetrica("Concordancia Formación vs. Mercado (1-4)", concordancia));

        return metricas;
    }

    // PM-09: Conversión unificada de Likert 1–4 (acepta tanto "1 - ..." como texto solo)
    private Double convertirLikertANumero(String texto) {
        Integer codigo = EncuestaCatalogos.likertCodigo(texto);
        return codigo != null ? codigo.doubleValue() : null;
    }

    private double redondear(double valor, int decimales) {
        double factor = Math.pow(10, decimales);
        return Math.round(valor * factor) / factor;
    }

    // ─── HU1: PERFIL Y EMPLEABILIDAD ────────────────────────────────────────────

    // RESUMEN ESTADÍSTICO DE ANTIGÜEDAD PROFESIONAL Y DESEMPLEO PARA LOS 4 KPI CARDS
    public Map<String, Object> calcularResumenAntigüedad(List<RespuestaTitulado> datos) {
        Map<String, Object> resultado = new LinkedHashMap<>();

        int total = datos.size();
        resultado.put("totalEncuestados", total);

        List<Double> aniosProf = datos.stream()
                .map(RespuestaTitulado::getAniosVidaProfesionalDecimalCalculado)
                .filter(Objects::nonNull)
                .sorted().toList();

        List<Double> mesesDesemp = datos.stream()
                .map(r -> {
                    if (r.getMesesDesempleo() != null) return r.getMesesDesempleo().doubleValue();
                    if (r.getAniosDesempleoDecimal() != null) return r.getAniosDesempleoDecimal() * 12.0;
                    return null;
                })
                .filter(Objects::nonNull)
                .sorted().toList();

        List<Double> aniosDesemp = mesesDesemp.stream()
                .map(m -> m / 12.0)
                .sorted().toList();

        int nDesemp = mesesDesemp.size();
        double medianaMeses = 0.0;
        double medianaDesempAnios = 0.0;
        if (nDesemp > 0) {
            medianaMeses = nDesemp % 2 == 1
                    ? mesesDesemp.get(nDesemp / 2)
                    : (mesesDesemp.get((nDesemp / 2) - 1) + mesesDesemp.get(nDesemp / 2)) / 2.0;
            // Calculada desde meses sin redondeos intermedios: 10.5 / 12.0 = 0.875
            medianaDesempAnios = medianaMeses / 12.0;
        }

        resultado.put("mediaAntigüedad",    aniosProf.isEmpty()  ? 0.0 : redondear(aniosProf.stream().mapToDouble(Double::doubleValue).average().orElse(0), 2));
        resultado.put("medianaAntigüedad",  calcularMediana(aniosProf));
        resultado.put("desvAntigüedad",     calcularDesv(aniosProf));
        resultado.put("nAntigüedad",        aniosProf.size());

        resultado.put("mediaDesempleo",        aniosDesemp.isEmpty() ? 0.0 : redondear(aniosDesemp.stream().mapToDouble(Double::doubleValue).average().orElse(0), 2));
        resultado.put("medianaDesempleo",      redondear(medianaDesempAnios, 2));
        resultado.put("medianaDesempleoMeses", redondear(medianaMeses, 1));
        resultado.put("desvDesempleo",         calcularDesv(aniosDesemp));
        resultado.put("nDesempleo",            nDesemp);

        return resultado;
    }

    // SEGMENTACIÓN POR MADUREZ PROFESIONAL (JUNIOR ≤3 AÑOS / SENIOR >3 AÑOS)
    public Map<String, Object> calcularSegmentacionMadurez(List<RespuestaTitulado> datos) {
        Map<String, Object> resultado = new LinkedHashMap<>();
        int total = datos.size();

        long junior = datos.stream()
                .filter(r -> r.getAniosVidaProfesional() != null && r.getAniosVidaProfesional() <= 3)
                .count();
        long senior = datos.stream()
                .filter(r -> r.getAniosVidaProfesional() != null && r.getAniosVidaProfesional() > 3)
                .count();
        long sinDato = total - junior - senior;

        double pctJunior = total > 0 ? redondear(junior * 100.0 / total, 1) : 0.0;
        double pctSenior = total > 0 ? redondear(senior * 100.0 / total, 1) : 0.0;

        resultado.put("junior",    junior);
        resultado.put("senior",    senior);
        resultado.put("sinDato",   sinDato);
        resultado.put("pctJunior", pctJunior);
        resultado.put("pctSenior", pctSenior);
        resultado.put("total",     total);
        return resultado;
    }

    // TASA DE INSERCIÓN LABORAL ACTIVA (TRABAJANDO + EMPRENDIENDO)
    public double calcularTasaInsercionActiva(List<RespuestaTitulado> datos) {
        long activos = datos.stream()
                .filter(r -> r.getSituacionLaboral() != null && (
                        r.getSituacionLaboral().contains("trabajando en una organización") ||
                        r.getSituacionLaboral().contains("EMPRENDIMIENTO") ||
                        r.getSituacionLaboral().toLowerCase().contains("emprendimiento")))
                .count();
        return datos.isEmpty() ? 0.0 : redondear(activos * 100.0 / datos.size(), 2);
    }

    // DISTRIBUCIÓN CON FRECUENCIA ABSOLUTA Y RELATIVA ORDENADA DE MAYOR A MENOR
    public List<Map<String, Object>> calcularFrecuenciaRelativa(List<RespuestaTitulado> datos,
            Function<RespuestaTitulado, String> extractor) {
        Map<String, Long> freq = frecuenciaPor(datos, extractor);
        long total = freq.values().stream().mapToLong(Long::longValue).sum();

        return freq.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .map(e -> {
                    Map<String, Object> fila = new LinkedHashMap<>();
                    fila.put("categoria", e.getKey());
                    fila.put("cantidad",  e.getValue());
                    fila.put("porcentaje", total > 0 ? redondear(e.getValue() * 100.0 / total, 1) : 0.0);
                    return fila;
                })
                .collect(Collectors.toList());
    }

    // PM-17: Mediana sin redondeo intermedio para cálculos internos consistentes
    public double calcularMediana(List<Double> ordenados) {
        if (ordenados == null || ordenados.isEmpty()) return 0.0;
        int n = ordenados.size();
        return n % 2 == 1
                ? ordenados.get(n / 2)
                : (ordenados.get((n / 2) - 1) + ordenados.get(n / 2)) / 2.0;
    }

    public double calcularDesv(List<Double> ordenados) {
        if (ordenados == null || ordenados.size() < 2) return 0.0;
        double media = ordenados.stream().mapToDouble(Double::doubleValue).average().orElse(0);
        double sumCuad = ordenados.stream().mapToDouble(v -> Math.pow(v - media, 2)).sum();
        return redondear(Math.sqrt(sumCuad / (ordenados.size() - 1)), 2);
    }

    public double calcularModa(List<Double> ordenados) {
        if (ordenados == null || ordenados.isEmpty()) return 0.0;
        Map<Double, Long> frecuencias = new LinkedHashMap<>();
        for (Double v : ordenados) {
            frecuencias.put(v, frecuencias.getOrDefault(v, 0L) + 1L);
        }
        long maxFrec = 0;
        double moda = ordenados.get(0);
        for (Map.Entry<Double, Long> entry : frecuencias.entrySet()) {
            if (entry.getValue() > maxFrec) {
                maxFrec = entry.getValue();
                moda = entry.getKey();
            }
        }
        return redondear(moda, 2);
    }

    public double[] calcularCuartiles(List<Double> ordenados) {
        if (ordenados == null || ordenados.isEmpty()) {
            return new double[]{0.0, 0.0, 0.0};
        }
        int n = ordenados.size();
        if (n == 1) {
            double v = ordenados.get(0);
            return new double[]{v, v, v};
        }
        double q2 = calcularMediana(ordenados);
        List<Double> lowerHalf = ordenados.subList(0, n / 2);
        List<Double> upperHalf = ordenados.subList(n % 2 == 1 ? (n / 2) + 1 : n / 2, n);
        double q1 = calcularMediana(lowerHalf);
        double q3 = calcularMediana(upperHalf);
        return new double[]{q1, q2, q3};
    }

    public double calcularPercentil(List<Double> ordenados, double percentil) {
        if (ordenados == null || ordenados.isEmpty()) return 0.0;
        int n = ordenados.size();
        if (n == 1) return redondear(ordenados.get(0), 2);
        double pos = (percentil / 100.0) * (n - 1);
        int base = (int) pos;
        double frac = pos - base;
        if (base + 1 < n) {
            return redondear(ordenados.get(base) + frac * (ordenados.get(base + 1) - ordenados.get(base)), 2);
        } else {
            return redondear(ordenados.get(base), 2);
        }
    }

    public List<Double> detectarOutliers(List<Double> ordenados, double q1, double q3) {
        if (ordenados == null || ordenados.isEmpty()) return Collections.emptyList();
        double iqr = q3 - q1;
        double limiteInf = q1 - 1.5 * iqr;
        double limiteSup = q3 + 1.5 * iqr;
        return ordenados.stream()
                .filter(v -> v < limiteInf || v > limiteSup)
                .map(v -> redondear(v, 2))
                .toList();
    }

    public String determinarAsimetria(double media, double mediana) {
        double diff = media - mediana;
        if (Math.abs(diff) < 0.05) {
            return "Simétrica";
        } else if (diff > 0) {
            return "Asimétrica a la derecha (sesgo positivo)";
        } else {
            return "Asimétrica a la izquierda (sesgo negativo)";
        }
    }

    // GENERACIÓN DE TABLA DE FRECUENCIA SIMPLE
    public List<FrecuenciaSimple> generarTablaFrecuenciaSimple(List<Double> valores) {
        if (valores == null || valores.isEmpty()) return Collections.emptyList();
        List<Double> ordenados = valores.stream().filter(Objects::nonNull).sorted().toList();
        long total = ordenados.size();

        Map<Double, Long> frecuencias = new LinkedHashMap<>();
        for (Double v : ordenados) {
            frecuencias.put(v, frecuencias.getOrDefault(v, 0L) + 1L);
        }

        List<FrecuenciaSimple> filas = new ArrayList<>();
        long acumulada = 0;
        for (Map.Entry<Double, Long> entry : frecuencias.entrySet()) {
            long fi = entry.getValue();
            acumulada += fi;
            double hi = (double) fi / total;
            filas.add(new FrecuenciaSimple(
                    entry.getKey(),
                    fi,
                    redondear(hi, 4),
                    acumulada,
                    redondear(hi * 100.0, 2)
            ));
        }
        return filas;
    }

    // GENERACIÓN DE TABLA POR INTERVALOS DE CLASE
    public List<IntervaloFrecuencia> generarTablaIntervalos(List<Double> valores, int numIntervalos) {
        if (valores == null || valores.isEmpty()) return Collections.emptyList();
        List<Double> ordenados = valores.stream().filter(Objects::nonNull).sorted().toList();
        int n = ordenados.size();
        double min = ordenados.get(0);
        double max = ordenados.get(n - 1);

        if (numIntervalos <= 0) {
            // Regla de Sturges: k = 1 + 3.322 * log10(n)
            numIntervalos = Math.max(3, (int) Math.round(1 + 3.322 * Math.log10(n)));
        }

        double rango = max - min;
        double amplitud = rango == 0 ? 1.0 : (rango / numIntervalos);

        List<IntervaloFrecuencia> resultado = new ArrayList<>();
        long acumulada = 0;

        for (int i = 0; i < numIntervalos; i++) {
            double limInf = min + i * amplitud;
            double limSup = (i == numIntervalos - 1) ? max : min + (i + 1) * amplitud;
            double marcaClase = (limInf + limSup) / 2.0;

            final int idx = i;
            final int totalK = numIntervalos;
            long count = ordenados.stream().filter(v -> {
                if (idx == totalK - 1) {
                    return v >= limInf && v <= limSup;
                } else {
                    return v >= limInf && v < limSup;
                }
            }).count();

            acumulada += count;
            double hi = (double) count / n;
            String formatoIntervalo = String.format("[%s - %s%s",
                    redondear(limInf, 1),
                    redondear(limSup, 1),
                    (idx == totalK - 1 ? "]" : ")")
            );

            resultado.add(new IntervaloFrecuencia(
                    formatoIntervalo,
                    redondear(limInf, 2),
                    redondear(limSup, 2),
                    redondear(marcaClase, 2),
                    count,
                    redondear(hi, 4),
                    acumulada,
                    redondear(hi * 100.0, 2)
            ));
        }
        return resultado;
    }

    // ─── HU2: DEMANDA DE POSGRADO ───────────────────────────────────────────────

    // RESUMEN DE KPIS PARA DEMANDA DE POSGRADO
    public Map<String, Object> calcularResumenDemandaPosgrado(List<RespuestaTitulado> datos) {
        Map<String, Object> kpis = new LinkedHashMap<>();
        int total = datos.size();

        // 1. % Interés en Posgrado
        long interesados = datos.stream()
                .filter(r -> Boolean.TRUE.equals(r.getInteresadoPosgrado()))
                .count();
        double pctInteres = total > 0 ? redondear(interesados * 100.0 / total, 1) : 0.0;

        // 2. % con Estudios Previos
        long conPrevios = datos.stream()
                .filter(r -> Boolean.TRUE.equals(r.getRealizoPosgrado()))
                .count();
        double pctPrevios = total > 0 ? redondear(conPrevios * 100.0 / total, 1) : 0.0;

        // 3. Área Más Demandada (Top 1)
        List<Map<String, Object>> freqAreas = calcularFrecuenciaRelativa(datos, RespuestaTitulado::getAreaInteresPosgrado);
        String topArea = "-";
        long topAreaCant = 0;
        double topAreaPct = 0.0;
        if (!freqAreas.isEmpty()) {
            topArea = (String) freqAreas.get(0).get("categoria");
            topAreaCant = (long) freqAreas.get(0).get("cantidad");
            topAreaPct = (double) freqAreas.get(0).get("porcentaje");
        }

        // 4. Nivel Más Buscado (separando posgrado cursado vs interés futuro PM-07)
        List<Map<String, Object>> freqNivel = calcularFrecuenciaRelativa(datos, r ->
                (r.getNivelPosgradoInteres() != null && !r.getNivelPosgradoInteres().isBlank())
                        ? r.getNivelPosgradoInteres() : r.getNivelPosgrado());
        String topNivel = "-";
        long topNivelCant = 0;
        double topNivelPct = 0.0;
        if (!freqNivel.isEmpty()) {
            topNivel = (String) freqNivel.get(0).get("categoria");
            topNivelCant = (long) freqNivel.get(0).get("cantidad");
            topNivelPct = (double) freqNivel.get(0).get("porcentaje");
        }

        kpis.put("total", total);
        kpis.put("interesados", interesados);
        kpis.put("pctInteres", pctInteres);
        kpis.put("conPrevios", conPrevios);
        kpis.put("pctPrevios", pctPrevios);
        kpis.put("topArea", topArea);
        kpis.put("topAreaCant", topAreaCant);
        kpis.put("topAreaPct", topAreaPct);
        kpis.put("topNivel", topNivel);
        kpis.put("topNivelCant", topNivelCant);
        kpis.put("topNivelPct", topNivelPct);

        return kpis;
    }

    // TABLA DE FRECUENCIAS POR ÁREA TECNOLÓGICA CON PORCENTAJE ACUMULADO
    public List<Map<String, Object>> calcularTablaAreaConAcumulado(List<RespuestaTitulado> datos) {
        List<Map<String, Object>> filas = calcularFrecuenciaRelativa(datos, RespuestaTitulado::getAreaInteresPosgrado);
        double acumulado = 0.0;
        boolean anteriorSupero70 = false;

        for (Map<String, Object> fila : filas) {
            double pct = (double) fila.get("porcentaje");
            acumulado = redondear(acumulado + pct, 1);
            if (acumulado > 100.0) acumulado = 100.0;
            fila.put("porcentajeAcumulado", acumulado);

            // Resaltar áreas que juntas alcanzan o superan el 70% (principio de Pareto)
            boolean esFoco = !anteriorSupero70;
            fila.put("esFoco70", esFoco);
            if (acumulado >= 70.0) {
                anteriorSupero70 = true;
            }
        }
        return filas;
    }

    // PÁRRAFO DE CONCLUSIÓN GENERADO AUTOMÁTICAMENTE PARA HU2
    public String generarConclusionHU2(List<RespuestaTitulado> datos, List<Map<String, Object>> tablaArea) {
        if (datos.isEmpty()) {
            return "No se registran datos suficientes de titulados para generar el análisis de demanda de posgrado.";
        }
        Map<String, Object> kpis = calcularResumenDemandaPosgrado(datos);
        int total = (int) kpis.get("total");
        long interesados = (long) kpis.get("interesados");
        double pctInteres = (double) kpis.get("pctInteres");
        long conPrevios = (long) kpis.get("conPrevios");
        double pctPrevios = (double) kpis.get("pctPrevios");

        List<String> areasFoco = new ArrayList<>();
        double pctFocoTotal = 0.0;
        for (Map<String, Object> fila : tablaArea) {
            if (Boolean.TRUE.equals(fila.get("esFoco70"))) {
                areasFoco.add(fila.get("categoria") + " (" + fila.get("porcentaje") + "%)");
                pctFocoTotal = (double) fila.get("porcentajeAcumulado");
            }
        }

        String textoAreas = areasFoco.isEmpty() ? "las áreas registradas" : String.join(", ", areasFoco);
        String topNivel = (String) kpis.get("topNivel");

        return String.format(
            "Con base en el levantamiento de información realizado sobre un universo de %d titulados, el %.1f%% (%d encuestados) manifiesta interés en realizar estudios de posgrado, mientras que el %.1f%% (%d encuestados) ya cuenta con estudios previos. La demanda formativa se concentra prioritariamente en las áreas de %s, las cuales en conjunto representan el %.1f%% del total de preferencias (concentración crítica superior al 70%% según el Principio de Pareto). Respecto al grado formativo, el nivel más solicitado es %s. Se recomienda priorizar la formulación y apertura de programas académicos en estas disciplinas estratégicas para maximizar la captación y pertinencia formativa en la FCyT.",
            total, pctInteres, interesados, pctPrevios, conPrevios, textoAreas, pctFocoTotal, topNivel
        );
    }

    // ─── HU3: FINANCIAMIENTO Y BECAS (CHI-CUADRADA) ───────────────────────────

    public String normalizarNivelPosgrado(String raw) {
        if (raw == null || raw.isBlank()) return "Otros";
        String r = raw.trim().toUpperCase();
        if (r.contains("DIPLOMADO")) return "Diplomado";
        if (r.contains("ESPECIALIDAD")) return "Especialidad";
        if (r.contains("MAESTR")) return "Maestría";
        if (r.contains("DOCTOR")) return "Doctorado";
        if (r.contains("POS DOCTOR") || r.contains("POST")) return "Pos Doctorado";
        return raw;
    }

    public String normalizarFuenteFinanciamiento(String raw) {
        if (raw == null || raw.isBlank()) return "Otros";
        String r = raw.trim().toUpperCase();
        if (r.contains("RECURSOS PROPIOS") || r.contains("PROPIOS")) return "Recursos Propios";
        if (r.contains("PARCIALMENTE") || r.contains("PARCIAL")) return "Beca Parcial";
        if (r.contains("TOTAL") && r.contains("BECA")) return "Beca Total";
        if (r.contains("CREDITO") || r.contains("CRÉDITO") || r.contains("PATROCINIO") || r.contains("EMPRESARIAL"))
            return "Crédito / Patrocinio";
        if (r.contains("BECA")) return "Beca Total";
        return "Crédito / Patrocinio";
    }

    // DISTRIBUCIÓN SIMPLE DE FUENTES DE FINANCIAMIENTO (PM-08: beca parcial + resto cuentan ambas fuentes, 1 participante)
    public List<Map<String, Object>> calcularDistribucionFuentes(List<RespuestaTitulado> datos) {
        List<RespuestaTitulado> conFuente = datos.stream()
                .filter(r -> r.getFinanciamientoPosgrado() != null && !r.getFinanciamientoPosgrado().isBlank())
                .collect(Collectors.toList());

        int totalParticipantes = conFuente.size();
        Map<String, Long> freq = new LinkedHashMap<>();

        String[] orden = {"Recursos Propios", "Beca Parcial", "Beca Total", "Crédito / Patrocinio"};
        for (String f : orden) freq.put(f, 0L);

        for (RespuestaTitulado r : conFuente) {
            String norm = normalizarFuenteFinanciamiento(r.getFinanciamientoPosgrado());
            freq.merge(norm, 1L, Long::sum);
            // PM-08: si recibió beca parcial e indicó cómo cubrió el resto, sumar también la fuente complementaria sin duplicar participantes
            if ("Beca Parcial".equals(norm) && r.getFinanciamientoResto() != null && !r.getFinanciamientoResto().isBlank()) {
                String restoNorm = normalizarFuenteFinanciamiento(r.getFinanciamientoResto());
                if (!restoNorm.equals(norm)) {
                    freq.merge(restoNorm, 1L, Long::sum);
                }
            }
        }

        List<Map<String, Object>> lista = new ArrayList<>();
        for (Map.Entry<String, Long> entry : freq.entrySet()) {
            if (entry.getValue() > 0 || Arrays.asList(orden).contains(entry.getKey())) {
                Map<String, Object> fila = new LinkedHashMap<>();
                fila.put("categoria", entry.getKey());
                fila.put("cantidad", entry.getValue());
                fila.put("porcentaje", totalParticipantes > 0 ? redondear(entry.getValue() * 100.0 / totalParticipantes, 1) : 0.0);
                lista.add(fila);
            }
        }
        return lista;
    }

    // TABLA DE CONTINGENCIA CRUZADA Y CÁLCULO DE CHI-CUADRADA
    public Map<String, Object> calcularTablaContingenciaChiCuadrada(List<RespuestaTitulado> datos) {
        List<String> filasDefinidas = Arrays.asList("Diplomado", "Especialidad", "Maestría", "Doctorado");
        List<String> colsDefinidas = Arrays.asList("Recursos Propios", "Beca Parcial", "Beca Total", "Crédito / Patrocinio");

        Map<String, Map<String, Long>> observados = new LinkedHashMap<>();
        for (String f : filasDefinidas) {
            Map<String, Long> colMap = new LinkedHashMap<>();
            for (String c : colsDefinidas) colMap.put(c, 0L);
            observados.put(f, colMap);
        }

        // Poblamos con los datos observados
        long n = 0;
        for (RespuestaTitulado r : datos) {
            if (r.getNivelPosgrado() != null && !r.getNivelPosgrado().isBlank()
                    && r.getFinanciamientoPosgrado() != null && !r.getFinanciamientoPosgrado().isBlank()) {
                String fNorm = normalizarNivelPosgrado(r.getNivelPosgrado());
                String cNorm = normalizarFuenteFinanciamiento(r.getFinanciamientoPosgrado());

                observados.computeIfAbsent(fNorm, k -> new LinkedHashMap<>())
                          .merge(cNorm, 1L, Long::sum);
                n++;
            }
        }

        // Totales por fila y columna
        Map<String, Long> totalFila = new LinkedHashMap<>();
        for (String f : observados.keySet()) {
            long sumF = observados.get(f).values().stream().mapToLong(Long::longValue).sum();
            totalFila.put(f, sumF);
        }

        Map<String, Long> totalColumna = new LinkedHashMap<>();
        for (String c : colsDefinidas) {
            long sumC = 0;
            for (String f : observados.keySet()) {
                sumC += observados.get(f).getOrDefault(c, 0L);
            }
            totalColumna.put(c, sumC);
        }

        // Frecuencias esperadas, Chi-cuadrada y CRITERIO DE COCHRAN (PM-15)
        Map<String, Map<String, Double>> esperados = new LinkedHashMap<>();
        double chiCuadrada = 0.0;

        List<String> filasActivasLista = totalFila.entrySet().stream()
                .filter(e -> e.getValue() > 0).map(Map.Entry::getKey).toList();
        List<String> colsActivasLista = totalColumna.entrySet().stream()
                .filter(e -> e.getValue() > 0).map(Map.Entry::getKey).toList();

        int filasActivas = filasActivasLista.size();
        int colsActivas = colsActivasLista.size();
        int gl = Math.max(1, (Math.max(1, filasActivas) - 1) * (Math.max(1, colsActivas) - 1));

        int totalCeldasActivas = 0;
        int celdasMenor1 = 0;
        int celdasMenor5 = 0;

        for (String f : observados.keySet()) {
            long rf = totalFila.getOrDefault(f, 0L);
            Map<String, Double> espRow = new LinkedHashMap<>();
            for (String c : colsDefinidas) {
                long cc = totalColumna.getOrDefault(c, 0L);
                double eij = n > 0 ? (rf * (double) cc) / n : 0.0;
                espRow.put(c, redondear(eij, 2));

                if (rf > 0 && cc > 0) {
                    totalCeldasActivas++;
                    if (eij < 1.0) celdasMenor1++;
                    if (eij < 5.0) celdasMenor5++;
                }

                if (eij > 0) {
                    long oij = observados.get(f).getOrDefault(c, 0L);
                    chiCuadrada += Math.pow(oij - eij, 2) / eij;
                }
            }
            esperados.put(f, espRow);
        }

        double pctMenor5 = totalCeldasActivas > 0 ? (celdasMenor5 * 100.0) / totalCeldasActivas : 0.0;
        boolean cochranIncumplido = totalCeldasActivas > 0 && (celdasMenor1 > 0 || pctMenor5 >= 20.0);
        String advertenciaCochran = cochranIncumplido
                ? String.format("Advertencia (Criterio de Cochran): %d celda(s) tienen frecuencia esperada < 1 y %.1f%% (%d/%d) son < 5 (límite recomendado: < 20%%). El resultado de χ² puede ser poco fiable; no se emite conclusión automática.",
                        celdasMenor1, pctMenor5, celdasMenor5, totalCeldasActivas)
                : "";

        double pValorRaw = calcularPValorChiCuadrada(chiCuadrada, gl);
        double chiMostrar = redondear(chiCuadrada, 2);
        double pValorMostrar = redondear(pValorRaw, 4);
        boolean existeDependencia = pValorRaw < 0.05;

        String conclusion = cochranIncumplido
                ? "Resultado no concluyente (incumple criterio de Cochran)"
                : (existeDependencia ? "Existe dependencia (p < 0.05)" : "Son independientes (p ≥ 0.05)");

        Map<String, Object> resultado = new LinkedHashMap<>();
        resultado.put("filas", new ArrayList<>(observados.keySet()));
        resultado.put("columnas", colsDefinidas);
        resultado.put("observados", observados);
        resultado.put("esperados", esperados);
        resultado.put("totalFila", totalFila);
        resultado.put("totalColumna", totalColumna);
        resultado.put("totalGeneral", n);
        resultado.put("chiCuadrada", chiMostrar);
        resultado.put("gradosLibertad", gl);
        resultado.put("pValor", pValorMostrar);
        resultado.put("existeDependencia", existeDependencia);
        resultado.put("cochranIncumplido", cochranIncumplido);
        resultado.put("celdasMenor1", celdasMenor1);
        resultado.put("celdasMenor5", celdasMenor5);
        resultado.put("totalCeldasActivas", totalCeldasActivas);
        resultado.put("pctMenor5", redondear(pctMenor5, 1));
        resultado.put("advertenciaCochran", advertenciaCochran);
        resultado.put("conclusionPrueba", conclusion);

        return resultado;
    }

    // RESUMEN DE KPIS SUPERIORES PARA HU3
    public Map<String, Object> calcularResumenFinanciamiento(List<RespuestaTitulado> datos) {
        Map<String, Object> analisisChi = calcularTablaContingenciaChiCuadrada(datos);
        long total = (long) analisisChi.get("totalGeneral");

        List<Map<String, Object>> dist = calcularDistribucionFuentes(datos);

        long autofinanciados = 0;
        double pctAutofinanciamiento = 0.0;
        long conBeca = 0;
        double pctCoberturaBeca = 0.0;

        for (Map<String, Object> item : dist) {
            String cat = (String) item.get("categoria");
            long cant = ((Number) item.get("cantidad")).longValue();
            double pct = ((Number) item.get("porcentaje")).doubleValue();

            if ("Recursos Propios".equalsIgnoreCase(cat)) {
                autofinanciados = cant;
                pctAutofinanciamiento = pct;
            } else if (cat.toLowerCase().contains("beca")) {
                conBeca += cant;
                pctCoberturaBeca += pct;
            }
        }
        pctCoberturaBeca = redondear(pctCoberturaBeca, 1);

        Map<String, Object> kpis = new LinkedHashMap<>();
        kpis.put("total", total);
        kpis.put("autofinanciados", autofinanciados);
        kpis.put("pctAutofinanciamiento", pctAutofinanciamiento);
        kpis.put("alertaAutofinanciamiento", pctAutofinanciamiento > 70.0);
        kpis.put("conBeca", conBeca);
        kpis.put("pctCoberturaBeca", pctCoberturaBeca);
        kpis.put("chiCuadrada", analisisChi.get("chiCuadrada"));
        kpis.put("gradosLibertad", analisisChi.get("gradosLibertad"));
        kpis.put("pValor", analisisChi.get("pValor"));
        kpis.put("existeDependencia", analisisChi.get("existeDependencia"));
        kpis.put("cochranIncumplido", analisisChi.get("cochranIncumplido"));
        kpis.put("advertenciaCochran", analisisChi.get("advertenciaCochran"));
        kpis.put("conclusionPrueba", analisisChi.get("conclusionPrueba"));

        return kpis;
    }

    // INTERPRETACIÓN AUTOMÁTICA DEL DIAGNÓSTICO HU3 (RESPETANDO CRITERIO DE COCHRAN PM-15)
    public String generarDiagnosticoHU3(Map<String, Object> kpis) {
        long total = ((Number) kpis.get("total")).longValue();
        if (total == 0) {
            return "No se registran datos suficientes de fuentes de financiamiento y nivel de posgrado para calcular la prueba Chi-Cuadrada.";
        }

        double pctAuto = ((Number) kpis.get("pctAutofinanciamiento")).doubleValue();
        double chi2 = ((Number) kpis.get("chiCuadrada")).doubleValue();
        int gl = ((Number) kpis.get("gradosLibertad")).intValue();
        double pVal = ((Number) kpis.get("pValor")).doubleValue();
        boolean dep = Boolean.TRUE.equals(kpis.get("existeDependencia"));
        boolean cochranIncumplido = Boolean.TRUE.equals(kpis.get("cochranIncumplido"));

        if (cochranIncumplido) {
            String adv = String.valueOf(kpis.getOrDefault("advertenciaCochran", ""));
            return String.format(
                "El %.1f%% de los titulados financia sus estudios con recursos propios. Se calculó χ² = %.2f (gl = %d, p = %.4f), pero NO se emite una conclusión automática de independencia o dependencia. %s",
                pctAuto, chi2, gl, pVal, adv
            );
        }

        String nivelRestriccion = pctAuto > 70.0 ? "una alta vulnerabilidad económica y fuerte restricción" : "una moderada dependencia";
        String resultadoChi = dep
                ? String.format("se confirma dependencia financiera en la muestra (p = %.4f < 0.05)", pVal)
                : String.format("las variables resultan estadísticamente independientes (p = %.4f ≥ 0.05)", pVal);

        String accionRecomendada = dep
                ? "lo que justifica gestionar convenios con entidades financieras y ampliar el programa de becas de la FCyT especialmente para niveles de Maestría y Especialidad."
                : "lo que sugiere una distribución equilibrada de fuentes entre los diferentes niveles académicos cursados.";

        return String.format(
            "El %.1f%% de los titulados financia sus estudios con recursos propios, evidenciando %s al acceso de becas y financiamiento externo. Al cruzar el nivel de posgrado con la fuente de financiamiento mediante la prueba Chi-Cuadrada (χ² = %.2f, gl = %d, p = %.4f), %s, %s",
            pctAuto, nivelRestriccion, chi2, gl, pVal, resultadoChi, accionRecomendada
        );
    }

    // ─── PM-15: CRUCE GENÉRICO DE DOS VARIABLES CATEGÓRICAS + COCHRAN ─────────
    public static final List<String> VARIABLES_CRUCE = List.of(
            "Nivel de Posgrado",
            "Fuente de Financiamiento",
            "Ocupación / Cargo",
            "Sector Laboral",
            "Situación Laboral",
            "Satisfacción con Formación",
            "Concordancia con Mercado",
            "Área de Interés Posgrado",
            "Rango de Edad",
            "Género"
    );

    public String extraerValorVariable(RespuestaTitulado r, String variable) {
        if (r == null || variable == null) return null;
        String val = switch (variable) {
            case "Nivel de Posgrado" -> (r.getNivelPosgrado() != null && !r.getNivelPosgrado().isBlank())
                    ? normalizarNivelPosgrado(r.getNivelPosgrado()) : null;
            case "Fuente de Financiamiento" -> (r.getFinanciamientoPosgrado() != null && !r.getFinanciamientoPosgrado().isBlank())
                    ? normalizarFuenteFinanciamiento(r.getFinanciamientoPosgrado()) : null;
            case "Ocupación / Cargo" -> r.getOcupacionEfectiva();
            case "Sector Laboral" -> r.getSector();
            case "Situación Laboral" -> r.getSituacionLaboral();
            case "Satisfacción con Formación" -> normalizarSatisfaccionFormacion(r.getSatisfaccionFormacion());
            case "Concordancia con Mercado" -> normalizarSatisfaccionFormacion(r.getConcordanciaMercado());
            case "Área de Interés Posgrado" -> normalizarAreaInteresPosgrado(r.getAreaInteresPosgrado());
            case "Rango de Edad" -> r.getEdad();
            case "Género" -> r.getGenero();
            default -> null;
        };
        if (val == null) return null;
        String t = val.trim();
        return (t.isEmpty() || t.equals("-") || t.equalsIgnoreCase("n/a")) ? null : t;
    }

    public Map<String, Object> calcularContingenciaGenerica(List<RespuestaTitulado> datos, String varFila, String varColumna) {
        Map<String, Map<String, Long>> observados = new LinkedHashMap<>();
        Set<String> colsSet = new LinkedHashSet<>();
        long n = 0;

        for (RespuestaTitulado r : datos) {
            String f = extraerValorVariable(r, varFila);
            String c = extraerValorVariable(r, varColumna);
            if (f != null && c != null) {
                observados.computeIfAbsent(f, k -> new LinkedHashMap<>()).merge(c, 1L, Long::sum);
                colsSet.add(c);
                n++;
            }
        }

        List<String> filas = new ArrayList<>(observados.keySet());
        List<String> columnas = new ArrayList<>(colsSet);

        Map<String, Long> totalFila = new LinkedHashMap<>();
        for (String f : filas) {
            totalFila.put(f, observados.get(f).values().stream().mapToLong(Long::longValue).sum());
        }
        Map<String, Long> totalColumna = new LinkedHashMap<>();
        for (String c : columnas) {
            long sumC = 0;
            for (String f : filas) sumC += observados.get(f).getOrDefault(c, 0L);
            totalColumna.put(c, sumC);
        }

        Map<String, Map<String, Double>> esperados = new LinkedHashMap<>();
        double chi2 = 0.0;
        int totalCeldas = 0, celdasMenor1 = 0, celdasMenor5 = 0;

        for (String f : filas) {
            long rf = totalFila.get(f);
            Map<String, Double> espRow = new LinkedHashMap<>();
            for (String c : columnas) {
                long cc = totalColumna.get(c);
                double eij = n > 0 ? (rf * (double) cc) / n : 0.0;
                espRow.put(c, redondear(eij, 2));
                if (rf > 0 && cc > 0) {
                    totalCeldas++;
                    if (eij < 1.0) celdasMenor1++;
                    if (eij < 5.0) celdasMenor5++;
                }
                if (eij > 0) {
                    long oij = observados.get(f).getOrDefault(c, 0L);
                    chi2 += Math.pow(oij - eij, 2) / eij;
                }
            }
            esperados.put(f, espRow);
        }

        int gl = (filas.size() >= 2 && columnas.size() >= 2) ? (filas.size() - 1) * (columnas.size() - 1) : 1;
        double pValRaw = (n > 0 && filas.size() >= 2 && columnas.size() >= 2) ? calcularPValorChiCuadrada(chi2, gl) : 1.0;
        double pctMenor5 = totalCeldas > 0 ? (celdasMenor5 * 100.0) / totalCeldas : 0.0;
        boolean cochranIncumplido = totalCeldas > 0 && (celdasMenor1 > 0 || pctMenor5 >= 20.0);
        String adv = cochranIncumplido
                ? String.format("Advertencia (Criterio de Cochran): %d celda(s) con E < 1 y %.1f%% (%d/%d) con E < 5. El resultado puede ser poco fiable; no se da una conclusión automática.",
                        celdasMenor1, pctMenor5, celdasMenor5, totalCeldas)
                : "";

        boolean dep = pValRaw < 0.05;
        String conclusion = (n == 0 || filas.size() < 2 || columnas.size() < 2)
                ? "Datos insuficientes para ejecutar la prueba (se requieren al menos 2 categorías por variable)."
                : (cochranIncumplido
                    ? "Resultado no concluyente (incumple criterio de Cochran)"
                    : (dep ? "Existe asociación estadística (p < 0.05)" : "Variables independientes (p ≥ 0.05)"));

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("varFila", varFila);
        res.put("varColumna", varColumna);
        res.put("filas", filas);
        res.put("columnas", columnas);
        res.put("observados", observados);
        res.put("esperados", esperados);
        res.put("totalFila", totalFila);
        res.put("totalColumna", totalColumna);
        res.put("totalGeneral", n);
        res.put("chiCuadrada", redondear(chi2, 2));
        res.put("gradosLibertad", gl);
        res.put("pValor", redondear(pValRaw, 4));
        res.put("existeDependencia", dep);
        res.put("cochranIncumplido", cochranIncumplido);
        res.put("celdasMenor1", celdasMenor1);
        res.put("celdasMenor5", celdasMenor5);
        res.put("totalCeldasActivas", totalCeldas);
        res.put("pctMenor5", redondear(pctMenor5, 1));
        res.put("advertenciaCochran", adv);
        res.put("conclusionPrueba", conclusion);
        return res;
    }

    // ─── PM-05: CARACTERIZACIÓN DE EMPRENDIMIENTOS ────────────────────────────
    public Map<String, Object> calcularCaracterizacionEmprendimientos(List<RespuestaTitulado> datos) {
        List<RespuestaTitulado> emprendedores = datos.stream()
                .filter(r -> EncuestaCatalogos.esSituacionEmprendedor(r.getSituacionLaboral())
                        || (r.getOrigenEmprendimiento() != null && !r.getOrigenEmprendimiento().isBlank()))
                .toList();
        int totalEncuestados = datos.size();
        int totalEmprendedores = emprendedores.size();
        int noAplica = totalEncuestados - totalEmprendedores;

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("totalEncuestados", totalEncuestados);
        res.put("totalEmprendedores", totalEmprendedores);
        res.put("noAplica", noAplica);
        res.put("origen", resumirVariableEmprendedor(emprendedores, noAplica, RespuestaTitulado::getOrigenEmprendimiento));
        res.put("entregable", resumirVariableEmprendedor(emprendedores, noAplica, RespuestaTitulado::getTipoEntregable));
        res.put("satisfaccion", resumirVariableEmprendedor(emprendedores, noAplica, RespuestaTitulado::getSatisfaccionNegocio));
        return res;
    }

    private Map<String, Object> resumirVariableEmprendedor(List<RespuestaTitulado> emprendedores,
                                                           int noAplica,
                                                           Function<RespuestaTitulado, String> extractor) {
        Map<String, Long> conteos = new LinkedHashMap<>();
        int validos = 0;
        int enBlanco = 0;

        for (RespuestaTitulado r : emprendedores) {
            String raw = extractor.apply(r);
            if (raw == null || raw.isBlank() || raw.trim().equals("-") || raw.trim().equalsIgnoreCase("n/a")) {
                enBlanco++;
            } else {
                validos++;
                conteos.merge(raw.trim(), 1L, Long::sum);
            }
        }

        final int denom = validos;
        List<Map<String, Object>> categorias = conteos.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .map(e -> {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("categoria", e.getKey());
                    row.put("cantidad", e.getValue());
                    row.put("porcentaje", denom > 0 ? redondear(e.getValue() * 100.0 / denom, 1) : 0.0);
                    return row;
                })
                .toList();

        Map<String, Object> info = new LinkedHashMap<>();
        info.put("validos", validos);
        info.put("enBlanco", enBlanco);
        info.put("noAplica", noAplica);
        info.put("totalEmprendedores", emprendedores.size());
        info.put("categorias", categorias);
        return info;
    }

    // ─── PM-16: FILTRADO POR SEGMENTO (SITUACIÓN LABORAL Y EXPERIENCIA) ──────
    public static final List<String> RANGOS_EXPERIENCIA_FILTRO = List.of(
            "Todos",
            "0 a 1 año",
            "Más de 1 a 3 años (Junior)",
            "Más de 3 a 5 años",
            "Más de 5 a 10 años",
            "Más de 10 años",
            "Sin dato"
    );

    public List<RespuestaTitulado> filtrarPorSegmento(List<RespuestaTitulado> datos,
                                                      String situacionFiltro,
                                                      String rangoExperiencia) {
        return datos.stream().filter(r -> {
            if (situacionFiltro != null && !situacionFiltro.isBlank() && !"Todas".equals(situacionFiltro)) {
                if (r.getSituacionLaboral() == null || !r.getSituacionLaboral().equals(situacionFiltro)) {
                    return false;
                }
            }
            if (rangoExperiencia != null && !rangoExperiencia.isBlank() && !"Todos".equals(rangoExperiencia)) {
                Double exp = r.getAniosVidaProfesionalDecimalCalculado();
                boolean coincide = switch (rangoExperiencia) {
                    case "0 a 1 año" -> exp != null && exp >= 0.0 && exp <= 1.0;
                    case "Más de 1 a 3 años (Junior)" -> exp != null && exp > 1.0 && exp <= 3.0;
                    case "Más de 3 a 5 años" -> exp != null && exp > 3.0 && exp <= 5.0;
                    case "Más de 5 a 10 años" -> exp != null && exp > 5.0 && exp <= 10.0;
                    case "Más de 10 años" -> exp != null && exp > 10.0;
                    case "Sin dato" -> exp == null;
                    default -> true;
                };
                if (!coincide) return false;
            }
            return true;
        }).toList();
    }

    // ─── ALGORITMOS MATEMÁTICOS PARA CÁLCULO DE VALOR P CHI-CUADRADA ─────────

    public static double calcularPValorChiCuadrada(double chi2, int df) {
        if (df <= 0 || chi2 <= 0.0) return 1.0;
        double a = df / 2.0;
        double x = chi2 / 2.0;
        return Math.max(0.0, Math.min(1.0, gammaQ(a, x)));
    }

    private static double gammaQ(double a, double x) {
        if (x < 0.0 || a <= 0.0) return 1.0;
        if (x == 0.0) return 1.0;
        if (x < a + 1.0) {
            return 1.0 - gammaP_Series(a, x);
        } else {
            return gammaQ_ContinuedFraction(a, x);
        }
    }

    private static double gammaP_Series(double a, double x) {
        double sum = 1.0 / a;
        double del = sum;
        double ap = a;
        for (int n = 1; n <= 100; n++) {
            ap += 1.0;
            del *= x / ap;
            sum += del;
            if (Math.abs(del) < Math.abs(sum) * 1e-12) break;
        }
        return sum * Math.exp(-x + a * Math.log(x) - logGamma(a));
    }

    private static double gammaQ_ContinuedFraction(double a, double x) {
        double b = x + 1.0 - a;
        double c = 1.0 / 1e-30;
        double d = 1.0 / b;
        double h = d;
        for (int i = 1; i <= 100; i++) {
            double an = -i * (i - a);
            b += 2.0;
            d = an * d + b;
            if (Math.abs(d) < 1e-30) d = 1e-30;
            c = b + an / c;
            if (Math.abs(c) < 1e-30) c = 1e-30;
            d = 1.0 / d;
            double del = d * c;
            h *= del;
            if (Math.abs(del - 1.0) < 1e-12) break;
        }
        return h * Math.exp(-x + a * Math.log(x) - logGamma(a));
    }

    private static double logGamma(double x) {
        double[] cof = {
            76.18009172947146,
            -86.50532032941677,
            24.01409824083091,
            -1.231739572450155,
            0.1208650973866179e-2,
            -0.5395239384953e-5
        };
        double y = x;
        double tmp = x + 5.5;
        tmp -= (x + 0.5) * Math.log(tmp);
        double ser = 1.000000000190015;
        for (int j = 0; j <= 5; j++) {
            y += 1.0;
            ser += cof[j] / y;
        }
        return -tmp + Math.log(2.5066282746310005 * ser / x);
    }



    // EXPORTA EXCEL PÚBLICO ANONIMIZADO (PM-03, PM-09, PM-13, PM-17)
    public ByteArrayInputStream exportarExcel() throws IOException {
        return generarExcel(false);
    }

    // EXPORTA EXCEL AUTORIZADO (SOLO ROLE_ADMIN) CON CONTACTOS CONSENTIDOS (PM-13)
    public ByteArrayInputStream exportarExcelAutorizado(boolean autorizado) throws IOException {
        if (!autorizado) {
            throw new org.springframework.security.access.AccessDeniedException("Acceso denegado: solo personal autorizado puede exportar datos de contacto.");
        }
        return generarExcel(true);
    }

    private ByteArrayInputStream generarExcel(boolean incluirContactosConsentidos) throws IOException {
        List<RespuestaTitulado> datos = tituladoService.listarTodos();
        try (XSSFWorkbook wb = new XSSFWorkbook()) {

            // ESTILOS REUTILIZABLES
            XSSFCellStyle estPortada  = estiloPortada(wb);
            XSSFCellStyle estTitulo   = estiloTitulo(wb);
            XSSFCellStyle estHeader   = estiloHeader(wb);
            XSSFCellStyle estDatoPar  = estiloDato(wb, true);
            XSSFCellStyle estDatoImpar = estiloDato(wb, false);
            XSSFCellStyle estFreqH    = estiloFreqHeader(wb);
            XSSFCellStyle estFreqD    = estiloFreqDato(wb);
            XSSFCellStyle estFreqPct  = estiloFreqPct(wb);

            crearHojaPortada(wb, estPortada, datos.size());
            crearHojaDatos(wb, datos, incluirContactosConsentidos, estTitulo, estHeader, estDatoPar, estDatoImpar);
            crearHojaFrecuencia(wb, datos, "Satisfacción Formación",
                    RespuestaTitulado::getSatisfaccionFormacion, estTitulo, estFreqH, estFreqD, estFreqPct);
            crearHojaFrecuencia(wb, datos, "Área de Interés",
                    RespuestaTitulado::getAreaInteresPosgrado, estTitulo, estFreqH, estFreqD, estFreqPct);
            crearHojaFrecuencia(wb, datos, "Financiamiento",
                    RespuestaTitulado::getFinanciamientoPosgrado, estTitulo, estFreqH, estFreqD, estFreqPct);
            crearHojaFrecuencia(wb, datos, "Concordancia Mercado",
                    RespuestaTitulado::getConcordanciaMercado, estTitulo, estFreqH, estFreqD, estFreqPct);
            crearHojaMatriz(wb, datos, estTitulo, estFreqH, estFreqD);
            crearHojaEstadisticas(wb, calcularEstadisticasDescriptivas(datos), datos.size(), estTitulo, estFreqH, estFreqD);

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            wb.write(out);
            return new ByteArrayInputStream(out.toByteArray());
        }
    }

    // HOJA 1: PORTADA INSTITUCIONAL
    private void crearHojaPortada(XSSFWorkbook wb, XSSFCellStyle estilo, int total) {
        Sheet s = wb.createSheet("Portada");
        s.setColumnWidth(0, 10000);

        String[][] filas = {
            {"UNIVERSIDAD MAYOR DE SAN SIMÓN"},
            {"Facultad de Ciencias y Tecnología"},
            {"Carrera de Ingeniería en Sistemas"},
            {""},
            {"ANÁLISIS DE MERCADO — TITULADOS"},
            {"Proceso de Autoevaluación y Acreditación ARCUSUR"},
            {""},
            {"Fecha de generación: " + LocalDateTime.now().format(FMT)},
            {"Total de respuestas: " + total},
            {""},
            {"Contenido del reporte:"},
            {"  • Hoja 'Datos Completos'   — Todas las respuestas individuales"},
            {"  • Hoja 'Satisfacción'       — Frecuencia: satisfacción con la formación"},
            {"  • Hoja 'Área de Interés'    — Frecuencia: área de interés de posgrado"},
            {"  • Hoja 'Financiamiento'     — Frecuencia: fuente de financiamiento"},
            {"  • Hoja 'Concordancia'       — Frecuencia: concordancia formación-mercado"},
            {"  • Hoja 'Matriz Cruzada'     — Satisfacción × Área de interés"},
            {"  • Hoja 'Estadísticas'       — Métricas descriptivas: media, mediana y desviación estándar"},
        };

        for (int i = 0; i < filas.length; i++) {
            Row row = s.createRow(i);
            row.setHeightInPoints(22);
            Cell cell = row.createCell(0);
            cell.setCellValue(filas[i][0]);
            if (i < 6 || i == 10) cell.setCellStyle(estilo);
        }
    }

    // HOJA 2: DATOS COMPLETOS (ANONIMIZADOS EN EXPORTACIÓN PÚBLICA PM-03, PM-13)
    private void crearHojaDatos(XSSFWorkbook wb, List<RespuestaTitulado> datos,
            boolean incluirContactosConsentidos,
            XSSFCellStyle estTitulo, XSSFCellStyle estHeader,
            XSSFCellStyle estPar, XSSFCellStyle estImpar) {
        Sheet s = wb.createSheet("Datos Completos");

        List<String> cols = new ArrayList<>(List.of(
            "Código", "Fecha Registro", "Edad", "Género",
            "Realizó Posgrado", "Posgrado Cursado", "Institución Posgrado", "Financiamiento Cursado", "Resto Beca Parcial", "Nombre Programa",
            "Interesado Posgrado", "Posgrado Deseado", "Área Interés", "Institución Interés", "Financiamiento Futuro", "Opinión FCyT",
            "Año Egreso", "Años Experiencia", "Años Desempleado", "Situación Laboral", "Ocupación", "Sector", "Primer Empleo",
            "Motivo No Trabaja", "Tiempo 1er Empleo", "Cantidad Empleos",
            "Origen Emprendimiento", "Tipo Entregable", "Satisfacción Negocio",
            "Satisfacción (1-4)", "Satisfacción (Texto)", "Concordancia (1-4)", "Concordancia (Texto)",
            "Comentario (Sanitizado)"
        ));
        if (incluirContactosConsentidos) {
            cols.add("Autoriza Contacto");
            cols.add("Email Contacto");
            cols.add("Teléfono Contacto");
            cols.add("LinkedIn");
        }

        Row tRow = s.createRow(0);
        tRow.setHeightInPoints(20);
        Cell tCell = tRow.createCell(0);
        tCell.setCellValue(incluirContactosConsentidos
                ? "Respuestas Individuales (Uso Autorizado — Contactos Consentidos)"
                : "Respuestas Individuales (Copia Pública Anonimizada)");
        tCell.setCellStyle(estTitulo);
        s.addMergedRegion(new CellRangeAddress(0, 0, 0, cols.size() - 1));

        Row hRow = s.createRow(1);
        hRow.setHeightInPoints(18);
        for (int i = 0; i < cols.size(); i++) {
            Cell c = hRow.createCell(i);
            c.setCellValue(cols.get(i));
            c.setCellStyle(estHeader);
            s.setColumnWidth(i, 5200);
        }

        int rowNum = 2;
        for (RespuestaTitulado r : datos) {
            Row row = s.createRow(rowNum);
            XSSFCellStyle est = (rowNum % 2 == 0) ? estPar : estImpar;
            int c = 0;
            setCelda(row, c++, r.getCodigoRespuestaEfectivo(), est);
            setCelda(row, c++, r.getFechaRegistro() != null ? r.getFechaRegistro().format(FMT) : "", est);
            setCelda(row, c++, str(r.getEdad()), est);
            setCelda(row, c++, str(r.getGenero()), est);
            setCelda(row, c++, bool(r.getRealizoPosgrado()), est);
            setCelda(row, c++, str(r.getNivelPosgrado()), est);
            setCelda(row, c++, str(r.getInstitucionPosgrado()), est);
            setCelda(row, c++, str(r.getFinanciamientoPosgrado()), est);
            setCelda(row, c++, str(r.getFinanciamientoResto()), est);
            setCelda(row, c++, privacidadService.sanitizarTexto(str(r.getNombrePrograma())), est);
            setCelda(row, c++, bool(r.getInteresadoPosgrado()), est);
            setCelda(row, c++, str(r.getNivelPosgradoInteres()), est);
            setCelda(row, c++, str(r.getAreaInteresPosgrado()), est);
            setCelda(row, c++, str(r.getInstitucionInteresPosgrado()), est);
            setCelda(row, c++, str(r.getFinanciamientoFuturo()), est);
            setCelda(row, c++, str(r.getOpinionPosgradoFcyt()), est);
            setCelda(row, c++, str(r.getAnioEgreso()), est);
            setCelda(row, c++, str(r.getAniosVidaProfesionalDecimalCalculado()), est);
            setCelda(row, c++, str(r.getAniosDesempleadoDecimalCalculado()), est);
            setCelda(row, c++, str(r.getSituacionLaboral()), est);
            setCelda(row, c++, str(r.getOcupacionEfectiva()), est);
            setCelda(row, c++, str(r.getSector()), est);
            setCelda(row, c++, bool(r.getPrimerEmpleo()), est);
            setCelda(row, c++, str(r.getRazonNoTrabaja()), est);
            setCelda(row, c++, str(r.getTiempoPrimerEmpleo()), est);
            setCelda(row, c++, str(r.getCantidadEmpleos()), est);
            setCelda(row, c++, str(r.getOrigenEmprendimiento()), est);
            setCelda(row, c++, str(r.getTipoEntregable()), est);
            setCelda(row, c++, str(r.getSatisfaccionNegocio()), est);
            setCelda(row, c++, str(EncuestaCatalogos.likertCodigo(r.getSatisfaccionFormacion())), est);
            setCelda(row, c++, str(EncuestaCatalogos.likertEtiquetaDesdeEntrada(r.getSatisfaccionFormacion())), est);
            setCelda(row, c++, str(EncuestaCatalogos.likertCodigo(r.getConcordanciaMercado())), est);
            setCelda(row, c++, str(EncuestaCatalogos.likertEtiquetaDesdeEntrada(r.getConcordanciaMercado())), est);
            setCelda(row, c++, privacidadService.sanitizarTexto(str(r.getAsignaturaVentajaOtra())), est);
            if (incluirContactosConsentidos) {
                boolean aut = Boolean.TRUE.equals(r.getAutorizaContacto());
                setCelda(row, c++, aut ? "Sí" : "No", est);
                setCelda(row, c++, aut ? str(r.getEmailContacto()) : "", est);
                setCelda(row, c++, aut ? str(r.getTelefonoContacto()) : "", est);
                setCelda(row, c++, aut ? str(r.getLinkedin()) : "", est);
            }
            rowNum++;
        }

        Row totRow = s.createRow(rowNum);
        Cell totLabel = totRow.createCell(0);
        totLabel.setCellValue("TOTAL DE RESPUESTAS: " + datos.size());
        totLabel.setCellStyle(estHeader);
        s.addMergedRegion(new CellRangeAddress(rowNum, rowNum, 0, 5));
    }

    // HOJA DE FRECUENCIA PARA UNA VARIABLE CATEGÓRICA
    private void crearHojaFrecuencia(XSSFWorkbook wb, List<RespuestaTitulado> datos,
            String nombre, Function<RespuestaTitulado, String> extractor,
            XSSFCellStyle estTitulo, XSSFCellStyle estHeader,
            XSSFCellStyle estDato, XSSFCellStyle estPct) {
        Sheet s = wb.createSheet(nombre);
        s.setColumnWidth(0, 12000);
        s.setColumnWidth(1, 5000);
        s.setColumnWidth(2, 5000);
        s.setColumnWidth(3, 5000);

        Row tRow = s.createRow(0);
        tRow.setHeightInPoints(20);
        Cell tCell = tRow.createCell(0);
        tCell.setCellValue("Distribución de Frecuencias — " + nombre);
        tCell.setCellStyle(estTitulo);
        s.addMergedRegion(new CellRangeAddress(0, 0, 0, 3));

        Row hRow = s.createRow(1);
        hRow.setHeightInPoints(16);
        for (String[] h : new String[][]{{"0","Categoría"},{"1","Frec. Absoluta"},{"2","Frec. Relativa (%)"},{"3","Frec. Acumulada"}}) {
            Cell c = hRow.createCell(Integer.parseInt(h[0]));
            c.setCellValue(h[1]);
            c.setCellStyle(estHeader);
        }

        Map<String, Long> freq = frecuenciaPor(datos, extractor);
        long total = freq.values().stream().mapToLong(Long::longValue).sum();
        long acum = 0;
        int rowNum = 2;
        for (Map.Entry<String, Long> e : freq.entrySet()) {
            acum += e.getValue();
            Row row = s.createRow(rowNum++);
            Cell cat = row.createCell(0); cat.setCellValue(e.getKey()); cat.setCellStyle(estDato);
            Cell fa  = row.createCell(1); fa.setCellValue(e.getValue()); fa.setCellStyle(estDato);
            Cell fr  = row.createCell(2);
            fr.setCellValue(total > 0 ? Math.round(e.getValue() * 1000.0 / total) / 10.0 : 0);
            fr.setCellStyle(estPct);
            Cell fac = row.createCell(3);
            fac.setCellValue(total > 0 ? Math.round(acum * 1000.0 / total) / 10.0 : 0);
            fac.setCellStyle(estPct);
        }

        // FILA TOTAL
        Row totRow = s.createRow(rowNum);
        Cell lbl = totRow.createCell(0); lbl.setCellValue("TOTAL"); lbl.setCellStyle(estHeader);
        Cell tot = totRow.createCell(1); tot.setCellValue(total); tot.setCellStyle(estHeader);
        Cell pct = totRow.createCell(2); pct.setCellValue(100.0); pct.setCellStyle(estHeader);
    }

    // HOJA DE MATRIZ CRUZADA SATISFACCIÓN × ÁREA DE INTERÉS
    private void crearHojaMatriz(XSSFWorkbook wb, List<RespuestaTitulado> datos,
            XSSFCellStyle estTitulo, XSSFCellStyle estHeader, XSSFCellStyle estDato) {
        Sheet s = wb.createSheet("Matriz Cruzada");

        String[] areas = {"IA", "Robótica", "Ingeniería de Software", "Base de Datos", "Redes de Datos y Seguridad"};
        String[] sats  = {"Totalmente de acuerdo", "De acuerdo", "En desacuerdo", "Totalmente en desacuerdo"};

        Row tRow = s.createRow(0);
        tRow.setHeightInPoints(20);
        Cell tCell = tRow.createCell(0);
        tCell.setCellValue("Matriz Cruzada — Satisfacción con la Formación × Área de Interés de Posgrado");
        tCell.setCellStyle(estTitulo);
        s.addMergedRegion(new CellRangeAddress(0, 0, 0, areas.length + 1));

        // ENCABEZADO DE COLUMNAS
        Row hRow = s.createRow(1);
        Cell corner = hRow.createCell(0);
        corner.setCellValue("Satisfacción \\ Área");
        corner.setCellStyle(estHeader);
        s.setColumnWidth(0, 9000);
        for (int j = 0; j < areas.length; j++) {
            Cell c = hRow.createCell(j + 1);
            c.setCellValue(areas[j]);
            c.setCellStyle(estHeader);
            s.setColumnWidth(j + 1, 6000);
        }
        Cell totH = hRow.createCell(areas.length + 1);
        totH.setCellValue("TOTAL FILA");
        totH.setCellStyle(estHeader);

        Map<String, Map<String, Long>> matriz = matrizCruzada(datos,
                RespuestaTitulado::getSatisfaccionFormacion,
                RespuestaTitulado::getAreaInteresPosgrado);

        long[] totalesCol = new long[areas.length];
        int rowNum = 2;
        for (String sat : sats) {
            Row row = s.createRow(rowNum++);
            Cell lbl = row.createCell(0); lbl.setCellValue(sat); lbl.setCellStyle(estHeader);
            Map<String, Long> cols = matriz.getOrDefault(sat, Map.of());
            long totFila = 0;
            for (int j = 0; j < areas.length; j++) {
                long val = cols.getOrDefault(areas[j], 0L);
                totalesCol[j] += val;
                totFila += val;
                Cell c = row.createCell(j + 1); c.setCellValue(val); c.setCellStyle(estDato);
            }
            Cell tf = row.createCell(areas.length + 1); tf.setCellValue(totFila); tf.setCellStyle(estHeader);
        }

        // FILA TOTALES COLUMNA
        Row totRow = s.createRow(rowNum);
        Cell totLbl = totRow.createCell(0); totLbl.setCellValue("TOTAL COLUMNA"); totLbl.setCellStyle(estHeader);
        long gran = 0;
        for (int j = 0; j < areas.length; j++) {
            gran += totalesCol[j];
            Cell c = totRow.createCell(j + 1); c.setCellValue(totalesCol[j]); c.setCellStyle(estHeader);
        }
        Cell gt = totRow.createCell(areas.length + 1); gt.setCellValue(gran); gt.setCellStyle(estHeader);
    }

    // HOJA DE MÉTRICAS ESTADÍSTICAS COMPLETAS (ARCUSUR Y CONSISTENCIA PM-17)
    private void crearHojaEstadisticas(XSSFWorkbook wb, List<MetricaEstadistica> metricas, int totalRegistros,
            XSSFCellStyle estTitulo, XSSFCellStyle estHeader, XSSFCellStyle estDato) {
        Sheet s = wb.createSheet("Estadísticas");
        s.setColumnWidth(0, 11000);
        s.setColumnWidth(1, 3500);
        s.setColumnWidth(2, 3500);
        s.setColumnWidth(3, 3500);
        s.setColumnWidth(4, 4000);
        s.setColumnWidth(5, 3500);
        s.setColumnWidth(6, 3500);
        s.setColumnWidth(7, 3000);
        s.setColumnWidth(8, 3000);
        s.setColumnWidth(9, 3000);
        s.setColumnWidth(10, 3000);
        s.setColumnWidth(11, 3000);
        s.setColumnWidth(12, 3000);
        s.setColumnWidth(13, 3000);
        s.setColumnWidth(14, 8000);
        s.setColumnWidth(15, 3000);
        s.setColumnWidth(16, 4000);

        Row tRow = s.createRow(0);
        tRow.setHeightInPoints(20);
        Cell tCell = tRow.createCell(0);
        tCell.setCellValue("Análisis Estadístico Descriptivo — Varianza muestral s² (n-1), Criterio de Tukey (PM-17)");
        tCell.setCellStyle(estTitulo);
        s.addMergedRegion(new CellRangeAddress(0, 0, 0, 16));

        Row hRow = s.createRow(1);
        hRow.setHeightInPoints(16);
        String[] headers = {
            "Variable Evaluada", "Media (x̄)", "Mediana (Me)", "Moda (Mo)", "Desv. Estándar (s)",
            "Varianza (s²)", "CV (%)", "Mínimo", "Máximo", "Rango (R)", "Q1", "Q3", "IQR", "P90",
            "Distribución", "Válidos (N)", "Excluidos (sin dato)"
        };
        for (int i = 0; i < headers.length; i++) {
            Cell c = hRow.createCell(i);
            c.setCellValue(headers[i]);
            c.setCellStyle(estHeader);
        }

        int rowNum = 2;
        for (MetricaEstadistica m : metricas) {
            Row row = s.createRow(rowNum++);
            Cell c0 = row.createCell(0); c0.setCellValue(m.variable()); c0.setCellStyle(estDato);
            Cell c1 = row.createCell(1); c1.setCellValue(m.media()); c1.setCellStyle(estDato);
            Cell c2 = row.createCell(2); c2.setCellValue(m.mediana()); c2.setCellStyle(estDato);
            Cell c3 = row.createCell(3); c3.setCellValue(m.moda()); c3.setCellStyle(estDato);
            Cell c4 = row.createCell(4); c4.setCellValue(m.desviacionEstandar()); c4.setCellStyle(estDato);
            Cell c5 = row.createCell(5); c5.setCellValue(m.varianza()); c5.setCellStyle(estDato);
            Cell c6 = row.createCell(6); c6.setCellValue(m.coeficienteVariacion()); c6.setCellStyle(estDato);
            Cell c7 = row.createCell(7); c7.setCellValue(m.min()); c7.setCellStyle(estDato);
            Cell c8 = row.createCell(8); c8.setCellValue(m.max()); c8.setCellStyle(estDato);
            Cell c9 = row.createCell(9); c9.setCellValue(m.rango()); c9.setCellStyle(estDato);
            Cell c10 = row.createCell(10); c10.setCellValue(m.q1()); c10.setCellStyle(estDato);
            Cell c11 = row.createCell(11); c11.setCellValue(m.q3()); c11.setCellStyle(estDato);
            Cell c12 = row.createCell(12); c12.setCellValue(m.iqr()); c12.setCellStyle(estDato);
            Cell c13 = row.createCell(13); c13.setCellValue(m.percentil90()); c13.setCellStyle(estDato);
            Cell c14 = row.createCell(14); c14.setCellValue(m.asimetria()); c14.setCellStyle(estDato);
            Cell c15 = row.createCell(15); c15.setCellValue(m.muestra()); c15.setCellStyle(estDato);
            Cell c16 = row.createCell(16); c16.setCellValue(Math.max(0, totalRegistros - m.muestra())); c16.setCellStyle(estDato);
        }

        Row notaRow = s.createRow(rowNum + 1);
        notaRow.createCell(0).setCellValue("Nota metodológica: varianza muestral s² = Σ(xᵢ - x̄)² / (n - 1). Valores atípicos por Tukey (fuera de [Q1 - 1.5·IQR, Q3 + 1.5·IQR]). Redondeo aplicado únicamente al mostrar.");
    }

    // EXPORTA CSV PÚBLICO ANONIMIZADO (PM-03, PM-09, PM-13)
    public ByteArrayInputStream exportarCsv() {
        return generarCsv(false);
    }

    // EXPORTA CSV AUTORIZADO (SOLO ROLE_ADMIN) CON CONTACTOS CONSENTIDOS (PM-13)
    public ByteArrayInputStream exportarCsvAutorizado(boolean autorizado) {
        if (!autorizado) {
            throw new org.springframework.security.access.AccessDeniedException("Acceso denegado: solo personal autorizado puede descargar datos de contacto.");
        }
        return generarCsv(true);
    }

    private ByteArrayInputStream generarCsv(boolean incluirContactosConsentidos) {
        List<RespuestaTitulado> datos = tituladoService.listarTodos();
        StringBuilder sb = new StringBuilder('\uFEFF'); // BOM para Excel
        sb.append("Código,Fecha Registro,Edad,Género,Realizó Posgrado,Posgrado Cursado,")
          .append("Institución Posgrado,Financiamiento Cursado,Resto Beca Parcial,Nombre Programa,")
          .append("Interesado Posgrado,Posgrado Deseado,Área Interés,Institución Interés,Financiamiento Futuro,Opinión Posgrado FCyT,")
          .append("Año Egreso,Años Experiencia,Años Desempleado,Situación Laboral,Ocupación,Sector,Primer Empleo,")
          .append("Motivo No Trabaja,Tiempo 1er Empleo,Cantidad Empleos,")
          .append("Origen Emprendimiento,Tipo Entregable,Satisfacción Negocio,")
          .append("Satisfacción (1-4),Satisfacción (Texto),Concordancia (1-4),Concordancia (Texto),Comentario Sanitizado");
        if (incluirContactosConsentidos) {
            sb.append(",Autoriza Contacto,Email Contacto,Teléfono Contacto,LinkedIn");
        }
        sb.append("\n");

        for (RespuestaTitulado r : datos) {
            sb.append(csv(r.getCodigoRespuestaEfectivo())).append(",")
              .append(csv(r.getFechaRegistro() != null ? r.getFechaRegistro().format(FMT) : "")).append(",")
              .append(csv(r.getEdad())).append(",")
              .append(csv(r.getGenero())).append(",")
              .append(csv(bool(r.getRealizoPosgrado()))).append(",")
              .append(csv(r.getNivelPosgrado())).append(",")
              .append(csv(r.getInstitucionPosgrado())).append(",")
              .append(csv(r.getFinanciamientoPosgrado())).append(",")
              .append(csv(r.getFinanciamientoResto())).append(",")
              .append(csv(privacidadService.sanitizarTexto(r.getNombrePrograma()))).append(",")
              .append(csv(bool(r.getInteresadoPosgrado()))).append(",")
              .append(csv(r.getNivelPosgradoInteres())).append(",")
              .append(csv(r.getAreaInteresPosgrado())).append(",")
              .append(csv(r.getInstitucionInteresPosgrado())).append(",")
              .append(csv(r.getFinanciamientoFuturo())).append(",")
              .append(csv(r.getOpinionPosgradoFcyt())).append(",")
              .append(csv(r.getAnioEgreso())).append(",")
              .append(csv(r.getAniosVidaProfesionalDecimalCalculado())).append(",")
              .append(csv(r.getAniosDesempleadoDecimalCalculado())).append(",")
              .append(csv(r.getSituacionLaboral())).append(",")
              .append(csv(r.getOcupacionEfectiva())).append(",")
              .append(csv(r.getSector())).append(",")
              .append(csv(bool(r.getPrimerEmpleo()))).append(",")
              .append(csv(r.getRazonNoTrabaja())).append(",")
              .append(csv(r.getTiempoPrimerEmpleo())).append(",")
              .append(csv(r.getCantidadEmpleos())).append(",")
              .append(csv(r.getOrigenEmprendimiento())).append(",")
              .append(csv(r.getTipoEntregable())).append(",")
              .append(csv(r.getSatisfaccionNegocio())).append(",")
              .append(csv(EncuestaCatalogos.likertCodigo(r.getSatisfaccionFormacion()))).append(",")
              .append(csv(EncuestaCatalogos.likertEtiquetaDesdeEntrada(r.getSatisfaccionFormacion()))).append(",")
              .append(csv(EncuestaCatalogos.likertCodigo(r.getConcordanciaMercado()))).append(",")
              .append(csv(EncuestaCatalogos.likertEtiquetaDesdeEntrada(r.getConcordanciaMercado()))).append(",")
              .append(csv(privacidadService.sanitizarTexto(r.getAsignaturaVentajaOtra())));
            if (incluirContactosConsentidos) {
                boolean aut = Boolean.TRUE.equals(r.getAutorizaContacto());
                sb.append(",").append(csv(aut ? "Sí" : "No"))
                  .append(",").append(csv(aut ? r.getEmailContacto() : ""))
                  .append(",").append(csv(aut ? r.getTelefonoContacto() : ""))
                  .append(",").append(csv(aut ? r.getLinkedin() : ""));
            }
            sb.append("\n");
        }
        return new ByteArrayInputStream(sb.toString().getBytes(StandardCharsets.UTF_8));
    }

    // HELPERS
    private void setCelda(Row row, int col, String val, XSSFCellStyle est) {
        Cell c = row.createCell(col); c.setCellValue(val); c.setCellStyle(est);
    }
    private String str(Object v)    { return v != null ? v.toString() : ""; }
    private String bool(Boolean v)  { return v == null ? "" : (v ? "Sí" : "No"); }
    private String csv(Object v)    {
        if (v == null) return "";
        String s = v.toString();
        if (s.contains(",") || s.contains("\"") || s.contains("\n"))
            return "\"" + s.replace("\"", "\"\"") + "\"";
        return s;
    }

    // DEFINICIONES DE ESTILOS EXCEL
    private XSSFCellStyle estiloPortada(XSSFWorkbook wb) {
        XSSFCellStyle s = wb.createCellStyle();
        XSSFFont f = wb.createFont();
        f.setBold(true); f.setFontHeightInPoints((short) 14);
        f.setColor(new XSSFColor(new byte[]{(byte)0, (byte)51, (byte)102}, null));
        s.setFont(f);
        return s;
    }
    private XSSFCellStyle estiloTitulo(XSSFWorkbook wb) {
        XSSFCellStyle s = wb.createCellStyle();
        s.setFillForegroundColor(new XSSFColor(new byte[]{(byte)0, (byte)51, (byte)102}, null));
        s.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        XSSFFont f = wb.createFont();
        f.setBold(true); f.setFontHeightInPoints((short) 13); f.setColor(IndexedColors.WHITE.getIndex());
        s.setFont(f);
        s.setAlignment(HorizontalAlignment.CENTER);
        return s;
    }
    private XSSFCellStyle estiloHeader(XSSFWorkbook wb) {
        XSSFCellStyle s = wb.createCellStyle();
        s.setFillForegroundColor(new XSSFColor(new byte[]{(byte)0, (byte)102, (byte)153}, null));
        s.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        XSSFFont f = wb.createFont();
        f.setBold(true); f.setColor(IndexedColors.WHITE.getIndex());
        s.setFont(f);
        s.setBorderBottom(BorderStyle.THIN); s.setBorderTop(BorderStyle.THIN);
        s.setBorderLeft(BorderStyle.THIN);  s.setBorderRight(BorderStyle.THIN);
        s.setAlignment(HorizontalAlignment.CENTER);
        s.setWrapText(true);
        return s;
    }
    private XSSFCellStyle estiloDato(XSSFWorkbook wb, boolean par) {
        XSSFCellStyle s = wb.createCellStyle();
        if (par) {
            s.setFillForegroundColor(new XSSFColor(new byte[]{(byte)235, (byte)244, (byte)255}, null));
            s.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        }
        s.setBorderBottom(BorderStyle.THIN); s.setBorderTop(BorderStyle.THIN);
        s.setBorderLeft(BorderStyle.THIN);  s.setBorderRight(BorderStyle.THIN);
        return s;
    }
    private XSSFCellStyle estiloFreqHeader(XSSFWorkbook wb) { return estiloHeader(wb); }
    private XSSFCellStyle estiloFreqDato(XSSFWorkbook wb)   { return estiloDato(wb, true); }
    private XSSFCellStyle estiloFreqPct(XSSFWorkbook wb) {
        XSSFCellStyle s = estiloDato(wb, false);
        DataFormat df = wb.createDataFormat();
        s.setDataFormat(df.getFormat("0.0\"%\""));
        s.setAlignment(HorizontalAlignment.CENTER);
        return s;
    }
}
