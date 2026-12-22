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
    $extra = json_decode((string)($r['extra_options_json'] ?? '{}'), true);
    return [
        'print_type' => (string)$r['print_type'],
        'title_mr' => (string)$r['title_mr'],
        'title_en' => (string)$r['title_en'],
        'bw_rate' => (float)$r['bw_rate'],
        'color_rate' => (float)$r['color_rate'],
        'double_side_factor' => (float)$r['double_side_factor'],
        'paper_multipliers' => json_decode((string)$r['paper_multipliers_json'], true) ?: ['normal' => 1.0],
        'sizes' => json_decode((string)($r['sizes_json'] ?? '[]'), true) ?: [],
        'extra_options' => is_array($extra) ? $extra : new stdClass(),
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
    $extra = json_decode((string)($rule['extra_options_json'] ?? '{}'), true);
    $extra = is_array($extra) ? $extra : [];
    $sizeMultMap = is_array($extra['size_multipliers'] ?? null) ? $extra['size_multipliers'] : [];
    $packMultMap = is_array($extra['pack_multipliers'] ?? null) ? $extra['pack_multipliers'] : [];
    $bindingFeeMap = is_array($extra['binding_fees'] ?? null) ? $extra['binding_fees'] : [];

    $subtotal = 0.0;
    if ($type === 'banner') {
        $w = max(0.5, (float)($in['width_ft'] ?? 4.0));
        $h = max(0.5, (float)($in['height_ft'] ?? 3.0));
        $area = $w * $h;
        $subtotal = $area * $colorRate * $paperFactor * $copies;
    } elseif ($type === 'visiting_card') {
        // Base rate is per 100 cards (DB-driven via extra_options_json.pack_multipliers)
        $packMult = 1.0;
        foreach ($packMultMap as $k => $v) {
            if (str_contains($sizeLabel, (string)$k)) {
                $packMult = (float)$v;
                break;
            }
        }
        $base = ($colorMode === 'color' ? $colorRate : $bwRate) * $packMult * $paperFactor;
        if ($sides === 'double') $base *= $doubleFactor;
        $subtotal = $base * $copies;
    } elseif ($type === 'photo') {
        $sizeMult = 1.0;
        foreach ($sizeMultMap as $k => $v) {
            if (str_contains(strtolower($sizeLabel), strtolower((string)$k))) {
                $sizeMult = (float)$v;
                break;
            }
        }
        $subtotal = $colorRate * $sizeMult * $paperFactor * $pages * $copies;
    } else {
        // xerox, document, book
        $sizeMult = 1.0;
        foreach ($sizeMultMap as $k => $v) {
            if (str_contains(strtolower($sizeLabel), strtolower((string)$k))) {
                $sizeMult = (float)$v;
                break;
            }
        }
        $perPage = ($colorMode === 'color' ? $colorRate : $bwRate) * $sizeMult * $paperFactor;
        if ($sides === 'double') $perPage *= $doubleFactor;
        $subtotal = $perPage * $pages * $copies;
        if ($type === 'book' && isset($bindingFeeMap[$binding])) {
            $subtotal += (float)$bindingFeeMap[$binding] * $copies;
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
        if (empty($_FILES['file'])) {
            errorResponse('No file received. Please select a PDF, image, or document file.', 400);
        }
        $file = $_FILES['file'];
        $errCode = (int)($file['error'] ?? UPLOAD_ERR_NO_FILE);
        if ($errCode !== UPLOAD_ERR_OK) {
            $errMsg = match ($errCode) {
                UPLOAD_ERR_INI_SIZE, UPLOAD_ERR_FORM_SIZE => 'File is too large. Maximum allowed size is 50 MB.',
                UPLOAD_ERR_PARTIAL => 'File upload was interrupted. Please try again.',
                UPLOAD_ERR_NO_FILE => 'Please select a file to upload.',
                default => 'File upload failed (error ' . $errCode . '). Please try again.',
            };
            errorResponse($errMsg, 400);
        }
        $maxBytes = 50 * 1024 * 1024; // 50 MB
        if ((int)$file['size'] <= 0 || (int)$file['size'] > $maxBytes) {
            errorResponse('File must be between 1 byte and 50 MB.', 400);
        }

        $origName = basename((string)($file['name'] ?? 'upload'));
        $ext = strtolower(pathinfo($origName, PATHINFO_EXTENSION));
        // Infer extension from MIME type if Android picker returned a filename without extension
        if ($ext === '') {
            $finfo = function_exists('finfo_open') ? finfo_open(FILEINFO_MIME_TYPE) : false;
            $detectedMime = $finfo ? (string)finfo_file($finfo, (string)$file['tmp_name']) : '';
            if ($finfo) finfo_close($finfo);
            $clientMime = strtolower((string)($file['type'] ?? ''));
            $mime = $detectedMime ?: $clientMime;
            $mimeToExt = [
                'application/pdf' => 'pdf',
                'image/jpeg' => 'jpg',
                'image/jpg' => 'jpg',
                'image/png' => 'png',
                'image/webp' => 'webp',
                'image/gif' => 'gif',
                'image/heic' => 'heic',
                'image/heif' => 'heif',
                'image/bmp' => 'bmp',
                'image/tiff' => 'tiff',
                'application/msword' => 'doc',
                'application/vnd.openxmlformats-officedocument.wordprocessingml.document' => 'docx',
                'application/vnd.ms-excel' => 'xls',
                'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' => 'xlsx',
                'application/vnd.ms-powerpoint' => 'ppt',
                'application/vnd.openxmlformats-officedocument.presentationml.presentation' => 'pptx',
                'application/rtf' => 'rtf',
                'text/plain' => 'txt',
                'text/csv' => 'csv',
                'application/zip' => 'zip',
            ];
            $ext = $mimeToExt[$mime] ?? ($mimeToExt[$clientMime] ?? '');
            if ($ext !== '') {
                $origName .= '.' . $ext;
            }
        }
        $ext = preg_replace('/[^a-z0-9]/', '', $ext) ?? '';

        // Block executable/script extensions while supporting ALL image, PDF, Office, design, and archive formats
        $blocked = ['php', 'phtml', 'phar', 'sh', 'bash', 'exe', 'bat', 'cmd', 'js', 'mjs', 'html', 'htm', 'svg', 'htaccess', 'pl', 'py', 'cgi', 'apk', 'dex', 'jar', 'so', 'dll'];
        if ($ext === '' || in_array($ext, $blocked, true)) {
            errorResponse('Unsupported file format. Please upload PDF, JPG, PNG, WEBP, DOC, DOCX, PPT, XLS, TXT, or ZIP.', 400);
        }

        $uploadDir = '/var/www/hingoliconnect/uploads/prints';
        if (!is_dir($uploadDir)) {
            @mkdir($uploadDir, 0755, true);
        }
        $safeBase = 'print_' . date('Ymd_His') . '_' . bin2hex(random_bytes(6)) . '.' . $ext;
        $dest = $uploadDir . '/' . $safeBase;
        if (!move_uploaded_file((string)$file['tmp_name'], $dest)) {
            errorResponse('Failed to save uploaded file on server.', 500);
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
        $stmt = $db->prepare("
            SELECT po.order_id, po.print_type, po.color_mode, po.sides, po.paper_type, po.size_label,
                   po.pages, po.copies, po.binding, po.file_name, po.estimated_price, po.delivery_fee,
                   po.total_price, po.address, po.status, po.created_at,
                   COALESCE(r.title_mr, po.print_type) AS title_mr,
                   COALESCE(r.title_en, po.print_type) AS title_en
            FROM print_orders po
            LEFT JOIN print_rate_rules r ON r.print_type = po.print_type
            WHERE po.user_id = ?
            ORDER BY po.order_id DESC
            LIMIT 50
        ");
        $stmt->execute([(string)$auth['user_id']]);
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
        $userId = ($auth && !empty($auth['user_id']) && is_numeric($auth['user_id'])) ? (string)$auth['user_id'] : null;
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

        // Notify ALL registered delivery boys so any one of them can accept & claim this print order
        $printTitle = (string)($rule['title_mr'] ?: $printType);
        $pages = max(1, (int)($body['pages'] ?? 1));
        $copies = max(1, (int)($body['copies'] ?? 1));
        $colorLbl = (($body['color_mode'] ?? 'bw') === 'color') ? 'Color' : 'B&W';
        $notifTitle = "नवीन प्रिंट ऑर्डर #$orderId • ₹" . (int)round((float)$pricing['total_price']);
        $notifBody = "$printTitle ($colorLbl, ${pages}p×$copies) → " . mb_substr($address, 0, 80);

        if (function_exists('hc_rtdb_sync_print_offer')) {
            hc_rtdb_sync_print_offer($orderId, [
                'order_id' => $orderId,
                'print_type' => $printType,
                'print_title' => $printTitle,
                'total_price' => (float)$pricing['total_price'],
                'delivery_fee' => (float)$pricing['delivery_fee'],
                'address' => mb_substr($address, 0, 140),
                'status' => 'pending',
            ]);
        }

        if (function_exists('hc_push_to_partner')) {
            try {
                $dBoys = $db->query("
                    SELECT partner_id FROM partner_profiles
                    WHERE role = 'delivery_boy' AND kyc_status != 'rejected'
                    ORDER BY is_online DESC, partner_id ASC
                    LIMIT 100
                ")->fetchAll(PDO::FETCH_COLUMN);
                $pushData = [
                    'type' => 'new_print_order',
                    'order_id' => $orderId,
                    'print_type' => $printType,
                    'print_title' => $printTitle,
                    'color_mode' => $colorLbl,
                    'pages' => $pages,
                    'copies' => $copies,
                    'total_price' => (float)$pricing['total_price'],
                    'delivery_fee' => (float)$pricing['delivery_fee'],
                    'address' => mb_substr($address, 0, 140),
                    'channel_id' => 'hc_partner_ride_alerts',
                ];
                foreach ($dBoys as $dbPid) {
                    hc_push_to_partner($db, (int)$dbPid, $notifTitle, $notifBody, $pushData, false);
                }
            } catch (Throwable $e) {
                error_log('print_order delivery notify err: ' . $e->getMessage());
            }
        }

        successResponse([
            'order_id' => $orderId,
            'status' => 'pending',
            'estimated_price' => $pricing['estimated_price'],
            'delivery_fee' => $pricing['delivery_fee'],
            'total_price' => $pricing['total_price'],
            'message' => 'तुमची प्रिंट ऑर्डर नोंदवली गेली आहे! डिलिव्हरी पार्टनरला सूचना पाठवली आहे.',
        ], 'Print order placed successfully', 201);
        return;
    }

    errorResponse('Not found', 404);
}
