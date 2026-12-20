package tss.view;

import com.vaadin.flow.component.Component;

/**
 * Utilidad ligera para aplicar transiciones suaves (fade + desplazamiento sutil)
 * al cambiar de vista en el menú lateral, cambiar de pestaña (Tabs) o mostrar
 * secciones condicionales del formulario.
 */
public final class AnimacionUI {

    private AnimacionUI() {}

    public static void instalarEstilosGlobales(Component host) {
        if (host == null) return;
        host.getElement().executeJs(
                "if (!document.getElementById('tss-smooth-transitions')) {" +
                "  const style = document.createElement('style');" +
                "  style.id = 'tss-smooth-transitions';" +
                "  style.textContent = `" +
                "    @keyframes tssFadeSlideIn {" +
                "      from { opacity: 0; transform: translateY(8px); }" +
                "      to   { opacity: 1; transform: translateY(0); }" +
                "    }" +
                "    .tss-smooth-enter {" +
                "      animation: tssFadeSlideIn 260ms cubic-bezier(0.22, 1, 0.36, 1) both;" +
                "      will-change: opacity, transform;" +
                "    }" +
                "    vaadin-tab, vaadin-side-nav-item {" +
                "      transition: background-color 180ms ease, color 180ms ease, transform 150ms ease;" +
                "    }" +
                "    @media (prefers-reduced-motion: reduce) {" +
                "      .tss-smooth-enter { animation: none !important; }" +
                "    }" +
                "  `;" +
                "  document.head.appendChild(style);" +
                "}"
        );
    }

    public static void animarEntrada(Component componente) {
        if (componente == null) return;
        componente.getElement().executeJs(
                "this.classList.remove('tss-smooth-enter');" +
                "void this.offsetWidth;" +
                "this.classList.add('tss-smooth-enter');"
        );
    }
}
