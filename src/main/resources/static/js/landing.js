(() => {
    "use strict";

    /* Animación de entrada de secciones */
    const elementos = document.querySelectorAll(".reveal:not(.is-visible)");
    if ("IntersectionObserver" in window) {
        const observador = new IntersectionObserver((entradas) => {
            entradas.forEach((entrada) => {
                if (entrada.isIntersecting) {
                    entrada.target.classList.add("is-visible");
                    observador.unobserve(entrada.target);
                }
            });
        }, { threshold: 0.12, rootMargin: "0px 0px -40px 0px" });

        elementos.forEach((elemento) => observador.observe(elemento));
    } else {
        elementos.forEach((elemento) => elemento.classList.add("is-visible"));
    }

    /* Resaltado del menú según la sección visible.
       Thymeleaf renderiza @{/#inicio} como "/#inicio", así que se extrae el hash. */
    const hashDe = (enlace) => {
        const href = enlace.getAttribute("href") || "";
        const indice = href.indexOf("#");
        return indice >= 0 && href.length > indice + 1
            ? "#" + href.substring(indice + 1)
            : null;
    };

    const enlaces = Array.from(document.querySelectorAll(".landing-menu .nav-link"));
    const secciones = enlaces
        .map((enlace) => {
            const hash = hashDe(enlace);
            return hash ? document.querySelector(hash) : null;
        })
        .filter(Boolean);

    if ("IntersectionObserver" in window && secciones.length) {
        const observadorSecciones = new IntersectionObserver((entradas) => {
            entradas.forEach((entrada) => {
                if (!entrada.isIntersecting) {
                    return;
                }
                enlaces.forEach((enlace) => {
                    enlace.classList.toggle(
                        "is-active",
                        hashDe(enlace) === "#" + entrada.target.id
                    );
                });
            });
        }, { rootMargin: "-35% 0px -55% 0px" });

        secciones.forEach((seccion) => observadorSecciones.observe(seccion));
    }

    /* Sombra de la barra al desplazarse */
    const barra = document.querySelector(".landing-nav");
    const actualizarBarra = () => {
        if (!barra) {
            return;
        }
        barra.classList.toggle("is-scrolled", window.scrollY > 24);
    };
    actualizarBarra();
    window.addEventListener("scroll", actualizarBarra, { passive: true });

    /* Cerrar el menú móvil al elegir una sección */
    const colapsable = document.getElementById("landingNavbar");
    document.querySelectorAll(".landing-nav a[href*='#']").forEach((enlace) => {
        enlace.addEventListener("click", () => {
            if (!colapsable || !colapsable.classList.contains("show")) {
                return;
            }
            if (window.bootstrap && window.bootstrap.Collapse) {
                const instancia = window.bootstrap.Collapse.getInstance(colapsable)
                    || new window.bootstrap.Collapse(colapsable);
                instancia.hide();
            } else {
                colapsable.classList.remove("show");
            }
        });
    });

    /* Año del pie de página */
    document.querySelectorAll("[data-current-year]").forEach((nodo) => {
        nodo.textContent = String(new Date().getFullYear());
    });
})();
