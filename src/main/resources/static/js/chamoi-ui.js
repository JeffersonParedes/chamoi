(() => {
    const container = document.querySelector('.app-container');
    const toggle = document.querySelector('[data-sidebar-toggle]');
    const navigation = document.getElementById('primary-navigation');

    if (!container || !toggle || !navigation) return;

    document.querySelectorAll('.nav-link.active').forEach((link) => {
        link.setAttribute('aria-current', 'page');
    });

    document.querySelectorAll('.table-container').forEach((region, index) => {
        region.setAttribute('tabindex', '0');
        region.setAttribute('role', 'region');
        const heading = region.closest('.table-card')?.querySelector('h2, h3, h4');
        region.setAttribute('aria-label', heading?.textContent.trim() || `Tabla de datos ${index + 1}; desplazable horizontalmente`);
    });

    const closeMenu = () => {
        container.classList.remove('menu-open');
        toggle.setAttribute('aria-expanded', 'false');
        toggle.setAttribute('aria-label', 'Abrir menú de navegación');
    };

    toggle.addEventListener('click', () => {
        const isOpen = container.classList.toggle('menu-open');
        toggle.setAttribute('aria-expanded', String(isOpen));
        toggle.setAttribute('aria-label', isOpen ? 'Cerrar menú de navegación' : 'Abrir menú de navegación');
        if (isOpen) navigation.querySelector('a')?.focus();
    });

    navigation.addEventListener('click', (event) => {
        if (event.target.closest('a')) closeMenu();
    });

    document.addEventListener('click', (event) => {
        if (container.classList.contains('menu-open') &&
            !navigation.contains(event.target) &&
            !toggle.contains(event.target)) {
            closeMenu();
        }
    });

    document.addEventListener('keydown', (event) => {
        if (event.key === 'Escape' && container.classList.contains('menu-open')) {
            closeMenu();
            toggle.focus();
            return;
        }

        if (event.key === 'Tab' && container.classList.contains('menu-open') && window.matchMedia('(max-width: 768px)').matches) {
            const focusable = container.querySelectorAll('.app-sidebar a[href], .app-sidebar button:not([disabled])');
            const first = focusable[0];
            const last = focusable[focusable.length - 1];
            if (event.shiftKey && document.activeElement === first) {
                event.preventDefault();
                last?.focus();
            } else if (!event.shiftKey && document.activeElement === last) {
                event.preventDefault();
                first?.focus();
            }
        }
    });

    window.matchMedia('(min-width: 769px)').addEventListener('change', closeMenu);
})();
