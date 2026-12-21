<?php
declare(strict_types=1);

/**
 * Hingoli Connect — Xerox & Print Order Mini-App API
 *
 * Routes:
 *   GET  /api/v1/print-orders/rates   (public backend-configurable rate rules)
 *   POST /api/v1/print-orders/upload  (multipart file upload: PDF, images, DOC, PPT, XLS, ZIP, etc.)
 *   POST /api/v1/print-orders         (create print order with server-verified price calculation)
 *   GET  /api/v1/print-orders/mine    (authenticated user's print orders)
 */

function hc_po_format_rule(array $r): array {
    return [
        'print_type' => (string)$r['print_type'],
        'title_mr' => (string)$r['title_mr'],
        'title_en' => (string)$r['title_en'],
        'bw_rate' => (float)$r['bw_rate'],
        'color_rate' => (float)$r['color_rate'],
        'double_side_factor' => (float)$r['double_side_factor'],
        'paper_multipliers' => json_decode((string)$r['paper_multipliers_json'], true) ?: ['normal' => 1.0],
        'sizes' => json_decode((string)($r['sizes_json'] ?? '[]'), true) ?: [],
        'min_order_amount' => (float)$r['min_order_amount'],
        'delivery_fee' => (float)$r['delivery_fee'],
        'free_delivery_above' => (float)$r['free_delivery_above'],
        'unit_label_mr' => (string)$r['unit_label_mr'],
        'unit_label_en' => (string)$r['unit_label_en'],
        'sort_order' => (int)$r['sort_order'],
    ];
}

function hc_po_calculate_price(array $rule, array $in): array {
    $type = (string)$rule['print_type'];
    $colorMode = ($in['color_mode'] ?? 'bw') === 'color' ? 'color' : 'bw';
    $sides = ($in['sides'] ?? 'single') === 'double' ? 'double' : 'single';
    $paperMultipliers = json_decode((string)$rule['paper_multipliers_json'], true) ?: ['normal' => 1.0];
    $paperType = (string)($in['paper_type'] ?? array_key_first($paperMultipliers));
    $paperFactor = (float)($paperMultipliers[$paperType] ?? 1.0);
    $pages = max(1, (int)($in['pages'] ?? 1));
    $copies = max(1, (int)($in['copies'] ?? 1));
    $sizeLabel = trim((string)($in['size_label'] ?? 'A4'));
    $binding = trim((string)($in['binding'] ?? 'none'));
    $bwRate = (float)$rule['bw_rate'];
    $colorRate = (float)$rule['color_rate'];
    $doubleFactor = (float)$rule['double_side_factor'];

    $subtotal = 0.0;
    if ($type === 'banner') {
        $w = max(0.5, (float)($in['width_ft'] ?? 4.0));
        $h = max(0.5, (float)($in['height_ft'] ?? 3.0));
        $area = $w * $h;
        $subtotal = $area * $colorRate * $paperFactor * $copies;
    } elseif ($type === 'visiting_card') {
        // Base rate is per 100 cards
        $packMult = 1.0;
        if (str_contains($sizeLabel, '250')) $packMult = 2.2;
        elseif (str_contains($sizeLabel, '500')) $packMult = 3.8;
        elseif (str_contains($sizeLabel, '1000')) $packMult = 6.5;
        $base = ($colorMode === 'color' ? $colorRate : $bwRate) * $packMult * $paperFactor;
        if ($sides === 'double') $base *= $doubleFactor;
        $subtotal = $base * $copies;
    } elseif ($type === 'photo') {
        $sizeMult = 1.0;
        if (str_contains($sizeLabel, '5x7')) $sizeMult = 1.6;
        elseif (str_contains($sizeLabel, 'A4')) $sizeMult = 3.2;
        elseif (str_contains(strtolower($sizeLabel), 'passport')) $sizeMult = 3.5;
        $subtotal = $colorRate * $sizeMult * $paperFactor * $pages * $copies;
    } else {
        // xerox, document, book
        $sizeMult = 1.0;
        if (str_contains($sizeLabel, 'Legal')) $sizeMult = 1.25;
        elseif (str_contains($sizeLabel, 'A3')) $sizeMult = 2.0;
        elseif (str_contains($sizeLabel, 'A5')) $sizeMult = 0.75;
        elseif (str_contains($sizeLabel, 'B5')) $sizeMult = 0.9;
        $perPage = ($colorMode === 'color' ? $colorRate : $bwRate) * $sizeMult * $paperFactor;
        if ($sides === 'double') $perPage *= $doubleFactor;
        $subtotal = $perPage * $pages * $copies;
        if ($type === 'book') {
            if ($binding === 'spiral') $subtotal += 30.0 * $copies;
            elseif ($binding === 'softcover') $subtotal += 50.0 * $copies;
            elseif ($binding === 'hardcover') $subtotal += 120.0 * $copies;
        }
    }

    $subtotal = max((float)$rule['min_order_amount'], round($subtotal, 2));
    $freeAbove = (float)$rule['free_delivery_above'];
    $deliveryFee = ($subtotal >= $freeAbove) ? 0.0 : (float)$rule['delivery_fee'];
    return [
        'estimated_price' => $subtotal,
        'delivery_fee' => $deliveryFee,
        'total_price' => round($subtotal + $deliveryFee, 2),
    ];
}

