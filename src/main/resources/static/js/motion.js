(() => {
    "use strict";

    const root = document.documentElement;
    const reduceMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
    root.classList.add("motion-enhanced");

    /* ------------------------------------------------------------------
       Barra de progreso de lectura (presente en panel y Landing).
       ------------------------------------------------------------------ */
    const progress = document.createElement("div");
    progress.className = "scroll-progress";
    progress.setAttribute("aria-hidden", "true");
    document.body.appendChild(progress);

    const actualizarProgreso = () => {
        const doc = document.documentElement;
        const maximo = doc.scrollHeight - doc.clientHeight;
        const porcentaje = maximo > 0 ? Math.min((doc.scrollTop / maximo) * 100, 100) : 0;
        progress.style.width = porcentaje + "%";
    };

    window.addEventListener("scroll", actualizarProgreso, { passive: true });
    window.addEventListener("resize", actualizarProgreso, { passive: true });
    actualizarProgreso();

    /* ------------------------------------------------------------------
       Barrido luminoso de entrada (no retrasa la navegación).
       ------------------------------------------------------------------ */
    if (!reduceMotion) {
        const wipe = document.createElement("div");
        wipe.className = "page-wipe";
        wipe.setAttribute("aria-hidden", "true");
        document.body.appendChild(wipe);
        window.requestAnimationFrame(() => wipe.classList.add("is-active"));
        window.setTimeout(() => wipe.remove(), 950);
    }

    /* ------------------------------------------------------------------
       Escalonado: cada grupo anima sus elementos con un pequeño retardo.
       ------------------------------------------------------------------ */
    const asignarIndice = (elementos, tope = 10) => {
        elementos.forEach((elemento, indice) => {
            elemento.style.setProperty("--motion-index", String(Math.min(indice, tope)));
        });
    };

    document.querySelectorAll(".reveal").forEach((elemento) => {
        const hermanos = Array.from(elemento.parentElement?.children || [])
            .filter((hermano) => hermano.classList.contains("reveal"));
        asignarIndice(hermanos, 8);
    });

    document.querySelectorAll(".table tbody").forEach((tbody) => {
        asignarIndice(Array.from(tbody.children), 10);
    });

    document.querySelectorAll(".tariff-list, .donut-legend, .contact-social").forEach((grupo) => {
        asignarIndice(Array.from(grupo.children), 9);
    });

    const gruposEscalonados = [
        ".sidebar .nav",
        ".topbar-actions",
        ".hero-copy",
        ".hero-actions",
        ".login-metrics",
        ".demo-credentials",
        ".landing-nav__actions",
        ".landing-menu",
        ".landing-footer__bottom",
        ".stat-card__top",
        ".form-actions",
        ".card-header",
        ".panel-head"
    ];

    gruposEscalonados.forEach((selector) => {
        document.querySelectorAll(selector).forEach((grupo) => {
            asignarIndice(Array.from(grupo.children), 9);
        });
    });

    document.querySelectorAll(".landing-footer").forEach((footer) => {
        asignarIndice(
            Array.from(footer.querySelectorAll("a:not(.landing-brand), .landing-footer__bottom > *")),
            10
        );
    });

    document.querySelectorAll(".step-card").forEach((tarjeta, indice) => {
        tarjeta.style.setProperty("--motion-index", String(indice));
    });

    /* ------------------------------------------------------------------
       Aura que sigue al puntero (solo dispositivos con mouse real).
       ------------------------------------------------------------------ */
    if (!reduceMotion && window.matchMedia("(hover: hover) and (pointer: fine)").matches) {
        const aura = document.createElement("div");
        aura.className = "cursor-aura";
        aura.setAttribute("aria-hidden", "true");
        document.body.appendChild(aura);

        window.addEventListener("pointermove", (evento) => {
            aura.style.setProperty("--mx", evento.clientX + "px");
            aura.style.setProperty("--my", evento.clientY + "px");
            document.body.classList.add("has-pointer");
        }, { passive: true });

        window.addEventListener("blur", () => document.body.classList.remove("has-pointer"));
        document.addEventListener("mouseleave", () => document.body.classList.remove("has-pointer"));
    }

    /* ------------------------------------------------------------------
       Brillo que sigue al cursor dentro de los botones principales.
       ------------------------------------------------------------------ */
    if (!reduceMotion) {
        document.querySelectorAll(".btn-neon, .btn-primary, .landing-btn--primary").forEach((boton) => {
            boton.addEventListener("pointermove", (evento) => {
                const rect = boton.getBoundingClientRect();
                const x = ((evento.clientX - rect.left) / rect.width) * 100;
                const y = ((evento.clientY - rect.top) / rect.height) * 100;
                boton.style.setProperty("--pointer-x", x.toFixed(1) + "%");
                boton.style.setProperty("--pointer-y", y.toFixed(1) + "%");
            }, { passive: true });
        });
    }

    /* ------------------------------------------------------------------
       Ripple al pulsar botones y credenciales de demostración.
       ------------------------------------------------------------------ */
    if (!reduceMotion) {
        document.addEventListener("pointerdown", (evento) => {
            const objetivo = evento.target.closest(
                ".btn, .landing-btn, .demo-credential, .btn-logout"
            );
            if (!objetivo) {
                return;
            }
            const rect = objetivo.getBoundingClientRect();
            const ripple = document.createElement("span");
            ripple.className = "motion-ripple";
            ripple.setAttribute("aria-hidden", "true");
            const tamano = Math.max(rect.width, rect.height) * 1.6;
            ripple.style.setProperty("--ripple-size", tamano + "px");
            ripple.style.left = (evento.clientX - rect.left) + "px";
            ripple.style.top = (evento.clientY - rect.top) + "px";
            objetivo.appendChild(ripple);
            ripple.addEventListener("animationend", () => ripple.remove(), { once: true });
        }, { passive: true });
    }

    /* ------------------------------------------------------------------
       Inclinación 3D sutil de tarjetas al pasar el cursor.
       ------------------------------------------------------------------ */
    if (!reduceMotion && window.matchMedia("(hover: hover) and (pointer: fine)").matches) {
        document.querySelectorAll(".glass-card, .stat-card").forEach((tarjeta) => {
            tarjeta.addEventListener("pointermove", (evento) => {
                const rect = tarjeta.getBoundingClientRect();
                const rx = ((evento.clientY - rect.top) / rect.height - 0.5) * -8;
                const ry = ((evento.clientX - rect.left) / rect.width - 0.5) * 8;
                tarjeta.style.setProperty("--rx", rx.toFixed(2) + "deg");
                tarjeta.style.setProperty("--ry", ry.toFixed(2) + "deg");
                tarjeta.classList.add("is-tilting");
            }, { passive: true });

            tarjeta.addEventListener("pointerleave", () => {
                tarjeta.style.setProperty("--rx", "0deg");
                tarjeta.style.setProperty("--ry", "0deg");
                tarjeta.classList.remove("is-tilting");
            }, { passive: true });
        });
    }

    /* ------------------------------------------------------------------
       Paralaje muy sutil del hero de la Landing.
       ------------------------------------------------------------------ */
    const hero = document.querySelector(".hero__inner");
    if (hero && !reduceMotion) {
        const aplicarParalaje = () => {
            const desplazamiento = window.scrollY;
            if (desplazamiento > window.innerHeight * 1.3) {
                return;
            }
            hero.style.transform = "translate3d(0, " + Math.min(desplazamiento * 0.06, 42) + "px, 0)";
        };
        window.addEventListener("scroll", aplicarParalaje, { passive: true });
        aplicarParalaje();
    }

    /* ------------------------------------------------------------------
       Paralaje de la galería sin interferir con el zoom de hover.
       ------------------------------------------------------------------ */
    const imagenesGaleria = Array.from(document.querySelectorAll(".gallery-card img"));
    if (imagenesGaleria.length && !reduceMotion) {
        const aplicarGaleria = () => {
            const centro = window.innerHeight / 2;
            imagenesGaleria.forEach((imagen) => {
                const rect = imagen.getBoundingClientRect();
                if (rect.bottom < 0 || rect.top > window.innerHeight) {
                    return;
                }
                const offset = ((rect.top + rect.height / 2 - centro) / centro) * -10;
                imagen.style.translate = "0 " + Math.max(-12, Math.min(12, offset)).toFixed(1) + "px";
            });
        };
        window.addEventListener("scroll", aplicarGaleria, { passive: true });
        aplicarGaleria();
    }

    /* ------------------------------------------------------------------
       Latido del reloj en vivo del panel.
       ------------------------------------------------------------------ */
    const reloj = document.querySelector("[data-live-clock]");
    if (reloj && !reduceMotion) {
        window.setInterval(() => {
            reloj.classList.remove("tick");
            void reloj.offsetWidth;
            reloj.classList.add("tick");
        }, 1000);
    }
})();
