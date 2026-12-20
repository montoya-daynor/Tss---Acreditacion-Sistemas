package tss.view;

import com.vaadin.flow.component.Component;

/**
 * Utilidad ligera para aplicar transiciones suaves y rápidas (sin forced reflow)
 * al cambiar de vista, pestaña o sección condicional.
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
                "      from { opacity: 0; transform: translateY(6px); }" +
                "      to   { opacity: 1; transform: translateY(0); }" +
                "    }" +
                "    .tss-smooth-enter {" +
                "      animation: tssFadeSlideIn 160ms cubic-bezier(0.22, 1, 0.36, 1) both;" +
                "    }" +
                "    vaadin-tab, vaadin-side-nav-item {" +
                "      transition: background-color 120ms ease, color 120ms ease;" +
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
                "const el = this;" +
                "el.classList.remove('tss-smooth-enter');" +
                "requestAnimationFrame(() => el.classList.add('tss-smooth-enter'));"
        );
    }
}
