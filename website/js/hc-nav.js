/* Hingoli Connect — Unified Navigation & Footer Runtime Helper
 * Single canonical menu shared by ALL static, app, legal, and SEO pages.
 * Highlights the active nav link, wires the shared mobile drawer, and replaces
 * any stray legacy header/footer if encountered.
 */
(function () {
  const TRACK_APP_URL = 'https://hingoliconnect.in/r/google-seo';

  const NAV_ITEMS = [
    { href: '/', label: 'Home', match: (p) => p === '/' || p === '/index.html' },
    { href: '/explore', label: 'Directory', match: (p) => p.startsWith('/explore') || p.startsWith('/hingoli/') || p.startsWith('/business/') || p.startsWith('/service/') || p.startsWith('/job/') || p.startsWith('/listings') || p.startsWith('/directory') || p.startsWith('/listing') },
    { href: '/hingoli-auto-bike-cab-booking', label: 'Auto & Cab', match: (p) => p.startsWith('/hingoli-auto-bike-cab-booking') || p === '/auto' },
    { href: '/hingoli-live-rates', label: 'Live Rates', match: (p) => p.startsWith('/hingoli-live-rates') },
    { href: '/hingoli-xerox-print-delivery', label: 'Xerox & Print', match: (p) => p.startsWith('/hingoli-xerox-print-delivery') },
    { href: '/about.html', label: 'About', match: (p) => p.startsWith('/about') },
    { href: '/contact.html', label: 'Contact', match: (p) => p.startsWith('/contact') }
  ];

  function buildNavLinks(path) {
    return NAV_ITEMS.map((item) => {
      const cls = item.match(path) ? ' class="is-active"' : '';
      return `<a href="${item.href}"${cls}>${item.label}</a>`;
    }).join('');
  }

  function buildHeaderHtml(path) {
    return `
      <div class="hcs-header-inner">
        <a href="/" class="hcs-brand">
          <img src="/images/logo.png" alt="Hingoli Connect">
          <div class="hcs-brand-text">
            <strong>Hingoli Connect</strong>
            <span>हिंगोली कनेक्ट • Super App</span>
          </div>
        </a>
        <nav class="hcs-nav" aria-label="Main Navigation">${buildNavLinks(path)}</nav>
        <div class="hcs-actions">
          <a href="${TRACK_APP_URL}" class="hcs-btn-app" rel="nofollow sponsored">Get App</a>
          <button type="button" class="hcs-burger" data-hcs-open aria-label="Open menu">☰</button>
        </div>
      </div>`;
  }

  function buildDrawerHtml(path) {
    return `
      <div class="hcs-drawer" role="dialog" aria-label="Menu">
        <div class="hcs-drawer-head">
          <strong>Hingoli Connect</strong>
          <button type="button" class="hcs-drawer-close" data-hcs-close aria-label="Close menu">✕</button>
        </div>
        <div class="hcs-drawer-links">
          ${buildNavLinks(path)}
          <div class="hcs-drawer-sep"></div>
          <a href="/cart.html">Shopping Cart</a>
          <a href="/login.html">Login / Account</a>
          <a href="/privacy-policy">Privacy Policy</a>
          <a href="/terms-of-service">Terms of Service</a>
        </div>
        <div class="hcs-drawer-foot">
          <a href="${TRACK_APP_URL}" class="hcs-btn-app" style="justify-content:center;padding:12px;" rel="nofollow sponsored">Download Free on Play Store →</a>
        </div>
      </div>`;
  }

  function buildFooterHtml() {
    return `
      <div class="hcs-footer-inner">
        <div class="hcs-footer-brand">
          <a href="/" class="hcs-brand">
            <img src="/images/logo.png" alt="Hingoli Connect">
            <div class="hcs-brand-text">
              <strong>Hingoli Connect</strong>
              <span>हिंगोली कनेक्ट • Hingoli, MH</span>
            </div>
          </a>
          <p>Hingoli's local super app for verified businesses, home services, bike/auto/cab rides, bazaar shopping, jobs, real estate, xerox delivery &amp; daily mandi rates.</p>
          <a href="${TRACK_APP_URL}" class="hcs-btn-app" rel="nofollow sponsored">Download on Play Store →</a>
        </div>
        <div>
          <h4>Explore Hingoli</h4>
          <ul>
            <li><a href="/explore">All Categories &amp; Directory</a></li>
            <li><a href="/hingoli-auto-bike-cab-booking">Auto, Bike &amp; Cab Fares</a></li>
            <li><a href="/hingoli-live-rates">Today Mandi &amp; Gold Rates</a></li>
            <li><a href="/hingoli-xerox-print-delivery">Xerox &amp; Print Delivery</a></li>
          </ul>
        </div>
        <div>
          <h4>Company</h4>
          <ul>
            <li><a href="/">Home</a></li>
            <li><a href="/about.html">About Us</a></li>
            <li><a href="/contact.html">Contact Support</a></li>
            <li><a href="/sitemap.xml">Sitemap</a></li>
          </ul>
        </div>
        <div>
          <h4>Legal &amp; Help</h4>
          <ul>
            <li><a href="/privacy-policy">Privacy Policy</a></li>
            <li><a href="/terms-of-service">Terms of Service</a></li>
            <li><a href="/refund-policy">Refund Policy</a></li>
            <li><a href="/shipping-policy.html">Shipping Policy</a></li>
            <li><a href="/delete-account">Account Deletion</a></li>
          </ul>
        </div>
      </div>
      <div class="hcs-footer-bottom">
        <span>© 2026 Hingoli Connect (hingoliconnect.in). All rights reserved.</span>
        <span>Hingoli, Maharashtra 431513 • support@hingoliconnect.in</span>
      </div>`;
  }

  function highlightActive(container, path) {
    if (!container) return;
    container.querySelectorAll('a').forEach((a) => {
      const href = a.getAttribute('href') || '';
      const item = NAV_ITEMS.find((n) => n.href === href);
      if (item && item.match(path)) {
        a.classList.add('is-active');
      } else if (item) {
        a.classList.remove('is-active');
      }
    });
  }

  function wireDrawer(backdrop) {
    const open = () => backdrop.classList.add('open');
    const close = () => backdrop.classList.remove('open');
    document.querySelectorAll('[data-hcs-open]').forEach((b) => {
      if (b.dataset.hcsBound) return;
      b.dataset.hcsBound = '1';
      b.addEventListener('click', open);
    });
    backdrop.querySelectorAll('[data-hcs-close]').forEach((b) => b.addEventListener('click', close));
    backdrop.addEventListener('click', (e) => { if (e.target === backdrop) close(); });
    document.addEventListener('keydown', (e) => { if (e.key === 'Escape') close(); });
    window.hcsToggleMenu = (force) => {
      if (force === true) open();
      else if (force === false) close();
      else backdrop.classList.toggle('open');
    };
  }

  function init() {
    const path = window.location.pathname || '/';
    document.body.classList.add('hcs-upgraded');

    // Remove any legacy duplicate mobile drawers
    document.querySelectorAll('#mobileMenu, #hcMobileDrawer').forEach((el) => el.remove());

    // Enforce unified header (never leave a legacy header or mismatched action bar)
    let header = document.querySelector('header.hcs-header[data-hc-unified="1"]');
    if (!header) {
      const oldHeader = document.querySelector('header.hcs-header, header.header, header.hc-topbar');
      header = document.createElement('header');
      header.className = 'hcs-header';
      header.setAttribute('data-hc-unified', '1');
      header.innerHTML = buildHeaderHtml(path);
      if (oldHeader) {
        oldHeader.replaceWith(header);
      } else {
        document.body.insertBefore(header, document.body.firstChild);
      }
    }
    highlightActive(header.querySelector('.hcs-nav'), path);

    // Enforce unified footer
    let footer = document.querySelector('footer.hcs-footer[data-hc-unified="1"]');
    if (!footer) {
      const oldFooter = document.querySelector('footer');
      footer = document.createElement('footer');
      footer.className = 'hcs-footer';
      footer.setAttribute('data-hc-unified', '1');
      footer.innerHTML = buildFooterHtml();
      if (oldFooter) {
        oldFooter.replaceWith(footer);
      } else {
        document.body.appendChild(footer);
      }
    }

    // Unified slide-in mobile drawer
    let backdrop = document.getElementById('hcsDrawerBackdrop');
    if (!backdrop) {
      backdrop = document.createElement('div');
      backdrop.id = 'hcsDrawerBackdrop';
      backdrop.className = 'hcs-drawer-backdrop';
      backdrop.innerHTML = buildDrawerHtml(path);
      document.body.appendChild(backdrop);
    }
    wireDrawer(backdrop);
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', init);
  } else {
    init();
  }
})();
