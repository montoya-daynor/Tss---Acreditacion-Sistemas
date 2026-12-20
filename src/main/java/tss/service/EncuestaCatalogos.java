package tss.service;

import java.text.Normalizer;
import java.util.*;

/**
 * Catálogos cerrados, escalas estandarizadas y reglas de validación compartidas
 * entre los formularios web (Vaadin) y los importadores CSV/Excel (Spring Boot).
 * Cubre PM-05, PM-06, PM-07, PM-08, PM-09, PM-10, PM-11 y PM-14.
 */
public final class EncuestaCatalogos {

    private EncuestaCatalogos() {}

    // ─── Datos generales ──────────────────────────────────────────────────────
    public static final List<String> RANGOS_EDAD = List.of(
            "Menos de 23 años",
            "23 - 26 años",
            "27 - 30 años",
            "31 - 35 años",
            "Más de 35 años"
    );

    public static final List<String> GENEROS = List.of(
            "Hombre",
            "Mujer",
            "Prefiero no responder"
    );

    // ─── PM-06: Antigüedad, ocupación y sector ────────────────────────────────
    public static final List<String> SITUACIONES_LABORALES = List.of(
            "Actualmente me encuentro trabajando en una organización",
            "Actualmente dedico mi tiempo COMPLETO a un emprendimiento propio",
            "Actualmente NO trabajo"
    );

    public static final String SITUACION_EMPLEADO = SITUACIONES_LABORALES.get(0);
    public static final String SITUACION_EMPRENDEDOR = SITUACIONES_LABORALES.get(1);
    public static final String SITUACION_NO_TRABAJA = SITUACIONES_LABORALES.get(2);

    public static final List<String> OCUPACIONES = List.of(
            "Desarrollador / Ingeniero de Software",
            "Analista de Sistemas / Datos",
            "Arquitecto de Software / Soluciones",
            "Administrador de Redes / Infraestructura",
            "Especialista en Ciberseguridad",
            "QA / Tester",
            "Líder Técnico / Scrum Master",
            "Jefatura / Ejecutivo / Gerencia",
            "Consultor TI",
            "Soporte Técnico",
            "Docente / Investigador",
            "Emprendedor / Independiente",
            "Otro"
    );

    public static final List<String> SECTORES = List.of(
            "PRIVADO",
            "PÚBLICO",
            "ONG / SIN FINES DE LUCRO",
            "ORGANISMO INTERNACIONAL",
            "MIXTO",
            "OTRO"
    );

    // ─── PM-07: Posgrado cursado vs. futuro (jerárquico) ──────────────────────
    public static final List<String> NIVELES_POSGRADO = List.of(
            "DIPLOMADO",
            "ESPECIALIDAD",
            "MAESTRIA",
            "DOCTORADO",
            "POS DOCTORADO"
    );

    public static final List<String> INSTITUCIONES_POSGRADO = List.of(
            "DIRECCIÓN DE POSGRADO FCyT",
            "EUPG",
            "IBNORCA",
            "UNIVERSIDADES PÚBLICAS NACIONALES",
            "UNIVERSIDADES PRIVADAS NACIONALES",
            "UNIVERSIDADES INTERNACIONALES",
            "OTRO"
    );

    public static final Map<String, List<String>> AREAS_POR_NIVEL_POSGRADO;
    static {
        Map<String, List<String>> m = new LinkedHashMap<>();
        m.put("DIPLOMADO", List.of(
                "Ingeniería de Software",
                "Base de Datos",
                "Redes de Datos y Seguridad",
                "IA",
                "Gestión de Proyectos TI",
                "Educación Superior"
        ));
        m.put("ESPECIALIDAD", List.of(
                "Ingeniería de Software",
                "Redes de Datos y Seguridad",
                "Base de Datos",
                "Ciberseguridad",
                "Cloud Computing / DevOps"
        ));
        m.put("MAESTRIA", List.of(
                "IA",
                "Ingeniería de Software",
                "Redes de Datos y Seguridad",
                "Base de Datos",
                "Robótica",
                "Ciencia de Datos"
        ));
        m.put("DOCTORADO", List.of(
                "IA",
                "Ingeniería de Software",
                "Robótica",
                "Ciencias de la Computación"
        ));
        m.put("POS DOCTORADO", List.of(
                "IA",
                "Ciencias de la Computación",
                "Robótica"
        ));
        AREAS_POR_NIVEL_POSGRADO = Collections.unmodifiableMap(m);
    }

