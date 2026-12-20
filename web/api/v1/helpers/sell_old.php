<?php
/**
 * Hingoli Connect — Sell Old / Used Products Mini-App Endpoints
 * Reuses existing `old_products` & `old_categories` tables (28 active items + Partner sell_old owners).
 *
 * Routes:
 *   GET /api/v1/sell-old/home?limit=8
 *   GET /api/v1/sell-old/categories
 *   GET /api/v1/sell-old?q=&category_id=&page=1&per_page=20
 */

function hc_format_sell_old_row(array $r): array {
    $extra = [];
    if (!empty($r['additional_images'])) {
        $dec = json_decode((string)$r['additional_images'], true);
        if (is_array($dec)) $extra = array_values(array_filter(array_map('strval', $dec)));
    }
    $partnerId = isset($r['partner_id']) && $r['partner_id'] !== null ? (int)$r['partner_id'] : 0;
    $callMode = 'direct';
    if ($partnerId > 0 && ($r['partner_call_mode'] ?? 'direct') === 'inapp') {
        $callMode = 'inapp';
    } elseif (($r['owner_call_mode'] ?? 'direct') === 'inapp') {
        $callMode = 'inapp';
    }
    $ownerName = trim((string)($r['partner_name'] ?: $r['owner_name'] ?: 'Hingoli Seller'));
    $phone = trim((string)($r['partner_phone'] ?: $r['owner_phone'] ?: ''));
    $catName = trim((string)($r['old_cat_name'] ?: $r['cat_name'] ?: 'Used Item'));
    $catNameMr = trim((string)($r['old_cat_name_mr'] ?: $r['cat_name_mr'] ?: $catName));

    return [
        'product_id' => (int)$r['product_id'],
        'user_id' => isset($r['user_id']) && $r['user_id'] !== null ? (int)$r['user_id'] : null,
        'partner_id' => $partnerId > 0 ? $partnerId : null,
        'product_name' => (string)($r['product_name'] ?? ''),
        'description' => (string)($r['description'] ?? ''),
        'price' => (float)($r['price'] ?? 0),
        'original_price' => $r['original_price'] !== null ? (float)$r['original_price'] : null,
        'image_url' => !empty($r['image_url']) ? (string)$r['image_url'] : null,
        'additional_images' => $extra,
        'condition' => (string)($r['condition'] ?? 'good'),
        'age_months' => $r['age_months'] !== null ? (int)$r['age_months'] : null,
        'has_bill' => (int)($r['has_bill'] ?? 0) === 1,
        'has_warranty' => (int)($r['has_warranty'] ?? 0) === 1,
        'brand' => (string)($r['brand'] ?? ''),
        'city' => (string)($r['city'] ?? 'Hingoli'),
        'category_id' => isset($r['old_category_id']) && $r['old_category_id'] !== null ? (int)$r['old_category_id'] : (int)($r['category_id'] ?? 0),
        'category_name' => $catName,
        'category_name_mr' => $catNameMr,
        'owner_name' => $ownerName,
        'owner_avatar' => !empty($r['owner_avatar']) ? (string)$r['owner_avatar'] : null,
        'owner_phone' => ((int)($r['show_phone'] ?? 1) === 1 && $phone !== '') ? $phone : null,
        'call_mode' => $callMode,
        'is_verified' => ($partnerId > 0 && ($r['partner_kyc'] ?? '') === 'verified'),
        'status' => (string)($r['status'] ?? 'active'),
        'is_featured' => (int)($r['is_featured'] ?? 0) === 1,
        'sort_order' => (int)($r['sort_order'] ?? 999999),
        'view_count' => (int)($r['view_count'] ?? 0),
        'created_at' => $r['created_at'] ?? null,
    ];
}

