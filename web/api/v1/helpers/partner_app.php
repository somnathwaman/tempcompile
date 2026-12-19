<?php
declare(strict_types=1);

/**
 * Hingoli Connect Partner API v1 (com.hellohingoli.info)
 * Unified backend for Captains (Auto/Cab/Tempo/Delivery),
 * Service Providers, Bazaar Shop Sellers, and Business / Travel Agencies.
 */

const HC_PARTNER_ROLES = ['captain_auto', 'captain_cab', 'captain_tempo', 'service', 'shop', 'business'];

function hc_partner_auth(): array {
    $payload = getAuthUser();
    if (!$payload) {
        errorResponse('Unauthorized. Please log in with Mobile Number and Password.', 401);
    }
    $db = getDB();
    $partnerId = (int)($payload['partner_id'] ?? 0);
    if ($partnerId > 0) {
        $stmt = $db->prepare("SELECT * FROM partner_profiles WHERE partner_id = ? LIMIT 1");
        $stmt->execute([$partnerId]);
        $row = $stmt->fetch();
        if ($row) return $row;
    }
    if (!empty($payload['user_id'])) {
        $stmt = $db->prepare("SELECT * FROM partner_profiles WHERE user_id = ? LIMIT 1");
        $stmt->execute([(int)$payload['user_id']]);
        $row = $stmt->fetch();
        if ($row) return $row;
    }
    errorResponse('Partner profile not found. Please register or log in again.', 401);
}

function hc_format_partner(array $p): array {
    return [
        'partner_id' => (int)$p['partner_id'],
        'user_id' => $p['user_id'] ? (int)$p['user_id'] : null,
        'phone' => (string)$p['phone'],
        'name' => (string)$p['name'],
        'role' => (string)$p['role'],
        'secondary_roles' => $p['secondary_roles'] ? array_values(array_filter(explode(',', (string)$p['secondary_roles']))) : [],
        'business_name' => $p['business_name'] ?? '',
        'address' => $p['address'] ?? '',
        'city' => $p['city'] ?? 'Hingoli',
        'vehicle_type' => $p['vehicle_type'] ?? '',
        'vehicle_number' => $p['vehicle_number'] ?? '',
        'upi_id' => $p['upi_id'] ?? '',
        'linked_listing_id' => $p['linked_listing_id'] ? (int)$p['linked_listing_id'] : null,
        'is_online' => (bool)$p['is_online'],
        'last_lat' => $p['last_lat'] !== null ? (float)$p['last_lat'] : 19.7157,
        'last_lng' => $p['last_lng'] !== null ? (float)$p['last_lng'] : 77.1494,
        'kyc_status' => (string)($p['kyc_status'] ?? 'pending'),
        'kyc_doc_ref' => $p['kyc_doc_ref'] ?? '',
        'rating' => (float)($p['rating'] ?? 4.8),
        'total_jobs' => (int)($p['total_jobs'] ?? 0),
        'total_earnings' => (float)($p['total_earnings'] ?? 0.0),
        'created_at' => $p['created_at'] ?? null,
    ];
}

function handlePartnerApi(string $method, array $segments): void {
    $section = $segments[0] ?? '';
    $sub = $segments[1] ?? '';
    $sub2 = $segments[2] ?? '';

    switch ($section) {
        case 'summary':
            handlePartnerDashboard($method);
            return;

        case 'captains':
            if ($sub === 'online' && $method === 'GET') {
                hc_partner_online_captains();
                return;
            }
            errorResponse('Endpoint not found', 404);

        case 'auth':
            if ($sub === 'login' && $method === 'POST') {
                hc_partner_login();
                return;
            }
            if (($sub === 'send-otp' || $sub === 'verify-otp') && $method === 'POST') {
                errorResponse('OTP login is disabled. Please login with Mobile Number and Password.', 403);
            }
            errorResponse('Endpoint not found', 404);

        case 'profile':
            $partner = hc_partner_auth();
            if ($method === 'GET') {
                successResponse(hc_format_partner($partner));
            } elseif ($method === 'PUT' || $method === 'POST') {
                hc_partner_update_profile($partner);
            } else {
                errorResponse('Method not allowed', 405);
            }
            return;

        case 'duty':
            if ($method !== 'POST') errorResponse('Method not allowed', 405);
            hc_partner_toggle_duty(hc_partner_auth());
            return;

        case 'location':
            if ($method !== 'POST') errorResponse('Method not allowed', 405);
            hc_partner_update_location(hc_partner_auth());
            return;

        case 'config':
            if ($method !== 'GET') errorResponse('Method not allowed', 405);
            hc_partner_get_config(hc_partner_auth());
            return;

        case 'pass':
            if ($sub === 'activate' && $method === 'POST') {
                hc_partner_activate_pass(hc_partner_auth());
                return;
            }
            errorResponse('Endpoint not found', 404);

        case 'pending-edits':
            if ($method !== 'GET') errorResponse('Method not allowed', 405);
            hc_partner_get_pending_edits(hc_partner_auth());
            return;

        case 'rides':
            $partner = hc_partner_auth();
            if ($method === 'GET' && $sub === 'nearby') {
                hc_partner_rides_nearby($partner);
            } elseif ($method === 'GET' && $sub === 'today') {
                hc_partner_rides_today($partner);
            } elseif ($method === 'POST' && ctype_digit($sub) && $sub2 === 'accept') {
                hc_partner_ride_accept($partner, (int)$sub);
            } elseif ($method === 'POST' && ctype_digit($sub) && $sub2 === 'start') {
                hc_partner_ride_start($partner, (int)$sub);
            } elseif ($method === 'POST' && ctype_digit($sub) && $sub2 === 'complete') {
                hc_partner_ride_complete($partner, (int)$sub);
            } else {
                errorResponse('Endpoint not found', 404);
            }
            return;

        case 'dashboard':
            if ($method !== 'GET') errorResponse('Method not allowed', 405);
            hc_partner_dashboard(hc_partner_auth());
            return;

        case 'requests':
            $partner = hc_partner_auth();
            if ($method === 'GET' && $sub === '') {
                hc_partner_get_requests($partner);
            } elseif ($method === 'POST' && ctype_digit($sub) && $sub2 === 'status') {
                hc_partner_update_request_status($partner, (int)$sub);
            } else {
                errorResponse('Endpoint not found', 404);
            }
            return;

        case 'catalog':
            $partner = hc_partner_auth();
            if ($sub === 'products') {
                hc_partner_catalog_products($method, $partner, $sub2);
            } elseif ($sub === 'fleet') {
                hc_partner_catalog_fleet($method, $partner, $sub2);
            } elseif ($sub === 'rate-card') {
                hc_partner_catalog_rate_card($method, $partner, $sub2);
            } else {
                errorResponse('Endpoint not found', 404);
            }
            return;

        case 'orders':
            $partner = hc_partner_auth();
            if ($method === 'GET' && $sub === '') {
                hc_partner_get_orders($partner);
            } elseif ($method === 'POST' && ctype_digit($sub) && $sub2 === 'status') {
                hc_partner_update_order_status($partner, (int)$sub);
            } else {
                errorResponse('Endpoint not found', 404);
            }
            return;

        case 'earnings':
            if ($method !== 'GET') errorResponse('Method not allowed', 405);
            hc_partner_get_earnings(hc_partner_auth());
            return;

        case 'kyc':
            if ($method !== 'POST') errorResponse('Method not allowed', 405);
            hc_partner_submit_kyc(hc_partner_auth());
            return;

        case 'inbox':
            if ($method !== 'GET') errorResponse('Method not allowed', 405);
            hc_partner_get_inbox(hc_partner_auth());
            return;

        case 'listings':
            hc_partner_listings($method, hc_partner_auth(), $sub);
            return;

        case 'jobs':
            hc_partner_jobs($method, hc_partner_auth(), $sub);
            return;

        case 'reviews':
            hc_partner_reviews($method, hc_partner_auth(), $sub, $sub2);
            return;

        default:
            errorResponse('Partner endpoint not found', 404);
    }
}

