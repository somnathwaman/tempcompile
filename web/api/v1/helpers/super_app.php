<?php
declare(strict_types=1);

/**
 * Hingoli Connect Super App API Handlers
 * Covers: City Notice Board, Mandi Rates, Civic Complaints, B2B Wholesale,
 * Bookings (Service/Doctor/Transport), Near Me Discovery, Favorites, Partner Dashboard.
 */

function hingoli_actor_user_id(): int {
    $auth = function_exists('getAuthUser') ? getAuthUser() : null;
    if ($auth && !empty($auth['user_id'])) {
        return (int)$auth['user_id'];
    }
    return 1; // Open-login fallback while auth screen is bypassed
}

function handleSuperAppHub(string $method): void {
    if ($method !== 'GET') {
        errorResponse('Method not allowed', 405);
    }
    $db = getDB();
    $auth = function_exists('getAuthUser') ? getAuthUser() : null;
    $authUserId = ($auth && ($auth['scope'] ?? '') !== 'partner' && !empty($auth['user_id'])) ? (int)$auth['user_id'] : 0;

    $notices = $db->query("
        SELECT notice_id, category, title, title_mr, subtitle, body, contact_number, badge_text, is_pinned, created_at
        FROM city_notices
        WHERE is_active = 1
        ORDER BY is_pinned DESC, notice_id ASC
        LIMIT 30
    ")->fetchAll();

    $b2b = $db->query("
        SELECT requirement_id, category_name, title, quantity_text, budget_text, locality, contact_phone, status, quotes_count, created_at
        FROM b2b_requirements
        ORDER BY requirement_id DESC
        LIMIT 15
    ")->fetchAll();

    // Only return the authenticated user's own bookings (never expose other users' rides/PINs!)
    $bookings = [];
    $favCount = 0;
    if ($authUserId > 0) {
        $bStmt = $db->prepare("
            SELECT booking_id, listing_id, listing_title, booking_type, selected_items, scheduled_date, time_slot,
                   pickup_location, drop_location, vehicle_type, ride_pin, assigned_partner_id,
                   pickup_lat, pickup_lng, drop_lat, drop_lng, distance_km,
                   estimated_amount, payment_mode, status, notes, created_at
            FROM service_bookings
            WHERE user_id = ?
            ORDER BY booking_id DESC
            LIMIT 20
        ");
        $bStmt->execute([$authUserId]);
        $bookings = $bStmt->fetchAll();

        $fStmt = $db->prepare("SELECT COUNT(*) FROM favorites WHERE user_id = ?");
        $fStmt->execute([$authUserId]);
        $favCount = (int)$fStmt->fetchColumn();
    }

    $complaints = $db->query("
        SELECT complaint_id, category, title, locality, description, status, created_at
        FROM civic_complaints
        ORDER BY complaint_id DESC
        LIMIT 15
    ")->fetchAll();

    successResponse([
        'notices' => array_map(fn($n) => [
            'notice_id' => (int)$n['notice_id'],
            'category' => $n['category'],
            'title' => $n['title'],
            'title_mr' => $n['title_mr'],
            'subtitle' => $n['subtitle'],
            'body' => $n['body'],
            'contact_number' => $n['contact_number'],
            'badge_text' => $n['badge_text'],
            'is_pinned' => (bool)$n['is_pinned'],
            'created_at' => $n['created_at']
        ], $notices),
        'b2b_requirements' => array_map(fn($r) => [
            'requirement_id' => (int)$r['requirement_id'],
            'category_name' => $r['category_name'],
            'title' => $r['title'],
            'quantity_text' => $r['quantity_text'],
            'budget_text' => $r['budget_text'],
            'locality' => $r['locality'],
            'contact_phone' => $r['contact_phone'],
            'status' => $r['status'],
            'quotes_count' => (int)$r['quotes_count'],
            'created_at' => $r['created_at']
        ], $b2b),
        'bookings' => array_map('hingoli_format_booking', $bookings),
        'complaints' => array_map(fn($c) => [
            'complaint_id' => (int)$c['complaint_id'],
            'category' => $c['category'],
            'title' => $c['title'],
            'locality' => $c['locality'],
            'description' => $c['description'],
            'status' => $c['status'],
            'created_at' => $c['created_at']
        ], $complaints),
        'favorites_count' => $favCount
    ]);
}

function hc_get_or_create_user_ride_pin(PDO $db, int $userId): string {
    if ($userId > 0) {
        $stmt = $db->prepare("SELECT ride_pin FROM users WHERE user_id = ? LIMIT 1");
        $stmt->execute([$userId]);
        $existing = trim((string)($stmt->fetchColumn() ?: ''));
        if (preg_match('/^\d{4}$/', $existing)) {
            return $existing;
        }
        $pin = str_pad((string)random_int(1000, 9999), 4, '0', STR_PAD_LEFT);
        $db->prepare("UPDATE users SET ride_pin = ? WHERE user_id = ?")->execute([$pin, $userId]);
        return $pin;
    }
    return str_pad((string)random_int(1000, 9999), 4, '0', STR_PAD_LEFT);
}

function hingoli_format_booking(array $b): array {
    return [
        'booking_id' => (int)$b['booking_id'],
        'listing_id' => $b['listing_id'] ? (int)$b['listing_id'] : null,
        'listing_title' => $b['listing_title'],
        'booking_type' => $b['booking_type'],
        'selected_items' => $b['selected_items'],
        'scheduled_date' => $b['scheduled_date'],
        'time_slot' => $b['time_slot'],
        'pickup_location' => $b['pickup_location'],
        'drop_location' => $b['drop_location'],
        'vehicle_type' => $b['vehicle_type'],
        'vehicle_category' => $b['vehicle_category'] ?? null,
        'ride_pin' => (
            ($b['booking_type'] ?? '') === 'transport'
            && !in_array((string)($b['status'] ?? ''), ['accepted', 'in_progress', 'completed'], true)
        ) ? null : ($b['ride_pin'] ?? null),
        'assigned_partner_id' => !empty($b['assigned_partner_id']) ? (int)$b['assigned_partner_id'] : null,
        'pickup_lat' => isset($b['pickup_lat']) && $b['pickup_lat'] !== null ? (float)$b['pickup_lat'] : null,
        'pickup_lng' => isset($b['pickup_lng']) && $b['pickup_lng'] !== null ? (float)$b['pickup_lng'] : null,
        'drop_lat' => isset($b['drop_lat']) && $b['drop_lat'] !== null ? (float)$b['drop_lat'] : null,
        'drop_lng' => isset($b['drop_lng']) && $b['drop_lng'] !== null ? (float)$b['drop_lng'] : null,
        'distance_km' => isset($b['distance_km']) && $b['distance_km'] !== null ? (float)$b['distance_km'] : null,
        'offer_expires_at' => $b['offer_expires_at'] ?? null,
        'estimated_amount' => (float)$b['estimated_amount'],
        'payment_mode' => $b['payment_mode'],
        'status' => $b['status'],
        'notes' => $b['notes'],
        'created_at' => $b['created_at']
    ];
}

function handleCityNotices(string $method): void {
    if ($method !== 'GET') {
        errorResponse('Method not allowed', 405);
    }
    $db = getDB();
    $cat = getQueryParam('category');
    $sql = "SELECT notice_id, category, title, title_mr, subtitle, body, contact_number, badge_text, is_pinned, created_at
            FROM city_notices WHERE is_active = 1";
    $params = [];
    if ($cat) {
        $sql .= " AND category = ?";
        $params[] = $cat;
    }
    $sql .= " ORDER BY is_pinned DESC, notice_id ASC";
    $stmt = $db->prepare($sql);
    $stmt->execute($params);
    $rows = $stmt->fetchAll();

    successResponse(array_map(fn($n) => [
        'notice_id' => (int)$n['notice_id'],
        'category' => $n['category'],
        'title' => $n['title'],
        'title_mr' => $n['title_mr'],
        'subtitle' => $n['subtitle'],
        'body' => $n['body'],
        'contact_number' => $n['contact_number'],
        'badge_text' => $n['badge_text'],
        'is_pinned' => (bool)$n['is_pinned'],
        'created_at' => $n['created_at']
    ], $rows));
}

function handleCivicComplaints(string $method): void {
    $db = getDB();
    if ($method === 'GET') {
        $rows = $db->query("SELECT complaint_id, category, title, locality, description, status, created_at FROM civic_complaints ORDER BY complaint_id DESC LIMIT 30")->fetchAll();
        successResponse(array_map(fn($c) => [
            'complaint_id' => (int)$c['complaint_id'],
            'category' => $c['category'],
            'title' => $c['title'],
            'locality' => $c['locality'],
            'description' => $c['description'],
            'status' => $c['status'],
            'created_at' => $c['created_at']
        ], $rows));
    } elseif ($method === 'POST') {
        $body = getJsonBody();
        $category = trim((string)($body['category'] ?? 'General'));
        $title = trim((string)($body['title'] ?? ''));
        $locality = trim((string)($body['locality'] ?? 'Hingoli'));
        $description = trim((string)($body['description'] ?? ''));
        if ($title === '') {
            errorResponse('Complaint title is required', 400);
        }
        $user = requireAuth();
        $userId = (int)$user['user_id'];
        $stmt = $db->prepare("INSERT INTO civic_complaints (user_id, category, title, locality, description, status) VALUES (?, ?, ?, ?, ?, 'submitted')");
        $stmt->execute([$userId, $category, $title, $locality, $description]);
        $id = (int)$db->lastInsertId();
        successResponse([
            'complaint_id' => $id,
            'category' => $category,
            'title' => $title,
            'locality' => $locality,
            'description' => $description,
            'status' => 'submitted'
        ], 'Complaint submitted to city desk', 201);
    } else {
        errorResponse('Method not allowed', 405);
    }
}

function handleB2bRequirements(string $method): void {
    $db = getDB();
    if ($method === 'GET') {
        $rows = $db->query("SELECT requirement_id, category_name, title, quantity_text, budget_text, locality, contact_phone, status, quotes_count, created_at FROM b2b_requirements ORDER BY requirement_id DESC LIMIT 30")->fetchAll();
        successResponse(array_map(fn($r) => [
            'requirement_id' => (int)$r['requirement_id'],
            'category_name' => $r['category_name'],
            'title' => $r['title'],
            'quantity_text' => $r['quantity_text'],
            'budget_text' => $r['budget_text'],
            'locality' => $r['locality'],
            'contact_phone' => $r['contact_phone'],
            'status' => $r['status'],
            'quotes_count' => (int)$r['quotes_count'],
            'created_at' => $r['created_at']
        ], $rows));
    } elseif ($method === 'POST') {
        $body = getJsonBody();
        $cat = trim((string)($body['category_name'] ?? 'Wholesale & B2B'));
        $title = trim((string)($body['title'] ?? ''));
        $qty = trim((string)($body['quantity_text'] ?? ''));
        $budget = trim((string)($body['budget_text'] ?? ''));
        $locality = trim((string)($body['locality'] ?? 'Hingoli'));
        $phone = trim((string)($body['contact_phone'] ?? ''));
        if ($title === '') {
            errorResponse('Requirement title is required', 400);
        }
        $user = requireAuth();
        $userId = (int)$user['user_id'];
        $stmt = $db->prepare("INSERT INTO b2b_requirements (user_id, category_name, title, quantity_text, budget_text, locality, contact_phone, status, quotes_count) VALUES (?, ?, ?, ?, ?, ?, ?, 'open', 0)");
        $stmt->execute([$userId, $cat, $title, $qty, $budget, $locality, $phone]);
        $id = (int)$db->lastInsertId();
        successResponse([
            'requirement_id' => $id,
            'category_name' => $cat,
            'title' => $title,
            'quantity_text' => $qty,
            'budget_text' => $budget,
            'locality' => $locality,
            'contact_phone' => $phone,
            'status' => 'open',
            'quotes_count' => 0
        ], 'Bulk buy requirement posted to Hingoli wholesalers', 201);
    } else {
        errorResponse('Method not allowed', 405);
    }
}

function hc_haversine_km(float $lat1, float $lng1, float $lat2, float $lng2): float {
    $earth = 6371.0;
    $dLat = deg2rad($lat2 - $lat1);
    $dLng = deg2rad($lng2 - $lng1);
    $a = sin($dLat / 2) ** 2 + cos(deg2rad($lat1)) * cos(deg2rad($lat2)) * sin($dLng / 2) ** 2;
    return $earth * 2 * atan2(sqrt($a), sqrt(max(0.0, 1 - $a)));
}

function hc_calculate_dynamic_fare(
    PDO $db,
    string $vehicleType,
    float $distanceKm,
    ?float $pickupLat = null,
    ?float $pickupLng = null,
    ?float $dropLat = null,
    ?float $dropLng = null,
    ?int $passengerCount = null
): array {
    $vt = strtolower(trim($vehicleType));
    if (!in_array($vt, ['bike', 'auto', 'cab', 'tempo'], true)) {
        $vt = str_contains($vt, 'bike') || str_contains($vt, 'moto') ? 'bike'
            : (str_contains($vt, 'cab') || str_contains($vt, 'car') ? 'cab'
            : (str_contains($vt, 'tempo') ? 'tempo' : 'auto'));
    }

    // Load DB rule up front so default/max passenger caps always come from backend DB
    $rStmt = $db->prepare("SELECT * FROM ride_fare_rules WHERE vehicle_type = ? AND is_active = 1 LIMIT 1");
    $rStmt->execute([$vt]);
    $rule = $rStmt->fetch();
    $fallbackPax = match ($vt) { 'bike' => 1, 'cab' => 4, 'tempo' => 2, default => 3 };
    $defaultPax = $rule ? max(1, (int)($rule['default_passengers'] ?? $fallbackPax)) : $fallbackPax;
    $maxPax = $rule ? max(1, (int)($rule['max_passengers'] ?? $defaultPax)) : $defaultPax;
    $ruleBasePax = $rule ? max(1, (int)($rule['base_passengers'] ?? $defaultPax)) : $defaultPax;
    $rulePaxDelta = $rule ? (float)($rule['per_passenger_delta'] ?? 0.0) : 0.0;
    $effectivePax = $passengerCount !== null ? max(1, min($maxPax, $passengerCount)) : $defaultPax;

    // 1. Check stop-to-stop fixed fare override first (bidirectional match!)
    if ($pickupLat !== null && $pickupLng !== null && $dropLat !== null && $dropLng !== null) {
        $ovStmt = $db->prepare("SELECT * FROM ride_stop_fares WHERE vehicle_type = ? AND is_active = 1");
        $ovStmt->execute([$vt]);
        foreach ($ovStmt->fetchAll() as $ov) {
            $rad = max(0.2, (float)$ov['radius_km']);
            $fwd = hc_haversine_km($pickupLat, $pickupLng, (float)$ov['from_lat'], (float)$ov['from_lng']) <= $rad
                && hc_haversine_km($dropLat, $dropLng, (float)$ov['to_lat'], (float)$ov['to_lng']) <= $rad;
            $rev = hc_haversine_km($pickupLat, $pickupLng, (float)$ov['to_lat'], (float)$ov['to_lng']) <= $rad
                && hc_haversine_km($dropLat, $dropLng, (float)$ov['from_lat'], (float)$ov['from_lng']) <= $rad;
            if ($fwd || $rev) {
                $ovBasePax = max(1, (int)($ov['base_passengers'] ?? $defaultPax));
                $ovPaxDelta = (float)($ov['per_passenger_delta'] ?? $rulePaxDelta);
                $fare = max(1.0, (float)$ov['fixed_fare'] + (($effectivePax - $ovBasePax) * $ovPaxDelta));
                return [
                    'fare' => round($fare, 0),
                    'vehicle_type' => $vt,
                    'passenger_count' => $effectivePax,
                    'source' => 'stop_override',
                    'override_label' => $ov['from_label'] . ' ↔ ' . $ov['to_label'],
                ];
            }
        }
    }

    // 2. Fallback to dynamic DB distance rule (base + per-km + per-passenger adjustment)
    $baseFare = $rule ? (float)$rule['base_fare'] : ($vt === 'bike' ? 15.0 : ($vt === 'cab' ? 60.0 : ($vt === 'tempo' ? 150.0 : 20.0)));
    $baseDist = $rule ? (float)$rule['base_distance_km'] : ($vt === 'auto' ? 3.0 : 2.0);
    $perKm = $rule ? (float)$rule['per_km_rate'] : ($vt === 'bike' ? 6.0 : ($vt === 'cab' ? 18.0 : ($vt === 'tempo' ? 30.0 : 10.0)));
    $minFare = $rule ? (float)$rule['min_fare'] : $baseFare;
    $nightMult = $rule ? (float)$rule['night_multiplier'] : 1.0;

    $extraKm = max(0.0, $distanceKm - $baseDist);
    $fare = $baseFare + ($extraKm * $perKm) + (($effectivePax - $ruleBasePax) * $rulePaxDelta);
    // Explicitly evaluate night hours in IST (Asia/Kolkata), NOT server UTC!
    $hourIst = (int)(new DateTimeImmutable('now', new DateTimeZone('Asia/Kolkata')))->format('G');
    if ($nightMult > 1.0 && ($hourIst >= 23 || $hourIst < 5)) {
        $fare *= $nightMult;
    }
    if ($rulePaxDelta < 0.0 && $effectivePax < $ruleBasePax) {
        $fare = max(10.0, $fare);
    } else {
        $fare = max($minFare, $fare);
    }

    return [
        'fare' => round($fare, 0),
        'vehicle_type' => $vt,
        'passenger_count' => $effectivePax,
        'source' => 'distance_rule',
        'override_label' => null,
    ];
}

function handleRideFares(string $method, array $subSegments = []): void {
    $db = getDB();
    $action = $subSegments[0] ?? 'fare-config';

    if ($method === 'GET' && $action === 'status') {
        successResponse(function_exists('hc_get_rides_service_status')
            ? hc_get_rides_service_status($db)
            : ['enabled' => true]);
        return;
    }

    if ($method === 'GET' && $action === 'fare-config') {
        $rules = $db->query("SELECT vehicle_type, base_fare, base_distance_km, per_km_rate, per_min_rate, min_fare, night_multiplier, default_passengers, max_passengers, base_passengers, per_passenger_delta FROM ride_fare_rules WHERE is_active = 1 ORDER BY rule_id")->fetchAll();
        $stops = $db->query("SELECT override_id, vehicle_type, from_label, to_label, from_lat, from_lng, to_lat, to_lng, radius_km, fixed_fare, base_passengers, per_passenger_delta FROM ride_stop_fares WHERE is_active = 1 ORDER BY override_id")->fetchAll();
        successResponse([
            'rules' => array_map(fn($r) => [
                'vehicle_type' => (string)$r['vehicle_type'],
                'base_fare' => (float)$r['base_fare'],
                'base_distance_km' => (float)$r['base_distance_km'],
                'per_km_rate' => (float)$r['per_km_rate'],
                'per_min_rate' => (float)$r['per_min_rate'],
                'min_fare' => (float)$r['min_fare'],
                'night_multiplier' => (float)$r['night_multiplier'],
                'default_passengers' => (int)($r['default_passengers'] ?? ($r['vehicle_type'] === 'cab' ? 4 : 3)),
                'max_passengers' => (int)($r['max_passengers'] ?? ($r['vehicle_type'] === 'cab' ? 4 : 3)),
                'base_passengers' => (int)($r['base_passengers'] ?? ($r['vehicle_type'] === 'cab' ? 4 : 3)),
                'per_passenger_delta' => (float)($r['per_passenger_delta'] ?? 0.0),
            ], $rules),
            'stop_fares' => array_map(fn($s) => [
                'override_id' => (int)$s['override_id'],
                'vehicle_type' => (string)$s['vehicle_type'],
                'from_label' => (string)$s['from_label'],
                'to_label' => (string)$s['to_label'],
                'from_lat' => (float)$s['from_lat'],
                'from_lng' => (float)$s['from_lng'],
                'to_lat' => (float)$s['to_lat'],
                'to_lng' => (float)$s['to_lng'],
                'radius_km' => (float)$s['radius_km'],
                'fixed_fare' => (float)$s['fixed_fare'],
                'base_passengers' => (int)($s['base_passengers'] ?? ($s['vehicle_type'] === 'cab' ? 4 : 3)),
                'per_passenger_delta' => (float)($s['per_passenger_delta'] ?? 0.0),
            ], $stops),
        ]);
        return;
    }

    if ($method === 'POST' && $action === 'estimate-fare') {
        $b = getJsonBody();
        $pLat = isset($b['pickup_lat']) ? (float)$b['pickup_lat'] : null;
        $pLng = isset($b['pickup_lng']) ? (float)$b['pickup_lng'] : null;
        $dLat = isset($b['drop_lat']) ? (float)$b['drop_lat'] : null;
        $dLng = isset($b['drop_lng']) ? (float)$b['drop_lng'] : null;
        $pax = isset($b['passenger_count']) ? (int)$b['passenger_count'] : null;
        $dist = isset($b['distance_km']) ? (float)$b['distance_km'] : (
            ($pLat && $pLng && $dLat && $dLng) ? hc_haversine_km($pLat, $pLng, $dLat, $dLng) * 1.25 : 0.0
        );
        successResponse([
            'distance_km' => round($dist, 2),
            'auto' => hc_calculate_dynamic_fare($db, 'auto', $dist, $pLat, $pLng, $dLat, $dLng, $pax),
            'cab' => hc_calculate_dynamic_fare($db, 'cab', $dist, $pLat, $pLng, $dLat, $dLng, $pax),
            'tempo' => hc_calculate_dynamic_fare($db, 'tempo', $dist, $pLat, $pLng, $dLat, $dLng, $pax),
        ]);
        return;
    }

    errorResponse('Ride fare endpoint not found', 404);
}

function handleBookings(string $method, array $subSegments = []): void {
    $db = getDB();
    $subId = $subSegments[0] ?? '';
    $subAction = $subSegments[1] ?? '';

    if ($method === 'POST' && ctype_digit($subId) && $subAction === 'cancel') {
        $authUser = requireAuth();
        $uid = (int)$authUser['user_id'];
        $bid = (int)$subId;
        $body = getJsonBody();
        $reason = trim((string)($body['reason'] ?? 'Cancelled by customer'));
        if ($reason === '') $reason = 'Cancelled by customer';
        $stmt = $db->prepare("SELECT booking_id, user_id, status, assigned_partner_id, pickup_location, drop_location FROM service_bookings WHERE booking_id = ? LIMIT 1");
        $stmt->execute([$bid]);
        $row = $stmt->fetch();
        if (!$row) errorResponse('Booking not found', 404);
        if ((int)$row['user_id'] !== $uid) {
            errorResponse('You are not authorized to cancel this booking.', 403);
        }
        if (!in_array((string)$row['status'], ['pending', 'confirmed', 'accepted', 'in_progress'], true)) {
            errorResponse('This booking cannot be cancelled now.', 400);
        }
        $prevStatus = (string)$row['status'];
        $noteSuffix = ' | Cancelled by customer (' . $prevStatus . '): ' . substr($reason, 0, 140);
        $db->prepare("UPDATE service_bookings SET status = 'cancelled', notes = CONCAT(COALESCE(notes,''), ?) WHERE booking_id = ?")
            ->execute([$noteSuffix, $bid]);

        // Notify assigned driver immediately via FCM HTTP v1 push + dismiss ride permanently for them
        if (function_exists('hc_rtdb_sync_ride')) {
            hc_rtdb_sync_ride($bid, [
                'booking_id' => $bid,
                'user_id' => (string)$uid,
                'assigned_partner_id' => (string)($row['assigned_partner_id'] ?? 0),
                'status' => 'cancelled',
            ]);
        }
        if (function_exists('hc_rtdb_sync_ride_offer') && !empty($row['vehicle_category'])) {
            hc_rtdb_sync_ride_offer((string)$row['vehicle_category'], $bid, null);
        }
        $partnerId = (int)($row['assigned_partner_id'] ?? 0);
        if ($partnerId > 0) {
            $db->prepare("INSERT IGNORE INTO ride_offer_dismissals (booking_id, partner_id, reason) VALUES (?, ?, 'declined')")
                ->execute([$bid, $partnerId]);
            if (function_exists('hc_push_to_partner')) {
                try {
                    hc_push_to_partner(
                        $db,
                        $partnerId,
                        'Ride Cancelled by Customer',
                        'Reason: ' . $reason,
                        [
                            'type' => 'ride_cancelled_by_customer',
                            'booking_id' => (string)$bid,
                            'reason' => $reason,
                            'prev_status' => $prevStatus,
                            'title' => 'Ride Cancelled by Customer',
                            'body' => 'Reason: ' . $reason,
                        ],
                        true
                    );
                } catch (Throwable $e) { /* non-fatal */ }
            }
        } elseif (($row['booking_type'] ?? '') === 'transport' && function_exists('hc_broadcast_fcm_data')) {
            // Unassigned ride cancelled while searching — dismiss notification on all matching drivers' phones
            try {
                $vc = (string)($row['vehicle_category'] ?? 'auto');
                $targetRole = match ($vc) {
                    'bike' => 'bike_rider',
                    'cab' => 'cab_rider',
                    'tempo' => 'tempo_driver',
                    default => 'auto_rider',
                };
                $otherStmt = $db->prepare("
                    SELECT fcm_token
                    FROM partner_profiles
                    WHERE role = ?
                      AND fcm_token IS NOT NULL AND fcm_token != ''
                      AND (is_online = 1 OR updated_at >= DATE_SUB(NOW(), INTERVAL 15 MINUTE))
                    LIMIT 50
                ");
                $otherStmt->execute([$targetRole]);
                $otherTokens = $otherStmt->fetchAll(PDO::FETCH_COLUMN);
                if (!empty($otherTokens)) {
                    hc_broadcast_fcm_data($otherTokens, 'Ride Cancelled', 'Cancelled by customer', [
                        'type' => 'ride_taken',
                        'booking_id' => (string)$bid,
                        'reason' => 'cancelled_by_customer',
                    ]);
                }
            } catch (Throwable $e) { /* non-fatal */ }
        }

        successResponse(['booking_id' => $bid, 'status' => 'cancelled', 'reason' => $reason], 'Ride cancelled');
        return;
    }

    if ($method === 'GET' && ctype_digit($subId)) {
        $authUser = requireAuth();
        $uid = (int)$authUser['user_id'];
        // Auto-expire stale unassigned ride before returning detail
        $db->prepare("UPDATE service_bookings SET status = 'expired' WHERE booking_id = ? AND booking_type = 'transport' AND assigned_partner_id IS NULL AND status IN ('pending','confirmed') AND offer_expires_at IS NOT NULL AND offer_expires_at < NOW()")->execute([(int)$subId]);
        $stmt = $db->prepare("
            SELECT sb.*, p.name AS driver_name, p.phone AS driver_phone, p.vehicle_type AS driver_vehicle,
                   p.vehicle_number AS driver_vehicle_number, p.last_lat AS driver_lat, p.last_lng AS driver_lng, p.rating AS driver_rating
            FROM service_bookings sb
            LEFT JOIN partner_profiles p ON sb.assigned_partner_id = p.partner_id
            WHERE sb.booking_id = ? LIMIT 1
        ");
        $stmt->execute([(int)$subId]);
        $row = $stmt->fetch();
        if (!$row) errorResponse('Booking not found', 404);
        if ((int)$row['user_id'] !== $uid) {
            errorResponse('You are not authorized to view this booking.', 403);
        }
        $out = hingoli_format_booking($row);
        // Only reveal Ride Start PIN once a driver has accepted!
        if ($row['booking_type'] === 'transport' && !in_array($row['status'], ['accepted', 'in_progress', 'completed'], true)) {
            $out['ride_pin'] = null;
        }
        if (!empty($row['assigned_partner_id'])) {
            $out['driver_name'] = $row['driver_name'];
            $out['driver_phone'] = $row['driver_phone'];
            $out['driver_vehicle'] = $row['driver_vehicle'];
            $out['driver_vehicle_number'] = $row['driver_vehicle_number'];
            $out['driver_lat'] = $row['driver_lat'] !== null ? (float)$row['driver_lat'] : null;
            $out['driver_lng'] = $row['driver_lng'] !== null ? (float)$row['driver_lng'] : null;
            $out['driver_rating'] = $row['driver_rating'] !== null ? (float)$row['driver_rating'] : 4.8;
        }
        successResponse($out);
        return;
    }

    if ($method === 'GET') {
        $authUser = requireAuth();
        $uid = (int)$authUser['user_id'];
        $type = getQueryParam('type');
        // Auto-expire stale unassigned transport rides before returning list
        $db->exec("UPDATE service_bookings SET status = 'expired' WHERE booking_type IN ('transport','car_rental','tempo_rental') AND assigned_partner_id IS NULL AND status IN ('pending','confirmed') AND offer_expires_at IS NOT NULL AND offer_expires_at < NOW()");

        $sql = "SELECT * FROM service_bookings WHERE user_id = ?";
        $params = [$uid];
        if ($type) {
            $sql .= " AND booking_type = ?";
            $params[] = $type;
        }
        $sql .= " ORDER BY booking_id DESC LIMIT 40";
        $stmt = $db->prepare($sql);
        $stmt->execute($params);
        $rows = $stmt->fetchAll();
        successResponse(array_map('hingoli_format_booking', $rows));
    } elseif ($method === 'POST') {
        $authUser = requireAuth();
        $userId = (int)$authUser['user_id'];
        $body = getJsonBody();
        $title = trim((string)($body['listing_title'] ?? ''));
        if ($title === '') {
            errorResponse('Title is required', 400);
        }
        $listingId = !empty($body['listing_id']) ? (int)$body['listing_id'] : null;
        if ($listingId !== null) {
            $lChk = $db->prepare("SELECT 1 FROM listings WHERE listing_id = ? LIMIT 1");
            $lChk->execute([$listingId]);
            if (!$lChk->fetchColumn()) {
                $listingId = null;
            }
        }
        $bookingType = in_array(($body['booking_type'] ?? 'service'), ['service', 'doctor', 'transport', 'car_rental', 'tempo_rental', 'quote'], true)
            ? $body['booking_type'] : 'service';
        if ($bookingType === 'transport' && function_exists('hc_get_rides_service_status')) {
            $rideStatus = hc_get_rides_service_status($db);
            if (!$rideStatus['enabled']) {
                errorResponse($rideStatus['message_mr'] ?: $rideStatus['message_en'], 503);
            }
        }
        $selectedItems = trim((string)($body['selected_items'] ?? ''));
        $scheduledDate = trim((string)($body['scheduled_date'] ?? 'Today'));
        $timeSlot = trim((string)($body['time_slot'] ?? '10:00 AM - 12:00 PM'));
        $pickup = trim((string)($body['pickup_location'] ?? ''));
        $drop = trim((string)($body['drop_location'] ?? ''));
        $vehicle = trim((string)($body['vehicle_type'] ?? ''));
        $amount = max(0.0, (float)($body['estimated_amount'] ?? 0));
        $notes = trim((string)($body['notes'] ?? ''));
        $rawPLat = isset($body['pickup_lat']) && $body['pickup_lat'] !== null ? (float)$body['pickup_lat'] : 0.0;
        $rawPLng = isset($body['pickup_lng']) && $body['pickup_lng'] !== null ? (float)$body['pickup_lng'] : 0.0;
        $pickupLat = ($rawPLat >= -90.0 && $rawPLat <= 90.0 && $rawPLat != 0.0) ? $rawPLat : 19.7173;
        $pickupLng = ($rawPLng >= -180.0 && $rawPLng <= 180.0 && $rawPLng != 0.0) ? $rawPLng : 77.1489;
        $dropLat = isset($body['drop_lat']) && $body['drop_lat'] !== null ? (float)$body['drop_lat'] : null;
        $dropLng = isset($body['drop_lng']) && $body['drop_lng'] !== null ? (float)$body['drop_lng'] : null;
        $distanceKm = isset($body['distance_km']) && $body['distance_km'] !== null ? (float)$body['distance_km'] : null;

        // Classify vehicle_category for exact single-role dispatch (bike_rider / auto_rider / cab_rider / tempo_driver)
        $isLiveRide = ($bookingType === 'transport');
        $vehicleCategory = null;
        if (in_array($bookingType, ['transport', 'car_rental', 'tempo_rental'], true)) {
            $needle = strtolower($vehicle . ' ' . $title . ' ' . $bookingType);
            if (str_contains($needle, 'bike') || str_contains($needle, 'moto') || str_contains($needle, 'scooter') || str_contains($needle, 'बाईक')) {
                $vehicleCategory = 'bike';
            } elseif (str_contains($needle, 'tempo') || str_contains($needle, 'ace') || str_contains($needle, 'eicher') || str_contains($needle, 'pickup') || str_contains($needle, 'shift')) {
                $vehicleCategory = 'tempo';
            } elseif (str_contains($needle, 'cab') || str_contains($needle, 'car') || str_contains($needle, 'dzire') || str_contains($needle, 'ertiga') || str_contains($needle, 'innova') || str_contains($needle, 'suv') || str_contains($needle, 'carens') || str_contains($needle, 'traveller') || str_contains($needle, 'urbania')) {
                $vehicleCategory = 'cab';
            } else {
                $vehicleCategory = 'auto';
            }
        }
        $targetRiderRole = match ($vehicleCategory) {
            'bike' => 'bike_rider',
            'tempo' => 'tempo_driver',
            'cab' => 'cab_rider',
            default => 'auto_rider',
        };

        // Server-authoritative dynamic fare calculation (stop-to-stop override OR distance rule + passenger count)
        $passengerCount = null;
        if ($isLiveRide) {
            $maxPaxCap = ($vehicleCategory === 'bike') ? 1 : (($vehicleCategory === 'cab') ? 4 : (($vehicleCategory === 'tempo') ? 2 : 3));
            $rawPax = isset($body['passenger_count']) && $body['passenger_count'] !== null ? (int)$body['passenger_count'] : $maxPaxCap;
            $passengerCount = max(1, min($maxPaxCap, $rawPax));
        }
        if ($isLiveRide && $dropLat !== null && $dropLng !== null && $vehicleCategory !== null) {
            $estDist = ($distanceKm !== null && $distanceKm > 0) ? $distanceKm : (hc_haversine_km($pickupLat, $pickupLng, $dropLat, $dropLng) * 1.25);
            $calc = hc_calculate_dynamic_fare($db, $vehicleCategory, $estDist, $pickupLat, $pickupLng, $dropLat, $dropLng, $passengerCount);
            if ($calc['fare'] > 0) {
                $amount = (float)$calc['fare'];
            }
        }

        // Reuse customer's fixed permanent 4-digit Ride Start PIN & 90s offer TTL for live transport rides
        $ridePin = $isLiveRide ? hc_get_or_create_user_ride_pin($db, $userId) : null;
        $offerExpiresSql = $isLiveRide ? 'DATE_ADD(NOW(), INTERVAL 90 SECOND)' : 'NULL';

        $initialStatus = $isLiveRide ? 'pending' : 'confirmed';
        $stmt = $db->prepare("
            INSERT INTO service_bookings
            (user_id, listing_id, listing_title, booking_type, selected_items, scheduled_date, time_slot,
             pickup_location, drop_location, vehicle_type, vehicle_category, passenger_count, ride_pin, pickup_lat, pickup_lng, drop_lat, drop_lng, distance_km,
             offer_expires_at, estimated_amount, payment_mode, status, notes)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, $offerExpiresSql, ?, 'pay_after_service', ?, ?)
        ");
        $stmt->execute([
            $userId, $listingId, $title, $bookingType, $selectedItems ?: null,
            $scheduledDate ?: null, $timeSlot ?: null, $pickup ?: null, $drop ?: null,
            $vehicle ?: null, $vehicleCategory, $passengerCount, $ridePin, $pickupLat, $pickupLng, $dropLat, $dropLng, $distanceKm,
            $amount, $initialStatus, $notes ?: null
        ]);
        $id = (int)$db->lastInsertId();

        if ($isLiveRide && function_exists('hc_rtdb_sync_ride')) {
            hc_rtdb_sync_ride($id, [
                'booking_id' => $id,
                'user_id' => (string)$userId,
                'assigned_partner_id' => '0',
                'status' => $initialStatus,
                'vehicle_category' => (string)($vehicleCategory ?? ''),
            ]);
            if (function_exists('hc_rtdb_sync_ride_offer') && !empty($vehicleCategory)) {
                hc_rtdb_sync_ride_offer((string)$vehicleCategory, $id, [
                    'booking_id' => $id,
                    'pickup_location' => (string)($pickup ?: 'Hingoli'),
                    'drop_location' => (string)($drop ?: 'Destination'),
                    'estimated_amount' => round((float)$amount, 2),
                    'distance_km' => $distanceKm !== null ? round((float)$distanceKm, 2) : 0,
                ]);
            }
        }

        // Dispatch proximity alert using live Firebase RTDB captain coordinates (zero MySQL GPS polling!)
        $notifiedCount = 0;
        if ($isLiveRide) {
            $radiusRaw = $db->query("SELECT config_value FROM app_config WHERE config_key = 'captain_dispatch_radius_km' LIMIT 1")->fetchColumn();
            $radiusKm = $radiusRaw !== false ? max(0.5, (float)$radiusRaw) : 3.0;
            $nearbyCaptains = [];
            $rtdbCaps = function_exists('hc_rtdb_get') ? hc_rtdb_get('hc_live/captains') : null;
            if (is_array($rtdbCaps) && !empty($rtdbCaps)) {
                $nowMs = (int)(microtime(true) * 1000);
                $candIds = [];
                foreach ($rtdbCaps as $cKey => $cap) {
                    if (!is_array($cap)) continue;
                    if ((string)($cap['role'] ?? '') !== $targetRiderRole) continue;
                    $upd = (int)($cap['updated_at'] ?? 0);
                    if ($upd > 0 && ($nowMs - $upd) > 300000) continue;
                    $cLat = (float)($cap['lat'] ?? 0);
                    $cLng = (float)($cap['lng'] ?? 0);
                    if ($cLat == 0.0 || $cLng == 0.0) continue;
                    $dLat = deg2rad($cLat - (float)$pickupLat);
                    $dLon = deg2rad($cLng - (float)$pickupLng);
                    $a = sin($dLat / 2) * sin($dLat / 2) + cos(deg2rad((float)$pickupLat)) * cos(deg2rad($cLat)) * sin($dLon / 2) * sin($dLon / 2);
                    $distKm = 6371.0 * 2 * atan2(sqrt($a), sqrt(max(0.0, 1 - $a)));
                    if ($distKm <= $radiusKm) {
                        $candIds[] = ['partner_id' => (int)($cap['partner_id'] ?? $cKey), 'dist_km' => $distKm];
                    }
                }
                usort($candIds, fn($x, $y) => $x['dist_km'] <=> $y['dist_km']);
                $candIds = array_slice($candIds, 0, 15);
                if (!empty($candIds)) {
                    $idsOnly = array_column($candIds, 'partner_id');
                    $ph = implode(',', array_fill(0, count($idsOnly), '?'));
                    $tokSt = $db->prepare("SELECT p.partner_id, p.name, COALESCE(t.fcm_token, p.fcm_token) AS fcm_token FROM partner_profiles p LEFT JOIN partner_fcm_tokens t ON t.partner_id = p.partner_id WHERE p.partner_id IN ($ph) AND p.is_online = 1 AND p.phone NOT IN ('9000000001','9000000002','9000000003','9000000004','9000000005','9000000006','9000000007','9000000008','9000000009','9000000010','9999999999','9595340264','9595340265')");
                    $tokSt->execute($idsOnly);
                    $nearbyCaptains = $tokSt->fetchAll();
                }
            }
            $notifiedCount = count($nearbyCaptains);

            if (function_exists('sendFcmNotification')) {
                $fareLabel = '₹' . (int)round($amount);
                $distLabel = $distanceKm ? sprintf('%.1f km', $distanceKm) : 'Local';
                $msgTitle = "New Ride Nearby • $fareLabel ($distLabel)";
                $msgBody = "Pickup: " . ($pickup ?: 'Hingoli') . " → Drop: " . ($drop ?: 'Destination');
                foreach ($nearbyCaptains as $cap) {
                    if (!empty($cap['fcm_token'])) {
                        try {
                            sendFcmNotification((string)$cap['fcm_token'], $msgTitle, $msgBody, [
                                'type' => 'new_ride',
                                'booking_id' => (string)$id,
                                'fare' => (string)$amount,
                                'distance_km' => (string)($distanceKm ?? 0),
                                'pickup' => $pickup,
                                'drop' => $drop,
                            ]);
                        } catch (Throwable $e) {
                            error_log('Captain FCM dispatch error: ' . $e->getMessage());
                        }
                    }
                }
            }
        }

        $row = $db->query("SELECT * FROM service_bookings WHERE booking_id = " . $id)->fetch();
        $out = hingoli_format_booking($row);
        if ($isLiveRide) {
            // Never reveal Ride Start PIN until a rider accepts!
            $out['ride_pin'] = null;
        }
        $out['nearby_captains_notified'] = $notifiedCount;
        $msg = $isLiveRide
            ? "Searching for a nearby driver... ($notifiedCount drivers alerted)"
            : 'Booking confirmed (Pay After Service)';
        successResponse($out, $msg, 201);
    } else {
        errorResponse('Method not allowed', 405);
    }
}

function handleNearby(string $method): void {
    if ($method !== 'GET') {
        errorResponse('Method not allowed', 405);
    }
    $db = getDB();
    $lat = (float)(getQueryParam('lat', 19.7173));
    $lng = (float)(getQueryParam('lng', 77.1489));
    $filter = (string)getQueryParam('filter', 'all');
    $city = getQueryParam('city');

    $sql = "
        SELECT l.listing_id, l.listing_type, l.title, l.description,
               l.category_id, l.subcategory_id, l.location, l.city, l.state,
               l.latitude, l.longitude, l.main_image_url, l.user_id,
               l.is_verified, l.is_featured, l.view_count, l.review_count,
               l.avg_rating, l.created_at,
               l.subscription_status, l.subscription_fee, COALESCE(l.bid_amount, 0) AS bid_amount,
               COALESCE(l.bid_positions, 0) AS bid_positions,
               c.name AS category_name,
               (6371 * ACOS(
                    LEAST(1.0, GREATEST(-1.0,
                        COS(RADIANS(?)) * COS(RADIANS(COALESCE(l.latitude, 19.7173))) *
                        COS(RADIANS(COALESCE(l.longitude, 77.1489)) - RADIANS(?)) +
                        SIN(RADIANS(?)) * SIN(RADIANS(COALESCE(l.latitude, 19.7173)))
                    ))
               )) AS distance_km
        FROM listings l
        LEFT JOIN categories c ON l.category_id = c.category_id
        WHERE l.status = 'active'
    ";
    $params = [$lat, $lng, $lat];

    if ($city) {
        $sql .= " AND l.city = ?";
        $params[] = $city;
    }

    switch ($filter) {
        case 'verified':
            $sql .= " AND l.is_verified = 1";
            break;
        case 'top_rated':
            $sql .= " AND l.avg_rating >= 4.0";
            break;
        case 'food':
            $sql .= " AND (l.category_id = 150086 OR l.subcategory_id IN (SELECT category_id FROM categories WHERE parent_id = 150086))";
            break;
        case 'health':
            $sql .= " AND (l.category_id IN (150089, 120004) OR l.subcategory_id IN (SELECT category_id FROM categories WHERE parent_id IN (150089, 120004)))";
            break;
        case 'services':
            $sql .= " AND l.listing_type = 'services'";
            break;
        case 'b2b':
            $sql .= " AND (l.category_id = 150200 OR l.subcategory_id IN (SELECT category_id FROM categories WHERE parent_id = 150200))";
            break;
    }

    $sql .= " ORDER BY COALESCE(l.bid_amount, 0) DESC, distance_km ASC, l.created_at ASC LIMIT 40";
    $stmt = $db->prepare($sql);
    $stmt->execute($params);
    $rows = $stmt->fetchAll();

    $out = [];
    foreach ($rows as $idx => $l) {
        $dist = round((float)($l['distance_km'] ?? 0.4), 2);
        $out[] = [
            'listing_id' => (int)$l['listing_id'],
            'listing_type' => $l['listing_type'],
            'title' => $l['title'],
            'description' => $l['description'],
            'category_id' => (int)$l['category_id'],
            'subcategory_id' => $l['subcategory_id'] ? (int)$l['subcategory_id'] : null,
            'category_name' => $l['category_name'],
            'location' => $l['location'],
            'city' => $l['city'],
            'state' => $l['state'],
            'latitude' => $l['latitude'] ? (float)$l['latitude'] : 19.7173,
            'longitude' => $l['longitude'] ? (float)$l['longitude'] : 77.1489,
            'main_image_url' => $l['main_image_url'],
            'is_verified' => (bool)$l['is_verified'],
            'is_featured' => (bool)$l['is_featured'],
            'subscription_status' => $l['subscription_status'] ?? 'none',
            'bid_amount' => (float)$l['bid_amount'],
            'bid_positions' => (int)$l['bid_positions'],
            'rank_position' => $idx + 1,
            'view_count' => (int)$l['view_count'],
            'review_count' => (int)$l['review_count'],
            'avg_rating' => (float)$l['avg_rating'],
            'distance_km' => $dist,
            'created_at' => $l['created_at']
        ];
    }
    successResponse($out);
}

function handleFavorites(string $method, array $segments): void {
    $db = getDB();
    $authUser = requireAuth();
    $userId = (int)$authUser['user_id'];
    $action = $segments[0] ?? '';

    if ($method === 'GET') {
        $stmt = $db->prepare("
            SELECT l.listing_id, l.listing_type, l.title, l.description, l.category_id, l.subcategory_id,
                   l.location, l.city, l.state, l.main_image_url, l.is_verified, l.is_featured,
                   l.subscription_status, COALESCE(l.bid_amount, 0) AS bid_amount,
                   l.view_count, l.review_count, l.avg_rating, l.created_at,
                   c.name AS category_name
            FROM favorites f
            JOIN listings l ON f.listing_id = l.listing_id
            LEFT JOIN categories c ON l.category_id = c.category_id
            WHERE f.user_id = ? AND l.status = 'active'
            ORDER BY f.created_at DESC
        ");
        $stmt->execute([$userId]);
        $rows = $stmt->fetchAll();
        successResponse(array_map(fn($l) => [
            'listing_id' => (int)$l['listing_id'],
            'listing_type' => $l['listing_type'],
            'title' => $l['title'],
            'description' => $l['description'],
            'category_id' => (int)$l['category_id'],
            'subcategory_id' => $l['subcategory_id'] ? (int)$l['subcategory_id'] : null,
            'category_name' => $l['category_name'],
            'location' => $l['location'],
            'city' => $l['city'],
            'state' => $l['state'],
            'main_image_url' => $l['main_image_url'],
            'is_verified' => (bool)$l['is_verified'],
            'is_featured' => (bool)$l['is_featured'],
            'subscription_status' => $l['subscription_status'] ?? 'none',
            'bid_amount' => (float)$l['bid_amount'],
            'view_count' => (int)$l['view_count'],
            'review_count' => (int)$l['review_count'],
            'avg_rating' => (float)$l['avg_rating'],
            'created_at' => $l['created_at']
        ], $rows));
    } elseif ($method === 'POST' && $action === 'toggle') {
        $body = getJsonBody();
        $listingId = (int)($body['listing_id'] ?? 0);
        if ($listingId <= 0) {
            errorResponse('listing_id is required', 400);
        }
        $chk = $db->prepare("SELECT COUNT(*) FROM favorites WHERE user_id = ? AND listing_id = ?");
        $chk->execute([$userId, $listingId]);
        if ((int)$chk->fetchColumn() > 0) {
            $db->prepare("DELETE FROM favorites WHERE user_id = ? AND listing_id = ?")->execute([$userId, $listingId]);
            successResponse(['listing_id' => $listingId, 'is_favorite' => false]);
        } else {
            $db->prepare("INSERT INTO favorites (user_id, listing_id) VALUES (?, ?)")->execute([$userId, $listingId]);
            successResponse(['listing_id' => $listingId, 'is_favorite' => true]);
        }
    } else {
        errorResponse('Method not allowed', 405);
    }
}

function handlePartnerDashboard(string $method): void {
    if ($method !== 'GET') {
        errorResponse('Method not allowed', 405);
    }
    $authUser = requireAuth();
    $authUid = (int)$authUser['user_id'];
    $db = getDB();
    $activePlans = (int)$db->query("SELECT COUNT(*) FROM listings WHERE subscription_status = 'active' AND status = 'active'")->fetchColumn();
    $boostedCount = (int)$db->query("SELECT COUNT(*) FROM listings WHERE bid_amount > 0 AND status = 'active'")->fetchColumn();
    $totalViews = (int)$db->query("SELECT COALESCE(SUM(view_count), 0) FROM listings WHERE status = 'active'")->fetchColumn();
    $totalEnquiries = (int)$db->query("SELECT COUNT(*) FROM enquiries")->fetchColumn();
    $totalBookings = (int)$db->query("SELECT COUNT(*) FROM service_bookings")->fetchColumn();
    $ordersRevenue = (float)$db->query("SELECT COALESCE(SUM(amount), 0) FROM listing_boost_orders WHERE status = 'active'")->fetchColumn();
    $revenueTotal = $ordersRevenue > 0 ? $ordersRevenue : (($activePlans * 199.0) + ($boostedCount * 99.0));

    $listings = $db->query("
        SELECT l.listing_id, l.listing_type, l.title, l.location, l.city, l.main_image_url,
               l.is_verified, l.is_featured, l.subscription_status, l.subscription_fee,
               COALESCE(l.bid_amount, 0) AS bid_amount, COALESCE(l.bid_positions, 0) AS bid_positions,
               l.view_count, l.review_count, l.avg_rating, l.created_at,
               c.name AS category_name
        FROM listings l
        LEFT JOIN categories c ON l.category_id = c.category_id
        WHERE l.status = 'active' AND l.listing_type IN ('business', 'services')
        ORDER BY COALESCE(l.bid_amount, 0) DESC, l.created_at ASC
        LIMIT 20
    ")->fetchAll();

    // Only include the authenticated user's own bookings (never leak others' bookings or Ride PINs!)
    $rbStmt = $db->prepare("SELECT * FROM service_bookings WHERE user_id = ? ORDER BY booking_id DESC LIMIT 10");
    $rbStmt->execute([$authUid]);
    $recentBookings = $rbStmt->fetchAll();

    $formattedListings = [];
    foreach ($listings as $idx => $l) {
        $formattedListings[] = [
            'listing_id' => (int)$l['listing_id'],
            'listing_type' => $l['listing_type'],
            'title' => $l['title'],
            'category_id' => 0,
            'category_name' => $l['category_name'],
            'location' => $l['location'],
            'city' => $l['city'],
            'main_image_url' => $l['main_image_url'],
            'is_verified' => (bool)$l['is_verified'],
            'is_featured' => (bool)$l['is_featured'],
            'subscription_status' => $l['subscription_status'] ?? 'none',
            'subscription_fee' => (float)($l['subscription_fee'] ?? 199),
            'bid_amount' => (float)$l['bid_amount'],
            'bid_positions' => (int)$l['bid_positions'],
            'rank_position' => $idx + 1,
            'view_count' => (int)$l['view_count'],
            'review_count' => (int)$l['review_count'],
            'avg_rating' => (float)$l['avg_rating'],
            'created_at' => $l['created_at']
        ];
    }

    successResponse([
        'active_plans' => $activePlans,
        'boosted_count' => $boostedCount,
        'total_views' => $totalViews,
        'total_enquiries' => $totalEnquiries,
        'total_bookings' => $totalBookings,
        'platform_revenue' => $revenueTotal,
        'monthly_fee' => 199.0,
        'bid_step_fee' => 99.0,
        'old_listing_fee' => 0.0,
        'listings' => $formattedListings,
        'recent_bookings' => array_map('hingoli_format_booking', $recentBookings)
    ]);
}

function handleAccountDeletionRequest(string $method): void {
    if ($method !== 'POST') {
        errorResponse('Method not allowed', 405);
    }
    $db = getDB();
    $body = getJsonBody();
    $phone = preg_replace('/\s+/', '', trim((string)($body['phone'] ?? '')));
    $fullName = trim((string)($body['full_name'] ?? ''));
    $reason = trim((string)($body['reason'] ?? 'User requested via Play Console Deletion URL'));
    $notes = trim((string)($body['notes'] ?? ''));

    if ($phone === '' || strlen(preg_replace('/\D/', '', $phone)) < 10) {
        errorResponse('Please enter a valid 10-digit registered mobile number.', 400);
    }

    $last10 = substr(preg_replace('/\D/', '', $phone), -10);
    // Indexed exact lookup first (hits idx_phone_active); fallback handles legacy formatted rows
    $userStmt = $db->prepare("SELECT user_id FROM users WHERE phone IN (?, ?, ?) LIMIT 1");
    $userStmt->execute([$phone, $last10, '+91' . $last10]);
    $matchedUserId = $userStmt->fetchColumn();
    if (!$matchedUserId) {
        $fallbackStmt = $db->prepare("SELECT user_id FROM users WHERE RIGHT(REPLACE(REPLACE(phone, ' ', ''), '+91', ''), 10) = ? LIMIT 1");
        $fallbackStmt->execute([$last10]);
        $matchedUserId = $fallbackStmt->fetchColumn();
    }

    $stmt = $db->prepare("
        INSERT INTO account_deletion_requests (user_id, phone, full_name, reason, notes, source, status)
        VALUES (?, ?, ?, ?, ?, 'web_form', 'pending')
    ");
    $stmt->execute([
        $matchedUserId ? (int)$matchedUserId : null,
        $phone,
        $fullName ?: null,
        $reason ?: 'User requested account deletion',
        $notes ?: null
    ]);
    $requestId = (int)$db->lastInsertId();

    successResponse([
        'request_id' => $requestId,
        'phone' => $phone,
        'status' => 'pending',
        'sla_days' => 7
    ], 'Account & data deletion request submitted. Reference ID #' . $requestId . ' will be processed within 7 business days.', 201);
}
