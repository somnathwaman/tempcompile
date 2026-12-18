// =====================================================
// Hingoli Connect Marketplace - UI Components
// =====================================================

const FALLBACK_IMG = 'https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/assets/home/hero_bazaar.png';

const components = {
    esc(str) {
        if (str === null || str === undefined) return '';
        return String(str)
            .replace(/&/g, '&amp;')
            .replace(/</g, '&lt;')
            .replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;');
    },

    // Listing Card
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

        const price = listing.price ? `
            <div class="listing-price">₹${this.formatPrice(listing.price)}</div>
        ` : '';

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

    // Category Card
    categoryCard(category, onClick) {
        const icons = {
            'services': '🔧',
            'selling': '🛒',
            'business': '🏪',
            'jobs': '💼'
        };

        const icon = icons[category.listing_type] || '📦';

        return `
            <div class="category-card" onclick="${onClick}">
                <div class="category-icon">${icon}</div>
                <h3 class="category-title">${category.name}</h3>
                <p class="category-count">${category.listing_count || 0} listings</p>
            </div>
        `;
    },

    // Main Category Card (for homepage)
    mainCategoryCard(type, title, description, icon) {
        return `
            <div class="category-card" onclick="app.goToListings('${type}')">
                <div class="category-icon">${icon}</div>
                <h3 class="category-title">${title}</h3>
                <p class="category-count">${description}</p>
            </div>
        `;
    },

    // Skeleton Loader for listing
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

    // Banner Slide
    bannerSlide(banner) {
        return `
            <div class="banner-slide">
                <img src="${banner.image_url}" alt="${banner.title || 'Banner'}" loading="lazy">
            </div>
        `;
    },

    // Format price
    formatPrice(price) {
        if (!price) return '';
        return new Intl.NumberFormat('en-IN').format(price);
    },

    // Empty state
    emptyState(message, icon = '📭') {
        return `
            <div class="empty-state" style="text-align: center; padding: 3rem; color: var(--gray-500);">
                <div style="font-size: 3rem; margin-bottom: 1rem;">${icon}</div>
                <p>${message}</p>
            </div>
        `;
    },

    // Error state
    errorState(message) {
        return `
            <div class="error-state" style="text-align: center; padding: 3rem; color: var(--error);">
                <div style="font-size: 3rem; margin-bottom: 1rem;">❌</div>
                <p>${message}</p>
                <button class="btn btn-outline mt-4" onclick="location.reload()">Try Again</button>
            </div>
        `;
    },

    // Product Card (for Hingoli Bazaar Online Shopping)
    productCard(product) {
        const priceNum = Number(product.price || 0);
        const discNum = Number(product.discounted_price || 0);
        const hasDiscount = discNum > 0 && discNum < priceNum;
        const displayPrice = hasDiscount ? discNum : priceNum;
        const pctOff = hasDiscount ? Math.round(((priceNum - discNum) / priceNum) * 100) : 0;

        const discountRibbon = pctOff > 0
            ? `<span class="hc-deal-badge">${pctOff}% OFF</span>`
            : '';

        const priceHtml = hasDiscount ? `
            <div class="listing-price">
                <span style="color: #059669; font-weight: 800;">₹${this.formatPrice(displayPrice)}</span>
                <span style="text-decoration: line-through; color: var(--gray-400); font-size: 0.75rem; margin-left: 6px;">₹${this.formatPrice(priceNum)}</span>
            </div>
        ` : `<div class="listing-price" style="font-weight: 800; color: #EA580C;">₹${this.formatPrice(displayPrice)}</div>`;

        return `
            <article class="listing-card hc-product-card" onclick="app.viewProduct(${product.product_id})">
                <div class="hc-product-thumb-wrap">
                    ${discountRibbon}
                    <img 
                        src="${this.esc(product.image_url || FALLBACK_IMG)}" 
                        alt="${this.esc(product.product_name)}"
                        class="listing-image hc-product-img"
                        loading="lazy"
                        onerror="this.src='${FALLBACK_IMG}'"
                    >
                </div>
                <div class="listing-content">
                    <span class="listing-category">${this.esc(product.category_name_mr || product.category_name || 'Bazaar')}</span>
                    <h3 class="listing-title">${this.esc(product.product_name)}</h3>
                    <div class="listing-location">
                        <span>🛍️</span>
                        <span>${this.esc(product.business_name || product.city || 'Hingoli Bazaar')}</span>
                    </div>
                    <div class="listing-meta">
                        ${priceHtml}
                    </div>
                </div>
            </article>
        `;
    }
};

// Export for use
window.components = components;