    public static List<String> areasDisponiblesParaNivel(String nivel) {
        if (nivel == null || nivel.isBlank()) return List.of();
        String norm = normalizarClave(nivel);
        for (Map.Entry<String, List<String>> e : AREAS_POR_NIVEL_POSGRADO.entrySet()) {
            if (normalizarClave(e.getKey()).equals(norm)) {
                return e.getValue();
            }
        }
        return List.of("IA", "Ingeniería de Software", "Redes de Datos y Seguridad", "Base de Datos", "Robótica");
    }

    // ─── PM-08: Financiamiento (pasado y futuro, beca parcial) ───────────────
    public static final String FIN_RECURSOS_PROPIOS = "FINANCIADO CON RECURSOS PROPIOS";
    public static final String FIN_BECA_TOTAL = "TOTAL FINANCIAMIENTO POR MEDIO DE UNA BECA";
    public static final String FIN_BECA_PARCIAL = "FINANCIADO PARCIALMENTE POR MEDIO DE UNA BECA";
    public static final String FIN_CREDITO_PATROCINIO = "CRÉDITO EDUCATIVO / PATROCINIO EMPRESARIAL";

    public static final List<String> FUENTES_FINANCIAMIENTO = List.of(
            FIN_RECURSOS_PROPIOS,
            FIN_BECA_TOTAL,
            FIN_BECA_PARCIAL,
            FIN_CREDITO_PATROCINIO
    );

    public static final List<String> FUENTES_RESTO_BECA_PARCIAL = List.of(
            FIN_RECURSOS_PROPIOS,
            FIN_CREDITO_PATROCINIO,
            "APOYO FAMILIAR",
            "OTRO"
    );

    public static boolean esBecaParcial(String fuente) {
        if (fuente == null) return false;
        return normalizarClave(fuente).contains("parcial");
    }

    // ─── PM-09: Escala Likert 1–4 estandarizada ───────────────────────────────
    public record OpcionLikert(int codigo, String etiqueta) {
        public String mostrar() {
            return codigo + " - " + etiqueta;
        }
    }

    public static final List<OpcionLikert> ESCALA_LIKERT_4 = List.of(
            new OpcionLikert(1, "Totalmente en desacuerdo"),
            new OpcionLikert(2, "En desacuerdo"),
            new OpcionLikert(3, "De acuerdo"),
            new OpcionLikert(4, "Totalmente de acuerdo")
    );

    public static final List<String> ESCALA_LIKERT_4_TEXTOS = ESCALA_LIKERT_4.stream()
            .map(OpcionLikert::mostrar)
            .toList();

    public static String likertEtiquetaDesdeEntrada(String valor) {
        if (valor == null || valor.isBlank()) return null;
        String clean = valor.trim();
        for (OpcionLikert op : ESCALA_LIKERT_4) {
            if (clean.equals(String.valueOf(op.codigo()))
                    || clean.startsWith(op.codigo() + " -")
                    || clean.startsWith(op.codigo() + "-")
                    || normalizarClave(clean).equals(normalizarClave(op.etiqueta()))) {
                return op.etiqueta();
            }
        }
        String norm = normalizarClave(clean);
        if (norm.contains("totalmente") && norm.contains("desacuerdo")) return "Totalmente en desacuerdo";
        if (norm.contains("totalmente") && norm.contains("acuerdo")) return "Totalmente de acuerdo";
        if (norm.contains("desacuerdo")) return "En desacuerdo";
        if (norm.contains("acuerdo") || norm.equals("satisfecho")) return "De acuerdo";
        return clean;
    }

    public static Integer likertCodigo(String valor) {
        String etiqueta = likertEtiquetaDesdeEntrada(valor);
        if (etiqueta == null) return null;
        for (OpcionLikert op : ESCALA_LIKERT_4) {
            if (op.etiqueta().equalsIgnoreCase(etiqueta)) {
                return op.codigo();
            }
        }
        return null;
    }

    // ─── PM-05 & PM-11: Emprendimiento y motivo de no trabajo ────────────────
    public static final List<String> ORIGENES_EMPRENDIMIENTO = List.of(
            "Startup",
            "Spin-off universitario",
            "Idea propia",
            "Empresa familiar",
            "Otro"
    );

