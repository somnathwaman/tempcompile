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

function hc_partner_update_profile(array $partner): void {
    $body = getJsonBody();
    $db = getDB();
    $pid = (int)$partner['partner_id'];

    $name = trim((string)($body['name'] ?? $partner['name']));
    $role = trim((string)($body['role'] ?? $partner['role']));
    if (!in_array($role, HC_PARTNER_ROLES, true)) {
        $role = (string)$partner['role'];
    }
    $businessName = trim((string)($body['business_name'] ?? ($partner['business_name'] ?? '')));
    $address = trim((string)($body['address'] ?? ($partner['address'] ?? '')));
    $vehicleType = trim((string)($body['vehicle_type'] ?? ($partner['vehicle_type'] ?? '')));
    $vehicleNumber = trim((string)($body['vehicle_number'] ?? ($partner['vehicle_number'] ?? '')));
    $upiId = trim((string)($body['upi_id'] ?? ($partner['upi_id'] ?? '')));
    $fcmToken = trim((string)($body['fcm_token'] ?? ($partner['fcm_token'] ?? '')));

    $stmt = $db->prepare("
        UPDATE partner_profiles
        SET name = ?, role = ?, business_name = ?, address = ?, vehicle_type = ?, vehicle_number = ?, upi_id = ?, fcm_token = ?
        WHERE partner_id = ?
    ");
    $stmt->execute([
        $name !== '' ? $name : $partner['name'],
        $role,
        $businessName !== '' ? $businessName : null,
        $address !== '' ? $address : null,
        $vehicleType !== '' ? $vehicleType : null,
        $vehicleNumber !== '' ? $vehicleNumber : null,
        $upiId !== '' ? $upiId : null,
        $fcmToken !== '' ? $fcmToken : null,
        $pid,
    ]);

    $fresh = $db->prepare("SELECT * FROM partner_profiles WHERE partner_id = ? LIMIT 1");
    $fresh->execute([$pid]);
    successResponse(hc_format_partner($fresh->fetch()), 'Profile updated');
}

function hc_partner_toggle_duty(array $partner): void {
    $body = getJsonBody();
    $db = getDB();
    $pid = (int)$partner['partner_id'];
    $isOnline = isset($body['is_online']) ? ((bool)$body['is_online'] ? 1 : 0) : ($partner['is_online'] ? 0 : 1);
    $lat = isset($body['lat']) ? (float)$body['lat'] : ($partner['last_lat'] !== null ? (float)$partner['last_lat'] : 19.7157);
    $lng = isset($body['lng']) ? (float)$body['lng'] : ($partner['last_lng'] !== null ? (float)$partner['last_lng'] : 77.1494);

    $stmt = $db->prepare("UPDATE partner_profiles SET is_online = ?, last_lat = ?, last_lng = ?, last_loc_at = NOW() WHERE partner_id = ?");
    $stmt->execute([$isOnline, $lat, $lng, $pid]);

    successResponse([
        'is_online' => (bool)$isOnline,
        'last_lat' => $lat,
        'last_lng' => $lng,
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

    successResponse(array_map('hingoli_format_booking', $rows));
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
    successResponse(hingoli_format_booking($stmt->fetch()), 'Status updated to ' . $status);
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
        $disc = isset($body['discounted_price']) && $body['discounted_price'] !== null ? (float)$body['discounted_price'] : null;
        $catId = (int)($body['shop_category_id'] ?? 1);
        $stock = (int)($body['stock_qty'] ?? 20);
        $listingId = $partner['linked_listing_id'] ? (int)$partner['linked_listing_id'] : 2150720;

        $ins = $db->prepare("
            INSERT INTO shop_products (listing_id, product_name, description, category_id, shop_category_id, price, discounted_price, currency, sell_online, `condition`, stock_qty, is_active)
            VALUES (?, ?, ?, 150003, ?, ?, ?, 'INR', 1, 'new', ?, 1)
        ");
        $ins->execute([$listingId, $name, trim((string)($body['description'] ?? 'Available in Hingoli')), $catId, $price, $disc, $stock]);
        successResponse(['product_id' => (int)$db->lastInsertId(), 'product_name' => $name, 'price' => $price, 'is_active' => true], 'Product added to Hingoli Bazaar', 201);
    } elseif (($method === 'PUT' || $method === 'POST') && ctype_digit($idStr)) {
        $prodId = (int)$idStr;
        $body = getJsonBody();
        $fields = [];
        $params = [];
        if (isset($body['is_active'])) { $fields[] = 'is_active = ?'; $params[] = (bool)$body['is_active'] ? 1 : 0; }
        if (isset($body['price'])) { $fields[] = 'price = ?'; $params[] = (float)$body['price']; }
        if (array_key_exists('discounted_price', $body)) { $fields[] = 'discounted_price = ?'; $params[] = $body['discounted_price'] !== null ? (float)$body['discounted_price'] : null; }
        if (isset($body['stock_qty'])) { $fields[] = 'stock_qty = ?'; $params[] = (int)$body['stock_qty']; }
        if (!$fields) errorResponse('No fields to update', 400);
        $params[] = $prodId;
        $db->prepare("UPDATE shop_products SET " . implode(', ', $fields) . " WHERE product_id = ?")->execute($params);
        successResponse(['product_id' => $prodId], 'Product updated');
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
        $ins = $db->prepare("
            INSERT INTO partner_fleet_vehicles (partner_id, listing_id, vehicle_name, seats_or_capacity, is_tempo, non_ac_rate_per_km, ac_rate_per_km, min_km_per_day, flat_price_label, is_available)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 1)
            ON DUPLICATE KEY UPDATE ac_rate_per_km = VALUES(ac_rate_per_km), non_ac_rate_per_km = VALUES(non_ac_rate_per_km), is_available = 1
        ");
        $ins->execute([
            $pid,
            $partner['linked_listing_id'] ? (int)$partner['linked_listing_id'] : null,
            $name,
            trim((string)($body['seats_or_capacity'] ?? '7 Seater')),
            (bool)($body['is_tempo'] ?? false) ? 1 : 0,
            isset($body['non_ac_rate_per_km']) ? (int)$body['non_ac_rate_per_km'] : null,
            (int)($body['ac_rate_per_km'] ?? 14),
            (int)($body['min_km_per_day'] ?? 300),
            trim((string)($body['flat_price_label'] ?? '')) ?: null,
        ]);
        successResponse(['vehicle_id' => (int)$db->lastInsertId(), 'vehicle_name' => $name], 'Vehicle saved', 201);
    } elseif ($method === 'PUT' && ctype_digit($idStr)) {
        $vid = (int)$idStr;
        $body = getJsonBody();
        $fields = [];
        $params = [];
        if (isset($body['is_available'])) { $fields[] = 'is_available = ?'; $params[] = (bool)$body['is_available'] ? 1 : 0; }
        if (isset($body['ac_rate_per_km'])) { $fields[] = 'ac_rate_per_km = ?'; $params[] = (int)$body['ac_rate_per_km']; }
        if (array_key_exists('non_ac_rate_per_km', $body)) { $fields[] = 'non_ac_rate_per_km = ?'; $params[] = $body['non_ac_rate_per_km'] !== null ? (int)$body['non_ac_rate_per_km'] : null; }
        if (array_key_exists('flat_price_label', $body)) { $fields[] = 'flat_price_label = ?'; $params[] = trim((string)$body['flat_price_label']) ?: null; }
        if (!$fields) errorResponse('No fields to update', 400);
        $params[] = $vid;
        $db->prepare("UPDATE partner_fleet_vehicles SET " . implode(', ', $fields) . " WHERE vehicle_id = ?")->execute($params);
        successResponse(['vehicle_id' => $vid], 'Fleet vehicle updated');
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
        $targetListing = $listingId > 0 ? $listingId : (int)($body['listing_id'] ?? $db->query("SELECT listing_id FROM listings WHERE listing_type='services' AND status='active' LIMIT 1")->fetchColumn());
        if ($targetListing <= 0) errorResponse('Create a service listing first before adding rates', 400);
        $db->prepare("INSERT INTO listing_price_list (listing_id, item_name, price, currency, is_active) VALUES (?, ?, ?, 'INR', 1)")
            ->execute([$targetListing, $name, $price]);
        successResponse(['id' => (int)$db->lastInsertId(), 'listing_id' => $targetListing, 'name' => $name, 'price' => $price], 'Rate added', 201);
    } elseif ($method === 'DELETE' && ctype_digit($idStr)) {
        $db->prepare("DELETE FROM listing_price_list WHERE item_id = ?")->execute([(int)$idStr]);
        successResponse(['id' => (int)$idStr], 'Rate removed');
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

        $desc = trim((string)($body['description'] ?? ''));
        $location = trim((string)($body['location'] ?? ($partner['address'] ?: 'Hingoli')));
        $city = trim((string)($body['city'] ?? 'Hingoli'));
        $phone = trim((string)($body['phone'] ?? $partner['phone']));
        $availability = trim((string)($body['availability'] ?? '9 AM - 9 PM'));
        $catId = (int)($body['category_id'] ?? ($type === 'business' ? 150088 : 150001));
        $ownerUid = $userId > 0 ? $userId : 1;

        $db->beginTransaction();
        try {
            $nextId = (int)$db->query("SELECT COALESCE(MAX(listing_id), 2150800) + 1 FROM listings")->fetchColumn();
            $db->prepare("
                INSERT INTO listings (listing_id, listing_type, title, description, category_id, location, city, state, country, user_id, status, is_verified, subscription_status)
                VALUES (?, ?, ?, ?, ?, ?, ?, 'Maharashtra', 'India', ?, 'active', ?, 'active')
            ")->execute([$nextId, $type, $title, $desc, $catId, $location, $city, $ownerUid, $partner['kyc_status'] === 'verified' ? 1 : 0]);

            if ($type === 'business') {
                $db->prepare("INSERT INTO business_listings (listing_id, business_name, business_phone, business_type) VALUES (?, ?, ?, 'local')")
                    ->execute([$nextId, $title, $phone]);
            } else {
                $rate = isset($body['hourly_rate']) ? (float)$body['hourly_rate'] : null;
                $db->prepare("INSERT INTO services_listings (listing_id, service_type, availability, hourly_rate) VALUES (?, ?, ?, ?)")
                    ->execute([$nextId, $title, $availability, $rate]);
            }

            if ($linkedId === 0) {
                $db->prepare("UPDATE partner_profiles SET linked_listing_id = ?, business_name = ? WHERE partner_id = ?")
                    ->execute([$nextId, $title, $pid]);
            }
            $db->commit();
            successResponse(['listing_id' => $nextId, 'title' => $title, 'listing_type' => $type, 'status' => 'active'], 'Listing created and live on Hingoli Connect', 201);
        } catch (Throwable $e) {
            $db->rollBack();
            errorResponse('Could not create listing: ' . $e->getMessage(), 500);
        }
    } elseif (($method === 'PUT' || $method === 'POST') && ctype_digit($idStr)) {
        $lid = (int)$idStr;
        $body = getJsonBody();
        $fields = [];
        $params = [];
        if (isset($body['title'])) { $fields[] = 'title = ?'; $params[] = trim((string)$body['title']); }
        if (isset($body['description'])) { $fields[] = 'description = ?'; $params[] = trim((string)$body['description']); }
        if (isset($body['location'])) { $fields[] = 'location = ?'; $params[] = trim((string)$body['location']); }
        if (isset($body['status']) && in_array($body['status'], ['active', 'paused', 'inactive'], true)) {
            $fields[] = 'status = ?';
            $params[] = $body['status'];
        }
        if ($fields) {
            $params[] = $lid;
            $db->prepare("UPDATE listings SET " . implode(', ', $fields) . " WHERE listing_id = ?")->execute($params);
        }
        if (isset($body['phone'])) {
            $db->prepare("UPDATE business_listings SET business_phone = ? WHERE listing_id = ?")
                ->execute([trim((string)$body['phone']), $lid]);
        }
        if (isset($body['availability'])) {
            $db->prepare("UPDATE services_listings SET availability = ? WHERE listing_id = ?")
                ->execute([trim((string)$body['availability']), $lid]);
        }
        if (!empty($body['title']) && $lid === $linkedId) {
            $db->prepare("UPDATE partner_profiles SET business_name = ? WHERE partner_id = ?")
                ->execute([trim((string)$body['title']), $pid]);
        }
        successResponse(['listing_id' => $lid], 'Listing updated live across both apps');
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