function handleSellOldEndpoint(string $method, array $segments): void {
    if ($method !== 'GET') errorResponse('Method not allowed', 405);
    $sub = strtolower($segments[0] ?? '');
    $db = getDB();

    if ($sub === 'categories') {
        $rows = $db->query("
            SELECT oc.id AS category_id, oc.name, oc.name_mr, COUNT(op.product_id) AS cnt
            FROM old_categories oc
            LEFT JOIN old_products op ON op.old_category_id = oc.id AND op.status = 'active'
            WHERE oc.parent_id IS NULL OR oc.parent_id = 0
            GROUP BY oc.id, oc.name, oc.name_mr
            ORDER BY cnt DESC, oc.id ASC
        ")->fetchAll(PDO::FETCH_ASSOC);
        $total = (int)$db->query("SELECT COUNT(*) FROM old_products WHERE status = 'active'")->fetchColumn();
        successResponse([
            'total_items' => $total,
            'categories' => array_map(fn($r) => [
                'category_id' => (int)$r['category_id'],
                'name' => (string)$r['name'],
                'name_mr' => (string)($r['name_mr'] ?: $r['name']),
                'count' => (int)$r['cnt'],
            ], $rows),
        ]);
        return;
    }

    $selectBase = "
        SELECT op.*,
               u.username AS owner_name, u.phone AS owner_phone, u.avatar_url AS owner_avatar, u.call_mode AS owner_call_mode,
               pp.name AS partner_name, pp.phone AS partner_phone, pp.call_mode AS partner_call_mode, pp.kyc_status AS partner_kyc,
               oc.name AS old_cat_name, oc.name_mr AS old_cat_name_mr,
               c.name AS cat_name, c.name_mr AS cat_name_mr
        FROM old_products op
        LEFT JOIN users u ON u.user_id = op.user_id
        LEFT JOIN partner_profiles pp ON pp.partner_id = op.partner_id
        LEFT JOIN old_categories oc ON oc.id = op.old_category_id
        LEFT JOIN categories c ON c.category_id = op.category_id
    ";

    if ($sub === 'home') {
        $limit = isset($_GET['limit']) ? max(2, min(16, (int)$_GET['limit'])) : 8;
        $stmt = $db->prepare("
            $selectBase
            WHERE op.status = 'active'
            ORDER BY op.sort_order ASC, op.is_featured DESC, op.product_id DESC
            LIMIT ?
        ");
        $stmt->bindValue(1, $limit, PDO::PARAM_INT);
        $stmt->execute();
        successResponse(array_map('hc_format_sell_old_row', $stmt->fetchAll(PDO::FETCH_ASSOC)));
        return;
    }

    $q = trim((string)($_GET['q'] ?? ''));
    $catId = isset($_GET['category_id']) && is_numeric($_GET['category_id']) ? (int)$_GET['category_id'] : 0;
    $page = isset($_GET['page']) ? max(1, (int)$_GET['page']) : 1;
    $perPage = isset($_GET['per_page']) ? max(5, min(50, (int)$_GET['per_page'])) : 20;
    $offset = ($page - 1) * $perPage;

    $where = ["op.status = 'active'"];
    $params = [];
    if ($catId > 0) {
        $where[] = "(op.old_category_id = ? OR oc.parent_id = ?)";
        $params[] = $catId;
        $params[] = $catId;
    }
    if ($q !== '') {
        $like = '%' . $q . '%';
        $where[] = "(op.product_name LIKE ? OR op.description LIKE ? OR op.brand LIKE ? OR op.city LIKE ? OR u.username LIKE ? OR pp.name LIKE ?)";
        array_push($params, $like, $like, $like, $like, $like, $like);
    }

    $whereSql = implode(' AND ', $where);
    $cntStmt = $db->prepare("
        SELECT COUNT(*)
        FROM old_products op
        LEFT JOIN users u ON u.user_id = op.user_id
        LEFT JOIN partner_profiles pp ON pp.partner_id = op.partner_id
        LEFT JOIN old_categories oc ON oc.id = op.old_category_id
        WHERE $whereSql
    ");
    $cntStmt->execute($params);
    $total = (int)$cntStmt->fetchColumn();

    $stmt = $db->prepare("
        $selectBase
        WHERE $whereSql
        ORDER BY op.sort_order ASC, op.is_featured DESC, op.product_id DESC
        LIMIT $perPage OFFSET $offset
    ");
    $stmt->execute($params);
    $rows = $stmt->fetchAll(PDO::FETCH_ASSOC);

    successResponse([
        'items' => array_map('hc_format_sell_old_row', $rows),
        'total' => $total,
        'page' => $page,
        'per_page' => $perPage,
        'has_more' => ($offset + count($rows)) < $total,
    ]);
}
