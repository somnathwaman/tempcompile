<?php
/**
 * Hingoli Connect — Business Directory Mini-App Endpoints
 *
 * Routes:
 *   GET /api/v1/businesses/popular?limit=10
 *   GET /api/v1/businesses/categories
 *   GET /api/v1/businesses?q=&category_id=&subcategory_id=&page=1&per_page=20
 */

function hc_format_business_row(array $r): array {
    $parentCatId = isset($r['parent_cat_id']) && $r['parent_cat_id'] !== null ? (int)$r['parent_cat_id'] : (int)($r['category_id'] ?? 0);
    $catId = (int)($r['category_id'] ?? 0);
    $catName = trim((string)($r['cat_name'] ?? ''));
    $catNameMr = trim((string)($r['cat_name_mr'] ?? ''));
    $parentName = trim((string)($r['parent_cat_name'] ?? ''));
    $parentNameMr = trim((string)($r['parent_cat_name_mr'] ?? ''));

    $partnerId = isset($r['partner_id']) && $r['partner_id'] !== null ? (int)$r['partner_id'] : 0;
    $callMode = 'direct';
    if ($partnerId > 0 && ($r['partner_call_mode'] ?? 'direct') === 'inapp') {
        $callMode = 'inapp';
    } elseif (($r['owner_call_mode'] ?? 'direct') === 'inapp') {
        $callMode = 'inapp';
    }
    if (function_exists('hc_apply_global_call_mode')) {
        $callMode = hc_apply_global_call_mode(getDB(), $callMode);
    }

    $phone = trim((string)($r['business_phone'] ?? ''));
    if ($phone === '') $phone = trim((string)($r['partner_phone'] ?? ''));
    if ($phone === '') $phone = trim((string)($r['owner_phone'] ?? ''));

    return [
        'listing_id' => (int)$r['listing_id'],
        'title' => (string)($r['title'] ?? ''),
        'category_id' => $catId,
        'parent_category_id' => $parentCatId > 0 ? $parentCatId : $catId,
        'category_name' => $catName !== '' ? $catName : ($parentName !== '' ? $parentName : 'Local Business'),
        'category_name_mr' => $catNameMr !== '' ? $catNameMr : ($parentNameMr !== '' ? $parentNameMr : ($catName !== '' ? $catName : 'स्थानिक व्यवसाय')),
        'parent_category_name' => $parentName !== '' ? $parentName : ($catName !== '' ? $catName : 'Local Business'),
        'parent_category_name_mr' => $parentNameMr !== '' ? $parentNameMr : ($catNameMr !== '' ? $catNameMr : ($parentName !== '' ? $parentName : 'स्थानिक व्यवसाय')),
        'location' => trim((string)($r['location'] ?? '')),
        'city' => trim((string)($r['city'] ?? 'Hingoli')),
        'main_image_url' => !empty($r['main_image_url']) ? (string)$r['main_image_url'] : null,
        'avg_rating' => (float)($r['avg_rating'] ?? 0),
        'review_count' => (int)($r['review_count'] ?? 0),
        'is_verified' => (int)($r['is_verified'] ?? 0) === 1,
        'is_featured' => (int)($r['is_featured'] ?? 0) === 1,
        'sort_order' => (int)($r['sort_order'] ?? 999999),
        'view_count' => (int)($r['view_count'] ?? 0),
        'phone' => $phone !== '' ? $phone : null,
        'partner_id' => $partnerId > 0 ? $partnerId : null,
        'call_mode' => $callMode,
    ];
}