function hc_partner_normalize_phone(string $raw): string {
    $digits = preg_replace('/\D/', '', $raw);
    return strlen($digits) >= 10 ? substr($digits, -10) : '';
}

function hc_partner_login(): void {
    $body = getJsonBody();
    $phone = hc_partner_normalize_phone((string)($body['phone'] ?? ($body['user_id'] ?? '')));
    $password = (string)($body['password'] ?? '');

    if (strlen($phone) !== 10 || $password === '') {
        errorResponse('Enter a valid 10-digit mobile number and password.', 400);
    }

    $db = getDB();
    $stmt = $db->prepare("SELECT * FROM partner_profiles WHERE phone = ? LIMIT 1");
    $stmt->execute([$phone]);
    $partner = $stmt->fetch();

    if (!$partner) {
        errorResponse('You are not registered. Please contact Hingoli Connect team.', 403);
    }

    $storedHash = (string)($partner['password_hash'] ?? '');
    if ($storedHash === '' || !password_verify($password, $storedHash)) {
        errorResponse('Invalid mobile number or password.', 401);
    }

    $accessToken = generateJWT([
        'partner_id' => (int)$partner['partner_id'],
        'user_id' => $partner['user_id'] ? (int)$partner['user_id'] : (int)$partner['partner_id'],
        'phone' => $phone,
        'role' => $partner['role'],
        'scope' => 'partner',
    ]);
    $refreshToken = generateJWT([
        'partner_id' => (int)$partner['partner_id'],
        'type' => 'refresh',
        'scope' => 'partner',
    ], 86400 * 30);

    successResponse([
        'access_token' => $accessToken,
        'refresh_token' => $refreshToken,
        'is_new_partner' => false,
        'partner' => hc_format_partner($partner),
    ], 'Partner login successful');
}

function hc_partner_send_otp(): void {
    $body = getJsonBody();
    $phone = hc_partner_normalize_phone((string)($body['phone'] ?? ''));
    if (strlen($phone) !== 10) {
        errorResponse('Enter a valid 10-digit mobile number', 400);
    }
    $db = getDB();
    $chk = $db->prepare("SELECT partner_id, role, name FROM partner_profiles WHERE phone = ? LIMIT 1");
    $chk->execute([$phone]);
    $existing = $chk->fetch();

    // Only dispatch real SMS OTP for registered partners (avoids SMS spend on unregistered numbers)
    $smsDispatched = false;
    if ($existing) {
        $otp = generateOtpCode(6);
        storeOtp('partner_' . $phone, $otp, 'login', 10);

        if (function_exists('sendOtpSms')) {
            try {
                $smsRes = sendOtpSms($phone, $otp);
                $smsDispatched = (bool)($smsRes['success'] ?? false);
            } catch (Throwable $e) {
                error_log('Partner OTP SMS error: ' . $e->getMessage());
            }
        }
    }

    successResponse([
        'phone' => $phone,
        'is_new_partner' => !$existing,
        'existing_role' => $existing['role'] ?? null,
        'sms_dispatched' => $smsDispatched,
    ], 'OTP sent to +91 ' . $phone);
}

function hc_partner_verify_otp(): void {
    $body = getJsonBody();
    $phone = hc_partner_normalize_phone((string)($body['phone'] ?? ''));
    $otp = trim((string)($body['otp'] ?? ''));
    $name = trim((string)($body['name'] ?? ''));
    $role = trim((string)($body['role'] ?? 'service'));
    $businessName = trim((string)($body['business_name'] ?? ''));

    if (strlen($phone) !== 10 || strlen($otp) !== 6) {
        errorResponse('Valid 10-digit phone and 6-digit OTP are required', 400);
    }
    if (!in_array($role, HC_PARTNER_ROLES, true)) {
        $role = 'service';
    }

    $db = getDB();
    $stmt = $db->prepare("SELECT * FROM partner_profiles WHERE phone = ? LIMIT 1");
    $stmt->execute([$phone]);
    $partner = $stmt->fetch();

    if (!$partner) {
        errorResponse('You are not registered. Please contact Hingoli Connect team.', 403);
    }

    $verify = verifyOtp('partner_' . $phone, $otp);
    if (!$verify['valid']) {
        errorResponse($verify['error'] ?? 'Invalid or expired OTP', 401);
    }
    $isNew = false;

    $accessToken = generateJWT([
        'partner_id' => (int)$partner['partner_id'],
        'user_id' => $partner['user_id'] ? (int)$partner['user_id'] : (int)$partner['partner_id'],
        'phone' => $phone,
        'role' => $partner['role'],
        'scope' => 'partner',
    ]);
    $refreshToken = generateJWT([
        'partner_id' => (int)$partner['partner_id'],
        'type' => 'refresh',
        'scope' => 'partner',
    ], 86400 * 30);

    successResponse([
        'access_token' => $accessToken,
        'refresh_token' => $refreshToken,
        'is_new_partner' => $isNew,
        'partner' => hc_format_partner($partner),
    ], 'Partner login successful');
}

function hc_partner_get_flag(PDO $db, string $key, string $default): string {
    $stmt = $db->prepare("SELECT config_value FROM app_config WHERE config_key = ? LIMIT 1");
    $stmt->execute([$key]);
    $val = $stmt->fetchColumn();
    return $val !== false && $val !== null ? trim((string)$val) : $default;
}

function hc_partner_has_active_pass(PDO $db, int $pid): bool {
    $stmt = $db->prepare("SELECT COUNT(*) FROM partner_daily_passes WHERE partner_id = ? AND pass_date = CURDATE() AND status = 'active'");
    $stmt->execute([$pid]);
    return (int)$stmt->fetchColumn() > 0;
}

function hc_partner_config_data(PDO $db, int $pid): array {
    $enabledRaw = strtolower(hc_partner_get_flag($db, 'captain_daily_pass_enabled', 'false'));
    $passEnabled = in_array($enabledRaw, ['1', 'true', 'yes', 'on'], true);
    $passAmount = (float)hc_partner_get_flag($db, 'captain_daily_pass_amount_inr', '20');
    $radiusKm = max(0.5, (float)hc_partner_get_flag($db, 'captain_dispatch_radius_km', '1.0'));
    $hasPass = hc_partner_has_active_pass($db, $pid);
    return [
        'daily_pass_enabled' => $passEnabled,
        'daily_pass_amount_inr' => $passAmount,
        'dispatch_radius_km' => $radiusKm,
        'has_active_pass_today' => $hasPass,
        'can_go_online' => !$passEnabled || $hasPass,
    ];
}

function hc_partner_get_config(array $partner): void {
    successResponse(hc_partner_config_data(getDB(), (int)$partner['partner_id']));
}

