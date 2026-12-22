/* Hingoli Connect — Unified Navigation & Footer Injector
 * Guarantees ONE identical header, mobile drawer, and footer across every page.
 */
(function () {
  const TRACK_APP_URL = 'https://hingoliconnect.in/r/google-seo';

  const NAV_ITEMS = [
    { href: '/', label: 'Home', match: (p) => p === '/' || p === '/index.html' },
    { href: '/explore', label: 'Directory', match: (p) => p.startsWith('/explore') || p.startsWith('/hingoli/') || p.startsWith('/business/') || p.startsWith('/service/') || p.startsWith('/job/') || p.startsWith('/listings') || p.startsWith('/directory') },
    { href: '/hingoli-auto-bike-cab-booking', label: 'Auto & Cab', match: (p) => p.startsWith('/hingoli-auto-bike-cab-booking') || p === '/auto' },
    { href: '/hingoli-live-rates', label: 'Live Rates', match: (p) => p.startsWith('/hingoli-live-rates') },
    { href: '/hingoli-xerox-print-delivery', label: 'Xerox & Print', match: (p) => p.startsWith('/hingoli-xerox-print-delivery') },
    { href: '/about.html', label: 'About', match: (p) => p.startsWith('/about') },
    { href: '/contact.html', label: 'Contact', match: (p) => p.startsWith('/contact') }
  ];

  function buildNavLinks(path) {
    return NAV_ITEMS.map((item) => {
      const active = item.match(path) ? ' is-active' : '';
      return `<a href="${item.href}" class="${active.trim()}">${item.label}</a>`;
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

  function wireDrawer(backdrop) {
    const open = () => backdrop.classList.add('open');
    const close = () => backdrop.classList.remove('open');
    document.querySelectorAll('[data-hcs-open]').forEach((b) => b.addEventListener('click', open));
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

    // Remove duplicate legacy mobile menu drawers on static pages
    const legacyMobile = document.getElementById('mobileMenu');
    if (legacyMobile) legacyMobile.remove();

    // Ensure unified header (upgrade existing legacy <header class="header"> or wire existing .hcs-header)
    let header = document.querySelector('header.hcs-header');
    if (!header) {
      const legacyHeader = document.querySelector('header.header');
      if (legacyHeader) {
        header = document.createElement('header');
        header.className = 'hcs-header';
        header.innerHTML = buildHeaderHtml(path);
        legacyHeader.replaceWith(header);
      }
    } else if (!header.querySelector('[data-hcs-open]')) {
      header.innerHTML = buildHeaderHtml(path);
    }

    // Ensure unified footer (upgrade legacy footer or skip if already .hcs-footer)
    let footer = document.querySelector('footer.hcs-footer');
    if (!footer) {
      const legacyFooter = document.querySelector('footer');
      if (legacyFooter) {
        footer = document.createElement('footer');
        footer.className = 'hcs-footer';
        footer.innerHTML = buildFooterHtml();
        legacyFooter.replaceWith(footer);
      }
    }

    // Ensure unified mobile drawer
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
