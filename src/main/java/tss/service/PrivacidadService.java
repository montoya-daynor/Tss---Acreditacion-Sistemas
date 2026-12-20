package tss.service;

import org.springframework.stereotype.Service;

import java.util.regex.Pattern;

/**
 * Servicio centralizado de privacidad, anonimización y redacción de datos personales.
 * Protege correos electrónicos, números telefónicos y enlaces personales en vistas públicas,
 * comentarios de texto libre, exportaciones públicas y datos de referente de empresas.
 * Cubre PM-02, PM-03 y PM-13.
 */
@Service
public class PrivacidadService {

    public static final String AREA_NO_INFORMADA = "Área no informada";
    public static final String ETIQUETA_CORREO_OCULTO = "[correo oculto]";
    public static final String ETIQUETA_TELEFONO_OCULTO = "[teléfono oculto]";
    public static final String ETIQUETA_LINK_OCULTO = "[enlace personal oculto]";

    private static final Pattern PATRON_EMAIL = Pattern.compile(
            "[a-zA-Z0-9._%+\\-]+@[a-zA-Z0-9.\\-]+\\.[a-zA-Z]{2,}"
    );

    // Teléfonos móviles/fijos bolivianos e internacionales (evita falsos positivos con años como 2024 o montos de 4 dígitos)
    private static final Pattern PATRON_TELEFONO = Pattern.compile(
            "(?:\\+?\\d{1,3}[\\s\\-]?)?(?:\\(?\\d{2,4}\\)?[\\s\\-]?)?[674]\\d{6,7}\\b|\\b\\d{3}[\\s\\-]\\d{4,5}\\b|\\+\\d{8,15}"
    );

    private static final Pattern PATRON_LINKEDIN = Pattern.compile(
            "(?i)https?://(?:www\\.)?linkedin\\.com/in/[a-zA-Z0-9_\\-%]+/?"
    );

    /**
     * Redacta correos electrónicos, teléfonos y URLs de perfiles personales dentro de cualquier texto libre.
     */
    public String sanitizarTexto(String texto) {
        if (texto == null || texto.isBlank()) return texto;
        String limpio = PATRON_EMAIL.matcher(texto).replaceAll(ETIQUETA_CORREO_OCULTO);
        limpio = PATRON_LINKEDIN.matcher(limpio).replaceAll(ETIQUETA_LINK_OCULTO);
        limpio = PATRON_TELEFONO.matcher(limpio).replaceAll(ETIQUETA_TELEFONO_OCULTO);
        return limpio;
    }

    /**
     * Retorna únicamente el área o cargo responsable para una empresa (PM-02).
     * Si falta o contiene datos de contacto personales (correo/teléfono), retorna "Área no informada".
     */
    public String sanitizarAreaReferente(String area) {
        if (area == null || area.isBlank()) {
            return AREA_NO_INFORMADA;
        }
        String trimmed = area.trim();
        if (contieneDatoPersonal(trimmed)) {
            return AREA_NO_INFORMADA;
        }
        return trimmed;
    }

    /**
     * Determina si un texto contiene correos electrónicos, teléfonos o perfiles personales de LinkedIn.
     */
    public boolean contieneDatoPersonal(String texto) {
        if (texto == null || texto.isBlank()) return false;
        return PATRON_EMAIL.matcher(texto).find()
                || PATRON_TELEFONO.matcher(texto).find()
                || PATRON_LINKEDIN.matcher(texto).find();
    }

    /**
     * Verifica si una cadena no es nula ni representa un marcador de omisión ("N/a", "-", "Prefiero no responder").
     */
    public boolean tieneValorReal(String valor) {
        if (valor == null) return false;
        String clean = valor.trim().toLowerCase();
        return !clean.isEmpty()
                && !clean.equals("-")
                && !clean.equals("n/a")
                && !clean.equals("na")
                && !clean.equals("prefiero no responder")
                && !clean.equals("anonymous");
    }
}