function hc_partner_activate_pass(array $partner): void {
    $db = getDB();
    $pid = (int)$partner['partner_id'];
    $body = getJsonBody();
    $amount = (float)hc_partner_get_flag($db, 'captain_daily_pass_amount_inr', '20');
    $payRef = trim((string)($body['payment_ref'] ?? ('PASS-' . $pid . '-' . date('Ymd'))));

    $stmt = $db->prepare("
        INSERT INTO partner_daily_passes (partner_id, pass_date, amount_inr, payment_ref, status)
        VALUES (?, CURDATE(), ?, ?, 'active')
        ON DUPLICATE KEY UPDATE amount_inr = VALUES(amount_inr), payment_ref = VALUES(payment_ref), status = 'active'
    ");
    $stmt->execute([$pid, $amount, $payRef]);
    successResponse(hc_partner_config_data($db, $pid), 'Today\'s ₹' . (int)$amount . ' Captain Pass activated!');
}

function hc_queue_pending_edit(PDO $db, int $pid, string $entityType, ?int $entityId, string $action, array $payload): int {
    $stmt = $db->prepare("
        INSERT INTO partner_pending_edits (partner_id, entity_type, entity_id, action, payload_json, status)
        VALUES (?, ?, ?, ?, ?, 'pending')
    ");
    $stmt->execute([$pid, $entityType, $entityId, $action, json_encode($payload, JSON_UNESCAPED_UNICODE)]);
    return (int)$db->lastInsertId();
}

function hc_partner_get_pending_edits(array $partner): void {
    $db = getDB();
    $pid = (int)$partner['partner_id'];
    $stmt = $db->prepare("
        SELECT edit_id, entity_type, entity_id, action, payload_json, status, review_note, reviewed_at, created_at
        FROM partner_pending_edits
        WHERE partner_id = ?
        ORDER BY edit_id DESC
        LIMIT 40
    ");
    $stmt->execute([$pid]);
    $rows = $stmt->fetchAll();
    successResponse(array_map(fn($r) => [
        'edit_id' => (int)$r['edit_id'],
        'entity_type' => (string)$r['entity_type'],
        'entity_id' => $r['entity_id'] !== null ? (int)$r['entity_id'] : null,
        'action' => (string)$r['action'],
        'payload' => json_decode((string)$r['payload_json'], true) ?: [],
        'status' => (string)$r['status'],
        'review_note' => $r['review_note'],
        'reviewed_at' => $r['reviewed_at'],
        'created_at' => $r['created_at'],
    ], $rows));
}

function hc_format_partner_ride(array $b): array {
    $out = hingoli_format_booking($b);
    unset($out['ride_pin']); // NEVER leak Ride Start PIN to captain!
    $out['pickup_distance_km'] = isset($b['pickup_distance_km']) ? round((float)$b['pickup_distance_km'], 2) : null;
    $out['ride_started_at'] = $b['ride_started_at'] ?? null;
    $out['ride_completed_at'] = $b['ride_completed_at'] ?? null;
    return $out;
}

function hc_partner_update_location(array $partner): void {
    $body = getJsonBody();
    $db = getDB();
    $pid = (int)$partner['partner_id'];
    $lat = isset($body['lat']) ? (float)$body['lat'] : null;
    $lng = isset($body['lng']) ? (float)$body['lng'] : null;
    if ($lat === null || $lng === null || $lat == 0.0 || $lng == 0.0) {
        errorResponse('Valid lat and lng required', 400);
    }
    $fcm = trim((string)($body['fcm_token'] ?? ''));
    if ($fcm !== '') {
        $db->prepare("UPDATE partner_profiles SET last_lat = ?, last_lng = ?, last_loc_at = NOW(), fcm_token = ? WHERE partner_id = ?")
            ->execute([$lat, $lng, $fcm, $pid]);
    } else {
        $db->prepare("UPDATE partner_profiles SET last_lat = ?, last_lng = ?, last_loc_at = NOW() WHERE partner_id = ?")
            ->execute([$lat, $lng, $pid]);
    }
    successResponse(['lat' => $lat, 'lng' => $lng], 'Location updated');
}

function hc_partner_rides_nearby(array $partner): void {
    $db = getDB();
    $pid = (int)$partner['partner_id'];
    $lat = isset($_GET['lat']) ? (float)$_GET['lat'] : (float)($partner['last_lat'] ?? 19.7157);
    $lng = isset($_GET['lng']) ? (float)$_GET['lng'] : (float)($partner['last_lng'] ?? 77.1494);
    $radiusKm = max(0.5, (float)hc_partner_get_flag($db, 'captain_dispatch_radius_km', '1.0'));

    // 1. Active rides already assigned to this captain
    $mineStmt = $db->prepare("
        SELECT *, 0 AS pickup_distance_km
        FROM service_bookings
        WHERE assigned_partner_id = ? AND status IN ('accepted', 'in_progress')
        ORDER BY booking_id DESC
    ");
    $mineStmt->execute([$pid]);
    $mine = $mineStmt->fetchAll();

    // 2. Unassigned transport rides within dispatch radius (default 1.0 km)
    $openStmt = $db->prepare("
        SELECT *,
               (6371 * ACOS(LEAST(1, GREATEST(-1,
                   COS(RADIANS(?)) * COS(RADIANS(COALESCE(pickup_lat, 19.7173))) *
                   COS(RADIANS(COALESCE(pickup_lng, 77.1489)) - RADIANS(?)) +
                   SIN(RADIANS(?)) * SIN(RADIANS(COALESCE(pickup_lat, 19.7173)))
               )))) AS pickup_distance_km
        FROM service_bookings
        WHERE booking_type = 'transport'
          AND status IN ('pending', 'confirmed')
          AND assigned_partner_id IS NULL
        HAVING pickup_distance_km <= ?
        ORDER BY pickup_distance_km ASC, booking_id DESC
        LIMIT 15
    ");
    $openStmt->execute([$lat, $lng, $lat, $radiusKm]);
    $open = $openStmt->fetchAll();

    successResponse([
        'radius_km' => $radiusKm,
        'active_rides' => array_map('hc_format_partner_ride', $mine),
        'nearby_rides' => array_map('hc_format_partner_ride', $open),
    ]);
}

function hc_partner_rides_today(array $partner): void {
    $db = getDB();
    $pid = (int)$partner['partner_id'];
    $stmt = $db->prepare("
        SELECT *
        FROM service_bookings
        WHERE assigned_partner_id = ?
          AND (DATE(created_at) = CURDATE() OR DATE(ride_completed_at) = CURDATE())
        ORDER BY booking_id DESC
        LIMIT 50
    ");
    $stmt->execute([$pid]);
    $rows = $stmt->fetchAll();
    $completedCount = 0;
    $todayFare = 0.0;
    foreach ($rows as $r) {
        if ($r['status'] === 'completed') {
            $completedCount++;
            $todayFare += (float)$r['estimated_amount'];
        }
    }
    successResponse([
        'total_rides' => count($rows),
        'completed_rides' => $completedCount,
        'today_fare_total' => $todayFare,
        'rides' => array_map('hc_format_partner_ride', $rows),
    ]);
}

function hc_partner_ride_accept(array $partner, int $bookingId): void {
    $db = getDB();
    $pid = (int)$partner['partner_id'];
    $cfg = hc_partner_config_data($db, $pid);
    if (!$cfg['can_go_online']) {
        errorResponse('Activate today\'s ₹' . (int)$cfg['daily_pass_amount_inr'] . ' Captain Pass to accept rides.', 402);
    }

    $upd = $db->prepare("
        UPDATE service_bookings
        SET status = 'accepted', assigned_partner_id = ?
        WHERE booking_id = ? AND status IN ('pending', 'confirmed') AND assigned_partner_id IS NULL
    ");
    $upd->execute([$pid, $bookingId]);
    if ($upd->rowCount() === 0) {
        errorResponse('Ride is already accepted by another captain or cancelled.', 409);
    }
    $row = $db->query("SELECT * FROM service_bookings WHERE booking_id = " . $bookingId)->fetch();
    successResponse(hc_format_partner_ride($row), 'Ride accepted! Ask customer for the 4-digit PIN to start.');
}

function hc_partner_ride_start(array $partner, int $bookingId): void {
    $body = getJsonBody();
    $pin = trim((string)($body['pin'] ?? ''));
    if (strlen($pin) !== 4 || !ctype_digit($pin)) {
        errorResponse('Enter the customer\'s 4-digit Ride Start PIN.', 400);
    }
    $db = getDB();
    $pid = (int)$partner['partner_id'];
    $stmt = $db->prepare("SELECT * FROM service_bookings WHERE booking_id = ? LIMIT 1");
    $stmt->execute([$bookingId]);
    $row = $stmt->fetch();
    if (!$row) errorResponse('Ride not found', 404);
    if ((int)($row['assigned_partner_id'] ?? 0) !== $pid) {
        errorResponse('This ride is not assigned to you.', 403);
    }
    if ($row['status'] !== 'accepted') {
        errorResponse('Ride must be accepted before starting.', 400);
    }
    if (!empty($row['ride_pin']) && !hash_equals((string)$row['ride_pin'], $pin)) {
        errorResponse('Invalid 4-digit Ride PIN. Please check with the customer.', 400);
    }
    $db->prepare("UPDATE service_bookings SET status = 'in_progress', ride_started_at = NOW() WHERE booking_id = ?")
        ->execute([$bookingId]);
    $stmt->execute([$bookingId]);
    successResponse(hc_format_partner_ride($stmt->fetch()), 'Ride started safely!');
}

function hc_partner_ride_complete(array $partner, int $bookingId): void {
    $body = getJsonBody();
    $db = getDB();
    $pid = (int)$partner['partner_id'];
    $stmt = $db->prepare("SELECT * FROM service_bookings WHERE booking_id = ? LIMIT 1");
    $stmt->execute([$bookingId]);
    $row = $stmt->fetch();
    if (!$row) errorResponse('Ride not found', 404);
    if ((int)($row['assigned_partner_id'] ?? 0) !== $pid) {
        errorResponse('This ride is not assigned to you.', 403);
    }
    if ($row['status'] !== 'in_progress') {
        errorResponse('Verify the 4-digit Ride PIN to start the ride before marking it completed.', 400);
    }
    $amount = (float)($body['final_amount'] ?? $row['estimated_amount'] ?? 0);
    if ($amount <= 0) $amount = 50.0;

    $db->prepare("UPDATE service_bookings SET status = 'completed', ride_completed_at = NOW() WHERE booking_id = ?")
        ->execute([$bookingId]);
    $db->prepare("INSERT INTO partner_payouts (partner_id, reference_type, reference_id, title, amount, status) VALUES (?, 'ride', ?, ?, ?, 'completed')")
        ->execute([$pid, $bookingId, (string)$row['listing_title'], $amount]);
    $db->prepare("UPDATE partner_profiles SET total_jobs = total_jobs + 1, total_earnings = total_earnings + ? WHERE partner_id = ?")
        ->execute([$amount, $pid]);

    $stmt->execute([$bookingId]);
    successResponse(hc_format_partner_ride($stmt->fetch()), 'Ride completed! ₹' . (int)round($amount) . ' recorded.');
}

function hc_partner_update_profile(array $partner): void {
    $body = getJsonBody();
    $db = getDB();
    $pid = (int)$partner['partner_id'];

    // FCM token updates immediately for live ride alerts
    if (isset($body['fcm_token']) && trim((string)$body['fcm_token']) !== '') {
        $db->prepare("UPDATE partner_profiles SET fcm_token = ? WHERE partner_id = ?")
            ->execute([trim((string)$body['fcm_token']), $pid]);
    }

    // Queue all profile/business edits for admin verification (never overwrite live profile directly)
    $payload = [
        'name' => trim((string)($body['name'] ?? $partner['name'])),
        'role' => in_array(($body['role'] ?? ''), HC_PARTNER_ROLES, true) ? (string)$body['role'] : (string)$partner['role'],
        'business_name' => trim((string)($body['business_name'] ?? ($partner['business_name'] ?? ''))),
        'address' => trim((string)($body['address'] ?? ($partner['address'] ?? ''))),
        'vehicle_type' => trim((string)($body['vehicle_type'] ?? ($partner['vehicle_type'] ?? ''))),
        'vehicle_number' => trim((string)($body['vehicle_number'] ?? ($partner['vehicle_number'] ?? ''))),
        'upi_id' => trim((string)($body['upi_id'] ?? ($partner['upi_id'] ?? ''))),
    ];
    $editId = hc_queue_pending_edit($db, $pid, 'profile', $pid, 'update', $payload);

    $out = hc_format_partner($partner);
    $out['moderation_status'] = 'pending';
    $out['pending_edit_id'] = $editId;
    successResponse($out, 'Profile update submitted for Hingoli Connect verification.');
}

function hc_partner_toggle_duty(array $partner): void {
    $body = getJsonBody();
    $db = getDB();
    $pid = (int)$partner['partner_id'];
    $isOnline = isset($body['is_online']) ? ((bool)$body['is_online'] ? 1 : 0) : ($partner['is_online'] ? 0 : 1);
    $lat = isset($body['lat']) ? (float)$body['lat'] : ($partner['last_lat'] !== null ? (float)$partner['last_lat'] : 19.7157);
    $lng = isset($body['lng']) ? (float)$body['lng'] : ($partner['last_lng'] !== null ? (float)$partner['last_lng'] : 77.1494);

    // Enforce ₹20/day pass ONLY when captain_daily_pass_enabled is true in app_config (currently false = FREE launch)
    if ($isOnline === 1 && in_array($partner['role'], ['captain_auto', 'captain_cab', 'captain_tempo'], true)) {
        $cfg = hc_partner_config_data($db, $pid);
        if (!$cfg['can_go_online']) {
            errorResponse('Daily ₹' . (int)$cfg['daily_pass_amount_inr'] . ' pass required to go online today.', 402);
        }
    }

    $stmt = $db->prepare("UPDATE partner_profiles SET is_online = ?, last_lat = ?, last_lng = ?, last_loc_at = NOW() WHERE partner_id = ?");
    $stmt->execute([$isOnline, $lat, $lng, $pid]);

    successResponse([
        'is_online' => (bool)$isOnline,
        'last_lat' => $lat,
        'last_lng' => $lng,
        'pass_config' => hc_partner_config_data($db, $pid),
    ], $isOnline ? 'You are now ONLINE' : 'You are now OFFLINE');
}

function hc_partner_online_captains(): void {
    $db = getDB();
    $type = getQueryParam('role');
    $sql = "SELECT partner_id, name, role, business_name, vehicle_type, vehicle_number, last_lat, last_lng, rating
            FROM partner_profiles
            WHERE is_online = 1 AND role IN ('captain_auto', 'captain_cab', 'captain_tempo')";
    $params = [];
    if ($type && in_array($type, ['captain_auto', 'captain_cab', 'captain_tempo'], true)) {
        $sql .= " AND role = ?";
        $params[] = $type;
    }
    $sql .= " LIMIT 40";
    $stmt = $db->prepare($sql);
    $stmt->execute($params);
    $rows = $stmt->fetchAll();

    successResponse(array_map(fn($r) => [
        'partner_id' => (int)$r['partner_id'],
        'name' => $r['name'],
        'role' => $r['role'],
        'business_name' => $r['business_name'],
        'vehicle_type' => $r['vehicle_type'],
        'vehicle_number' => $r['vehicle_number'],
        'lat' => (float)$r['last_lat'],
        'lng' => (float)$r['last_lng'],
        'rating' => (float)$r['rating'],
    ], $rows));
}

function hc_partner_dashboard(array $partner): void {
    $db = getDB();
    $pid = (int)$partner['partner_id'];

    $todayEarnings = (float)$db->query("SELECT COALESCE(SUM(amount), 0) FROM partner_payouts WHERE partner_id = $pid AND DATE(created_at) = CURDATE()")->fetchColumn();
    $weekEarnings = (float)$db->query("SELECT COALESCE(SUM(amount), 0) FROM partner_payouts WHERE partner_id = $pid AND created_at >= DATE_SUB(NOW(), INTERVAL 7 DAY)")->fetchColumn();
    $pendingBookings = (int)$db->query("SELECT COUNT(*) FROM service_bookings WHERE status IN ('pending', 'confirmed', 'accepted')")->fetchColumn();
    $pendingOrders = (int)$db->query("SELECT COUNT(*) FROM orders WHERE order_status IN ('pending', 'confirmed', 'packed')")->fetchColumn();
    $productsCount = (int)$db->query("SELECT COUNT(*) FROM shop_products WHERE is_active = 1")->fetchColumn();
    $fleetCount = (int)$db->query("SELECT COUNT(*) FROM partner_fleet_vehicles WHERE partner_id = $pid AND is_available = 1")->fetchColumn();
    $enquiriesCount = (int)$db->query("SELECT COUNT(*) FROM enquiries")->fetchColumn();

    successResponse([
        'profile' => hc_format_partner($partner),
        'today_earnings' => $todayEarnings,
        'week_earnings' => $weekEarnings,
        'total_earnings' => (float)$partner['total_earnings'],
        'total_jobs' => (int)$partner['total_jobs'],
        'pending_requests' => $pendingBookings,
        'pending_orders' => $pendingOrders,
        'active_products' => $productsCount,
        'active_fleet' => $fleetCount,
        'total_enquiries' => $enquiriesCount,
    ]);
}

function hc_partner_get_requests(array $partner): void {
    $db = getDB();
    $role = (string)$partner['role'];
    $statusFilter = getQueryParam('status');

    $sql = "SELECT * FROM service_bookings WHERE 1=1";
    $params = [];
    if (in_array($role, ['captain_auto', 'captain_cab', 'captain_tempo'], true)) {
        $sql .= " AND booking_type IN ('transport', 'car_rental', 'tempo_rental')";
    } elseif ($role === 'service') {
        $sql .= " AND booking_type IN ('service', 'doctor', 'quote')";
    }
    if ($statusFilter && $statusFilter !== 'all') {
        $sql .= " AND status = ?";
        $params[] = $statusFilter;
    }
    $sql .= " ORDER BY booking_id DESC LIMIT 40";
    $stmt = $db->prepare($sql);
    $stmt->execute($params);
    $rows = $stmt->fetchAll();

    successResponse(array_map('hc_format_partner_ride', $rows));
}

function hc_partner_update_request_status(array $partner, int $bookingId): void {
    $body = getJsonBody();
    $status = trim((string)($body['status'] ?? ''));
    $allowed = ['accepted', 'in_progress', 'completed', 'cancelled'];
    if (!in_array($status, $allowed, true)) {
        errorResponse('Invalid status. Allowed: accepted, in_progress, completed, cancelled', 400);
    }

    $db = getDB();
    $stmt = $db->prepare("SELECT * FROM service_bookings WHERE booking_id = ? LIMIT 1");
    $stmt->execute([$bookingId]);
    $row = $stmt->fetch();
    if (!$row) {
        errorResponse('Booking not found', 404);
    }

    $upd = $db->prepare("UPDATE service_bookings SET status = ? WHERE booking_id = ?");
    $upd->execute([$status, $bookingId]);

    $pid = (int)$partner['partner_id'];
    if ($status === 'completed' && $row['status'] !== 'completed') {
        $amount = (float)($body['final_amount'] ?? $row['estimated_amount'] ?? 0);
        if ($amount <= 0) $amount = 150.0;
        $refType = in_array($row['booking_type'], ['transport', 'car_rental', 'tempo_rental'], true) ? 'ride' : 'booking';

        $db->prepare("INSERT INTO partner_payouts (partner_id, reference_type, reference_id, title, amount, status) VALUES (?, ?, ?, ?, ?, 'completed')")
            ->execute([$pid, $refType, $bookingId, (string)$row['listing_title'], $amount]);
        $db->prepare("UPDATE partner_profiles SET total_jobs = total_jobs + 1, total_earnings = total_earnings + ? WHERE partner_id = ?")
            ->execute([$amount, $pid]);
    }

    $stmt->execute([$bookingId]);
    successResponse(hc_format_partner_ride($stmt->fetch()), 'Status updated to ' . $status);
}

function hc_partner_catalog_products(string $method, array $partner, string $idStr): void {
    $db = getDB();
    if ($method === 'GET') {
        $search = trim((string)getQueryParam('search', ''));
        $sql = "SELECT product_id, listing_id, product_name, shop_category_id, price, discounted_price, image_url, stock_qty, is_active
                FROM shop_products";
        $params = [];
        if ($search !== '') {
            $sql .= " WHERE product_name LIKE ?";
            $params[] = "%$search%";
        }
        $sql .= " ORDER BY product_id DESC LIMIT 60";
        $stmt = $db->prepare($sql);
        $stmt->execute($params);
        $rows = $stmt->fetchAll();
        successResponse(array_map(fn($r) => [
            'product_id' => (int)$r['product_id'],
            'listing_id' => $r['listing_id'] ? (int)$r['listing_id'] : null,
            'product_name' => $r['product_name'],
            'shop_category_id' => $r['shop_category_id'] ? (int)$r['shop_category_id'] : null,
            'price' => (float)$r['price'],
            'discounted_price' => $r['discounted_price'] !== null ? (float)$r['discounted_price'] : null,
            'image_url' => $r['image_url'],
            'stock_qty' => (int)($r['stock_qty'] ?? 10),
            'is_active' => (bool)$r['is_active'],
        ], $rows));
    } elseif ($method === 'POST') {
        $body = getJsonBody();
        $name = trim((string)($body['product_name'] ?? ''));
        $price = (float)($body['price'] ?? 0);
        if ($name === '' || $price <= 0) {
            errorResponse('Product name and price are required', 400);
        }
        $payload = [
            'product_name' => $name,
            'description' => trim((string)($body['description'] ?? 'Available in Hingoli')),
            'shop_category_id' => (int)($body['shop_category_id'] ?? 1),
            'price' => $price,
            'discounted_price' => isset($body['discounted_price']) && $body['discounted_price'] !== null ? (float)$body['discounted_price'] : null,
            'stock_qty' => (int)($body['stock_qty'] ?? 20),
            'listing_id' => $partner['linked_listing_id'] ? (int)$partner['linked_listing_id'] : null,
        ];
        $editId = hc_queue_pending_edit($db, (int)$partner['partner_id'], 'product', null, 'create', $payload);
        successResponse([
            'edit_id' => $editId,
            'product_name' => $name,
            'price' => $price,
            'moderation_status' => 'pending',
        ], 'Product submitted for Hingoli Connect verification.', 202);
    } elseif (($method === 'PUT' || $method === 'POST') && ctype_digit($idStr)) {
        $prodId = (int)$idStr;
        $body = getJsonBody();
        if (!$body) errorResponse('No fields to update', 400);
        $editId = hc_queue_pending_edit($db, (int)$partner['partner_id'], 'product', $prodId, 'update', $body);
        successResponse([
            'edit_id' => $editId,
            'product_id' => $prodId,
            'moderation_status' => 'pending',
        ], 'Product update submitted for Hingoli Connect verification.', 202);
    } else {
        errorResponse('Method not allowed', 405);
    }
}

function hc_partner_catalog_fleet(string $method, array $partner, string $idStr): void {
    $db = getDB();
    $pid = (int)$partner['partner_id'];
    if ($method === 'GET') {
        $stmt = $db->prepare("SELECT * FROM partner_fleet_vehicles WHERE partner_id = ? ORDER BY is_tempo ASC, vehicle_id ASC");
        $stmt->execute([$pid]);
        $rows = $stmt->fetchAll();
        // If new partner has no custom fleet yet, show Hingoli agency template
        if (!$rows) {
            $rows = $db->query("SELECT * FROM partner_fleet_vehicles ORDER BY is_tempo ASC, vehicle_id ASC LIMIT 12")->fetchAll();
        }
        successResponse(array_map(fn($r) => [
            'vehicle_id' => (int)$r['vehicle_id'],
            'partner_id' => (int)$r['partner_id'],
            'vehicle_name' => $r['vehicle_name'],
            'seats_or_capacity' => $r['seats_or_capacity'],
            'is_tempo' => (bool)$r['is_tempo'],
            'non_ac_rate_per_km' => $r['non_ac_rate_per_km'] !== null ? (int)$r['non_ac_rate_per_km'] : null,
            'ac_rate_per_km' => (int)$r['ac_rate_per_km'],
            'min_km_per_day' => (int)$r['min_km_per_day'],
            'flat_price_label' => $r['flat_price_label'],
            'is_available' => (bool)$r['is_available'],
            'image_url' => $r['image_url'],
        ], $rows));
    } elseif ($method === 'POST' && $idStr === '') {
        $body = getJsonBody();
        $name = trim((string)($body['vehicle_name'] ?? ''));
        if ($name === '') errorResponse('Vehicle name required', 400);
        $editId = hc_queue_pending_edit($db, $pid, 'fleet', null, 'create', $body);
        successResponse(['edit_id' => $editId, 'vehicle_name' => $name, 'moderation_status' => 'pending'], 'Vehicle submitted for verification.', 202);
    } elseif ($method === 'PUT' && ctype_digit($idStr)) {
        $vid = (int)$idStr;
        $body = getJsonBody();
        if (!$body) errorResponse('No fields to update', 400);
        $editId = hc_queue_pending_edit($db, $pid, 'fleet', $vid, 'update', $body);
        successResponse(['edit_id' => $editId, 'vehicle_id' => $vid, 'moderation_status' => 'pending'], 'Fleet update submitted for verification.', 202);
    } else {
        errorResponse('Method not allowed', 405);
    }
}

function hc_partner_catalog_rate_card(string $method, array $partner, string $idStr): void {
    $db = getDB();
    $listingId = $partner['linked_listing_id'] ? (int)$partner['linked_listing_id'] : 0;
    if ($method === 'GET') {
        if ($listingId > 0) {
            $stmt = $db->prepare("SELECT item_id, listing_id, item_name, price, discounted_price, is_active FROM listing_price_list WHERE listing_id = ? AND is_active = 1 ORDER BY sort_order ASC, item_id ASC");
            $stmt->execute([$listingId]);
            $rows = $stmt->fetchAll();
        } else {
            $rows = $db->query("SELECT item_id, listing_id, item_name, price, discounted_price, is_active FROM listing_price_list WHERE is_active = 1 ORDER BY item_id DESC LIMIT 30")->fetchAll();
        }
        successResponse(array_map(fn($r) => [
            'id' => (int)$r['item_id'],
            'listing_id' => (int)$r['listing_id'],
            'name' => (string)$r['item_name'],
            'price' => (float)($r['price'] ?? 0),
        ], $rows));
    } elseif ($method === 'POST') {
        $body = getJsonBody();
        $name = trim((string)($body['name'] ?? ''));
        $price = (float)($body['price'] ?? 0);
        if ($name === '' || $price <= 0) errorResponse('Service name and price required', 400);
        $editId = hc_queue_pending_edit($db, (int)$partner['partner_id'], 'rate_card', $listingId > 0 ? $listingId : null, 'create', [
            'name' => $name,
            'price' => $price,
            'listing_id' => $listingId > 0 ? $listingId : null,
        ]);
        successResponse(['edit_id' => $editId, 'name' => $name, 'price' => $price, 'moderation_status' => 'pending'], 'Rate item submitted for verification.', 202);
    } elseif ($method === 'DELETE' && ctype_digit($idStr)) {
        $editId = hc_queue_pending_edit($db, (int)$partner['partner_id'], 'rate_card', (int)$idStr, 'delete', ['item_id' => (int)$idStr]);
        successResponse(['edit_id' => $editId, 'id' => (int)$idStr, 'moderation_status' => 'pending'], 'Rate removal submitted for verification.', 202);
    } else {
        errorResponse('Method not allowed', 405);
    }
}

function hc_partner_get_orders(array $partner): void {
    $db = getDB();
    $rows = $db->query("
        SELECT o.order_id, o.order_number, o.total_amount, o.payment_method, o.payment_status,
               o.order_status, o.delivery_earnings, o.created_at,
               u.username AS customer_name, u.phone AS customer_phone,
               a.address_line1, a.city, a.postal_code
        FROM orders o
        LEFT JOIN users u ON o.user_id = u.user_id
        LEFT JOIN user_addresses a ON o.address_id = a.address_id
        ORDER BY o.order_id DESC
        LIMIT 30
    ")->fetchAll();

    successResponse(array_map(fn($o) => [
        'order_id' => (int)$o['order_id'],
        'order_number' => (string)$o['order_number'],
        'total_amount' => (float)$o['total_amount'],
        'payment_method' => (string)$o['payment_method'],
        'payment_status' => (string)$o['payment_status'],
        'order_status' => (string)$o['order_status'],
        'delivery_earnings' => (float)($o['delivery_earnings'] ?? 40.0),
        'customer_name' => $o['customer_name'] ?? 'Hingoli Customer',
        'customer_phone' => $o['customer_phone'] ?? '',
        'delivery_address' => trim(($o['address_line1'] ?? '') . ', ' . ($o['city'] ?? 'Hingoli') . ' ' . ($o['postal_code'] ?? '')),
        'created_at' => $o['created_at'],
    ], $rows));
}

function hc_partner_update_order_status(array $partner, int $orderId): void {
    $body = getJsonBody();
    $status = trim((string)($body['status'] ?? ''));
    $allowed = ['confirmed', 'packed', 'out_for_delivery', 'delivered', 'cancelled'];
    if (!in_array($status, $allowed, true)) {
        errorResponse('Invalid order status', 400);
    }
    $db = getDB();
    $stmt = $db->prepare("SELECT order_id, order_number, order_status, delivery_earnings FROM orders WHERE order_id = ? LIMIT 1");
    $stmt->execute([$orderId]);
    $o = $stmt->fetch();
    if (!$o) errorResponse('Order not found', 404);

    $extraSql = $status === 'delivered' ? ', delivered_at = NOW()' : ($status === 'out_for_delivery' ? ', delivery_picked_at = NOW()' : '');
    $db->prepare("UPDATE orders SET order_status = ? $extraSql WHERE order_id = ?")->execute([$status, $orderId]);

    $pid = (int)$partner['partner_id'];
    if ($status === 'delivered' && $o['order_status'] !== 'delivered') {
        $amt = (float)($o['delivery_earnings'] ?: 40.0);
        $db->prepare("INSERT INTO partner_payouts (partner_id, reference_type, reference_id, title, amount, status) VALUES (?, 'order', ?, ?, ?, 'completed')")
            ->execute([$pid, $orderId, 'Order #' . $o['order_number'], $amt]);
        $db->prepare("UPDATE partner_profiles SET total_jobs = total_jobs + 1, total_earnings = total_earnings + ? WHERE partner_id = ?")
            ->execute([$amt, $pid]);
    }
    successResponse(['order_id' => $orderId, 'order_status' => $status], 'Order updated to ' . $status);
}

function hc_partner_get_earnings(array $partner): void {
    $db = getDB();
    $pid = (int)$partner['partner_id'];
    $today = (float)$db->query("SELECT COALESCE(SUM(amount), 0) FROM partner_payouts WHERE partner_id = $pid AND DATE(created_at) = CURDATE()")->fetchColumn();
    $week = (float)$db->query("SELECT COALESCE(SUM(amount), 0) FROM partner_payouts WHERE partner_id = $pid AND created_at >= DATE_SUB(NOW(), INTERVAL 7 DAY)")->fetchColumn();
    $month = (float)$db->query("SELECT COALESCE(SUM(amount), 0) FROM partner_payouts WHERE partner_id = $pid AND created_at >= DATE_SUB(NOW(), INTERVAL 30 DAY)")->fetchColumn();
    $recent = $db->query("SELECT payout_id, reference_type, reference_id, title, amount, status, created_at FROM partner_payouts WHERE partner_id = $pid ORDER BY payout_id DESC LIMIT 25")->fetchAll();

    successResponse([
        'today' => $today,
        'this_week' => $week,
        'this_month' => $month,
        'total' => (float)$partner['total_earnings'],
        'total_jobs' => (int)$partner['total_jobs'],
        'upi_id' => $partner['upi_id'] ?? '',
        'payouts' => array_map(fn($r) => [
            'payout_id' => (int)$r['payout_id'],
            'reference_type' => $r['reference_type'],
            'title' => $r['title'],
            'amount' => (float)$r['amount'],
            'status' => $r['status'],
            'created_at' => $r['created_at'],
        ], $recent),
    ]);
}

function hc_partner_submit_kyc(array $partner): void {
    $body = getJsonBody();
    $docRef = trim((string)($body['doc_ref'] ?? ''));
    if ($docRef === '') errorResponse('Document number or proof reference is required', 400);
    $db = getDB();
    $pid = (int)$partner['partner_id'];
    $db->prepare("UPDATE partner_profiles SET kyc_doc_ref = ?, kyc_status = 'pending' WHERE partner_id = ?")->execute([$docRef, $pid]);
    successResponse(['kyc_status' => 'pending', 'kyc_doc_ref' => $docRef], 'KYC submitted for Hingoli Connect verification');
}

function hc_partner_get_inbox(array $partner): void {
    $db = getDB();
    $enquiries = $db->query("
        SELECT e.enquiry_id, e.listing_id, e.enquiry_type, e.name, e.phone, e.message, e.created_at,
               l.title AS listing_title, u.username AS customer_name
        FROM enquiries e
        LEFT JOIN listings l ON e.listing_id = l.listing_id
        LEFT JOIN users u ON e.user_id = u.user_id
        ORDER BY e.enquiry_id DESC
        LIMIT 25
    ")->fetchAll();

    $bookings = $db->query("
        SELECT booking_id, listing_id, listing_title, booking_type, selected_items, status, created_at
        FROM service_bookings
        ORDER BY booking_id DESC
        LIMIT 20
    ")->fetchAll();

    successResponse([
        'enquiries' => array_map(fn($r) => [
            'id' => (int)$r['enquiry_id'],
            'listing_id' => $r['listing_id'] ? (int)$r['listing_id'] : null,
            'title' => $r['listing_title'] ?? 'Customer Enquiry',
            'customer_name' => trim((string)($r['name'] ?: $r['customer_name'] ?: 'Hingoli Customer')),
            'phone' => (string)($r['phone'] ?? ''),
            'message' => $r['message'] ?: ('New ' . ($r['enquiry_type'] ?? 'chat') . ' inquiry'),
            'created_at' => $r['created_at'],
        ], $enquiries),
        'bookings' => array_map(fn($b) => [
            'booking_id' => (int)$b['booking_id'],
            'title' => $b['listing_title'],
            'type' => $b['booking_type'],
            'summary' => $b['selected_items'] ?: 'Direct customer booking request',
            'status' => $b['status'],
            'created_at' => $b['created_at'],
        ], $bookings),
    ]);
}

function hc_partner_listings(string $method, array $partner, string $idStr): void {
    $db = getDB();
    $pid = (int)$partner['partner_id'];
    $userId = $partner['user_id'] ? (int)$partner['user_id'] : 0;
    $linkedId = $partner['linked_listing_id'] ? (int)$partner['linked_listing_id'] : 0;

    if ($method === 'GET' && $idStr === '') {
        $conds = [];
        $params = [];
        if ($linkedId > 0) { $conds[] = 'l.listing_id = ?'; $params[] = $linkedId; }
        if ($userId > 0) { $conds[] = 'l.user_id = ?'; $params[] = $userId; }

        $sql = "SELECT l.listing_id, l.listing_type, l.title, l.description, l.location, l.city,
                       l.main_image_url, l.status, l.is_verified, l.view_count, l.review_count, l.avg_rating,
                       c.name AS category_name,
                       bl.business_phone, bl.website_url,
                       sl.availability, sl.hourly_rate
                FROM listings l
                LEFT JOIN categories c ON l.category_id = c.category_id
                LEFT JOIN business_listings bl ON l.listing_id = bl.listing_id
                LEFT JOIN services_listings sl ON l.listing_id = sl.listing_id";
        if ($conds) {
            $sql .= " WHERE (" . implode(' OR ', $conds) . ") AND l.listing_type IN ('business', 'services')";
        } else {
            $sql .= " WHERE l.listing_type IN ('business', 'services')";
        }
        $sql .= " ORDER BY l.updated_at DESC, l.listing_id DESC LIMIT 20";
        $stmt = $db->prepare($sql);
        $stmt->execute($params);
        $rows = $stmt->fetchAll();

        successResponse(array_map(fn($l) => [
            'listing_id' => (int)$l['listing_id'],
            'listing_type' => (string)$l['listing_type'],
            'title' => (string)$l['title'],
            'description' => (string)($l['description'] ?? ''),
            'category_name' => (string)($l['category_name'] ?? ''),
            'location' => (string)($l['location'] ?? ''),
            'city' => (string)($l['city'] ?? 'Hingoli'),
            'phone' => (string)($l['business_phone'] ?? $partner['phone']),
            'availability' => (string)($l['availability'] ?? '9 AM - 9 PM'),
            'hourly_rate' => $l['hourly_rate'] !== null ? (float)$l['hourly_rate'] : 0.0,
            'main_image_url' => $l['main_image_url'],
            'status' => (string)$l['status'],
            'is_verified' => (bool)$l['is_verified'],
            'view_count' => (int)($l['view_count'] ?? 0),
            'review_count' => (int)($l['review_count'] ?? 0),
            'avg_rating' => (float)($l['avg_rating'] ?? 0),
        ], $rows));
    } elseif ($method === 'POST' && $idStr === '') {
        $body = getJsonBody();
        $title = trim((string)($body['title'] ?? ''));
        $type = in_array(($body['listing_type'] ?? 'services'), ['business', 'services'], true) ? $body['listing_type'] : 'services';
        if ($title === '') errorResponse('Business or service title is required', 400);
        $payload = [
            'title' => $title,
            'listing_type' => $type,
            'description' => trim((string)($body['description'] ?? '')),
            'location' => trim((string)($body['location'] ?? ($partner['address'] ?: 'Hingoli'))),
            'city' => trim((string)($body['city'] ?? 'Hingoli')),
            'phone' => trim((string)($body['phone'] ?? $partner['phone'])),
            'availability' => trim((string)($body['availability'] ?? '9 AM - 9 PM')),
            'category_id' => (int)($body['category_id'] ?? ($type === 'business' ? 150088 : 150001)),
        ];
        $editId = hc_queue_pending_edit($db, $pid, 'listing', null, 'create', $payload);
        successResponse(['edit_id' => $editId, 'title' => $title, 'listing_type' => $type, 'moderation_status' => 'pending'], 'Listing submitted for Hingoli Connect verification.', 202);
    } elseif (($method === 'PUT' || $method === 'POST') && ctype_digit($idStr)) {
        $lid = (int)$idStr;
        $body = getJsonBody();
        if (!$body) errorResponse('No fields to update', 400);
        $editId = hc_queue_pending_edit($db, $pid, 'listing', $lid, 'update', $body);
        successResponse(['edit_id' => $editId, 'listing_id' => $lid, 'moderation_status' => 'pending'], 'Listing update submitted for Hingoli Connect verification.', 202);
    } else {
        errorResponse('Method not allowed', 405);
    }
}

function hc_partner_jobs(string $method, array $partner, string $idStr): void {
    $db = getDB();
    $userId = $partner['user_id'] ? (int)$partner['user_id'] : 1;

    if ($method === 'GET' && $idStr === '') {
        $rows = $db->query("
            SELECT l.listing_id, l.title, l.description, l.location, l.city, l.status, l.created_at,
                   j.job_title, j.employment_type, j.salary_min, j.salary_max, j.vacancies, j.education_required
            FROM listings l
            LEFT JOIN job_listings j ON l.listing_id = j.listing_id
            WHERE l.listing_type = 'jobs'
            ORDER BY l.listing_id DESC
            LIMIT 25
        ")->fetchAll();
        successResponse(array_map(fn($r) => [
            'listing_id' => (int)$r['listing_id'],
            'title' => (string)($r['job_title'] ?: $r['title']),
            'description' => (string)($r['description'] ?? ''),
            'location' => (string)($r['location'] ?? 'Hingoli'),
            'employment_type' => (string)($r['employment_type'] ?? 'full_time'),
            'salary_min' => $r['salary_min'] !== null ? (float)$r['salary_min'] : 0.0,
            'salary_max' => $r['salary_max'] !== null ? (float)$r['salary_max'] : 0.0,
            'vacancies' => (int)($r['vacancies'] ?? 1),
            'education_required' => (string)($r['education_required'] ?? ''),
            'status' => (string)$r['status'],
            'created_at' => $r['created_at'],
        ], $rows));
    } elseif ($method === 'POST' && $idStr === '') {
        $body = getJsonBody();
        $title = trim((string)($body['title'] ?? ''));
        if ($title === '') errorResponse('Job title is required', 400);
        $desc = trim((string)($body['description'] ?? ''));
        $location = trim((string)($body['location'] ?? ($partner['address'] ?: 'Hingoli')));
        $empType = trim((string)($body['employment_type'] ?? 'full_time'));
        $salMin = isset($body['salary_min']) ? (float)$body['salary_min'] : 10000.0;
        $salMax = isset($body['salary_max']) ? (float)$body['salary_max'] : 18000.0;
        $vacancies = max(1, (int)($body['vacancies'] ?? 1));
        $edu = trim((string)($body['education_required'] ?? 'Any Graduate / 12th'));

        $db->beginTransaction();
        try {
            $nextId = (int)$db->query("SELECT COALESCE(MAX(listing_id), 2150900) + 1 FROM listings")->fetchColumn();
            $db->prepare("
                INSERT INTO listings (listing_id, listing_type, title, description, category_id, location, city, state, country, user_id, status)
                VALUES (?, 'jobs', ?, ?, 150090, ?, 'Hingoli', 'Maharashtra', 'India', ?, 'active')
            ")->execute([$nextId, $title, $desc, $location, $userId]);
            $db->prepare("
                INSERT INTO job_listings (listing_id, job_title, employment_type, salary_min, salary_max, salary_period, vacancies, education_required)
                VALUES (?, ?, ?, ?, ?, 'month', ?, ?)
            ")->execute([$nextId, $title, $empType, $salMin, $salMax, $vacancies, $edu]);
            $db->commit();
            successResponse(['listing_id' => $nextId, 'title' => $title, 'status' => 'active'], 'Job posted to Hingoli Jobs', 201);
        } catch (Throwable $e) {
            $db->rollBack();
            errorResponse('Could not post job: ' . $e->getMessage(), 500);
        }
    } elseif ($method === 'DELETE' && ctype_digit($idStr)) {
        $db->prepare("UPDATE listings SET status = 'inactive' WHERE listing_id = ? AND listing_type = 'jobs'")->execute([(int)$idStr]);
        successResponse(['listing_id' => (int)$idStr], 'Job closed');
    } else {
        errorResponse('Method not allowed', 405);
    }
}

function hc_partner_reviews(string $method, array $partner, string $idStr, string $action): void {
    $db = getDB();
    $linkedId = $partner['linked_listing_id'] ? (int)$partner['linked_listing_id'] : 0;

    if ($method === 'GET') {
        if ($linkedId > 0) {
            $stmt = $db->prepare("
                SELECT r.review_id, r.listing_id, r.rating, r.content, r.seller_response, r.created_at,
                       u.username AS reviewer_name, l.title AS listing_title
                FROM reviews r
                LEFT JOIN users u ON r.reviewer_id = u.user_id
                LEFT JOIN listings l ON r.listing_id = l.listing_id
                WHERE r.listing_id = ?
                ORDER BY r.review_id DESC LIMIT 30
            ");
            $stmt->execute([$linkedId]);
            $rows = $stmt->fetchAll();
        } else {
            $rows = $db->query("
                SELECT r.review_id, r.listing_id, r.rating, r.content, r.seller_response, r.created_at,
                       u.username AS reviewer_name, l.title AS listing_title
                FROM reviews r
                LEFT JOIN users u ON r.reviewer_id = u.user_id
                LEFT JOIN listings l ON r.listing_id = l.listing_id
                ORDER BY r.review_id DESC LIMIT 20
            ")->fetchAll();
        }
        successResponse(array_map(fn($r) => [
            'review_id' => (int)$r['review_id'],
            'listing_id' => (int)($r['listing_id'] ?? 0),
            'listing_title' => (string)($r['listing_title'] ?? ''),
            'reviewer_name' => (string)($r['reviewer_name'] ?? 'Hingoli User'),
            'rating' => (int)($r['rating'] ?? 5),
            'content' => (string)($r['content'] ?? ''),
            'seller_response' => (string)($r['seller_response'] ?? ''),
            'created_at' => $r['created_at'],
        ], $rows));
    } elseif ($method === 'POST' && ctype_digit($idStr) && $action === 'reply') {
        $body = getJsonBody();
        $reply = trim((string)($body['reply'] ?? ''));
        if ($reply === '') errorResponse('Reply text is required', 400);
        $db->prepare("UPDATE reviews SET seller_response = ?, seller_response_at = NOW() WHERE review_id = ?")
            ->execute([$reply, (int)$idStr]);
        successResponse(['review_id' => (int)$idStr, 'seller_response' => $reply], 'Reply posted');
    } else {
        errorResponse('Method not allowed', 405);
    }
}

function handleTravelAgenciesPublic(string $method): void {
    if ($method !== 'GET') errorResponse('Method not allowed', 405);
    $db = getDB();
    $isTempo = getQueryParam('type') === 'tempo';

    $agencies = $db->query("
        SELECT p.partner_id, p.business_name, p.name, p.address, p.rating, p.total_jobs, p.linked_listing_id, p.is_online
        FROM partner_profiles p
        WHERE p.role IN ('business', 'captain_cab', 'captain_tempo')
          AND " . ($isTempo ? "p.role = 'captain_tempo'" : "p.role IN ('business', 'captain_cab')") . "
        ORDER BY p.rating DESC, p.total_jobs DESC
        LIMIT 25
    ")->fetchAll();

    $fleetRows = $db->query("
        SELECT vehicle_id, partner_id, listing_id, vehicle_name, seats_or_capacity, is_tempo,
               non_ac_rate_per_km, ac_rate_per_km, min_km_per_day, flat_price_label, image_url
        FROM partner_fleet_vehicles
        WHERE is_available = 1
        ORDER BY is_tempo ASC, vehicle_id ASC
    ")->fetchAll();

    $byPartner = [];
    foreach ($fleetRows as $fv) {
        $byPartner[(int)$fv['partner_id']][] = [
            'vehicle_id' => (int)$fv['vehicle_id'],
            'name' => $fv['vehicle_name'],
            'seats_or_capacity' => $fv['seats_or_capacity'],
            'is_tempo' => (bool)$fv['is_tempo'],
            'non_ac_rate_per_km' => $fv['non_ac_rate_per_km'] !== null ? (int)$fv['non_ac_rate_per_km'] : null,
            'ac_rate_per_km' => (int)$fv['ac_rate_per_km'],
            'min_km_per_day' => (int)$fv['min_km_per_day'],
            'flat_price_label' => $fv['flat_price_label'],
            'image_url' => $fv['image_url'],
        ];
    }

    successResponse(array_map(fn($a) => [
        'partner_id' => (int)$a['partner_id'],
        'listing_id' => $a['linked_listing_id'] ? (int)$a['linked_listing_id'] : null,
        'name' => $a['business_name'] ?: $a['name'],
        'address' => $a['address'] ?: 'Hingoli, Maharashtra',
        'rating' => (float)$a['rating'],
        'trips_completed' => (int)$a['total_jobs'],
        'is_online' => (bool)$a['is_online'],
        'vehicles' => $byPartner[(int)$a['partner_id']] ?? [],
    ], $agencies));
}