function handleBusinessesEndpoint(string $method, array $segments): void {
    if ($method !== 'GET') {
        errorResponse('Method not allowed', 405);
    }

    $sub = strtolower($segments[0] ?? '');
    $db = getDB();

    // 1. GET /businesses/popular?limit=10 (balanced mix across parent categories, max 2 per category)
    if ($sub === 'popular') {
        $limit = isset($_GET['limit']) ? max(2, min(20, (int)$_GET['limit'])) : 10;
        $sql = "
            SELECT l.listing_id, l.title, l.category_id, l.subcategory_id, l.location, l.city,
                   l.main_image_url, l.avg_rating, l.review_count, l.is_verified, l.is_featured, l.sort_order, l.view_count,
                   bl.business_phone,
                   c.name AS cat_name, c.name_mr AS cat_name_mr, c.parent_id AS cat_parent_id,
                   COALESCE(pc.category_id, c.category_id, l.category_id) AS parent_cat_id,
                   COALESCE(pc.name, c.name) AS parent_cat_name,
                   COALESCE(pc.name_mr, c.name_mr) AS parent_cat_name_mr,
                   pp.partner_id, pp.phone AS partner_phone, pp.call_mode AS partner_call_mode,
                   u.phone AS owner_phone, u.call_mode AS owner_call_mode
            FROM listings l
            LEFT JOIN business_listings bl ON bl.listing_id = l.listing_id
            LEFT JOIN categories c ON c.category_id = l.category_id
            LEFT JOIN categories pc ON pc.category_id = c.parent_id
            LEFT JOIN (
                SELECT linked_listing_id, MAX(partner_id) AS partner_id, MAX(phone) AS phone, MAX(call_mode) AS call_mode
                FROM partner_profiles
                WHERE linked_listing_id IS NOT NULL
                GROUP BY linked_listing_id
            ) pp ON pp.linked_listing_id = l.listing_id
            LEFT JOIN users u ON u.user_id = l.user_id
            WHERE l.listing_type = 'business'
              AND l.status = 'active'
              AND l.main_image_url IS NOT NULL
              AND l.main_image_url != ''
            ORDER BY l.sort_order ASC, l.is_featured DESC, l.view_count DESC, l.avg_rating DESC, l.listing_id DESC
            LIMIT 160
        ";
        $candidates = $db->query($sql)->fetchAll(PDO::FETCH_ASSOC);

        $selected = [];
        $overflow = [];
        $catCounts = [];
        $seenIds = [];
        $maxPerCategory = 2;

        foreach ($candidates as $row) {
            $lid = (int)$row['listing_id'];
            if (isset($seenIds[$lid])) continue;
            $seenIds[$lid] = true;

            // Manually pinned items (sort_order < 999999) ALWAYS appear first in exact order
            $isPinned = ((int)($row['sort_order'] ?? 999999)) < 999999;
            $rootCat = (int)($row['parent_cat_id'] ?? $row['category_id'] ?? 0);
            $cur = $catCounts[$rootCat] ?? 0;
            if ($isPinned || $cur < $maxPerCategory) {
                $catCounts[$rootCat] = $cur + 1;
                $selected[] = hc_format_business_row($row);
                if (count($selected) >= $limit) break;
            } else {
                $overflow[] = $row;
            }
        }

        if (count($selected) < $limit) {
            foreach ($overflow as $row) {
                $selected[] = hc_format_business_row($row);
                if (count($selected) >= $limit) break;
            }
        }

        successResponse($selected);
        return;
    }

    // 2. GET /businesses/categories (active parent categories + subcategories with live non-zero counts)
    if ($sub === 'categories') {
        $total = (int)$db->query("
            SELECT COUNT(*) FROM listings WHERE listing_type = 'business' AND status = 'active'
        ")->fetchColumn();

        $sql = "
            SELECT l.category_id, l.subcategory_id,
                   c.name AS cat_name, c.name_mr AS cat_name_mr, c.parent_id AS cat_parent_id,
                   pc.name AS parent_name, pc.name_mr AS parent_name_mr,
                   sc.name AS sub_name, sc.name_mr AS sub_name_mr,
                   COUNT(*) AS cnt
            FROM listings l
            LEFT JOIN categories c ON c.category_id = l.category_id
            LEFT JOIN categories pc ON pc.category_id = c.parent_id
            LEFT JOIN categories sc ON sc.category_id = l.subcategory_id
            WHERE l.listing_type = 'business' AND l.status = 'active'
            GROUP BY l.category_id, l.subcategory_id
        ";
        $rows = $db->query($sql)->fetchAll(PDO::FETCH_ASSOC);

        $parents = [];
        foreach ($rows as $r) {
            $cnt = (int)$r['cnt'];
            if ($cnt <= 0) continue;
            $catId = (int)($r['category_id'] ?? 0);
            $catParentId = isset($r['cat_parent_id']) && $r['cat_parent_id'] !== null ? (int)$r['cat_parent_id'] : 0;
            $subId = isset($r['subcategory_id']) && $r['subcategory_id'] !== null ? (int)$r['subcategory_id'] : 0;

            if ($catParentId > 0) {
                $rootId = $catParentId;
                $rootName = trim((string)($r['parent_name'] ?? '')) ?: 'Other';
                $rootNameMr = trim((string)($r['parent_name_mr'] ?? '')) ?: $rootName;
                $childId = $catId;
                $childName = trim((string)($r['cat_name'] ?? ''));
                $childNameMr = trim((string)($r['cat_name_mr'] ?? '')) ?: $childName;
            } elseif (!empty($r['cat_name'])) {
                $rootId = $catId;
                $rootName = trim((string)$r['cat_name']);
                $rootNameMr = trim((string)($r['cat_name_mr'] ?? '')) ?: $rootName;
                $childId = $subId;
                $childName = trim((string)($r['sub_name'] ?? ''));
                $childNameMr = trim((string)($r['sub_name_mr'] ?? '')) ?: $childName;
            } else {
                // Skip orphan category_id without category row from chips (still included in "All" total)
                continue;
            }

            if (!isset($parents[$rootId])) {
                $parents[$rootId] = [
                    'category_id' => $rootId,
                    'name' => $rootName,
                    'name_mr' => $rootNameMr,
                    'count' => 0,
                    'subcategories' => [],
                ];
            }
            $parents[$rootId]['count'] += $cnt;

            if ($childId > 0 && $childName !== '' && $childId !== $rootId) {
                if (!isset($parents[$rootId]['subcategories'][$childId])) {
                    $parents[$rootId]['subcategories'][$childId] = [
                        'category_id' => $childId,
                        'name' => $childName,
                        'name_mr' => $childNameMr,
                        'count' => 0,
                    ];
                }
                $parents[$rootId]['subcategories'][$childId]['count'] += $cnt;
            }
        }

        $out = [];
        foreach ($parents as $p) {
            $subs = array_values($p['subcategories']);
            usort($subs, fn($a, $b) => $b['count'] <=> $a['count']);
            $p['subcategories'] = $subs;
            $out[] = $p;
        }
        usort($out, fn($a, $b) => $b['count'] <=> $a['count']);

        successResponse([
            'total_businesses' => $total,
            'categories' => $out,
        ]);
        return;
    }

    // 3. GET /businesses?q=&category_id=&subcategory_id=&page=1&per_page=20
    $q = trim((string)($_GET['q'] ?? ''));
    $categoryId = isset($_GET['category_id']) && is_numeric($_GET['category_id']) ? (int)$_GET['category_id'] : 0;
    $subcategoryId = isset($_GET['subcategory_id']) && is_numeric($_GET['subcategory_id']) ? (int)$_GET['subcategory_id'] : 0;
    $page = isset($_GET['page']) ? max(1, (int)$_GET['page']) : 1;
    $perPage = isset($_GET['per_page']) ? max(5, min(50, (int)$_GET['per_page'])) : 20;
    $offset = ($page - 1) * $perPage;

    $where = ["l.listing_type = 'business'", "l.status = 'active'"];
    $params = [];

    if ($subcategoryId > 0) {
        $where[] = "(l.category_id = ? OR l.subcategory_id = ?)";
        $params[] = $subcategoryId;
        $params[] = $subcategoryId;
    } elseif ($categoryId > 0) {
        $where[] = "(l.category_id = ? OR l.subcategory_id = ? OR c.parent_id = ?)";
        $params[] = $categoryId;
        $params[] = $categoryId;
        $params[] = $categoryId;
    }

    if ($q !== '') {
        [$sClause, $sParams] = hc_build_bilingual_search_clause(
            $q,
            ['l.title', 'l.description', 'l.location', 'c.name', 'c.name_mr', 'pc.name', 'pc.name_mr']
        );
        $where[] = $sClause;
        array_push($params, ...$sParams);
    }

    $whereSql = implode(' AND ', $where);

    $countSql = "
        SELECT COUNT(DISTINCT l.listing_id)
        FROM listings l
        LEFT JOIN categories c ON c.category_id = l.category_id
        LEFT JOIN categories pc ON pc.category_id = c.parent_id
        WHERE $whereSql
    ";
    $countStmt = $db->prepare($countSql);
    $countStmt->execute($params);
    $total = (int)$countStmt->fetchColumn();
    if ($q !== '') {
        hc_log_search($db, 'businesses', $q, $total);
    }

    $dataSql = "
        SELECT l.listing_id, l.title, l.category_id, l.subcategory_id, l.location, l.city,
               l.main_image_url, l.avg_rating, l.review_count, l.is_verified, l.is_featured, l.sort_order, l.view_count,
               bl.business_phone,
               c.name AS cat_name, c.name_mr AS cat_name_mr, c.parent_id AS cat_parent_id,
               COALESCE(pc.category_id, c.category_id, l.category_id) AS parent_cat_id,
               COALESCE(pc.name, c.name) AS parent_cat_name,
               COALESCE(pc.name_mr, c.name_mr) AS parent_cat_name_mr,
               pp.partner_id, pp.phone AS partner_phone, pp.call_mode AS partner_call_mode,
               u.phone AS owner_phone, u.call_mode AS owner_call_mode
        FROM listings l
        LEFT JOIN business_listings bl ON bl.listing_id = l.listing_id
        LEFT JOIN categories c ON c.category_id = l.category_id
        LEFT JOIN categories pc ON pc.category_id = c.parent_id
        LEFT JOIN (
            SELECT linked_listing_id, MAX(partner_id) AS partner_id, MAX(phone) AS phone, MAX(call_mode) AS call_mode
            FROM partner_profiles
            WHERE linked_listing_id IS NOT NULL
            GROUP BY linked_listing_id
        ) pp ON pp.linked_listing_id = l.listing_id
        LEFT JOIN users u ON u.user_id = l.user_id
        WHERE $whereSql
        ORDER BY l.sort_order ASC, l.is_featured DESC, l.view_count DESC, l.avg_rating DESC, l.listing_id DESC
        LIMIT $perPage OFFSET $offset
    ";
    $stmt = $db->prepare($dataSql);
    $stmt->execute($params);
    $rows = $stmt->fetchAll(PDO::FETCH_ASSOC);

    successResponse([
        'items' => array_map('hc_format_business_row', $rows),
        'total' => $total,
        'page' => $page,
        'per_page' => $perPage,
        'has_more' => ($offset + count($rows)) < $total,
    ]);
}
