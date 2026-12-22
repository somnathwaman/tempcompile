<?php
/**
 * Admin Catalog Management API (Categories & Listings)
 *
 * Protected by X-Admin-Key (or Authorization: Bearer <key>) matched via hash_equals()
 * against 'admin_api_key' stored outside web root in /var/www/hingoliconnect/secrets.php.
 *
 * Routes:
 *   GET    /api/v1/admin/categories[?type=services|business|selling|jobs]
 *   POST   /api/v1/admin/categories
 *   PUT    /api/v1/admin/categories/{id}
 *   DELETE /api/v1/admin/categories/{id}[?hard=1]
 *
 *   GET    /api/v1/admin/listings[?type=services&category_id=&status=]
 *   POST   /api/v1/admin/listings
 *   PUT    /api/v1/admin/listings/{id}
 *   DELETE /api/v1/admin/listings/{id}[?hard=1]
 */

function hc_require_admin_key(): void {
    $secretsPath = '/var/www/hingoliconnect/secrets.php';
    if (!is_readable($secretsPath)) {
        errorResponse('Admin API not configured', 503);
    }
    $secrets = require $secretsPath;
    $expected = is_array($secrets) ? trim((string)($secrets['admin_api_key'] ?? '')) : '';
    if ($expected === '') {
        errorResponse('Admin API key not configured in secrets.php', 503);
    }

    $provided = trim((string)($_SERVER['HTTP_X_ADMIN_KEY'] ?? ''));
    if ($provided === '') {
        $authHeader = (string)($_SERVER['HTTP_AUTHORIZATION'] ?? $_SERVER['REDIRECT_HTTP_AUTHORIZATION'] ?? '');
        if (stripos($authHeader, 'Bearer ') === 0) {
            $provided = trim(substr($authHeader, 7));
        }
    }

    if ($provided === '' || !hash_equals($expected, $provided)) {
        errorResponse('Unauthorized admin request', 401);
    }
}

function hc_slugify_admin(string $name): string {
    $slug = strtolower(trim($name));
    $slug = preg_replace('/[^a-z0-9]+/', '-', $slug) ?? '';
    $slug = trim($slug, '-');
    return $slug !== '' ? substr($slug, 0, 85) : 'cat-' . bin2hex(random_bytes(3));
}

function hc_save_admin_image(string $base64Input, string $folder): ?string {
    $allowedFolders = ['categories', 'listings'];
    if (!in_array($folder, $allowedFolders, true)) {
        return null;
    }

    $raw = trim($base64Input);
    if ($raw === '') {
        return null;
    }
    if (preg_match('#^data:image/[a-zA-Z0-9.+-]+;base64,#', $raw)) {
        $raw = substr($raw, strpos($raw, ',') + 1);
    }
    $bytes = base64_decode($raw, true);
    if ($bytes === false || strlen($bytes) === 0) {
        errorResponse('Invalid base64 image data', 400);
    }
    if (strlen($bytes) > 2 * 1024 * 1024) {
        errorResponse('Image exceeds 2 MB limit', 400);
    }

    $ext = null;
    if (substr($bytes, 0, 3) === "\xFF\xD8\xFF") {
        $ext = 'jpg';
    } elseif (substr($bytes, 0, 8) === "\x89PNG\r\n\x1A\n") {
        $ext = 'png';
    } elseif (substr($bytes, 0, 4) === 'RIFF' && substr($bytes, 8, 4) === 'WEBP') {
        $ext = 'webp';
    }
    if ($ext === null) {
        errorResponse('Only JPEG, PNG, or WEBP images are allowed', 400);
    }

    $dir = '/var/www/hingoliconnect/uploads/' . $folder;
    if (!is_dir($dir) && !@mkdir($dir, 0755, true)) {
        errorResponse('Upload directory unavailable', 500);
    }
    $filename = $folder . '_' . date('Ymd_His') . '_' . bin2hex(random_bytes(4)) . '.' . $ext;
    if (file_put_contents($dir . '/' . $filename, $bytes) === false) {
        errorResponse('Failed to save uploaded image', 500);
    }

    return 'https://hingoliconnect.in/uploads/' . $folder . '/' . $filename;
}

function hc_unique_category_slug(PDO $db, string $baseSlug, ?int $excludeId = null): string {
    $slug = $baseSlug;
    $suffix = 1;
    while (true) {
        if ($excludeId !== null) {
            $stmt = $db->prepare('SELECT 1 FROM categories WHERE slug = ? AND category_id != ? LIMIT 1');
            $stmt->execute([$slug, $excludeId]);
        } else {
            $stmt = $db->prepare('SELECT 1 FROM categories WHERE slug = ? LIMIT 1');
            $stmt->execute([$slug]);
        }
        if (!$stmt->fetchColumn()) {
            return $slug;
        }
        $suffix++;
        $slug = substr($baseSlug, 0, 80) . '-' . $suffix;
    }
}

function handleAdminCatalog(string $method, array $segments): void {
    hc_require_admin_key();

    $resource = $segments[0] ?? '';
    $idSeg = $segments[1] ?? null;

    switch ($resource) {
        case 'categories':
            hc_admin_categories($method, $idSeg);
            break;
        case 'shop-categories':
            hc_admin_shop_categories($method, $idSeg);
            break;
        case 'listings':
            hc_admin_listings($method, $idSeg);
            break;
        case 'config':
            hc_admin_config($method, $idSeg);
            break;
        case 'landmarks':
            hc_admin_landmarks($method, $idSeg);
            break;
        case 'transport-catalog':
            hc_admin_transport_catalog($method, $idSeg);
            break;
        case 'notifications':
            hc_admin_notifications($method, $idSeg);
            break;
        case 'reorder':
            hc_admin_reorder($method, $idSeg);
            break;
        case 'pending-edits':
            hc_admin_pending_edits($method, $idSeg, $segments[2] ?? null);
            break;
        default:
            errorResponse('Admin endpoint not found', 404);
    }
}

