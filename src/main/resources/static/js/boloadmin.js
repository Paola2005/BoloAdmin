(() => {
    "use strict";

    const body = document.body;
    const sidebar = document.getElementById("appSidebar");
    const backdrop = document.querySelector("[data-sidebar-backdrop]");
    const openButton = document.querySelector("[data-sidebar-toggle]");
    const closeButtons = document.querySelectorAll("[data-sidebar-close]");

    const setSidebar = (open) => {
        if (!sidebar) {
            return;
        }
        sidebar.classList.toggle("is-open", open);
        backdrop?.classList.toggle("is-open", open);
        body.classList.toggle("sidebar-open", open);
        openButton?.setAttribute("aria-expanded", String(open));
    };

    openButton?.addEventListener("click", () => setSidebar(true));
    closeButtons.forEach((button) => button.addEventListener("click", () => setSidebar(false)));
    backdrop?.addEventListener("click", () => setSidebar(false));
    document.addEventListener("keydown", (event) => {
        if (event.key === "Escape") {
            setSidebar(false);
        }
    });

    const currentPath = (window.location.pathname.replace(/\/+$/, "") || "/");
    document.querySelectorAll("[data-nav]").forEach((link) => {
        const target = link.dataset.nav;
        const isDashboard = target === "/dashboard";
        const active = isDashboard
            ? currentPath === "/dashboard" || currentPath === "/"
            : currentPath === target || currentPath.startsWith(`${target}/`);

        link.classList.toggle("active", active);
        if (active) {
            link.setAttribute("aria-current", "page");
        }
    });

    const prefersReducedMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches;

    const animateCounter = (element) => {
        const target = Number(element.dataset.counter || 0);
        if (!Number.isFinite(target) || prefersReducedMotion) {
            element.textContent = String(target);
            return;
        }

        const duration = 850;
        const startedAt = performance.now();
        const step = (now) => {
            const progress = Math.min((now - startedAt) / duration, 1);
            const eased = 1 - Math.pow(1 - progress, 3);
            element.textContent = String(Math.round(target * eased));
            if (progress < 1) {
                window.requestAnimationFrame(step);
            }
        };
        window.requestAnimationFrame(step);
    };

    const counters = document.querySelectorAll("[data-counter]");
    if ("IntersectionObserver" in window) {
        const observer = new IntersectionObserver((entries, currentObserver) => {
            entries.forEach((entry) => {
                if (entry.isIntersecting) {
                    animateCounter(entry.target);
                    currentObserver.unobserve(entry.target);
                }
            });
        }, { threshold: 0.35 });
        counters.forEach((counter) => observer.observe(counter));
    } else {
        counters.forEach(animateCounter);
    }

    if (!prefersReducedMotion && "IntersectionObserver" in window) {
        const revealObserver = new IntersectionObserver((entries, currentObserver) => {
            entries.forEach((entry) => {
                if (entry.isIntersecting) {
                    entry.target.classList.add("is-visible");
                    currentObserver.unobserve(entry.target);
                }
            });
        }, { threshold: 0.08 });

        document.querySelectorAll(".reveal").forEach((element) => {
            element.classList.add("reveal-ready");
            revealObserver.observe(element);
        });
    }

    const clock = document.querySelector("[data-live-clock]");
    if (clock) {
        const formatter = new Intl.DateTimeFormat("es-CO", {
            hour: "2-digit",
            minute: "2-digit",
            second: "2-digit",
            hour12: false
        });
        const updateClock = () => {
            clock.textContent = formatter.format(new Date());
        };
        updateClock();
        window.setInterval(updateClock, 1000);
    }
})();