    public static final List<String> TIPOS_ENTREGABLE = List.of(
            "Producto",
            "Servicio",
            "Ambos"
    );

    public static final List<String> SATISFACCION_NEGOCIO = List.of(
            "Muy insatisfecho",
            "Insatisfecho",
            "Satisfecho",
            "Muy satisfecho"
    );

    public static final List<String> IMPORTANCIA_FORMACION_NEGOCIO = List.of(
            "Nada importante",
            "Poco Importante",
            "Importante",
            "Muy importante"
    );

    public static final List<String> MOTIVOS_NO_TRABAJA = List.of(
            "Búsqueda activa de empleo",
            "Continuidad de estudios / Posgrado",
            "Motivos personales o familiares",
            "Falta de oportunidades en el área",
            "Otro"
    );

    public static final List<String> TIEMPOS_PRIMER_EMPLEO = List.of(
            "Ya trabajaba antes de titularse",
            "Menos de 1 mes",
            "Entre 1 - 4 meses",
            "Entre 4 - 8 meses",
            "Entre 8 - 12 meses",
            "Más de 12 meses"
    );

    public static final List<String> CANTIDADES_EMPLEOS = List.of(
            "1", "2", "3", "Más de 3"
    );

    // ─── PM-04: Estados de encuesta a empleadores ────────────────────────────
    public static final List<String> ESTADOS_ENCUESTA_EMPLEADOR = List.of(
            "Respondida",
            "Invitación recibida",
            "Pendiente de respuesta",
            "No contactada"
    );

    // ─── Validación compartida de campos numéricos y de fila (PM-10) ─────────
    public static String validarAniosProfesionales(String valorCrudo, int filaNum) {
        if (valorCrudo == null || valorCrudo.trim().isEmpty()) return null;
        String clean = valorCrudo.trim().replace(",", ".");
        try {
            double v = Double.parseDouble(clean);
            if (v < 0 || v > 60) {
                return "Fila " + filaNum + ", años de vida profesional: ingrese un número entre 0 y 60 (recibido: '" + valorCrudo.trim() + "').";
            }
            return null;
        } catch (NumberFormatException e) {
            return "Fila " + filaNum + ", años de vida profesional: escriba un número (recibido: '" + valorCrudo.trim() + "').";
        }
    }

    public static String validarAniosDesempleo(String valorCrudo, Double aniosProf, int filaNum) {
        if (valorCrudo == null || valorCrudo.trim().isEmpty()) return null;
        String clean = valorCrudo.trim().replace(",", ".");
        try {
            double v = Double.parseDouble(clean);
            if (v < 0 || v > 60) {
                return "Fila " + filaNum + ", años de desempleo: ingrese un número entre 0 y 60 (recibido: '" + valorCrudo.trim() + "').";
            }
            if (aniosProf != null && v > aniosProf) {
                return "Fila " + filaNum + ", años de desempleo (" + v + ") no puede ser mayor que los años de vida profesional (" + aniosProf + ").";
            }
            return null;
        } catch (NumberFormatException e) {
            return "Fila " + filaNum + ", años de desempleo: escriba un número (recibido: '" + valorCrudo.trim() + "').";
        }
    }

    public static String validarAnioEgreso(Integer anio, int filaNum) {
        if (anio == null) return null;
        if (anio < 1975 || anio > 2026) {
            return "Fila " + filaNum + ", año de egreso: escriba un año válido entre 1975 y 2026 (recibido: " + anio + ").";
        }
        return null;
    }

    public static String normalizarClave(String s) {
        if (s == null) return "";
        String n = Normalizer.normalize(s, Normalizer.Form.NFD);
        n = n.replaceAll("\\p{M}", "");
        return n.replaceAll("[^a-zA-Z0-9]", "").toLowerCase();
    }

    public static boolean esSituacionEmprendedor(String situacion) {
        return situacion != null && situacion.toLowerCase().contains("emprendimiento");
    }

    public static boolean esSituacionNoTrabaja(String situacion) {
        if (situacion == null) return false;
        String low = situacion.toLowerCase();
        return low.contains("no trabajo") || low.contains("no trabaja");
    }

    public static boolean esSituacionEmpleado(String situacion) {
        if (situacion == null) return false;
        String low = situacion.toLowerCase();
        return low.contains("trabajando en una organizaci") || (low.contains("trabajando") && !esSituacionEmprendedor(situacion));
    }
}
