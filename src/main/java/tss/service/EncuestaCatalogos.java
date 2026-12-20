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
            "Idea propia.",
            "Idea conjunta con compañeros.",
            "StartUp",
            "Spin Off (derivado de un proyecto de la Universidad)",
            "Empresa familiar",
            "Otro."
    );

    public static final List<String> RUBROS_TITULADO = List.of(
            "Desarrollo de Software",
            "Servicios de TI / Consultoría",
            "Telecomunicaciones y Redes",
            "Banca y Servicios Financieros",
            "Educación e Investigación",
            "Instituciones Públicas / Gobierno",
            "Comercio / E-commerce",
            "Industria y Manufactura",
            "Salud",
            "Otro"
    );

    public static final List<String> DEPARTAMENTOS_BOLIVIA = List.of(
            "COCHABAMBA",
            "LA PAZ",
            "SANTA CRUZ",
            "ORURO",
            "POTOSÍ",
            "CHUQUISACA",
            "TARIJA",
            "BENI",
            "PANDO",
            "EXTERIOR"
    );

    public static final List<String> ANTIGUEDADES_TRABAJO = List.of(
            "Menos de 6 meses",
            "Entre 6 meses y 1 año",
            "Entre 1 a 2 años",
            "Entre 2 a 5 años",
            "Más de 5 años"
    );

    public static final List<String> MEDIOS_OBTENCION_TRABAJO = List.of(
            "POSTULACIÓN COMPETITIVA (CONVOCATORIAS PÚBLICAS Y PRIVADAS)",
            "RECOMENDACIÓN / RED DE CONTACTOS",
            "PASANTÍA O PRÁCTICA PROFESIONAL",
            "BOLSA DE TRABAJO / REDES SOCIALES",
            "INICIATIVA PROPIA",
            "OTRO"
    );

    public static final List<String> RANGOS_REMUNERACION = List.of(
            "Menos de Bs. 3.000",
            "Entre Bs. 3.001 - Bs. 5.000",
            "Entre Bs. 5.001 - Bs. 7.000",
            "Entre Bs. 7.001 - Bs. 10.000",
            "Más de Bs. 10.000",
            "Prefiero no responder"
    );

    // ─── Catálogos oficiales Encuesta Empleadores (Anexo) ───────────────────
    public static final List<String> RUBROS_EMPLEADOR = List.of(
            "Desarrollo de software",
            "Servicios de tecnologías de información (TI)",
            "Telecomunicaciones y redes",
            "Soporte técnico y mantenimiento de sistemas",
            "Consultoría en sistemas / transformación digital",
            "Banca y servicios financieros",
            "Instituciones públicas / gobierno",
            "Educación e investigación",
            "Industria y manufactura",
            "Comercio y comercio electrónico",
            "Salud",
            "Seguridad informática / ciberseguridad",
            "Análisis de datos / inteligencia de negocios",
            "Startups o emprendimientos tecnológicos",
            "Otros"
    );

    public static final List<String> PREVISIONES_CONTRATACION = List.of(
            "Sí, alta probabilidad",
            "Sí, según crecimiento o proyectos",
            "No prevista",
            "No requiere profesionales del área de Sistemas"
    );

    public static final List<String> NIVELES_FORMACION_EMPLEADOR = List.of(
            "Licenciatura",
            "Diplomado",
            "Especialidad",
            "Maestría",
            "Doctorado",
            "Post-doctorado"
    );

    public static final List<String> MEDIOS_CONVOCATORIA_EMPLEADOR = List.of(
            "Medios escritos y audiovisuales",
            "Internet y Redes sociales",
            "Postulación competitiva (convocatorias públicas y privadas)",
            "Oferta profesional personal",
            "Recomendación de terceros",
            "Otros"
    );

    public static final List<String> CARGOS_EMPLEADOR = List.of(
            "De apoyo / asistencia tecnológica",
            "Técnico (desarrollo de software, administración de sistemas, redes, bases de datos, soporte TI)",
            "Analista (sistemas, datos, procesos o soluciones tecnológicas)",
            "Especialista (ciberseguridad, arquitectura de software, infraestructura tecnológica, entre otros)",
            "Supervisor / Coordinador de área tecnológica",
            "Jefatura o Gerencial (gestión de proyectos, dirección de TI, transformación digital)",
            "Consultor tecnológico",
            "Docente / Capacitador"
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
