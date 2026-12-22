<?php
/**
 * Hingoli Connect — Real Estate Mini-App Endpoints
 *
 * Routes:
 *   GET /api/v1/real-estate/featured?limit=4   (Home 2x2 plot section)
 *   GET /api/v1/real-estate?type=plot|house|farm|shop&deal=sale|rent&q=&page=1&per_page=20
 *   GET /api/v1/real-estate/{id}
 */

function hc_format_real_estate_row(array $r): array {
    $extra = [];
    if (!empty($r['additional_images'])) {
        $dec = json_decode((string)$r['additional_images'], true);
        if (is_array($dec)) $extra = array_values(array_filter(array_map('strval', $dec)));
    }
    $price = (float)($r['price'] ?? 0);
    $dealType = (string)($r['deal_type'] ?? 'sale');
    $label = trim((string)($r['price_label'] ?? ''));
    if ($label === '') {
        if ($price >= 10000000) {
            $label = '₹' . rtrim(rtrim(number_format($price / 10000000, 2), '0'), '.') . ' Cr';
        } elseif ($price >= 100000) {
            $label = '₹' . rtrim(rtrim(number_format($price / 100000, 2), '0'), '.') . ' लाख';
        } elseif ($price > 0) {
            $label = '₹' . number_format($price, 0);
        } else {
            $label = 'किंमत कॉलवर';
        }
        if ($dealType === 'rent' && !str_contains($label, 'महिना')) {
            $label .= ' / महिना';
        }
    }

    return [
        'property_id' => (int)$r['property_id'],
        'partner_id' => isset($r['partner_id']) && $r['partner_id'] !== null ? (int)$r['partner_id'] : null,
        'user_id' => isset($r['user_id']) && $r['user_id'] !== null ? (int)$r['user_id'] : null,
        'property_type' => (string)($r['property_type'] ?? 'plot'),
        'deal_type' => $dealType,
        'title' => (string)($r['title'] ?? ''),
        'description' => (string)($r['description'] ?? ''),
        'price' => $price,
        'price_label' => $label,
        'area_text' => (string)($r['area_text'] ?? ''),
        'location' => (string)($r['location'] ?? ''),
        'city' => (string)($r['city'] ?? 'Hingoli'),
        'main_image_url' => !empty($r['main_image_url']) ? (string)$r['main_image_url'] : null,
        'additional_images' => $extra,
        'owner_name' => (string)($r['owner_name'] ?? 'Hingoli Owner'),
        'phone' => !empty($r['phone']) ? (string)$r['phone'] : null,
        'call_mode' => function_exists('hc_apply_global_call_mode')
            ? hc_apply_global_call_mode(getDB(), ($r['call_mode'] ?? 'direct') === 'inapp' ? 'inapp' : 'direct')
            : (($r['call_mode'] ?? 'direct') === 'inapp' ? 'inapp' : 'direct'),
        'status' => (string)($r['status'] ?? 'pending'),
        'is_featured' => (int)($r['is_featured'] ?? 0) === 1,
        'sort_order' => (int)($r['sort_order'] ?? 999999),
        'view_count' => (int)($r['view_count'] ?? 0),
        'created_at' => $r['created_at'] ?? null,
    ];
}

function handleRealEstateEndpoint(string $method, array $segments): void {
    if ($method !== 'GET') errorResponse('Method not allowed', 405);
    $sub = strtolower($segments[0] ?? '');
    $db = getDB();

    if ($sub === 'featured') {
        $limit = isset($_GET['limit']) ? max(1, min(12, (int)$_GET['limit'])) : 4;
        $stmt = $db->prepare("
            SELECT * FROM real_estate_listings
            WHERE status = 'active' AND property_type = 'plot'
            ORDER BY sort_order ASC, is_featured DESC, view_count DESC, property_id DESC
            LIMIT ?
        ");
        $stmt->bindValue(1, $limit, PDO::PARAM_INT);
        $stmt->execute();
        $rows = $stmt->fetchAll(PDO::FETCH_ASSOC);
        if (count($rows) < $limit) {
            $haveIds = array_map(fn($r) => (int)$r['property_id'], $rows);
            $excl = empty($haveIds) ? '' : 'AND property_id NOT IN (' . implode(',', $haveIds) . ')';
            $more = $db->query("
                SELECT * FROM real_estate_listings
                WHERE status = 'active' $excl
                ORDER BY sort_order ASC, is_featured DESC, view_count DESC, property_id DESC
                LIMIT " . ($limit - count($rows))
            )->fetchAll(PDO::FETCH_ASSOC);
            $rows = array_merge($rows, $more);
        }
        successResponse(array_map('hc_format_real_estate_row', $rows));
        return;
    }

    if (ctype_digit($sub)) {
        $pid = (int)$sub;
        $stmt = $db->prepare("SELECT * FROM real_estate_listings WHERE property_id = ? AND status = 'active' LIMIT 1");
        $stmt->execute([$pid]);
        $row = $stmt->fetch(PDO::FETCH_ASSOC);
        if (!$row) errorResponse('Property not found', 404);
        $db->prepare("UPDATE real_estate_listings SET view_count = view_count + 1 WHERE property_id = ?")->execute([$pid]);
        $row['view_count'] = (int)$row['view_count'] + 1;
        successResponse(hc_format_real_estate_row($row));
        return;
    }

    $type = strtolower(trim((string)($_GET['type'] ?? '')));
    $deal = strtolower(trim((string)($_GET['deal'] ?? '')));
    $q = trim((string)($_GET['q'] ?? ''));
    $page = isset($_GET['page']) ? max(1, (int)$_GET['page']) : 1;
    $perPage = isset($_GET['per_page']) ? max(5, min(50, (int)$_GET['per_page'])) : 20;
    $offset = ($page - 1) * $perPage;

    $where = ["status = 'active'"];
    $params = [];
    if (in_array($type, ['plot', 'house', 'farm', 'shop'], true)) {
        $where[] = "property_type = ?";
        $params[] = $type;
    }
    if (in_array($deal, ['sale', 'rent'], true)) {
        $where[] = "deal_type = ?";
        $params[] = $deal;
    }
    if ($q !== '') {
        [$sClause, $sParams] = hc_build_bilingual_search_clause(
            $q,
            ['title', 'description', 'location', 'area_text', 'owner_name', 'property_type', 'deal_type']
        );
        $where[] = $sClause;
        array_push($params, ...$sParams);
    }

    $whereSql = implode(' AND ', $where);
    $cntStmt = $db->prepare("SELECT COUNT(*) FROM real_estate_listings WHERE $whereSql");
    $cntStmt->execute($params);
    $total = (int)$cntStmt->fetchColumn();
    if ($q !== '') {
        hc_log_search($db, 'real_estate', $q, $total);
    }

    $stmt = $db->prepare("
        SELECT * FROM real_estate_listings
        WHERE $whereSql
        ORDER BY sort_order ASC, is_featured DESC, view_count DESC, property_id DESC
        LIMIT $perPage OFFSET $offset
    ");
    $stmt->execute($params);
    $rows = $stmt->fetchAll(PDO::FETCH_ASSOC);

    successResponse([
        'items' => array_map('hc_format_real_estate_row', $rows),
        'total' => $total,
        'page' => $page,
        'per_page' => $perPage,
        'has_more' => ($offset + count($rows)) < $total,
    ]);
}