function hc_admin_categories(string $method, ?string $idSeg): void {
    $db = getDB();
    $allowedTypes = ['services', 'selling', 'business', 'jobs'];

    if ($method === 'GET' && $idSeg === null) {
        $type = getQueryParam('type');
        $sql = "SELECT category_id, parent_id, name, name_mr, slug, listing_type, depth, path,
                       icon_url, image_url, description, sort_order, is_active, listing_count, updated_at
                FROM categories";
        $params = [];
        if ($type !== null && in_array($type, $allowedTypes, true)) {
            $sql .= " WHERE listing_type = ?";
            $params[] = $type;
        }
        $sql .= " ORDER BY listing_type, COALESCE(parent_id, 0), sort_order, category_id";
        $stmt = $db->prepare($sql);
        $stmt->execute($params);
        successResponse($stmt->fetchAll(PDO::FETCH_ASSOC));
        return;
    }

    if ($method === 'POST' && $idSeg === null) {
        $body = getJsonBody();
        $name = trim((string)($body['name'] ?? ''));
        $nameMr = trim((string)($body['name_mr'] ?? ''));
        $listingType = trim((string)($body['listing_type'] ?? 'services'));
        $parentId = isset($body['parent_id']) && $body['parent_id'] !== '' && $body['parent_id'] !== null
            ? (int)$body['parent_id']
            : null;
        $sortOrder = isset($body['sort_order']) ? (int)$body['sort_order'] : 99;
        $isActive = array_key_exists('is_active', $body) ? ((int)!empty($body['is_active'])) : 1;
        $iconUrl = isset($body['icon_url']) ? trim((string)$body['icon_url']) : null;
        $description = isset($body['description']) ? trim((string)$body['description']) : null;
        $imageUrl = isset($body['image_url']) ? trim((string)$body['image_url']) : null;

        if ($name === '') {
            errorResponse('Category name is required', 400);
        }
        if (!in_array($listingType, $allowedTypes, true)) {
            errorResponse('Invalid listing_type', 400);
        }
        if (!empty($body['image_base64'])) {
            $imageUrl = hc_save_admin_image((string)$body['image_base64'], 'categories');
        }

        $depth = 0;
        $parentPath = '';
        if ($parentId !== null) {
            $pStmt = $db->prepare('SELECT category_id, depth, path, listing_type FROM categories WHERE category_id = ? LIMIT 1');
            $pStmt->execute([$parentId]);
            $parent = $pStmt->fetch(PDO::FETCH_ASSOC);
            if (!$parent) {
                errorResponse('Parent category not found', 404);
            }
            $depth = ((int)$parent['depth']) + 1;
            $parentPath = (string)($parent['path'] ?: $parent['category_id']);
            $listingType = (string)$parent['listing_type'];
        }

        $rawSlug = trim((string)($body['slug'] ?? ''));
        $slug = hc_unique_category_slug($db, hc_slugify_admin($rawSlug !== '' ? $rawSlug : $name));

        $stmt = $db->prepare("
            INSERT INTO categories (parent_id, name, name_mr, slug, listing_type, depth, icon_url, image_url, description, sort_order, is_active)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        ");
        $stmt->execute([
            $parentId,
            $name,
            $nameMr !== '' ? $nameMr : $name,
            $slug,
            $listingType,
            $depth,
            $iconUrl !== '' ? $iconUrl : null,
            $imageUrl !== '' ? $imageUrl : null,
            $description !== '' ? $description : null,
            $sortOrder,
            $isActive,
        ]);
        $newId = (int)$db->lastInsertId();
        $path = $parentPath !== '' ? ($parentPath . '/' . $newId) : (string)$newId;
        $db->prepare('UPDATE categories SET path = ? WHERE category_id = ?')->execute([$path, $newId]);

        $fetch = $db->prepare('SELECT * FROM categories WHERE category_id = ? LIMIT 1');
        $fetch->execute([$newId]);
        successResponse($fetch->fetch(PDO::FETCH_ASSOC), 'Category created', 201);
        return;
    }

    if ($method === 'PUT' && $idSeg !== null && ctype_digit($idSeg)) {
        $catId = (int)$idSeg;
        $curStmt = $db->prepare('SELECT * FROM categories WHERE category_id = ? LIMIT 1');
        $curStmt->execute([$catId]);
        $existing = $curStmt->fetch(PDO::FETCH_ASSOC);
        if (!$existing) {
            errorResponse('Category not found', 404);
        }

        $body = getJsonBody();
        $fields = [];
        $params = [];

        foreach (['name', 'name_mr', 'icon_url', 'image_url', 'description'] as $col) {
            if (array_key_exists($col, $body)) {
                $val = trim((string)($body[$col] ?? ''));
                $fields[] = "$col = ?";
                $params[] = $val !== '' ? $val : null;
            }
        }
        if (!empty($body['image_base64'])) {
            $savedUrl = hc_save_admin_image((string)$body['image_base64'], 'categories');
            $fields = array_values(array_filter($fields, fn($f) => strpos($f, 'image_url =') !== 0));
            $fields[] = 'image_url = ?';
            $params[] = $savedUrl;
        }
        if (array_key_exists('slug', $body) && trim((string)$body['slug']) !== '') {
            $slug = hc_unique_category_slug($db, hc_slugify_admin((string)$body['slug']), $catId);
            $fields[] = 'slug = ?';
            $params[] = $slug;
        }
        if (array_key_exists('sort_order', $body)) {
            $fields[] = 'sort_order = ?';
            $params[] = (int)$body['sort_order'];
        }
        if (array_key_exists('is_active', $body)) {
            $fields[] = 'is_active = ?';
            $params[] = !empty($body['is_active']) ? 1 : 0;
        }
        if (array_key_exists('parent_id', $body)) {
            $newParentId = ($body['parent_id'] === null || $body['parent_id'] === '') ? null : (int)$body['parent_id'];
            if ($newParentId === $catId) {
                errorResponse('Category cannot be its own parent', 400);
            }
            $newDepth = 0;
            $newPath = (string)$catId;
            if ($newParentId !== null) {
                $pStmt = $db->prepare('SELECT depth, path FROM categories WHERE category_id = ? LIMIT 1');
                $pStmt->execute([$newParentId]);
                $parentRow = $pStmt->fetch(PDO::FETCH_ASSOC);
                if (!$parentRow) {
                    errorResponse('Parent category not found', 404);
                }
                $newDepth = ((int)$parentRow['depth']) + 1;
                $parentPath = (string)($parentRow['path'] ?: $newParentId);
                $newPath = $parentPath . '/' . $catId;
            }
            $fields[] = 'parent_id = ?';
            $params[] = $newParentId;
            $fields[] = 'depth = ?';
            $params[] = $newDepth;
            $fields[] = 'path = ?';
            $params[] = $newPath;
        }

        if (empty($fields)) {
            errorResponse('No fields provided to update', 400);
        }

        $params[] = $catId;
        $db->prepare('UPDATE categories SET ' . implode(', ', $fields) . ' WHERE category_id = ?')->execute($params);

        $fetch = $db->prepare('SELECT * FROM categories WHERE category_id = ? LIMIT 1');
        $fetch->execute([$catId]);
        successResponse($fetch->fetch(PDO::FETCH_ASSOC), 'Category updated');
        return;
    }

    if ($method === 'DELETE' && $idSeg !== null && ctype_digit($idSeg)) {
        $catId = (int)$idSeg;
        $hard = getQueryParam('hard') === '1';
        if ($hard) {
            $cStmt = $db->prepare('SELECT COUNT(*) FROM categories WHERE parent_id = ?');
            $cStmt->execute([$catId]);
            $lStmt = $db->prepare('SELECT COUNT(*) FROM listings WHERE category_id = ? OR subcategory_id = ?');
            $lStmt->execute([$catId, $catId]);
            if ((int)$cStmt->fetchColumn() > 0 || (int)$lStmt->fetchColumn() > 0) {
                errorResponse('Cannot hard-delete category referenced by subcategories or listings; omit ?hard=1 to deactivate.', 409);
            }
            $db->prepare('DELETE FROM categories WHERE category_id = ?')->execute([$catId]);
            successResponse(['category_id' => $catId, 'deleted' => true], 'Category deleted');
        } else {
            $db->prepare('UPDATE categories SET is_active = 0 WHERE category_id = ?')->execute([$catId]);
            successResponse(['category_id' => $catId, 'is_active' => 0], 'Category deactivated');
        }
        return;
    }

    errorResponse('Method or route not allowed', 405);
}



function hc_admin_listings(string $method, ?string $idSeg): void {
    $db = getDB();
    $allowedTypes = ['services', 'business', 'jobs'];
    $allowedStatuses = ['draft', 'pending', 'active', 'inactive', 'sold', 'expired', 'deleted', 'rejected'];

    if ($method === 'GET' && $idSeg === null) {
        $conds = [];
        $params = [];
        $type = getQueryParam('type');
        $catId = getQueryParam('category_id');
        $status = getQueryParam('status');

        if ($type !== null && in_array($type, $allowedTypes, true)) {
            $conds[] = 'l.listing_type = ?';
            $params[] = $type;
        }
        if ($catId !== null && ctype_digit((string)$catId)) {
            $conds[] = '(l.category_id = ? OR l.subcategory_id = ?)';
            $params[] = (int)$catId;
            $params[] = (int)$catId;
        }
        if ($status !== null && in_array($status, $allowedStatuses, true)) {
            $conds[] = 'l.status = ?';
            $params[] = $status;
        }

        $sql = "SELECT l.listing_id, l.listing_type, l.title, l.category_id, l.subcategory_id,
                       c.name AS category_name, sc.name AS subcategory_name,
                       l.location, l.city, l.main_image_url, l.status, l.is_verified, l.user_id, l.created_at
                FROM listings l
                LEFT JOIN categories c ON l.category_id = c.category_id
                LEFT JOIN categories sc ON l.subcategory_id = sc.category_id";
        if (!empty($conds)) {
            $sql .= ' WHERE ' . implode(' AND ', $conds);
        }
        $sql .= ' ORDER BY l.listing_id DESC LIMIT 100';

        $stmt = $db->prepare($sql);
        $stmt->execute($params);
        successResponse($stmt->fetchAll(PDO::FETCH_ASSOC));
        return;
    }

    if ($method === 'POST' && $idSeg === null) {
        $body = getJsonBody();
        $title = trim((string)($body['title'] ?? ''));
        $listingType = trim((string)($body['listing_type'] ?? 'services'));
        $categoryId = (int)($body['category_id'] ?? 0);
        $subcategoryId = isset($body['subcategory_id']) && $body['subcategory_id'] !== '' ? (int)$body['subcategory_id'] : null;
        $userId = isset($body['user_id']) && (int)$body['user_id'] > 0 ? (int)$body['user_id'] : hingoli_actor_user_id();
        $city = trim((string)($body['city'] ?? 'Hingoli'));
        $state = trim((string)($body['state'] ?? 'Maharashtra'));
        $location = trim((string)($body['location'] ?? 'Hingoli'));
        $description = trim((string)($body['description'] ?? ''));
        $status = trim((string)($body['status'] ?? 'active'));
        $isVerified = array_key_exists('is_verified', $body) ? ((int)!empty($body['is_verified'])) : 1;
        $imageUrl = isset($body['main_image_url']) ? trim((string)$body['main_image_url']) : null;

        if ($title === '' || $categoryId <= 0) {
            errorResponse('title and category_id are required', 400);
        }
        if (!in_array($listingType, $allowedTypes, true)) {
            errorResponse('Invalid listing_type', 400);
        }
        if (!in_array($status, $allowedStatuses, true)) {
            $status = 'active';
        }
        if (!empty($body['image_base64'])) {
            $imageUrl = hc_save_admin_image((string)$body['image_base64'], 'listings');
        }

        // If caller passed a subcategory as category_id, auto-resolve its parent
        $catRowStmt = $db->prepare('SELECT category_id, parent_id FROM categories WHERE category_id = ? LIMIT 1');
        $catRowStmt->execute([$categoryId]);
        $catRow = $catRowStmt->fetch(PDO::FETCH_ASSOC);
        if (!$catRow) {
            errorResponse('category_id not found', 404);
        }
        if ($catRow['parent_id'] !== null && $subcategoryId === null) {
            $subcategoryId = $categoryId;
            $categoryId = (int)$catRow['parent_id'];
        }

        $db->beginTransaction();
        try {
            $ins = $db->prepare("
                INSERT INTO listings (
                    listing_type, title, description, category_id, subcategory_id,
                    location, city, state, main_image_url, user_id, status, is_verified,
                    latitude, longitude
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            ");
            $ins->execute([
                $listingType,
                $title,
                $description !== '' ? $description : null,
                $categoryId,
                $subcategoryId,
                $location,
                $city,
                $state,
                $imageUrl !== '' ? $imageUrl : null,
                $userId,
                $status,
                $isVerified,
                isset($body['latitude']) ? (float)$body['latitude'] : null,
                isset($body['longitude']) ? (float)$body['longitude'] : null,
            ]);
            $newId = (int)$db->lastInsertId();

            if ($listingType === 'services') {
                $db->prepare("
                    INSERT INTO services_listings (listing_id, hourly_rate, availability)
                    VALUES (?, ?, ?)
                ")->execute([
                    $newId,
                    isset($body['hourly_rate']) ? (float)$body['hourly_rate'] : 0.0,
                    trim((string)($body['availability'] ?? '9 AM - 9 PM')),
                ]);
            } elseif ($listingType === 'business') {
                $db->prepare("
                    INSERT INTO business_listings (listing_id, business_name, business_phone)
                    VALUES (?, ?, ?)
                ")->execute([
                    $newId,
                    $title,
                    trim((string)($body['phone'] ?? '')),
                ]);
            }

            if ($status === 'active') {
                $db->prepare('UPDATE categories SET listing_count = listing_count + 1 WHERE category_id IN (?, ?)')
                    ->execute([$categoryId, $subcategoryId ?? 0]);
            }

            $db->commit();
            successResponse(['listing_id' => $newId, 'category_id' => $categoryId, 'subcategory_id' => $subcategoryId, 'status' => $status, 'main_image_url' => $imageUrl], 'Listing created', 201);
        } catch (Throwable $e) {
            $db->rollBack();
            throw $e;
        }
        return;
    }

    if ($method === 'PUT' && $idSeg !== null && ctype_digit($idSeg)) {
        $lid = (int)$idSeg;
        $body = getJsonBody();
        $fields = [];
        $params = [];

        foreach (['title', 'description', 'location', 'city', 'state', 'main_image_url'] as $col) {
            if (array_key_exists($col, $body)) {
                $fields[] = "$col = ?";
                $params[] = trim((string)($body[$col] ?? ''));
            }
        }
        if (!empty($body['image_base64'])) {
            $savedUrl = hc_save_admin_image((string)$body['image_base64'], 'listings');
            $fields[] = 'main_image_url = ?';
            $params[] = $savedUrl;
        }
        if (array_key_exists('category_id', $body) && (int)$body['category_id'] > 0) {
            $fields[] = 'category_id = ?';
            $params[] = (int)$body['category_id'];
        }
        if (array_key_exists('subcategory_id', $body)) {
            $fields[] = 'subcategory_id = ?';
            $params[] = ($body['subcategory_id'] === null || $body['subcategory_id'] === '') ? null : (int)$body['subcategory_id'];
        }
        if (array_key_exists('status', $body) && in_array((string)$body['status'], $allowedStatuses, true)) {
            $fields[] = 'status = ?';
            $params[] = (string)$body['status'];
        }
        if (array_key_exists('is_verified', $body)) {
            $fields[] = 'is_verified = ?';
            $params[] = !empty($body['is_verified']) ? 1 : 0;
        }

        if (empty($fields)) {
            errorResponse('No fields provided to update', 400);
        }
        $params[] = $lid;
        $db->prepare('UPDATE listings SET ' . implode(', ', $fields) . ' WHERE listing_id = ?')->execute($params);
        successResponse(['listing_id' => $lid], 'Listing updated');
        return;
    }

    if ($method === 'DELETE' && $idSeg !== null && ctype_digit($idSeg)) {
        $lid = (int)$idSeg;
        $db->prepare("UPDATE listings SET status = 'deleted' WHERE listing_id = ?")->execute([$lid]);
        successResponse(['listing_id' => $lid, 'status' => 'deleted'], 'Listing deleted');
        return;
    }

    errorResponse('Method or route not allowed', 405);
}


function hc_admin_config(string $method, ?string $keySeg): void {
    $db = getDB();
    if ($method === 'GET' && $keySeg === null) {
        $rows = $db->query('SELECT config_key, config_value, description, updated_at FROM app_config ORDER BY config_key')->fetchAll(PDO::FETCH_ASSOC);
        successResponse($rows);
        return;
    }
    if (($method === 'PUT' || $method === 'POST') && $keySeg === null) {
        $body = getJsonBody();
        $updates = isset($body['configs']) && is_array($body['configs']) ? $body['configs'] : $body;
        $stmt = $db->prepare('INSERT INTO app_config (config_key, config_value) VALUES (?, ?) ON DUPLICATE KEY UPDATE config_value = VALUES(config_value)');
        $changed = 0;
        foreach ($updates as $k => $v) {
            $key = preg_replace('/[^a-zA-Z0-9_]/', '', (string)$k) ?? '';
            if ($key === '') continue;
            $val = (is_array($v) || is_object($v)) ? json_encode($v, JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES) : (string)$v;
            $stmt->execute([$key, $val]);
            $changed++;
        }
        if (function_exists('apcu_delete')) {
            apcu_delete('hc_app_config_map_v1');
        }
        successResponse(['updated' => $changed], 'Config updated');
        return;
    }
    errorResponse('Method or route not allowed', 405);
}


function hc_admin_landmarks(string $method, ?string $idSeg): void {
    $db = getDB();
    if ($method === 'GET' && $idSeg === null) {
        successResponse(hc_get_landmarks($db, false));
        return;
    }
    if ($method === 'POST' && $idSeg === null) {
        $b = getJsonBody();
        $nameEn = trim((string)($b['name_en'] ?? ''));
        $nameMr = trim((string)($b['name_mr'] ?? $nameEn));
        $lat = (float)($b['latitude'] ?? 0);
        $lng = (float)($b['longitude'] ?? 0);
        if ($nameEn === '' || $lat == 0.0 || $lng == 0.0) {
            errorResponse('name_en, latitude, longitude are required', 400);
        }
        $type = in_array((string)($b['landmark_type'] ?? 'other'), ['chowk','transit','hospital','market','road','colony','office','midc','other'], true) ? (string)$b['landmark_type'] : 'other';
        $stmt = $db->prepare('INSERT INTO map_landmarks (name_en, name_mr, landmark_type, latitude, longitude, is_popular, sort_order, is_active) VALUES (?, ?, ?, ?, ?, ?, ?, ?)');
        $stmt->execute([$nameEn, $nameMr, $type, $lat, $lng, array_key_exists('is_popular', $b) ? (int)!empty($b['is_popular']) : 1, (int)($b['sort_order'] ?? 99), array_key_exists('is_active', $b) ? (int)!empty($b['is_active']) : 1]);
        successResponse(['id' => (int)$db->lastInsertId()], 'Landmark created', 201);
        return;
    }
    if ($method === 'PUT' && $idSeg !== null && ctype_digit($idSeg)) {
        $id = (int)$idSeg;
        $b = getJsonBody();
        $fields = [];
        $params = [];
        foreach (['name_en', 'name_mr', 'landmark_type'] as $col) {
            if (array_key_exists($col, $b)) { $fields[] = "$col = ?"; $params[] = trim((string)$b[$col]); }
        }
        foreach (['latitude', 'longitude'] as $col) {
            if (array_key_exists($col, $b)) { $fields[] = "$col = ?"; $params[] = (float)$b[$col]; }
        }
        foreach (['sort_order'] as $col) {
            if (array_key_exists($col, $b)) { $fields[] = "$col = ?"; $params[] = (int)$b[$col]; }
        }
        foreach (['is_popular', 'is_active'] as $col) {
            if (array_key_exists($col, $b)) { $fields[] = "$col = ?"; $params[] = !empty($b[$col]) ? 1 : 0; }
        }
        if (empty($fields)) errorResponse('No fields provided', 400);
        $params[] = $id;
        $db->prepare('UPDATE map_landmarks SET ' . implode(', ', $fields) . ' WHERE id = ?')->execute($params);
        successResponse(['id' => $id], 'Landmark updated');
        return;
    }
    if ($method === 'DELETE' && $idSeg !== null && ctype_digit($idSeg)) {
        $db->prepare('UPDATE map_landmarks SET is_active = 0 WHERE id = ?')->execute([(int)$idSeg]);
        successResponse(['id' => (int)$idSeg, 'is_active' => 0], 'Landmark deactivated');
        return;
    }
    errorResponse('Method or route not allowed', 405);
}


function hc_admin_transport_catalog(string $method, ?string $idSeg): void {
    $db = getDB();
    if ($method === 'GET' && $idSeg === null) {
        successResponse(hc_get_transport_catalog($db, null, false));
        return;
    }
    if ($method === 'POST' && $idSeg === null) {
        $b = getJsonBody();
        $code = trim((string)($b['code'] ?? ''));
        $nameEn = trim((string)($b['name_en'] ?? ''));
        $nameMr = trim((string)($b['name_mr'] ?? $nameEn));
        if ($code === '' || $nameEn === '') errorResponse('code and name_en are required', 400);
        $type = in_array((string)($b['catalog_type'] ?? 'tempo'), ['tempo', 'travel'], true) ? (string)$b['catalog_type'] : 'tempo';
        $stmt = $db->prepare('INSERT INTO transport_catalog (code, catalog_type, name_mr, name_en, subtitle_mr, subtitle_en, flat_price_label, ac_rate_per_km, non_ac_rate_per_km, min_km, image_url, sort_order, is_active) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)');
        $stmt->execute([
            $code, $type, $nameMr, $nameEn,
            $b['subtitle_mr'] ?? null, $b['subtitle_en'] ?? null, $b['flat_price_label'] ?? null,
            isset($b['ac_rate_per_km']) ? (float)$b['ac_rate_per_km'] : null,
            isset($b['non_ac_rate_per_km']) ? (float)$b['non_ac_rate_per_km'] : null,
            isset($b['min_km']) ? (int)$b['min_km'] : null,
            $b['image_url'] ?? null, (int)($b['sort_order'] ?? 99),
            array_key_exists('is_active', $b) ? (int)!empty($b['is_active']) : 1
        ]);
        successResponse(['id' => (int)$db->lastInsertId()], 'Transport item created', 201);
        return;
    }
    if ($method === 'PUT' && $idSeg !== null && ctype_digit($idSeg)) {
        $id = (int)$idSeg;
        $b = getJsonBody();
        $fields = [];
        $params = [];
        foreach (['code','catalog_type','name_mr','name_en','subtitle_mr','subtitle_en','flat_price_label','image_url'] as $col) {
            if (array_key_exists($col, $b)) { $fields[] = "$col = ?"; $params[] = $b[$col] !== null ? trim((string)$b[$col]) : null; }
        }
        foreach (['ac_rate_per_km','non_ac_rate_per_km'] as $col) {
            if (array_key_exists($col, $b)) { $fields[] = "$col = ?"; $params[] = $b[$col] !== null ? (float)$b[$col] : null; }
        }
        foreach (['min_km','sort_order'] as $col) {
            if (array_key_exists($col, $b)) { $fields[] = "$col = ?"; $params[] = $b[$col] !== null ? (int)$b[$col] : null; }
        }
        if (array_key_exists('is_active', $b)) { $fields[] = 'is_active = ?'; $params[] = !empty($b['is_active']) ? 1 : 0; }
        if (empty($fields)) errorResponse('No fields provided', 400);
        $params[] = $id;
        $db->prepare('UPDATE transport_catalog SET ' . implode(', ', $fields) . ' WHERE id = ?')->execute($params);
        successResponse(['id' => $id], 'Transport item updated');
        return;
    }
    if ($method === 'DELETE' && $idSeg !== null && ctype_digit($idSeg)) {
        $db->prepare('UPDATE transport_catalog SET is_active = 0 WHERE id = ?')->execute([(int)$idSeg]);
        successResponse(['id' => (int)$idSeg, 'is_active' => 0], 'Transport item deactivated');
        return;
    }
    errorResponse('Method or route not allowed', 405);
}


function hc_admin_shop_categories(string $method, ?string $idSeg): void {
    $db = getDB();
    if ($method === 'GET' && $idSeg === null) {
        $rows = $db->query('SELECT id, parent_id, level, name, name_mr, image_url, sort_order, is_active FROM shop_categories ORDER BY COALESCE(parent_id, 0), sort_order, id')->fetchAll(PDO::FETCH_ASSOC);
        successResponse($rows);
        return;
    }
    if ($method === 'POST' && $idSeg === null) {
        $b = getJsonBody();
        $name = trim((string)($b['name'] ?? ''));
        if ($name === '') errorResponse('name is required', 400);
        $imageUrl = isset($b['image_url']) ? trim((string)$b['image_url']) : null;
        if (!empty($b['image_base64'])) {
            $imageUrl = hc_save_admin_image((string)$b['image_base64'], 'categories');
        }
        $parentId = !empty($b['parent_id']) ? (int)$b['parent_id'] : null;
        $level = $parentId ? 2 : 1;
        $slug = hc_slugify_admin($name) . '-' . bin2hex(random_bytes(2));
        $db->prepare('INSERT INTO shop_categories (parent_id, level, name, name_mr, slug, image_url, sort_order, is_active) VALUES (?, ?, ?, ?, ?, ?, ?, ?)')
            ->execute([$parentId, $level, $name, trim((string)($b['name_mr'] ?? $name)), $slug, $imageUrl, (int)($b['sort_order'] ?? 99), array_key_exists('is_active', $b) ? (int)!empty($b['is_active']) : 1]);
        successResponse(['id' => (int)$db->lastInsertId(), 'image_url' => $imageUrl], 'Shop category created', 201);
        return;
    }
    if ($method === 'PUT' && $idSeg !== null && ctype_digit($idSeg)) {
        $id = (int)$idSeg;
        $b = getJsonBody();
        $fields = [];
        $params = [];
        foreach (['name', 'name_mr', 'image_url'] as $col) {
            if (array_key_exists($col, $b)) { $fields[] = "$col = ?"; $params[] = trim((string)$b[$col]); }
        }
        if (!empty($b['image_base64'])) {
            $fields[] = 'image_url = ?';
            $params[] = hc_save_admin_image((string)$b['image_base64'], 'categories');
        }
        if (array_key_exists('sort_order', $b)) { $fields[] = 'sort_order = ?'; $params[] = (int)$b['sort_order']; }
        if (array_key_exists('is_active', $b)) { $fields[] = 'is_active = ?'; $params[] = !empty($b['is_active']) ? 1 : 0; }
        if (empty($fields)) errorResponse('No fields provided', 400);
        $params[] = $id;
        $db->prepare('UPDATE shop_categories SET ' . implode(', ', $fields) . ' WHERE id = ?')->execute($params);
        successResponse(['id' => $id], 'Shop category updated');
        return;
    }
    if ($method === 'DELETE' && $idSeg !== null && ctype_digit($idSeg)) {
        $db->prepare('UPDATE shop_categories SET is_active = 0 WHERE id = ?')->execute([(int)$idSeg]);
        successResponse(['id' => (int)$idSeg, 'is_active' => 0], 'Shop category deactivated');
        return;
    }
    errorResponse('Method or route not allowed', 405);
}


function hc_admin_notifications(string $method, ?string $action): void {
    if ($method === 'POST' && $action === 'send-rich') {
        $body = getJsonBody();
        $audience = strtolower(trim((string)($body['audience'] ?? 'connect')));
        if (!in_array($audience, ['connect', 'partner', 'all'], true)) {
            errorResponse('audience must be connect, partner, or all', 400);
        }
        $payload = isset($body['notification']) && is_array($body['notification']) ? $body['notification'] : $body;
        if (!empty($body['dry_run'])) {
            successResponse([
                'dry_run' => true,
                'audience' => $audience,
                'fcm_data' => hc_build_rich_fcm_data($payload),
            ], 'Rich notification payload validated (dry run)');
            return;
        }
        $filters = [
            'tokens' => $body['tokens'] ?? null,
            'user_ids' => $body['user_ids'] ?? null,
            'partner_ids' => $body['partner_ids'] ?? null,
            'partner_role' => $body['partner_role'] ?? '',
        ];
        $result = hc_send_rich_notification(getDB(), $payload, $audience, $filters);
        if (!empty($result['error'])) {
            errorResponse($result['error'], 400);
        }
        successResponse($result, 'Rich notification dispatched');
        return;
    }
    errorResponse('Method or route not allowed', 405);
}

/**
 * Unified Admin Reorder API — instantly control display order & featured pinning
 * across EVERY section of Hingoli Connect & Partner apps with zero app rebuild.
 *
 *   GET /api/v1/admin/reorder?table=listings&listing_type=business&limit=50
 *   PUT /api/v1/admin/reorder
 *       Body: { "table": "listings", "items": [{ "id": 12, "sort_order": 1, "is_featured": true }] }
 */
function hc_admin_reorder(string $method, ?string $idSeg): void {
    $allowed = [
        'listings' => ['pk' => 'listing_id', 'label' => 'title', 'has_featured' => true, 'where' => "status = 'active'"],
        'real_estate_listings' => ['pk' => 'property_id', 'label' => 'title', 'has_featured' => true, 'where' => "status = 'active'"],
        'old_products' => ['pk' => 'product_id', 'label' => 'product_name', 'has_featured' => true, 'where' => "status = 'active'"],
        'shop_products' => ['pk' => 'product_id', 'label' => 'product_name', 'has_featured' => false, 'where' => "is_active = 1"],
        'categories' => ['pk' => 'category_id', 'label' => 'name', 'has_featured' => false, 'where' => "is_active = 1"],
        'old_categories' => ['pk' => 'id', 'label' => 'name', 'has_featured' => false, 'where' => "1=1"],
        'shop_categories' => ['pk' => 'id', 'label' => 'name', 'has_featured' => false, 'where' => "is_active = 1"],
        'banners' => ['pk' => 'banner_id', 'label' => 'title', 'has_featured' => false, 'where' => "is_active = 1"],
    ];

    $db = getDB();

    if ($method === 'GET') {
        $table = strtolower(trim((string)($_GET['table'] ?? 'listings')));
        if (!isset($allowed[$table])) {
            errorResponse('Invalid table. Allowed: ' . implode(', ', array_keys($allowed)), 400);
        }
        $meta = $allowed[$table];
        $limit = isset($_GET['limit']) ? max(1, min(300, (int)$_GET['limit'])) : 100;
        $where = $meta['where'];
        $params = [];
        if ($table === 'listings' && !empty($_GET['listing_type'])) {
            $lt = trim((string)$_GET['listing_type']);
            if (in_array($lt, ['services', 'business', 'jobs', 'selling'], true)) {
                $where .= ' AND listing_type = ?';
                $params[] = $lt;
            }
        }
        if ($table === 'real_estate_listings' && !empty($_GET['property_type'])) {
            $pt = trim((string)$_GET['property_type']);
            if (in_array($pt, ['plot', 'house', 'farm', 'shop'], true)) {
                $where .= ' AND property_type = ?';
                $params[] = $pt;
            }
        }
        $featCol = $meta['has_featured'] ? ', is_featured' : '';
        $orderSql = $meta['has_featured']
            ? "sort_order ASC, is_featured DESC, {$meta['pk']} DESC"
            : "sort_order ASC, {$meta['pk']} DESC";
        $sql = "SELECT {$meta['pk']} AS id, {$meta['label']} AS title, sort_order{$featCol}
                  FROM `{$table}`
                 WHERE {$where}
                 ORDER BY {$orderSql}
                 LIMIT {$limit}";
        $st = $db->prepare($sql);
        $st->execute($params);
        successResponse([
            'table' => $table,
            'count' => $st->rowCount(),
            'items' => $st->fetchAll(PDO::FETCH_ASSOC),
        ]);
        return;
    }

    if ($method === 'PUT' || $method === 'POST') {
        $body = getJsonBody();
        $table = strtolower(trim((string)($body['table'] ?? '')));
        if (!isset($allowed[$table])) {
            errorResponse('Invalid table. Allowed: ' . implode(', ', array_keys($allowed)), 400);
        }
        $items = $body['items'] ?? null;
        if (!is_array($items) || empty($items)) {
            errorResponse('items array is required', 400);
        }
        if (count($items) > 500) {
            errorResponse('Maximum 500 items per reorder request', 400);
        }
        $meta = $allowed[$table];
        $pk = $meta['pk'];
        $hasFeat = $meta['has_featured'];

        $db->beginTransaction();
        try {
            $updOrderOnly = $db->prepare("UPDATE `{$table}` SET sort_order = ? WHERE `{$pk}` = ?");
            $updWithFeat = $hasFeat
                ? $db->prepare("UPDATE `{$table}` SET sort_order = ?, is_featured = ? WHERE `{$pk}` = ?")
                : null;
            $updated = 0;
            foreach ($items as $idx => $entry) {
                if (!is_array($entry)) continue;
                $id = isset($entry['id']) ? (int)$entry['id'] : 0;
                if ($id <= 0) continue;
                $order = isset($entry['sort_order']) ? max(0, min(999999, (int)$entry['sort_order'])) : ($idx + 1);
                if ($hasFeat && array_key_exists('is_featured', $entry) && $updWithFeat) {
                    $feat = !empty($entry['is_featured']) ? 1 : 0;
                    $updWithFeat->execute([$order, $feat, $id]);
                } else {
                    $updOrderOnly->execute([$order, $id]);
                }
                $updated++;
            }
            $db->commit();
            successResponse([
                'table' => $table,
                'updated' => $updated,
            ], 'Display order updated successfully');
        } catch (Throwable $e) {
            if ($db->inTransaction()) $db->rollBack();
            errorResponse('Failed to update order: ' . $e->getMessage(), 500);
        }
        return;
    }

    errorResponse('Method or route not allowed', 405);
}

/**
 * Admin approval queue for Partner pending edits (`partner_pending_edits`).
 *
 *   GET  /api/v1/admin/pending-edits[?status=pending|approved|rejected]
 *   POST /api/v1/admin/pending-edits/{edit_id}/approve
 *   POST /api/v1/admin/pending-edits/{edit_id}/reject   { "review_note": "..." }
 */
function hc_admin_pending_edits(string $method, ?string $idSeg, ?string $action): void {
    $db = getDB();

    if ($method === 'GET' && $idSeg === null) {
        $status = trim((string)($_GET['status'] ?? 'pending'));
        $allowedSt = ['pending', 'approved', 'rejected', 'all'];
        if (!in_array($status, $allowedSt, true)) $status = 'pending';
        $sql = "SELECT e.*, p.name AS partner_name, p.phone AS partner_phone, p.role AS partner_role, p.linked_listing_id
                  FROM partner_pending_edits e
                  LEFT JOIN partner_profiles p ON p.partner_id = e.partner_id";
        $params = [];
        if ($status !== 'all') {
            $sql .= " WHERE e.status = ?";
            $params[] = $status;
        }
        $sql .= " ORDER BY e.edit_id DESC LIMIT 100";
        $st = $db->prepare($sql);
        $st->execute($params);
        $rows = $st->fetchAll(PDO::FETCH_ASSOC);
        successResponse(array_map(fn($r) => [
            'edit_id' => (int)$r['edit_id'],
            'partner_id' => (int)$r['partner_id'],
            'partner_name' => (string)($r['partner_name'] ?? ''),
            'partner_phone' => (string)($r['partner_phone'] ?? ''),
            'partner_role' => (string)($r['partner_role'] ?? ''),
            'entity_type' => (string)$r['entity_type'],
            'entity_id' => $r['entity_id'] !== null ? (int)$r['entity_id'] : null,
            'action' => (string)$r['action'],
            'payload' => json_decode((string)$r['payload_json'], true) ?: [],
            'status' => (string)$r['status'],
            'review_note' => $r['review_note'],
            'reviewed_at' => $r['reviewed_at'],
            'created_at' => $r['created_at'],
        ], $rows));
        return;
    }

    if ($method === 'POST' && $idSeg !== null && ctype_digit($idSeg) && $action === 'reject') {
        $editId = (int)$idSeg;
        $body = getJsonBody();
        $note = mb_substr(trim((string)($body['review_note'] ?? 'Rejected by admin')), 0, 255);
        $upd = $db->prepare("UPDATE partner_pending_edits SET status = 'rejected', review_note = ?, reviewed_at = NOW() WHERE edit_id = ? AND status = 'pending'");
        $upd->execute([$note, $editId]);
        if ($upd->rowCount() === 0) errorResponse('Pending edit not found or already reviewed', 404);
        successResponse(['edit_id' => $editId, 'status' => 'rejected'], 'Edit rejected');
        return;
    }

    if ($method === 'POST' && $idSeg !== null && ctype_digit($idSeg) && $action === 'approve') {
        $editId = (int)$idSeg;
        $body = getJsonBody();
        $note = mb_substr(trim((string)($body['review_note'] ?? 'Approved by admin')), 0, 255);

        $st = $db->prepare("
            SELECT e.*, p.user_id AS p_user_id, p.phone AS p_phone, p.linked_listing_id AS p_linked_listing_id, p.name AS p_name, p.address AS p_address
              FROM partner_pending_edits e
              LEFT JOIN partner_profiles p ON p.partner_id = e.partner_id
             WHERE e.edit_id = ? LIMIT 1
        ");
        $st->execute([$editId]);
        $edit = $st->fetch(PDO::FETCH_ASSOC);
        if (!$edit) errorResponse('Pending edit not found', 404);
        if ($edit['status'] !== 'pending') errorResponse('Edit already reviewed (' . $edit['status'] . ')', 409);

        $payload = json_decode((string)$edit['payload_json'], true) ?: [];
        $pid = (int)$edit['partner_id'];
        $eType = (string)$edit['entity_type'];
        $eAction = (string)$edit['action'];
        $eId = $edit['entity_id'] !== null ? (int)$edit['entity_id'] : null;
        $pUserId = !empty($edit['p_user_id']) ? (int)$edit['p_user_id'] : null;
        $linkedId = !empty($edit['p_linked_listing_id']) ? (int)$edit['p_linked_listing_id'] : null;

        $db->beginTransaction();
        try {
            $appliedId = $eId;

            if ($eType === 'listing' && $eAction === 'create') {
                $lType = in_array(($payload['listing_type'] ?? ''), ['services', 'business', 'jobs'], true)
                    ? $payload['listing_type'] : 'business';
                $title = trim((string)($payload['title'] ?? ''));
                if ($title === '') throw new RuntimeException('Listing title missing in payload');
                $catId = (int)($payload['category_id'] ?? ($lType === 'services' ? 120001 : ($lType === 'jobs' ? 130001 : 150088)));
                $subCatId = !empty($payload['subcategory_id']) ? (int)$payload['subcategory_id'] : null;
                $desc = trim((string)($payload['description'] ?? ''));
                $loc = trim((string)($payload['location'] ?? ($edit['p_address'] ?: 'Hingoli')));
                $city = trim((string)($payload['city'] ?? 'Hingoli'));
                $ownerUser = !empty($payload['user_id']) ? (int)$payload['user_id'] : $pUserId;

                $db->prepare("
                    INSERT INTO listings (listing_type, title, description, category_id, subcategory_id, location, city, state, user_id, partner_id, status, is_verified)
                    VALUES (?, ?, ?, ?, ?, ?, ?, 'Maharashtra', ?, ?, 'active', 1)
                ")->execute([$lType, $title, $desc, $catId, $subCatId, $loc, $city, $ownerUser, $pid]);
                $appliedId = (int)$db->lastInsertId();

                if ($lType === 'services') {
                    $db->prepare("INSERT INTO services_listings (listing_id, availability) VALUES (?, ?)")
                       ->execute([$appliedId, 'flexible']);
                } elseif ($lType === 'business') {
                    $db->prepare("INSERT INTO business_listings (listing_id, business_name, business_phone) VALUES (?, ?, ?)")
                       ->execute([$appliedId, $title, (string)($payload['phone'] ?? $edit['p_phone'] ?? '')]);
                } elseif ($lType === 'jobs') {
                    $db->prepare("
                        INSERT INTO job_listings (listing_id, job_title, employment_type, salary_min, salary_max, salary_period, experience_required_years, education_required, remote_option, vacancies)
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    ")->execute([
                        $appliedId,
                        $title,
                        in_array(($payload['employment_type'] ?? ''), ['full_time','part_time','contract','internship','freelance'], true) ? $payload['employment_type'] : 'full_time',
                        isset($payload['salary_min']) ? (float)$payload['salary_min'] : null,
                        isset($payload['salary_max']) ? (float)$payload['salary_max'] : null,
                        in_array(($payload['salary_period'] ?? ''), ['hourly','daily','weekly','monthly','yearly'], true) ? $payload['salary_period'] : 'monthly',
                        max(0, (int)($payload['experience_required_years'] ?? 0)),
                        $payload['education_required'] ?? null,
                        in_array(($payload['remote_option'] ?? ''), ['on_site','remote','hybrid'], true) ? $payload['remote_option'] : 'on_site',
                        max(1, (int)($payload['vacancies'] ?? 1)),
                    ]);
                }
                if (($lType === 'business' || $lType === 'services') && !$linkedId) {
                    $db->prepare("UPDATE partner_profiles SET linked_listing_id = ? WHERE partner_id = ? AND linked_listing_id IS NULL")
                       ->execute([$appliedId, $pid]);
                }
            } elseif ($eType === 'listing' && $eAction === 'update' && $eId) {
                $sets = [];
                $vals = [];
                foreach (['title', 'description', 'location', 'city'] as $col) {
                    if (array_key_exists($col, $payload)) {
                        $sets[] = "`$col` = ?";
                        $vals[] = trim((string)$payload[$col]);
                    }
                }
                if ($sets) {
                    $vals[] = $eId;
                    $db->prepare("UPDATE listings SET " . implode(', ', $sets) . " WHERE listing_id = ?")->execute($vals);
                }
            } elseif ($eType === 'product' && $eAction === 'create') {
                $targetListing = (int)($payload['listing_id'] ?? $linkedId ?? 0);
                if ($targetListing <= 0) throw new RuntimeException('Partner has no linked shop listing yet');
                $sellOnline = !empty($payload['sell_online']) ? 1 : 0;
                $db->prepare("
                    INSERT INTO shop_products (listing_id, product_name, description, shop_category_id, price, discounted_price, stock_qty, image_url, sell_online, `condition`, is_active)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 'new', 1)
                ")->execute([
                    $targetListing,
                    trim((string)($payload['product_name'] ?? 'Product')),
                    trim((string)($payload['description'] ?? 'Available in Hingoli')),
                    max(1, (int)($payload['shop_category_id'] ?? 1)),
                    (float)($payload['price'] ?? 0),
                    isset($payload['discounted_price']) && $payload['discounted_price'] !== null ? (float)$payload['discounted_price'] : null,
                    max(1, (int)($payload['stock_qty'] ?? 20)),
                    $payload['image_url'] ?? null,
                    $sellOnline,
                ]);
                $appliedId = (int)$db->lastInsertId();
            } elseif ($eType === 'product' && $eAction === 'update' && $eId) {
                $sets = [];
                $vals = [];
                foreach (['product_name', 'description', 'price', 'discounted_price', 'stock_qty', 'sell_online', 'image_url'] as $col) {
                    if (array_key_exists($col, $payload)) {
                        $sets[] = "`$col` = ?";
                        $vals[] = $payload[$col];
                    }
                }
                if ($sets) {
                    $vals[] = $eId;
                    $db->prepare("UPDATE shop_products SET " . implode(', ', $sets) . " WHERE product_id = ?")->execute($vals);
                }
            } elseif ($eType === 'fleet' && $eAction === 'create') {
                $db->prepare("
                    INSERT INTO partner_fleet_vehicles (partner_id, listing_id, vehicle_name, seats_or_capacity, is_tempo, non_ac_rate_per_km, ac_rate_per_km, min_km_per_day, flat_price_label, is_available, image_url)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 1, ?)
                ")->execute([
                    $pid,
                    !empty($payload['listing_id']) ? (int)$payload['listing_id'] : $linkedId,
                    trim((string)($payload['vehicle_name'] ?? 'Vehicle')),
                    trim((string)($payload['seats_or_capacity'] ?? '7 Seater')),
                    !empty($payload['is_tempo']) ? 1 : 0,
                    isset($payload['non_ac_rate_per_km']) && $payload['non_ac_rate_per_km'] !== null ? (int)$payload['non_ac_rate_per_km'] : null,
                    max(1, (int)($payload['ac_rate_per_km'] ?? 14)),
                    max(0, (int)($payload['min_km_per_day'] ?? 300)),
                    $payload['flat_price_label'] ?? null,
                    $payload['image_url'] ?? null,
                ]);
                $appliedId = (int)$db->lastInsertId();
            } elseif ($eType === 'fleet' && $eAction === 'update' && $eId) {
                $sets = [];
                $vals = [];
                foreach (['vehicle_name', 'seats_or_capacity', 'ac_rate_per_km', 'non_ac_rate_per_km', 'min_km_per_day', 'flat_price_label', 'is_available', 'image_url'] as $col) {
                    if (array_key_exists($col, $payload)) {
                        $sets[] = "`$col` = ?";
                        $vals[] = $payload[$col];
                    }
                }
                if ($sets) {
                    $vals[] = $eId;
                    $vals[] = $pid;
                    $db->prepare("UPDATE partner_fleet_vehicles SET " . implode(', ', $sets) . " WHERE vehicle_id = ? AND partner_id = ?")->execute($vals);
                }
            } elseif ($eType === 'rate_card' && $eAction === 'create') {
                $targetListing = (int)($payload['listing_id'] ?? $linkedId ?? 0);
                if ($targetListing <= 0) throw new RuntimeException('Partner has no linked service/business listing yet — approve the listing first.');
                $db->prepare("
                    INSERT INTO listing_price_list (listing_id, item_name, item_description, item_category, price, discounted_price, price_unit, duration_minutes, is_active)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, 1)
                ")->execute([
                    $targetListing,
                    trim((string)($payload['name'] ?? 'Service')),
                    trim((string)($payload['description'] ?? '')),
                    $payload['item_category'] ?? null,
                    (float)($payload['price'] ?? 0),
                    isset($payload['discounted_price']) && $payload['discounted_price'] !== null ? (float)$payload['discounted_price'] : null,
                    (string)($payload['price_unit'] ?? 'per_service'),
                    isset($payload['duration_minutes']) && $payload['duration_minutes'] !== null ? (int)$payload['duration_minutes'] : null,
                ]);
                $appliedId = (int)$db->lastInsertId();
            } elseif ($eType === 'rate_card' && $eAction === 'update' && $eId) {
                $db->prepare("
                    UPDATE listing_price_list
                       SET item_name = ?, item_description = ?, price = ?, discounted_price = ?, price_unit = ?
                     WHERE item_id = ?
                ")->execute([
                    trim((string)($payload['name'] ?? 'Service')),
                    trim((string)($payload['description'] ?? '')),
                    (float)($payload['price'] ?? 0),
                    isset($payload['discounted_price']) && $payload['discounted_price'] !== null ? (float)$payload['discounted_price'] : null,
                    (string)($payload['price_unit'] ?? 'per_service'),
                    $eId,
                ]);
            } elseif ($eType === 'rate_card' && $eAction === 'delete' && $eId) {
                $db->prepare("UPDATE listing_price_list SET is_active = 0 WHERE item_id = ?")->execute([$eId]);
            } else {
                throw new RuntimeException("Unsupported pending edit: {$eType}/{$eAction}");
            }

            $db->prepare("UPDATE partner_pending_edits SET status = 'approved', entity_id = ?, review_note = ?, reviewed_at = NOW() WHERE edit_id = ?")
               ->execute([$appliedId, $note, $editId]);
            $db->commit();
            successResponse([
                'edit_id' => $editId,
                'entity_type' => $eType,
                'action' => $eAction,
                'applied_id' => $appliedId,
                'status' => 'approved',
            ], 'Pending edit approved and published');
        } catch (Throwable $e) {
            if ($db->inTransaction()) $db->rollBack();
            errorResponse('Failed to approve pending edit: ' . $e->getMessage(), 400);
        }
        return;
    }

    errorResponse('Method or route not allowed', 405);
}
