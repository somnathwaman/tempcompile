// =====================================================
// Hingoli Connect - Super app - UI & Cart Components
// =====================================================

const FALLBACK_IMG = 'https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/assets/home/hero_bazaar.png';
const GUEST_CART_KEY = 'hc_guest_cart_v1';

const components = {
    esc(str) {
        if (str === null || str === undefined) return '';
        return String(str)
            .replace(/&/g, '&amp;')
            .replace(/</g, '&lt;')
            .replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;');
    },

    formatPrice(price) {
        if (price === null || price === undefined || isNaN(Number(price))) return '0';
        return new Intl.NumberFormat('en-IN').format(Math.round(Number(price)));
    },

    getGuestCart() {
        try {
            const arr = JSON.parse(localStorage.getItem(GUEST_CART_KEY) || '[]');
            return Array.isArray(arr) ? arr : [];
        } catch {
            return [];
        }
    },

    saveGuestCart(items) {
        localStorage.setItem(GUEST_CART_KEY, JSON.stringify(items || []));
    },

    getCartQuantityMap() {
        const map = {};
        this.getGuestCart().forEach(i => {
            map[Number(i.product_id)] = Number(i.quantity || 0);
        });
        return map;
    },

    listingCard(listing) {
        const rating = listing.avg_rating > 0 ? `
            <div class="listing-rating">
                <span>★</span>
                <span>${parseFloat(listing.avg_rating).toFixed(1)}</span>
            </div>
        ` : '';

        const verifiedBadge = (listing.is_verified == 1 || listing.is_verified === true)
            ? `<span class="hc-verified-dot" title="Verified">✓</span>`
            : '';

        const price = listing.price ? `<div class="listing-price">₹${this.formatPrice(listing.price)}</div>` : '';

        return `
            <article class="listing-card" onclick="app.viewListing(${listing.listing_id})">
                <img 
                    src="${this.esc(listing.main_image_url || FALLBACK_IMG)}" 
                    alt="${this.esc(listing.title)}"
                    class="listing-image"
                    loading="lazy"
                    onerror="this.src='${FALLBACK_IMG}'"
                >
                <div class="listing-content">
                    <span class="listing-category">${this.esc(listing.category_name || listing.listing_type)}</span>
                    <h3 class="listing-title">${this.esc(listing.title)} ${verifiedBadge}</h3>
                    <div class="listing-location">
                        <span>📍</span>
                        <span>${this.esc(listing.city || 'Hingoli')}</span>
                    </div>
                    <div class="listing-meta">
                        ${rating}
                        ${price}
                    </div>
                </div>
            </article>
        `;
    },

    bazaarDealCard(product, qty = 0, horizontal = true) {
        const pid = Number(product.product_id);
        const priceNum = Number(product.price || 0);
        const discNum = Number(product.discounted_price || 0);
        const hasDiscount = discNum > 0 && discNum < priceNum;
        const sellPrice = hasDiscount ? discNum : priceNum;
        const pct = hasDiscount ? Math.round(((priceNum - discNum) / priceNum) * 100) : 0;

        // Encode minimal JSON payload safely for + Add
        const payload = this.esc(JSON.stringify({
            product_id: pid,
            product_name: product.product_name || 'Product',
            price: sellPrice,
            mrp: priceNum,
            image_url: product.image_url || FALLBACK_IMG,
            category_name: product.category_name_mr || product.category_name || 'Bazaar',
            business_name: product.business_name || 'Hingoli Bazaar'
        }));

        const stepperHtml = qty > 0 ? `
            <div class="hc-qty-stepper" onclick="event.stopPropagation()">
                <button type="button" onclick="app.updateBazaarQty(${pid}, -1)">−</button>
                <span>${qty}</span>
                <button type="button" onclick="app.updateBazaarQty(${pid}, 1)">+</button>
            </div>
        ` : `
            <button type="button" class="hc-add-btn" onclick="event.stopPropagation(); app.addToBazaarCart('${payload}')">+ Add</button>
        `;

        return `
            <article class="hc-bz-card ${horizontal ? 'is-row' : ''}" onclick="app.viewProduct(${pid})">
                <div class="hc-bz-thumb">
                    ${pct > 0 ? `<span class="hc-deal-badge">${pct}% सूट</span>` : ''}
                    <img src="${this.esc(product.image_url || FALLBACK_IMG)}" alt="${this.esc(product.product_name)}" loading="lazy" onerror="this.src='${FALLBACK_IMG}'">
                </div>
                <div class="hc-bz-body">
                    <div class="hc-bz-cat">${this.esc(product.category_name_mr || product.category_name || 'Bazaar')}</div>
                    <h4 class="hc-bz-title">${this.esc(product.product_name)}</h4>
                    <div class="hc-bz-foot">
                        <div class="hc-bz-prices">
                            <span class="hc-bz-sell">₹${this.formatPrice(sellPrice)}</span>
                            ${hasDiscount ? `<span class="hc-bz-mrp">₹${this.formatPrice(priceNum)}</span>` : ''}
                        </div>
                        ${stepperHtml}
                    </div>
                </div>
            </article>
        `;
    },

    productCard(product) {
        const qtyMap = this.getCartQuantityMap();
        return this.bazaarDealCard(product, qtyMap[Number(product.product_id)] || 0, false);
    },

    listingCardSkeleton() {
        return `
            <div class="listing-card">
                <div class="skeleton skeleton-image"></div>
                <div class="listing-content">
                    <div class="skeleton skeleton-text" style="width: 40%"></div>
                    <div class="skeleton skeleton-text"></div>
                    <div class="skeleton skeleton-text-sm"></div>
                </div>
            </div>
        `;
    },

    emptyState(message, icon = '📭') {
        return `
            <div class="empty-state" style="text-align: center; padding: 2.5rem; color: var(--gray-500); grid-column: 1 / -1;">
                <div style="font-size: 2.5rem; margin-bottom: 0.75rem;">${icon}</div>
                <p>${this.esc(message)}</p>
            </div>
        `;
    },

    errorState(message) {
        return `
            <div class="error-state" style="text-align: center; padding: 2.5rem; color: var(--error); grid-column: 1 / -1;">
                <div style="font-size: 2.5rem; margin-bottom: 0.75rem;">❌</div>
                <p>${this.esc(message)}</p>
                <button class="btn btn-outline mt-4" onclick="location.reload()">Try Again</button>
            </div>
        `;
    }
};

window.components = components;