function handlePrintOrdersEndpoint(string $method, array $segments): void {
    $db = getDB();
    $sub = strtolower($segments[0] ?? '');

    if ($method === 'GET' && $sub === 'rates') {
        $rows = $db->query("SELECT * FROM print_rate_rules WHERE is_active = 1 ORDER BY sort_order ASC")->fetchAll(PDO::FETCH_ASSOC);
        successResponse(array_map('hc_po_format_rule', $rows));
        return;
    }

    if ($method === 'POST' && $sub === 'upload') {
        if (empty($_FILES['file']) || $_FILES['file']['error'] !== UPLOAD_ERR_OK) {
            errorResponse('Please select a file to upload', 400);
        }
        $file = $_FILES['file'];
        $maxBytes = 20 * 1024 * 1024; // 20 MB
        if ((int)$file['size'] <= 0 || (int)$file['size'] > $maxBytes) {
            errorResponse('File must be between 1 byte and 20 MB', 400);
        }
        $origName = basename((string)$file['name']);
        $ext = strtolower(pathinfo($origName, PATHINFO_EXTENSION));
        // Block executable/script extensions while supporting PDF, images, Office, design, and archive files
        $blocked = ['php', 'phtml', 'phar', 'sh', 'bash', 'exe', 'bat', 'cmd', 'js', 'html', 'htm', 'svg', 'htaccess', 'pl', 'py', 'cgi'];
        if ($ext === '' || in_array($ext, $blocked, true)) {
            errorResponse('Unsupported or unsafe file type. Upload PDF, JPG, PNG, DOC, DOCX, PPT, XLS, ZIP, etc.', 400);
        }

        $uploadDir = '/var/www/hingoliconnect/uploads/prints';
        if (!is_dir($uploadDir)) {
            @mkdir($uploadDir, 0755, true);
        }
        $safeBase = 'print_' . date('Ymd_His') . '_' . bin2hex(random_bytes(6)) . '.' . $ext;
        $dest = $uploadDir . '/' . $safeBase;
        if (!move_uploaded_file((string)$file['tmp_name'], $dest)) {
            errorResponse('Failed to save uploaded file', 500);
        }
        @chmod($dest, 0644);
        $url = 'https://hingoliconnect.in/uploads/prints/' . $safeBase;
        successResponse([
            'file_url' => $url,
            'file_name' => mb_substr($origName, 0, 200),
            'file_size_kb' => max(1, (int)round(((int)$file['size']) / 1024)),
        ]);
        return;
    }

    if ($method === 'GET' && $sub === 'mine') {
        $auth = getAuthUser();
        if (!$auth || empty($auth['user_id'])) {
            errorResponse('Authentication required', 401);
        }
        $stmt = $db->prepare("SELECT * FROM print_orders WHERE user_id = ? ORDER BY order_id DESC LIMIT 50");
        $stmt->execute([(int)$auth['user_id']]);
        successResponse($stmt->fetchAll(PDO::FETCH_ASSOC));
        return;
    }

    if ($method === 'POST' && $sub === '') {
        $body = json_decode((string)file_get_contents('php://input'), true) ?: $_POST;
        $printType = strtolower(trim((string)($body['print_type'] ?? 'xerox')));
        $phone = preg_replace('/\D/', '', (string)($body['phone'] ?? ''));
        if (strlen($phone) > 10 && str_starts_with($phone, '91')) $phone = substr($phone, 2);
        $address = trim((string)($body['address'] ?? ''));
        if (strlen($phone) < 10) {
            errorResponse('Valid 10-digit mobile number is required', 400);
        }
        if ($address === '') {
            errorResponse('Delivery address is required', 400);
        }

        $stmt = $db->prepare("SELECT * FROM print_rate_rules WHERE print_type = ? AND is_active = 1 LIMIT 1");
        $stmt->execute([$printType]);
        $rule = $stmt->fetch(PDO::FETCH_ASSOC);
        if (!$rule) {
            errorResponse('Invalid print type', 400);
        }

        $auth = function_exists('getAuthUser') ? getAuthUser() : null;
        $userId = ($auth && !empty($auth['user_id'])) ? (int)$auth['user_id'] : null;
        $pricing = hc_po_calculate_price($rule, $body);

        $fileUrl = trim((string)($body['file_url'] ?? ''));
        if ($fileUrl !== '' && !preg_match('#^https://hingoliconnect\.in/uploads/prints/#i', $fileUrl)) {
            $fileUrl = '';
        }

        $ins = $db->prepare("
            INSERT INTO print_orders (
                user_id, print_type, color_mode, sides, paper_type, size_label,
                pages, copies, width_ft, height_ft, binding,
                file_url, file_name, file_size_kb,
                estimated_price, delivery_fee, total_price,
                customer_name, phone, address, notes, status
            ) VALUES (
                ?, ?, ?, ?, ?, ?,
                ?, ?, ?, ?, ?,
                ?, ?, ?,
                ?, ?, ?,
                ?, ?, ?, ?, 'pending'
            )
        ");
        $ins->execute([
            $userId,
            $printType,
            ($body['color_mode'] ?? 'bw') === 'color' ? 'color' : 'bw',
            ($body['sides'] ?? 'single') === 'double' ? 'double' : 'single',
            mb_substr(trim((string)($body['paper_type'] ?? 'normal')), 0, 40),
            mb_substr(trim((string)($body['size_label'] ?? 'A4')), 0, 40),
            max(1, (int)($body['pages'] ?? 1)),
            max(1, (int)($body['copies'] ?? 1)),
            isset($body['width_ft']) && is_numeric($body['width_ft']) ? (float)$body['width_ft'] : null,
            isset($body['height_ft']) && is_numeric($body['height_ft']) ? (float)$body['height_ft'] : null,
            mb_substr(trim((string)($body['binding'] ?? 'none')), 0, 32),
            $fileUrl ?: null,
            !empty($body['file_name']) ? mb_substr(trim((string)$body['file_name']), 0, 255) : null,
            isset($body['file_size_kb']) ? (int)$body['file_size_kb'] : null,
            $pricing['estimated_price'],
            $pricing['delivery_fee'],
            $pricing['total_price'],
            mb_substr(trim((string)($body['customer_name'] ?? '')), 0, 120) ?: null,
            $phone,
            mb_substr($address, 0, 1000),
            mb_substr(trim((string)($body['notes'] ?? '')), 0, 1000) ?: null,
        ]);
        $orderId = (int)$db->lastInsertId();
        successResponse([
            'order_id' => $orderId,
            'status' => 'pending',
            'estimated_price' => $pricing['estimated_price'],
            'delivery_fee' => $pricing['delivery_fee'],
            'total_price' => $pricing['total_price'],
            'message' => 'तुमची प्रिंट ऑर्डर नोंदवली गेली आहे! लवकरच संपर्क केला जाईल.',
        ], 'Print order placed successfully', 201);
        return;
    }

    errorResponse('Not found', 404);
}
