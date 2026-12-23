<?php
declare(strict_types=1);

/**
 * Hingoli Connect Partner API v1 (com.hellohingoli.info)
 * Strictly Isolated Single-Role Architecture (8 Immutable Roles):
 *   - auto_rider, cab_rider, tempo_driver  -> Dedicated Rider app (live map, 30s offer, PIN, history)
 *   - delivery_boy                         -> Dedicated Bazaar Delivery Boy app (packed orders, pickup->drop)
 *   - travel_agency                        -> Agency listings, fleet & rates, own trip bookings/chats
 *   - service_provider                     -> Own service bookings, rich unit-priced rate catalog, chats
 *   - shop_seller                          -> Own Bazaar products & own shop orders (pending->packed), chats
 *   - business_directory                   -> Own directory listing, leads/chats, own job postings
 */

const HC_PARTNER_ROLES = [
    'bike_rider', 'auto_rider', 'cab_rider', 'tempo_driver', 'delivery_boy',
    'travel_agency', 'service_provider', 'shop_seller', 'business_directory',
    'real_estate', 'sell_old',
];
const HC_RIDER_ROLES = ['bike_rider', 'auto_rider', 'cab_rider', 'tempo_driver'];
const HC_PRICE_UNITS = [
    'per_service', 'per_day', 'per_hour', 'per_visit',
    'per_sqft', 'per_point', 'starting_from',
];

function hc_partner_auth(): array {
    $payload = getAuthUser();
    if (!$payload || ($payload['scope'] ?? '') !== 'partner' || ($payload['type'] ?? 'access') === 'refresh') {
        errorResponse('Unauthorized. Please log in with Mobile Number and PIN.', 401);
    }
    $db = getDB();
    $partnerId = (int)($payload['partner_id'] ?? 0);
    if ($partnerId > 0) {
        $stmt = $db->prepare("SELECT * FROM partner_profiles WHERE partner_id = ? LIMIT 1");
        $stmt->execute([$partnerId]);
        $row = $stmt->fetch();
        if ($row) {
            if (strtolower((string)($row['kyc_status'] ?? '')) === 'rejected') {
                errorResponse('Your partner account has been suspended or KYC was rejected. Contact support.', 403);
            }
            return $row;
        }
    }
    errorResponse('Partner profile not found. Please contact Hingoli Connect team.', 401);
}

function hc_require_roles(array $partner, array $allowed): void {
    $role = (string)($partner['role'] ?? '');
    if (!in_array($role, $allowed, true)) {
        errorResponse(
            'Access denied for your account role (' . $role . '). This feature belongs to a different partner role.',
            403
        );
    }
}

function hc_rider_vehicle_category(string $role): string {
    return match ($role) {
        'bike_rider' => 'bike',
        'cab_rider' => 'cab',
        'tempo_driver' => 'tempo',
        default => 'auto',
    };
}

function hc_format_partner(array $p): array {
    return [
        'partner_id' => (int)$p['partner_id'],
        'user_id' => $p['user_id'] ? (int)$p['user_id'] : null,
        'phone' => (string)$p['phone'],
        'name' => (string)$p['name'],
        'role' => (string)$p['role'],
        'secondary_roles' => [], // Strict single-role isolation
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
        'wallet_balance' => (float)($p['wallet_balance'] ?? 0.0),
        'created_at' => $p['created_at'] ?? null,
    ];
}

function handlePartnerApi(string $method, array $segments): void {
    $section = $segments[0] ?? '';
    $sub = $segments[1] ?? '';
    $sub2 = $segments[2] ?? '';
    $sub3 = $segments[3] ?? '';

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
            if ($sub === 'register' && $method === 'POST') {
                hc_partner_register();
                return;
            }
            if ($sub === 'change-pin' && $method === 'POST') {
                hc_partner_change_pin(hc_partner_auth());
                return;
            }
            if ($sub === 'reviewer-login' && $method === 'POST') {
                hc_partner_reviewer_login();
                return;
            }
            if (($sub === 'send-otp' || $sub === 'verify-otp') && $method === 'POST') {
                errorResponse('OTP login is disabled. Please login with Mobile Number and PIN.', 403);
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

        case 'fcm-token':
            if ($method !== 'POST') errorResponse('Method not allowed', 405);
            $partner = hc_partner_auth();
            $body = getJsonBody();
            $tok = trim((string)($body['fcm_token'] ?? ''));
            if ($tok === '') errorResponse('fcm_token required', 400);
            $dev = trim((string)($body['device_info'] ?? '')) ?: null;
            if (function_exists('hc_upsert_partner_fcm_token')) {
                hc_upsert_partner_fcm_token(getDB(), (int)$partner['partner_id'], $tok, $dev);
            } else {
                getDB()->prepare("UPDATE partner_profiles SET fcm_token = ? WHERE partner_id = ?")
                    ->execute([$tok, (int)$partner['partner_id']]);
            }
            successResponse(['saved' => true], 'FCM token registered');
            return;

        case 'config':
            if ($method !== 'GET') errorResponse('Method not allowed', 405);
            hc_partner_get_config(hc_partner_auth());
            return;

        case 'pass':
            if ($sub === 'activate' && $method === 'POST') {
                $partner = hc_partner_auth();
                hc_require_roles($partner, HC_RIDER_ROLES);
                hc_partner_activate_pass($partner);
                return;
            }
            errorResponse('Endpoint not found', 404);

        case 'pending-edits':
            if ($method !== 'GET') errorResponse('Method not allowed', 405);
            hc_partner_get_pending_edits(hc_partner_auth());
            return;

        // Rider-only live dispatch endpoints
        case 'rides':
            $partner = hc_partner_auth();
            hc_require_roles($partner, HC_RIDER_ROLES);
            if ($method === 'GET' && $sub === 'nearby') {
                hc_partner_rides_nearby($partner);
            } elseif ($method === 'GET' && $sub === 'today') {
                hc_partner_rides_today($partner);
            } elseif ($method === 'GET' && $sub === 'history') {
                hc_partner_rides_history($partner);
            } elseif ($method === 'GET' && $sub === 'daily-target') {
                hc_partner_rides_daily_target($partner);
            } elseif ($method === 'POST' && ctype_digit($sub) && $sub2 === 'accept') {
                hc_partner_ride_accept($partner, (int)$sub);
            } elseif ($method === 'POST' && ctype_digit($sub) && $sub2 === 'decline') {
                hc_partner_ride_decline($partner, (int)$sub);
            } elseif ($method === 'POST' && ctype_digit($sub) && $sub2 === 'arrived') {
                hc_partner_ride_arrived($partner, (int)$sub);
            } elseif ($method === 'POST' && ctype_digit($sub) && $sub2 === 'start') {
                hc_partner_ride_start($partner, (int)$sub);
            } elseif ($method === 'POST' && ctype_digit($sub) && $sub2 === 'complete') {
                hc_partner_ride_complete($partner, (int)$sub);
            } elseif ($method === 'POST' && ctype_digit($sub) && $sub2 === 'cancel') {
                hc_partner_ride_cancel($partner, (int)$sub);
            } else {
                errorResponse('Endpoint not found', 404);
            }
            return;

        // Delivery-Boy-only Bazaar shopping order dispatch endpoints
        case 'deliveries':
            $partner = hc_partner_auth();
            hc_require_roles($partner, ['delivery_boy']);
            if ($method === 'GET' && $sub === 'nearby') {
                hc_partner_deliveries_nearby($partner);
            } elseif ($method === 'GET' && $sub === 'history') {
                hc_partner_deliveries_history($partner);
            } elseif ($method === 'POST' && ctype_digit($sub) && $sub2 === 'accept') {
                hc_partner_delivery_accept($partner, (int)$sub);
            } elseif ($method === 'POST' && ctype_digit($sub) && $sub2 === 'decline') {
                hc_partner_delivery_decline($partner, (int)$sub);
            } elseif ($method === 'POST' && ctype_digit($sub) && $sub2 === 'pickup') {
                hc_partner_delivery_pickup($partner, (int)$sub);
            } elseif ($method === 'POST' && ctype_digit($sub) && $sub2 === 'complete') {
                hc_partner_delivery_complete($partner, (int)$sub);
            } else {
                errorResponse('Endpoint not found', 404);
            }
            return;

        // Delivery-Boy-only Xerox & Print Order dispatch endpoints
        case 'print-orders':
            $partner = hc_partner_auth();
            hc_require_roles($partner, ['delivery_boy']);
            if ($method === 'GET' && $sub === '') {
                hc_partner_print_orders_list($partner);
            } elseif ($method === 'POST' && ctype_digit($sub) && $sub2 === 'accept') {
                hc_partner_print_order_accept($partner, (int)$sub);
            } elseif ($method === 'POST' && ctype_digit($sub) && $sub2 === 'decline') {
                hc_partner_print_order_decline($partner, (int)$sub);
            } elseif ($method === 'POST' && ctype_digit($sub) && $sub2 === 'status') {
                hc_partner_print_order_status($partner, (int)$sub);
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
            hc_require_roles($partner, ['travel_agency', 'service_provider', 'business_directory']);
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
                hc_require_roles($partner, ['shop_seller']);
                hc_partner_catalog_products($method, $partner, $sub2, $sub3);
            } elseif ($sub === 'fleet') {
                hc_require_roles($partner, ['travel_agency']);
                hc_partner_catalog_fleet($method, $partner, $sub2, $sub3);
            } elseif ($sub === 'rate-card') {
                hc_require_roles($partner, ['service_provider', 'business_directory']);
                hc_partner_catalog_rate_card($method, $partner, $sub2, $sub3);
            } else {
                errorResponse('Endpoint not found', 404);
            }
            return;

        case 'orders':
            $partner = hc_partner_auth();
            hc_require_roles($partner, ['shop_seller']);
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

        case 'wallet':
            $partner = hc_partner_auth();
            if ($method === 'GET' && $sub === '') {
                hc_partner_wallet_get($partner);
            } elseif ($method === 'POST' && $sub === 'withdraw') {
                hc_partner_wallet_withdraw($partner);
            } else {
                errorResponse('Endpoint not found', 404);
            }
            return;

        case 'kyc':
            if ($method !== 'POST') errorResponse('Method not allowed', 405);
            hc_partner_submit_kyc(hc_partner_auth());
            return;

        case 'inbox':
            if ($method !== 'GET') errorResponse('Method not allowed', 405);
            $partner = hc_partner_auth();
            hc_require_roles($partner, ['travel_agency', 'service_provider', 'shop_seller', 'business_directory']);
            hc_partner_get_inbox($partner);
            return;

        case 'listings':
            $partner = hc_partner_auth();
            hc_require_roles($partner, ['travel_agency', 'service_provider', 'shop_seller', 'business_directory']);
            hc_partner_listings($method, $partner, $sub, $sub2);
            return;

        case 'jobs':
            $partner = hc_partner_auth();
            hc_require_roles($partner, ['business_directory']);
            hc_partner_jobs($method, $partner, $sub);
            return;

        case 'reviews':
            $partner = hc_partner_auth();
            hc_require_roles($partner, ['travel_agency', 'service_provider', 'shop_seller', 'business_directory']);
            hc_partner_reviews($method, $partner, $sub, $sub2);
            return;

        case 'real-estate':
            $partner = hc_partner_auth();
            hc_require_roles($partner, ['real_estate']);
            hc_partner_real_estate($method, $partner, $sub, $sub2);
            return;

        case 'old-products':
            $partner = hc_partner_auth();
            hc_require_roles($partner, ['sell_old']);
            hc_partner_old_products($method, $partner, $sub, $sub2);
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
    $pin = (string)($body['pin'] ?? ($body['password'] ?? ''));

    if (strlen($phone) !== 10 || $pin === '') {
        errorResponse('Enter a valid 10-digit mobile number and 4-digit PIN.', 400);
    }

    // Brute-force guard (5 wrong PIN attempts per 15 min per phone via APCu)
    $useApcu = function_exists('apcu_enabled') && apcu_enabled();
    $failKey = "hc_pin_fail_{$phone}";
    if ($useApcu && (int)apcu_fetch($failKey) >= 5) {
        errorResponse('Too many wrong PIN attempts. Please try again after 15 minutes.', 429);
    }

    $db = getDB();
    $stmt = $db->prepare("SELECT * FROM partner_profiles WHERE phone = ? LIMIT 1");
    $stmt->execute([$phone]);
    $partner = $stmt->fetch();

    if (!$partner) {
        errorResponse('You are not registered. Please contact Hingoli Connect team.', 403);
    }

    $storedHash = (string)($partner['password_hash'] ?? '');
    if ($storedHash === '' || !password_verify($pin, $storedHash)) {
        if ($useApcu) {
            apcu_store($failKey, (int)apcu_fetch($failKey) + 1, 900);
        }
        errorResponse('Invalid mobile number or PIN.', 401);
    }

    if ($useApcu) {
        apcu_delete($failKey);
    }

    $accessToken = generateJWT([
        'partner_id' => (int)$partner['partner_id'],
        'user_id' => $partner['user_id'] ? (int)$partner['user_id'] : null,
        'phone' => $phone,
        'role' => $partner['role'],
        'scope' => 'partner',
        'type' => 'access',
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

function hc_partner_change_pin(array $partner): void {
    $body = getJsonBody();
    $current = (string)($body['current_pin'] ?? ($body['current_password'] ?? ''));
    $newPin = trim((string)($body['new_pin'] ?? ''));
    if (!preg_match('/^\d{4}$/', $newPin)) {
        errorResponse('New PIN must be exactly 4 digits.', 400);
    }
    $phone = (string)($partner['phone'] ?? '');
    $useApcu = function_exists('apcu_enabled') && apcu_enabled();
    $failKey = "hc_chgpin_fail_{$phone}";
    if ($useApcu && (int)apcu_fetch($failKey) >= 5) {
        errorResponse('Too many wrong attempts. Please try again after 15 minutes.', 429);
    }
    $storedHash = (string)($partner['password_hash'] ?? '');
    if ($storedHash === '' || !password_verify($current, $storedHash)) {
        if ($useApcu) {
            apcu_store($failKey, (int)apcu_fetch($failKey) + 1, 900);
        }
        errorResponse('Current PIN is incorrect.', 401);
    }
    if ($useApcu) {
        apcu_delete($failKey);
    }
    $db = getDB();
    $db->prepare("UPDATE partner_profiles SET password_hash = ?, updated_at = NOW() WHERE partner_id = ?")
        ->execute([password_hash($newPin, PASSWORD_DEFAULT), (int)$partner['partner_id']]);
    successResponse(['ok' => true], 'Login PIN updated successfully');
}

function hc_partner_register(): void {
    $body = getJsonBody();
    $phone = hc_partner_normalize_phone((string)($body['phone'] ?? ''));
    $name = trim((string)($body['name'] ?? ''));
    $roleRaw = strtolower(trim((string)($body['role'] ?? '')));
    $role = match ($roleRaw) {
        'bike', 'bike_driver', 'bike_rider', 'captain_bike' => 'bike_rider',
        'auto', 'auto_driver', 'auto_rider' => 'auto_rider',
        'cab', 'cab_driver', 'cab_rider' => 'cab_rider',
        'tempo', 'tempo_driver' => 'tempo_driver',
        'delivery', 'delivery_boy' => 'delivery_boy',
        'travel', 'travel_agency' => 'travel_agency',
        'service', 'service_provider' => 'service_provider',
        'shop', 'shop_seller' => 'shop_seller',
        'business', 'business_directory' => 'business_directory',
        'real_estate', 'realestate', 'property' => 'real_estate',
        'sell_old', 'old_seller', 'old' => 'sell_old',
        default => '',
    };
    $name = mb_substr(preg_replace('/\s+/', ' ', trim((string)($body['name'] ?? ''))), 0, 120);
    $businessName = mb_substr(preg_replace('/\s+/', ' ', trim((string)($body['business_name'] ?? ''))), 0, 160);
    $address = mb_substr(preg_replace('/\s+/', ' ', trim((string)($body['address'] ?? ''))), 0, 255);
    $vehicleType = mb_substr(preg_replace('/\s+/', ' ', trim((string)($body['vehicle_type'] ?? ''))), 0, 80);
    $vehicleNumber = substr(strtoupper(preg_replace('/[^A-Za-z0-9-]/', '', trim((string)($body['vehicle_number'] ?? '')))), 0, 40);
    $identityType = strtolower(preg_replace('/[^a-z_]/', '', trim((string)($body['identity_type'] ?? 'aadhaar'))));
    $identityNumber = strtoupper(preg_replace('/[^A-Za-z0-9]/', '', trim((string)($body['identity_number'] ?? ''))));
    $password = (string)($body['pin'] ?? ($body['password'] ?? ''));
    $photoB64 = (string)($body['kyc_photo_base64'] ?? '');
    $selfieB64 = (string)($body['selfie_photo_base64'] ?? '');
    $vehiclePhotoB64 = (string)($body['vehicle_photo_base64'] ?? '');

    $tier1Roles = ['real_estate', 'sell_old'];
    $tier2Roles = ['service_provider', 'business_directory', 'shop_seller', 'travel_agency'];
    $tier3Roles = ['bike_rider', 'auto_rider', 'cab_rider', 'tempo_driver', 'delivery_boy'];
    $isTier1 = in_array($role, $tier1Roles, true);
    $isTier2 = in_array($role, $tier2Roles, true);
    $isTier3 = in_array($role, $tier3Roles, true);

    if (strlen($phone) !== 10) errorResponse('Please enter a valid 10-digit mobile number.', 400);
    if (mb_strlen($name) < 3) errorResponse('Please enter your full name (min 3 characters).', 400);
    if ($role === '' || !in_array($role, HC_PARTNER_ROLES, true)) {
        errorResponse('Please select a valid partner role.', 400);
    }
    if (strlen($password) < 4) {
        errorResponse('Please enter a 4-digit numeric PIN.', 400);
    }
    if (mb_strlen($address) < 2) {
        errorResponse('Please enter your address or Hingoli area.', 400);
    }

    if ($isTier2 && mb_strlen($businessName) < 2) {
        errorResponse('Please enter your business or shop name.', 400);
    }

    if ($isTier3) {
        // Tier 3 (Safety-critical transport): Driving License first (Aadhaar NOT required!)
        if (!in_array($identityType, ['driving_license', 'aadhaar', 'pan'], true)) {
            $identityType = 'driving_license';
        }
        if ($identityNumber === '' || strlen($identityNumber) < 6) {
            errorResponse('Please enter a valid Driving License number.', 400);
        }
        if ($identityType === 'aadhaar' && !preg_match('/^\d{12}$/', $identityNumber)) {
            errorResponse('Aadhaar number must be exactly 12 digits.', 400);
        }
        if (in_array($role, ['bike_rider', 'auto_rider', 'cab_rider', 'tempo_driver'], true) && strlen($vehicleNumber) < 6) {
            errorResponse('Please enter a valid vehicle number (e.g. MH-38-AB-1234).', 400);
        }
    } else {
        // Tier 1 & Tier 2: ZERO Aadhaar/PAN/ID required up front (optional later via Account tab for Verified badge)
        $identityType = in_array($identityType, ['aadhaar', 'driving_license', 'pan', 'shop_act'], true) && $identityNumber !== ''
            ? $identityType
            : 'none';
        if ($identityType === 'none') {
            $identityNumber = '';
        }
    }

    $db = getDB();
    $existing = $db->prepare("SELECT partner_id, kyc_status, password_hash FROM partner_profiles WHERE phone = ? LIMIT 1");
    $existing->execute([$phone]);
    $row = $existing->fetch();

    if (!$row && !preg_match('/^\d{4}$/', $password)) {
        errorResponse('Please create a 4-digit numeric PIN (digits 0-9 only).', 400);
    }

    if ($row) {
        $st = strtolower((string)$row['kyc_status']);
        if ($st === 'verified') {
            errorResponse('This mobile number is already registered and verified. Please login with your PIN instead.', 409);
        }
        $oldHash = (string)($row['password_hash'] ?? '');
        if ($oldHash === '' || !password_verify($password, $oldHash)) {
            errorResponse('This mobile number is already registered. Please login with your PIN or contact support.', 409);
        }
    }

    $saveKycImage = function (string $b64, string $tag) use ($phone): string {
        if ($b64 === '') return '';
        if (str_contains($b64, ',')) {
            $b64 = substr($b64, strpos($b64, ',') + 1);
        }
        $bin = base64_decode($b64, true);
        if ($bin === false || strlen($bin) <= 100 || strlen($bin) > 2_600_000) return '';
        $ext = '';
        if (substr($bin, 0, 3) === "\xFF\xD8\xFF") $ext = 'jpg';
        elseif (substr($bin, 0, 8) === "\x89PNG\r\n\x1a\n") $ext = 'png';
        if ($ext === '') return '';
        $kycDir = '/var/www/hingoliconnect/uploads/kyc';
        if (!is_dir($kycDir)) {
            @mkdir($kycDir, 0750, true);
        }
        $fname = $tag . '_' . $phone . '_' . bin2hex(random_bytes(5)) . '.' . $ext;
        return (@file_put_contents($kycDir . '/' . $fname, $bin) !== false) ? $fname : '';
    };

    $savedPhoto = $saveKycImage($photoB64, $isTier2 ? 'shop' : 'id');
    $savedSelfie = $saveKycImage($selfieB64, 'selfie');
    $savedVehicle = $saveKycImage($vehiclePhotoB64, 'veh');

    if ($isTier2 && $savedPhoto === '') {
        errorResponse('Please upload a shop or work photo.', 400);
    }
    if ($isTier3 && ($savedSelfie === '' || $savedPhoto === '' || $savedVehicle === '')) {
        errorResponse('Please upload Selfie, Driving License photo, and Vehicle photo.', 400);
    }

    $categoryId = isset($body['category_id']) && is_numeric($body['category_id']) ? (int)$body['category_id'] : null;
    $subcategoryId = isset($body['subcategory_id']) && is_numeric($body['subcategory_id']) ? (int)$body['subcategory_id'] : null;
    $categoryName = mb_substr(trim((string)($body['category_name'] ?? '')), 0, 100);
    $subcategoryName = mb_substr(trim((string)($body['subcategory_name'] ?? '')), 0, 100);

    $docRef = json_encode([
        'tier' => $isTier1 ? 1 : ($isTier2 ? 2 : 3),
        'identity_type' => $identityType,
        'identity_number' => substr($identityNumber, 0, 32),
        'category_id' => $categoryId,
        'subcategory_id' => $subcategoryId,
        'category_name' => $categoryName,
        'subcategory_name' => $subcategoryName,
        'photo_file' => $savedPhoto,
        'selfie_file' => $savedSelfie,
        'vehicle_photo_file' => $savedVehicle,
        'submitted_at' => date('c'),
    ], JSON_UNESCAPED_UNICODE);

    $pwHash = password_hash($password, PASSWORD_DEFAULT);
    $autoLogin = ($isTier1 || $isTier2);
    $initialStatus = $autoLogin ? 'unverified' : 'pending';
    $initialOnline = $autoLogin ? 1 : 0;

    if ($row) {
        $pid = (int)$row['partner_id'];
        $db->prepare("
            UPDATE partner_profiles
            SET name = ?, role = ?, business_name = ?, address = ?, vehicle_type = ?, vehicle_number = ?,
                password_hash = ?, kyc_status = ?, kyc_doc_ref = ?, is_online = ?, updated_at = NOW()
            WHERE partner_id = ?
        ")->execute([
            $name, $role, $businessName, $address, $vehicleType, $vehicleNumber,
            $pwHash, $initialStatus, $docRef, $initialOnline, $pid,
        ]);
    } else {
        $db->prepare("
            INSERT INTO partner_profiles
                (user_id, phone, password_hash, name, role, business_name, address, city, vehicle_type, vehicle_number, call_mode, is_online, kyc_status, kyc_doc_ref)
            VALUES (NULL, ?, ?, ?, ?, ?, ?, 'Hingoli', ?, ?, 'inapp', ?, ?, ?)
        ")->execute([
            $phone, $pwHash, $name, $role, $businessName, $address, $vehicleType, $vehicleNumber, $initialOnline, $initialStatus, $docRef,
        ]);
        $pid = (int)$db->lastInsertId();
    }

    $resp = [
        'partner_id' => $pid,
        'phone' => $phone,
        'name' => $name,
        'role' => $role,
        'kyc_status' => $initialStatus,
        'photo_uploaded' => ($savedPhoto !== '' || $savedSelfie !== ''),
        'auto_login' => $autoLogin,
    ];

    if ($autoLogin) {
        $pStmt = $db->prepare("SELECT * FROM partner_profiles WHERE partner_id = ? LIMIT 1");
        $pStmt->execute([$pid]);
        $partnerRow = $pStmt->fetch();
        $resp['access_token'] = generateJWT([
            'partner_id' => $pid,
            'user_id' => null,
            'phone' => $phone,
            'role' => $role,
            'scope' => 'partner',
            'type' => 'access',
        ]);
        $resp['refresh_token'] = generateJWT([
            'partner_id' => $pid,
            'type' => 'refresh',
            'scope' => 'partner',
        ], 86400 * 30);
        $resp['partner'] = hc_format_partner($partnerRow);
        successResponse($resp, 'खाते तयार झाले! तुम्ही आता लगेच सुरू करू शकता.');
        return;
    }

    successResponse($resp, 'We are verifying your details. You will get a call shortly!');
}

function hc_partner_reviewer_login(): void {
    // Strictly scoped to dedicated NON-ADMIN synthetic Play Store reviewer demo accounts (user_id IS NULL)
    $body = getJsonBody();
    $roleRaw = strtolower(trim((string)($body['role'] ?? 'auto_rider')));
    $rolePhoneMap = [
        'bike' => '9000000011',
        'bike_driver' => '9000000011',
        'bike_rider' => '9000000011',
        'auto' => '9999999999',
        'auto_driver' => '9999999999',
        'auto_rider' => '9999999999',
        'cab' => '9000000002',
        'cab_driver' => '9000000002',
        'cab_rider' => '9000000002',
        'tempo' => '9000000003',
        'tempo_driver' => '9000000003',
        'service' => '9000000004',
        'service_provider' => '9000000004',
        'shop' => '9000000005',
        'shop_seller' => '9000000005',
        'business' => '9000000006',
        'business_directory' => '9000000006',
        'delivery' => '9000000007',
        'delivery_boy' => '9000000007',
        'real_estate' => '9000000008',
        'realestate' => '9000000008',
        'property' => '9000000008',
        'sell_old' => '9000000009',
        'old_seller' => '9000000009',
        'old' => '9000000009',
        'travel' => '9000000010',
        'travel_agency' => '9000000010',
    ];
    $targetPhone = $rolePhoneMap[$roleRaw] ?? '9999999999';

    $db = getDB();
    $stmt = $db->prepare("SELECT * FROM partner_profiles WHERE phone = ? AND user_id IS NULL LIMIT 1");
    $stmt->execute([$targetPhone]);
    $partner = $stmt->fetch();
    if (!$partner) {
        errorResponse('Reviewer demo account is not configured for this role.', 404);
    }
    if (strtolower((string)($partner['kyc_status'] ?? '')) !== 'verified') {
        $db->prepare("UPDATE partner_profiles SET kyc_status = 'verified', is_online = 1 WHERE partner_id = ? AND user_id IS NULL")
           ->execute([(int)$partner['partner_id']]);
        $partner['kyc_status'] = 'verified';
        $partner['is_online'] = 1;
    }

    $accessToken = generateJWT([
        'partner_id' => (int)$partner['partner_id'],
        'user_id' => null,
        'phone' => $targetPhone,
        'role' => (string)$partner['role'],
        'scope' => 'partner',
        'type' => 'access',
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
    ], 'Reviewer login successful');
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
    $radiusKm = max(0.5, (float)hc_partner_get_flag($db, 'captain_dispatch_radius_km', '3.0'));
    $hasPass = hc_partner_has_active_pass($db, $pid);
    $rideStatus = function_exists('hc_get_rides_service_status')
        ? hc_get_rides_service_status($db)
        : ['enabled' => true];
    return [
        'daily_pass_enabled' => $passEnabled,
        'daily_pass_amount_inr' => $passAmount,
        'dispatch_radius_km' => $radiusKm,
        'has_active_pass_today' => $hasPass,
        'can_go_online' => (!$passEnabled || $hasPass) && !empty($rideStatus['enabled']),
        'rides_service' => $rideStatus,
    ];
}

function hc_partner_get_config(array $partner): void {
    successResponse(hc_partner_config_data(getDB(), (int)$partner['partner_id']));
}

function hc_partner_activate_pass(array $partner): void {
    $db = getDB();
    $cfg = hc_partner_config_data($db, (int)$partner['partner_id']);
    if (!$cfg['daily_pass_enabled']) {
        successResponse($cfg, 'Free launch mode is active — no daily pass required!');
        return;
    }
    // Block unverified client payment_ref activation until Razorpay webhook verification is wired
    errorResponse('Online pass payment verification is not enabled yet. Please contact Hingoli Connect support.', 501);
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
    unset($out['ride_pin']); // NEVER leak Ride Start PIN to rider!
    $out['vehicle_category'] = $b['vehicle_category'] ?? null;
    $out['pickup_distance_km'] = isset($b['pickup_distance_km']) ? round((float)$b['pickup_distance_km'], 2) : null;
    $out['ride_started_at'] = $b['ride_started_at'] ?? null;
    $out['arrived_at'] = $b['arrived_at'] ?? null;
    $out['ride_completed_at'] = $b['ride_completed_at'] ?? null;
    $out['offer_expires_at'] = $b['offer_expires_at'] ?? null;
    $out['seconds_remaining'] = isset($b['seconds_remaining']) ? max(0, (int)$b['seconds_remaining']) : 30;
    if (array_key_exists('customer_name', $b)) {
        $out['customer_name'] = $b['customer_name'] ? (string)$b['customer_name'] : 'Hingoli Customer';
    }
    if (array_key_exists('customer_phone', $b)) {
        $out['customer_phone'] = $b['customer_phone'] ? (string)$b['customer_phone'] : '';
    }
    return $out;
}

function hc_partner_update_location(array $partner): void {
    $body = getJsonBody();
    $db = getDB();
    $pid = (int)$partner['partner_id'];
    $lat = isset($body['lat']) ? (float)$body['lat'] : null;
    $lng = isset($body['lng']) ? (float)$body['lng'] : null;
    if ($lat === null || $lng === null || $lat == 0.0 || $lng == 0.0 || $lat < -90.0 || $lat > 90.0 || $lng < -180.0 || $lng > 180.0) {
        errorResponse('Valid lat and lng required', 400);
    }
    $fcm = trim((string)($body['fcm_token'] ?? ''));
    if ($fcm !== '') {
        if (function_exists('hc_upsert_partner_fcm_token')) {
            hc_upsert_partner_fcm_token($db, $pid, $fcm);
        } else {
            $db->prepare("UPDATE partner_profiles SET fcm_token = ? WHERE partner_id = ?")->execute([$fcm, $pid]);
        }
    }
    // Skip redundant InnoDB + binlog writes when driver barely moved (<15m) within last 20s
    $prevLat = isset($partner['last_lat']) ? (float)$partner['last_lat'] : 0.0;
    $prevLng = isset($partner['last_lng']) ? (float)$partner['last_lng'] : 0.0;
    $prevAt = !empty($partner['last_loc_at']) ? strtotime((string)$partner['last_loc_at']) : 0;
    $movedDeg = max(abs($lat - $prevLat), abs($lng - $prevLng));
    if ($movedDeg >= 0.00014 || (time() - $prevAt) >= 20) {
        $db->prepare("UPDATE partner_profiles SET last_lat = ?, last_lng = ?, last_loc_at = NOW() WHERE partner_id = ?")
            ->execute([$lat, $lng, $pid]);
        $isVerifiedRider = in_array((string)($partner['role'] ?? ''), ['bike_rider', 'auto_rider', 'cab_rider', 'tempo_driver'], true)
            && strtolower((string)($partner['kyc_status'] ?? '')) === 'verified';
        if (!empty($partner['is_online']) && $isVerifiedRider && function_exists('hc_rtdb_sync_captain')) {
            hc_rtdb_sync_captain($pid, [
                'partner_id' => $pid,
                'role' => (string)$partner['role'],
                'vehicle_type' => (string)($partner['vehicle_type'] ?? ''),
                'rating' => (float)($partner['rating'] ?? 4.8),
                'lat' => $lat,
                'lng' => $lng,
            ]);
        }
    }
    successResponse(['lat' => $lat, 'lng' => $lng], 'Location updated');
}

// ---------- RIDER DISPATCH (auto_rider / cab_rider / tempo_driver) ----------

function hc_partner_rides_nearby(array $partner): void {
    $db = getDB();
    $pid = (int)$partner['partner_id'];
    $vehCat = hc_rider_vehicle_category((string)$partner['role']);
    $lat = isset($_GET['lat']) ? (float)$_GET['lat'] : (float)($partner['last_lat'] ?? 19.7157);
    $lng = isset($_GET['lng']) ? (float)$_GET['lng'] : (float)($partner['last_lng'] ?? 77.1494);
    $radiusKm = max(0.5, (float)hc_partner_get_flag($db, 'captain_dispatch_radius_km', '3.0'));

    // Note: Expired offer cleanup runs every 2 min via hc-expire-offers.timer (not on every driver poll!).
    // Bounding-box pre-filter (~0.009 deg/km lat) avoids unnecessary Haversine math at scale.
    $latDelta = $radiusKm / 110.574;
    $lngDelta = $radiusKm / max(10.0, 111.320 * cos(deg2rad($lat)));
    $minLat = $lat - $latDelta;
    $maxLat = $lat + $latDelta;
    $minLng = $lng - $lngDelta;
    $maxLng = $lng + $lngDelta;

    // 1. Active rides already assigned to this rider (include customer contact for pickup calls)
    $mineStmt = $db->prepare("
        SELECT sb.*, u.username AS customer_name, u.phone AS customer_phone,
               0 AS pickup_distance_km, 0 AS seconds_remaining
        FROM service_bookings sb
        LEFT JOIN users u ON sb.user_id = u.user_id
        WHERE sb.assigned_partner_id = ? AND sb.status IN ('accepted', 'in_progress')
        ORDER BY sb.booking_id DESC
    ");
    $mineStmt->execute([$pid]);
    $mine = $mineStmt->fetchAll();

    // 2. Unassigned matching vehicle_category rides within radius, NOT dismissed by this rider, NOT expired
    $openStmt = $db->prepare("
        SELECT sb.*,
               (6371 * ACOS(LEAST(1, GREATEST(-1,
                   COS(RADIANS(?)) * COS(RADIANS(COALESCE(sb.pickup_lat, 19.7173))) *
                   COS(RADIANS(COALESCE(sb.pickup_lng, 77.1489)) - RADIANS(?)) +
                   SIN(RADIANS(?)) * SIN(RADIANS(COALESCE(sb.pickup_lat, 19.7173)))
               )))) AS pickup_distance_km,
               LEAST(30, GREATEST(0, COALESCE(TIMESTAMPDIFF(SECOND, NOW(), sb.offer_expires_at), 30))) AS seconds_remaining
        FROM service_bookings sb
        WHERE sb.booking_type = 'transport'
          AND sb.vehicle_category = ?
          AND sb.status IN ('pending', 'confirmed')
          AND sb.assigned_partner_id IS NULL
          AND (sb.offer_expires_at IS NULL OR sb.offer_expires_at >= NOW())
          AND (sb.pickup_lat IS NULL OR (sb.pickup_lat BETWEEN ? AND ? AND sb.pickup_lng BETWEEN ? AND ?))
          AND NOT EXISTS (
              SELECT 1 FROM ride_offer_dismissals d
              WHERE d.booking_id = sb.booking_id AND d.partner_id = ?
          )
        HAVING pickup_distance_km <= ?
        ORDER BY pickup_distance_km ASC, sb.booking_id DESC
        LIMIT 10
    ");
    $openStmt->execute([$lat, $lng, $lat, $vehCat, $minLat, $maxLat, $minLng, $maxLng, $pid, $radiusKm]);
    $open = $openStmt->fetchAll();

    successResponse([
        'radius_km' => $radiusKm,
        'vehicle_category' => $vehCat,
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
          AND status IN ('completed', 'in_progress', 'accepted')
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

function hc_partner_rides_history(array $partner): void {
    $db = getDB();
    $pid = (int)$partner['partner_id'];
    $stmt = $db->prepare("
        SELECT *
        FROM service_bookings
        WHERE assigned_partner_id = ?
          AND status IN ('completed', 'in_progress', 'accepted')
        ORDER BY booking_id DESC
        LIMIT 60
    ");
    $stmt->execute([$pid]);
    $rows = $stmt->fetchAll();
    $completed = 0;
    $totalFare = 0.0;
    foreach ($rows as $r) {
        if ($r['status'] === 'completed') {
            $completed++;
            $totalFare += (float)$r['estimated_amount'];
        }
    }
    successResponse([
        'total_rides' => count($rows),
        'completed_rides' => $completed,
        'today_fare_total' => $totalFare,
        'rides' => array_map('hc_format_partner_ride', $rows),
    ]);
}

function hc_partner_ride_accept(array $partner, int $bookingId): void {
    $db = getDB();
    $pid = (int)$partner['partner_id'];
    $vehCat = hc_rider_vehicle_category((string)$partner['role']);
    $cfg = hc_partner_config_data($db, $pid);
    if (!$cfg['can_go_online']) {
        errorResponse('Activate today\'s ₹' . (int)$cfg['daily_pass_amount_inr'] . ' Captain Pass to accept rides.', 402);
    }

    // Reject if already dismissed/timed out for this rider
    $dis = $db->prepare("SELECT 1 FROM ride_offer_dismissals WHERE booking_id = ? AND partner_id = ? LIMIT 1");
    $dis->execute([$bookingId, $pid]);
    if ($dis->fetchColumn()) {
        errorResponse('This ride offer has already expired or been declined for you.', 410);
    }

    $upd = $db->prepare("
        UPDATE service_bookings
        SET status = 'accepted', assigned_partner_id = ?
        WHERE booking_id = ?
          AND booking_type = 'transport'
          AND vehicle_category = ?
          AND status IN ('pending', 'confirmed')
          AND assigned_partner_id IS NULL
          AND (offer_expires_at IS NULL OR offer_expires_at >= NOW())
    ");
    $upd->execute([$pid, $bookingId, $vehCat]);
    if ($upd->rowCount() === 0) {
        errorResponse('Ride expired, wrong vehicle type, or already accepted by another rider.', 409);
    }
    $fetchStmt = $db->prepare("
        SELECT sb.*, u.username AS customer_name, u.phone AS customer_phone
        FROM service_bookings sb
        LEFT JOIN users u ON sb.user_id = u.user_id
        WHERE sb.booking_id = ? LIMIT 1
    ");
    $fetchStmt->execute([$bookingId]);
    $row = $fetchStmt->fetch();
    if ($row && function_exists('hc_rtdb_sync_ride')) {
        hc_rtdb_sync_ride($bookingId, [
            'booking_id' => $bookingId,
            'user_id' => (string)($row['user_id'] ?? 0),
            'assigned_partner_id' => (string)$pid,
            'status' => 'accepted',
            'driver_name' => (string)($partner['name'] ?? ''),
            'vehicle_number' => (string)($partner['vehicle_number'] ?? ''),
        ]);
        if (function_exists('hc_rtdb_sync_ride_offer')) {
            hc_rtdb_sync_ride_offer($vehCat, $bookingId, null);
        }
    }
    if ($row && !empty($row['user_id']) && function_exists('hc_push_to_user')) {
        try {
            hc_push_to_user($db, (int)$row['user_id'], 'Driver Accepted Your Ride', ($partner['name'] ?? 'Captain') . ' is heading to your pickup.', [
                'type' => 'ride_accepted',
                'booking_id' => $bookingId,
            ], true);
        } catch (Throwable $ignore) {}
    }
    // Immediately dismiss this ride notification & offer popup on all other drivers' phones in parallel
    if (function_exists('hc_broadcast_fcm_data')) {
        try {
            $otherStmt = $db->prepare("
                SELECT DISTINCT t.fcm_token
                FROM partner_profiles p
                JOIN partner_fcm_tokens t ON t.partner_id = p.partner_id
                WHERE p.role = ?
                  AND p.partner_id != ?
                  AND (p.is_online = 1 OR p.updated_at >= DATE_SUB(NOW(), INTERVAL 15 MINUTE))
                LIMIT 100
            ");
            $otherStmt->execute([(string)$partner['role'], $pid]);
            $otherTokens = $otherStmt->fetchAll(PDO::FETCH_COLUMN);
            if (!empty($otherTokens)) {
                hc_broadcast_fcm_data($otherTokens, 'Ride Accepted', 'Accepted by another driver', [
                    'type' => 'ride_taken',
                    'booking_id' => (string)$bookingId,
                    'reason' => 'accepted_by_other',
                ]);
            }
        } catch (Throwable $ignore) {}
    }
    successResponse(hc_format_partner_ride($row), 'Ride accepted! Head to pickup and ask for the 4-digit PIN.');
}

function hc_partner_ride_decline(array $partner, int $bookingId): void {
    $body = getJsonBody();
    $reason = ($body['reason'] ?? 'declined') === 'timeout' ? 'timeout' : 'declined';
    $db = getDB();
    $pid = (int)$partner['partner_id'];
    $db->prepare("
        INSERT IGNORE INTO ride_offer_dismissals (booking_id, partner_id, reason)
        VALUES (?, ?, ?)
    ")->execute([$bookingId, $pid, $reason]);
    successResponse(['booking_id' => $bookingId, 'reason' => $reason], 'Ride offer dismissed permanently.');
}

function hc_partner_rides_daily_target(array $partner): void {
    $db = getDB();
    $pid = (int)$partner['partner_id'];
    $cfg = function_exists('hc_load_app_config_map') ? hc_load_app_config_map($db) : [];
    $rap = json_decode((string)($cfg['rapido_settings_json'] ?? '{}'), true) ?: [];
    $target = max(1, (int)($rap['daily_target_rides'] ?? 5));
    $bonus = (float)($rap['daily_target_bonus_inr'] ?? 50);
    $st = $db->prepare("SELECT COUNT(*) FROM service_bookings WHERE assigned_partner_id = ? AND booking_type = 'transport' AND status = 'completed' AND DATE(ride_completed_at) = CURDATE()");
    $st->execute([$pid]);
    $done = (int)$st->fetchColumn();
    successResponse([
        'completed_today' => $done,
        'target_rides' => $target,
        'bonus_inr' => $bonus,
        'remaining' => max(0, $target - $done),
        'achieved' => $done >= $target,
    ]);
}

function hc_partner_ride_arrived(array $partner, int $bookingId): void {
    $db = getDB();
    $pid = (int)$partner['partner_id'];
    $stmt = $db->prepare("SELECT booking_id, user_id, assigned_partner_id, status, arrived_at FROM service_bookings WHERE booking_id = ? LIMIT 1");
    $stmt->execute([$bookingId]);
    $row = $stmt->fetch(PDO::FETCH_ASSOC);
    if (!$row) errorResponse('Ride not found', 404);
    if ((int)$row['assigned_partner_id'] !== $pid) errorResponse('This ride is not assigned to you.', 403);
    if ($row['status'] !== 'accepted') errorResponse('Ride must be accepted first.', 400);
    if (empty($row['arrived_at'])) {
        $db->prepare("UPDATE service_bookings SET arrived_at = NOW() WHERE booking_id = ?")->execute([$bookingId]);
    }
    $arrivedAt = (string)$db->query("SELECT arrived_at FROM service_bookings WHERE booking_id = $bookingId")->fetchColumn();
    if (function_exists('hc_rtdb_sync_ride')) {
        hc_rtdb_sync_ride($bookingId, [
            'booking_id' => $bookingId,
            'user_id' => (string)($row['user_id'] ?? 0),
            'assigned_partner_id' => (string)$pid,
            'status' => 'accepted',
            'arrived_at' => $arrivedAt,
        ]);
    }
    if (function_exists('hc_push_to_user') && !empty($row['user_id'])) {
        try {
            hc_push_to_user(
                $db,
                (int)$row['user_id'],
                'Captain Arrived!',
                'Your Hingoli Connect captain is waiting at pickup.',
                ['type' => 'ride_arrived', 'booking_id' => (string)$bookingId]
            );
        } catch (Throwable $e) { /* non-fatal */ }
    }
    successResponse(['booking_id' => $bookingId, 'arrived_at' => $arrivedAt], 'Marked as arrived at pickup');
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
    if (function_exists('hc_rtdb_sync_ride')) {
        hc_rtdb_sync_ride($bookingId, [
            'booking_id' => $bookingId,
            'user_id' => (string)($row['user_id'] ?? 0),
            'assigned_partner_id' => (string)$pid,
            'status' => 'in_progress',
        ]);
    }
    if (!empty($row['user_id']) && function_exists('hc_push_to_user')) {
        try {
            hc_push_to_user($db, (int)$row['user_id'], 'Ride Started', 'Have a safe ride with Hingoli Connect!', [
                'type' => 'ride_started',
                'booking_id' => $bookingId,
            ], true);
        } catch (Throwable $ignore) {}
    }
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
    $dbAmt = max(0.0, (float)($row['estimated_amount'] ?? 0));
    $rawAmt = isset($body['final_amount']) ? (float)$body['final_amount'] : $dbAmt;
    $maxAllowed = max(5000.0, $dbAmt * 2.0);
    $amount = ($rawAmt > 0.0 && $rawAmt <= $maxAllowed) ? round($rawAmt, 2) : ($dbAmt > 0.0 ? $dbAmt : 50.0);

    $rewardAmt = max(0.0, (float)hc_partner_get_flag($db, 'rider_reward_per_ride_inr', '5'));

    // Atomic transition inside transaction prevents double-tap reward/earnings double-credit!
    $db->beginTransaction();
    try {
        $upd = $db->prepare("
            UPDATE service_bookings
            SET status = 'completed', ride_completed_at = NOW(), estimated_amount = ?
            WHERE booking_id = ? AND assigned_partner_id = ? AND status = 'in_progress'
        ");
        $upd->execute([$amount, $bookingId, $pid]);
        if ($upd->rowCount() !== 1) {
            $db->rollBack();
            errorResponse('Ride is already completed or not in progress.', 409);
        }
        $db->prepare("INSERT INTO partner_payouts (partner_id, reference_type, reference_id, title, amount, status) VALUES (?, 'ride', ?, ?, ?, 'completed')")
            ->execute([$pid, $bookingId, (string)$row['listing_title'], $amount]);
        $db->prepare("UPDATE partner_profiles SET total_jobs = total_jobs + 1, total_earnings = total_earnings + ?, wallet_balance = wallet_balance + ? WHERE partner_id = ?")
            ->execute([$amount, $rewardAmt, $pid]);
        if ($rewardAmt > 0) {
            $db->prepare("INSERT INTO partner_wallet_transactions (partner_id, tx_type, amount, reference_id, description, status) VALUES (?, 'reward', ?, ?, ?, 'completed')")
                ->execute([$pid, $rewardAmt, $bookingId, 'Ride #' . $bookingId . ' reward']);
        }
        $db->commit();
    } catch (Throwable $e) {
        if ($db->inTransaction()) $db->rollBack();
        errorResponse('Could not complete ride. Please try again.', 500);
    }

    if (function_exists('hc_rtdb_sync_ride')) {
        hc_rtdb_sync_ride($bookingId, [
            'booking_id' => $bookingId,
            'user_id' => (string)($row['user_id'] ?? 0),
            'assigned_partner_id' => (string)$pid,
            'status' => 'completed',
            'estimated_amount' => $amount,
        ]);
    }
    if (!empty($row['user_id']) && function_exists('hc_push_to_user')) {
        try {
            hc_push_to_user($db, (int)$row['user_id'], 'Ride Completed', 'Thank you for riding with Hingoli Connect!', [
                'type' => 'ride_completed',
                'booking_id' => $bookingId,
            ], true);
        } catch (Throwable $ignore) {}
    }

    $stmt->execute([$bookingId]);
    $out = hc_format_partner_ride($stmt->fetch());
    $out['reward_credited'] = $rewardAmt;
    successResponse($out, 'राईड पूर्ण! ₹' . (int)round($amount) . ' नोंद झाली व वॉलेटमध्ये ₹' . (int)round($rewardAmt) . ' रिवॉर्ड जमा!');
}

function hc_partner_wallet_get(array $partner): void {
    $db = getDB();
    $pid = (int)$partner['partner_id'];
    $bal = (float)($partner['wallet_balance'] ?? 0.0);
    $rewardPerRide = max(0.0, (float)hc_partner_get_flag($db, 'rider_reward_per_ride_inr', '5'));
    $minWithdraw = max(10.0, (float)hc_partner_get_flag($db, 'wallet_min_withdrawal_inr', '100'));

    $tStmt = $db->prepare("SELECT * FROM partner_wallet_transactions WHERE partner_id = ? ORDER BY tx_id DESC LIMIT 40");
    $tStmt->execute([$pid]);
    $wStmt = $db->prepare("SELECT * FROM partner_withdrawals WHERE partner_id = ? ORDER BY withdrawal_id DESC LIMIT 20");
    $wStmt->execute([$pid]);

    successResponse([
        'balance' => round($bal, 2),
        'reward_per_ride' => round($rewardPerRide, 2),
        'min_withdrawal' => round($minWithdraw, 2),
        'upi_id' => (string)($partner['upi_id'] ?? ''),
        'can_withdraw' => $bal >= $minWithdraw,
        'transactions' => array_map(fn($r) => [
            'tx_id' => (int)$r['tx_id'],
            'tx_type' => (string)$r['tx_type'],
            'amount' => (float)$r['amount'],
            'reference_id' => $r['reference_id'] !== null ? (int)$r['reference_id'] : null,
            'description' => (string)$r['description'],
            'status' => (string)$r['status'],
            'created_at' => $r['created_at'],
        ], $tStmt->fetchAll()),
        'withdrawals' => array_map(fn($w) => [
            'withdrawal_id' => (int)$w['withdrawal_id'],
            'amount' => (float)$w['amount'],
            'upi_id' => (string)$w['upi_id'],
            'bank_details' => (string)$w['bank_details'],
            'status' => (string)$w['status'],
            'admin_note' => $w['admin_note'],
            'requested_at' => $w['requested_at'],
            'processed_at' => $w['processed_at'],
        ], $wStmt->fetchAll()),
    ]);
}

function hc_partner_wallet_withdraw(array $partner): void {
    $body = getJsonBody();
    $db = getDB();
    $pid = (int)$partner['partner_id'];
    $minWithdraw = max(10.0, (float)hc_partner_get_flag($db, 'wallet_min_withdrawal_inr', '100'));
    $amount = round((float)($body['amount'] ?? 0), 2);
    $upiId = trim((string)($body['upi_id'] ?? ($partner['upi_id'] ?? '')));
    $bankDetails = trim((string)($body['bank_details'] ?? ''));

    if ($amount < $minWithdraw) {
        errorResponse('किमान ₹' . (int)round($minWithdraw) . ' पैसे काढता येतील (Minimum withdrawal ₹' . (int)round($minWithdraw) . ').', 400);
    }
    if ($upiId === '' && $bankDetails === '') {
        errorResponse('कृपया वैध UPI ID किंवा बँक माहिती द्या.', 400);
    }
    if ($upiId !== '' && !preg_match('/^[a-zA-Z0-9._-]{2,64}@[a-zA-Z]{2,32}$/', $upiId)) {
        errorResponse('UPI ID अवैध आहे (उदा. name@upi).', 400);
    }

    $db->beginTransaction();
    try {
        $chk = $db->prepare("SELECT wallet_balance FROM partner_profiles WHERE partner_id = ? FOR UPDATE");
        $chk->execute([$pid]);
        $bal = (float)$chk->fetchColumn();
        if ($amount > $bal) {
            $db->rollBack();
            errorResponse('वॉलेटमध्ये पुरेशी रक्कम नाही. उपलब्ध: ₹' . number_format($bal, 0), 400);
        }
        $db->prepare("UPDATE partner_profiles SET wallet_balance = wallet_balance - ?, upi_id = IF(? <> '', ?, upi_id) WHERE partner_id = ?")
            ->execute([$amount, $upiId, $upiId, $pid]);
        $db->prepare("INSERT INTO partner_withdrawals (partner_id, amount, upi_id, bank_details, status) VALUES (?, ?, ?, ?, 'pending')")
            ->execute([$pid, $amount, $upiId, substr($bankDetails, 0, 250)]);
        $wid = (int)$db->lastInsertId();
        $db->prepare("INSERT INTO partner_wallet_transactions (partner_id, tx_type, amount, reference_id, description, status) VALUES (?, 'withdrawal', ?, ?, ?, 'pending')")
            ->execute([$pid, -$amount, $wid, 'Withdrawal request #' . $wid]);
        $db->commit();

        successResponse([
            'withdrawal_id' => $wid,
            'amount' => $amount,
            'new_balance' => round($bal - $amount, 2),
            'status' => 'pending',
        ], 'पैसे काढण्याची विनंती पाठवली! पडताळणीनंतर बँक/UPI वर रक्कम जमा होईल.');
    } catch (Throwable $e) {
        if ($db->inTransaction()) $db->rollBack();
        errorResponse('Withdrawal failed. Please try again.', 500);
    }
}

function hc_partner_ride_cancel(array $partner, int $bookingId): void {
    $body = getJsonBody();
    $reason = trim((string)($body['reason'] ?? 'Customer did not respond'));
    if ($reason === '') $reason = 'Customer did not respond';
    $db = getDB();
    $pid = (int)$partner['partner_id'];
    $stmt = $db->prepare("SELECT * FROM service_bookings WHERE booking_id = ? LIMIT 1");
    $stmt->execute([$bookingId]);
    $row = $stmt->fetch();
    if (!$row) errorResponse('Ride not found', 404);
    if ((int)($row['assigned_partner_id'] ?? 0) !== $pid) {
        errorResponse('This ride is not assigned to you.', 403);
    }
    if (!in_array((string)$row['status'], ['accepted', 'in_progress'], true)) {
        errorResponse('Only active rides can be cancelled.', 400);
    }
    $noteSuffix = ' | Cancelled by driver: ' . substr($reason, 0, 140);
    $db->prepare("UPDATE service_bookings SET status = 'cancelled', notes = CONCAT(COALESCE(notes,''), ?) WHERE booking_id = ?")
        ->execute([$noteSuffix, $bookingId]);

    if (function_exists('hc_rtdb_sync_ride')) {
        hc_rtdb_sync_ride($bookingId, [
            'booking_id' => $bookingId,
            'user_id' => (string)($row['user_id'] ?? 0),
            'assigned_partner_id' => (string)$pid,
            'status' => 'cancelled',
        ]);
    }

    // Dismiss permanently for this driver so it never reappears
    $db->prepare("INSERT IGNORE INTO ride_offer_dismissals (booking_id, partner_id, reason) VALUES (?, ?, 'declined')")
        ->execute([$bookingId, $pid]);

    // Notify customer via FCM HTTP v1 push if available
    $custUid = (int)($row['user_id'] ?? 0);
    if ($custUid > 0 && function_exists('hc_push_to_user')) {
        try {
            hc_push_to_user(
                $db,
                $custUid,
                'Ride Cancelled by Driver',
                'Driver cancelled the ride: ' . $reason,
                [
                    'type' => 'ride_cancelled',
                    'booking_id' => (string)$bookingId,
                    'reason' => $reason,
                ],
                false
            );
        } catch (Throwable $e) { /* non-fatal */ }
    }

    $stmt->execute([$bookingId]);
    successResponse(hc_format_partner_ride($stmt->fetch()), 'Ride cancelled.');
}

// ---------- DELIVERY BOY DISPATCH (delivery_boy ONLY) ----------

function hc_format_delivery_order(array $o): array {
    return [
        'order_id' => (int)$o['order_id'],
        'order_number' => (string)$o['order_number'],
        'total_amount' => (float)$o['total_amount'],
        'payment_method' => (string)$o['payment_method'],
        'payment_status' => (string)$o['payment_status'],
        'order_status' => (string)$o['order_status'],
        'delivery_earnings' => (float)($o['delivery_earnings'] ?? 40.0),
        'shop_name' => (string)($o['shop_name'] ?? 'Hingoli Bazaar Shop'),
        'shop_address' => (string)($o['shop_address'] ?? 'Gandhi Chowk, Hingoli'),
        'customer_name' => (string)($o['customer_name'] ?? 'Hingoli Customer'),
        'customer_phone' => (string)($o['customer_phone'] ?? ''),
        'delivery_address' => trim(($o['address_line1'] ?? '') . ', ' . ($o['city'] ?? 'Hingoli') . ' ' . ($o['postal_code'] ?? '')),
        'item_count' => (int)($o['item_count'] ?? 1),
        'offer_expires_at' => $o['delivery_offer_expires_at'] ?? null,
        'seconds_remaining' => isset($o['seconds_remaining']) ? max(0, (int)$o['seconds_remaining']) : 30,
        'created_at' => $o['created_at'],
    ];
}

function hc_partner_deliveries_nearby(array $partner): void {
    $db = getDB();
    $pid = (int)$partner['partner_id'];

    // 1. Active deliveries assigned to this delivery boy (grouped join instead of 3 correlated subqueries/row)
    $mineStmt = $db->prepare("
        SELECT o.*, u.username AS customer_name, u.phone AS customer_phone,
               a.address_line1, a.city, a.pincode AS postal_code,
               l.title AS shop_name,
               l.location AS shop_address,
               COALESCE(oi_agg.item_count, 1) AS item_count,
               0 AS seconds_remaining
        FROM orders o
        LEFT JOIN users u ON o.user_id = u.user_id
        LEFT JOIN user_addresses a ON o.address_id = a.address_id
        LEFT JOIN (
            SELECT order_id, MIN(listing_id) AS first_listing_id, COUNT(*) AS item_count
            FROM order_items
            GROUP BY order_id
        ) oi_agg ON oi_agg.order_id = o.order_id
        LEFT JOIN listings l ON l.listing_id = oi_agg.first_listing_id
        WHERE o.delivery_partner_id = ? AND o.order_status IN ('packed', 'accepted', 'out_for_delivery')
        ORDER BY o.order_id DESC
    ");
    $mineStmt->execute([$pid]);
    $mine = $mineStmt->fetchAll();

    // 2. Unassigned packed Bazaar shopping orders not dismissed by this delivery boy
    $openStmt = $db->prepare("
        SELECT o.*, u.username AS customer_name, u.phone AS customer_phone,
               a.address_line1, a.city, a.pincode AS postal_code,
               l.title AS shop_name,
               l.location AS shop_address,
               COALESCE(oi_agg.item_count, 1) AS item_count,
               LEAST(30, GREATEST(0, COALESCE(TIMESTAMPDIFF(SECOND, NOW(), o.delivery_offer_expires_at), 30))) AS seconds_remaining
        FROM orders o
        LEFT JOIN users u ON o.user_id = u.user_id
        LEFT JOIN user_addresses a ON o.address_id = a.address_id
        LEFT JOIN (
            SELECT order_id, MIN(listing_id) AS first_listing_id, COUNT(*) AS item_count
            FROM order_items
            GROUP BY order_id
        ) oi_agg ON oi_agg.order_id = o.order_id
        LEFT JOIN listings l ON l.listing_id = oi_agg.first_listing_id
        WHERE o.order_status = 'packed'
          AND o.delivery_partner_id IS NULL
          AND (o.delivery_offer_expires_at IS NULL OR o.delivery_offer_expires_at >= NOW())
          AND NOT EXISTS (
              SELECT 1 FROM delivery_offer_dismissals d
              WHERE d.order_id = o.order_id AND d.partner_id = ?
          )
        ORDER BY o.order_id DESC
        LIMIT 10
    ");
    $openStmt->execute([$pid]);
    $open = $openStmt->fetchAll();

    successResponse([
        'active_deliveries' => array_map('hc_format_delivery_order', $mine),
        'nearby_deliveries' => array_map('hc_format_delivery_order', $open),
    ]);
}

function hc_partner_deliveries_history(array $partner): void {
    $db = getDB();
    $pid = (int)$partner['partner_id'];
    $stmt = $db->prepare("
        SELECT o.*, u.username AS customer_name, u.phone AS customer_phone,
               a.address_line1, a.city, a.pincode AS postal_code,
               l.title AS shop_name,
               l.location AS shop_address,
               COALESCE(oi_agg.item_count, 1) AS item_count
        FROM orders o
        LEFT JOIN users u ON o.user_id = u.user_id
        LEFT JOIN user_addresses a ON o.address_id = a.address_id
        LEFT JOIN (
            SELECT order_id, MIN(listing_id) AS first_listing_id, COUNT(*) AS item_count
            FROM order_items
            GROUP BY order_id
        ) oi_agg ON oi_agg.order_id = o.order_id
        LEFT JOIN listings l ON l.listing_id = oi_agg.first_listing_id
        WHERE o.delivery_partner_id = ?
        ORDER BY o.order_id DESC
        LIMIT 50
    ");
    $stmt->execute([$pid]);
    $rows = $stmt->fetchAll();
    successResponse(array_map('hc_format_delivery_order', $rows));
}

function hc_partner_delivery_accept(array $partner, int $orderId): void {
    $db = getDB();
    $pid = (int)$partner['partner_id'];
    $dis = $db->prepare("SELECT 1 FROM delivery_offer_dismissals WHERE order_id = ? AND partner_id = ? LIMIT 1");
    $dis->execute([$orderId, $pid]);
    if ($dis->fetchColumn()) {
        errorResponse('This delivery offer was already dismissed or timed out for you.', 410);
    }

    $upd = $db->prepare("
        UPDATE orders
        SET delivery_partner_id = ?, order_status = 'accepted', delivery_accepted_at = NOW()
        WHERE order_id = ?
          AND order_status = 'packed'
          AND delivery_partner_id IS NULL
          AND (delivery_offer_expires_at IS NULL OR delivery_offer_expires_at >= NOW())
    ");
    $upd->execute([$pid, $orderId]);
    if ($upd->rowCount() === 0) {
        errorResponse('Order expired or already claimed by another delivery partner.', 409);
    }
    $stmt = $db->prepare("
        SELECT o.*, u.username AS customer_name, u.phone AS customer_phone,
               a.address_line1, a.city, a.pincode AS postal_code,
               l.title AS shop_name,
               l.location AS shop_address,
               COALESCE(oi_agg.item_count, 1) AS item_count
        FROM orders o
        LEFT JOIN users u ON o.user_id = u.user_id
        LEFT JOIN user_addresses a ON o.address_id = a.address_id
        LEFT JOIN (
            SELECT order_id, MIN(listing_id) AS first_listing_id, COUNT(*) AS item_count
            FROM order_items
            WHERE order_id = ?
            GROUP BY order_id
        ) oi_agg ON oi_agg.order_id = o.order_id
        LEFT JOIN listings l ON l.listing_id = oi_agg.first_listing_id
        WHERE o.order_id = ? LIMIT 1
    ");
    $stmt->execute([$orderId, $orderId]);
    if (function_exists('hc_rtdb_sync_delivery_offer')) {
        hc_rtdb_sync_delivery_offer($orderId, null);
    }
    successResponse(hc_format_delivery_order($stmt->fetch()), 'Delivery accepted! Head to the shop for pickup.');
}

function hc_partner_delivery_decline(array $partner, int $orderId): void {
    $body = getJsonBody();
    $reason = ($body['reason'] ?? 'declined') === 'timeout' ? 'timeout' : 'declined';
    $db = getDB();
    $pid = (int)$partner['partner_id'];
    $db->prepare("
        INSERT IGNORE INTO delivery_offer_dismissals (order_id, partner_id, reason)
        VALUES (?, ?, ?)
    ")->execute([$orderId, $pid, $reason]);
    successResponse(['order_id' => $orderId, 'reason' => $reason], 'Delivery offer dismissed.');
}

function hc_partner_delivery_pickup(array $partner, int $orderId): void {
    $db = getDB();
    $pid = (int)$partner['partner_id'];
    $upd = $db->prepare("
        UPDATE orders
        SET order_status = 'out_for_delivery', delivery_picked_at = NOW()
        WHERE order_id = ? AND delivery_partner_id = ? AND order_status IN ('accepted', 'packed')
    ");
    $upd->execute([$orderId, $pid]);
    if ($upd->rowCount() === 0) {
        errorResponse('Order not assigned to you or cannot be marked picked up.', 403);
    }
    successResponse(['order_id' => $orderId, 'order_status' => 'out_for_delivery'], 'Order picked up! Navigate to customer.');
}

function hc_partner_delivery_complete(array $partner, int $orderId): void {
    $db = getDB();
    $pid = (int)$partner['partner_id'];
    $stmt = $db->prepare("SELECT order_id, order_number, order_status, delivery_earnings, delivery_partner_id FROM orders WHERE order_id = ? LIMIT 1");
    $stmt->execute([$orderId]);
    $o = $stmt->fetch();
    if (!$o) errorResponse('Order not found', 404);
    if ((int)($o['delivery_partner_id'] ?? 0) !== $pid) {
        errorResponse('This delivery is not assigned to you.', 403);
    }
    if ($o['order_status'] !== 'out_for_delivery') {
        errorResponse('Mark order as picked up before completing delivery.', 400);
    }
    $fee = (float)($o['delivery_earnings'] ?: 40.0);
    $db->beginTransaction();
    try {
        $upd = $db->prepare("
            UPDATE orders
            SET order_status = 'delivered', delivered_at = NOW()
            WHERE order_id = ? AND delivery_partner_id = ? AND order_status = 'out_for_delivery'
        ");
        $upd->execute([$orderId, $pid]);
        if ($upd->rowCount() !== 1) {
            $db->rollBack();
            errorResponse('Order already delivered or invalid state.', 409);
        }
        $db->prepare("INSERT INTO partner_payouts (partner_id, reference_type, reference_id, title, amount, status) VALUES (?, 'order', ?, ?, ?, 'completed')")
            ->execute([$pid, $orderId, 'Delivery #' . $o['order_number'], $fee]);
        $db->prepare("UPDATE partner_profiles SET total_jobs = total_jobs + 1, total_earnings = total_earnings + ? WHERE partner_id = ?")
            ->execute([$fee, $pid]);
        $db->commit();
    } catch (Throwable $e) {
        if ($db->inTransaction()) $db->rollBack();
        errorResponse('Could not complete delivery. Please try again.', 500);
    }
    successResponse(['order_id' => $orderId, 'order_status' => 'delivered', 'earned' => $fee], 'Delivered! ₹' . (int)round($fee) . ' added to earnings.');
}

function hc_format_print_order(array $o): array {
    return [
        'order_id' => (int)$o['order_id'],
        'user_id' => $o['user_id'] !== null ? (int)$o['user_id'] : null,
        'print_type' => (string)$o['print_type'],
        'print_title_mr' => (string)($o['title_mr'] ?? $o['print_type']),
        'print_title_en' => (string)($o['title_en'] ?? $o['print_type']),
        'color_mode' => (string)$o['color_mode'],
        'sides' => (string)$o['sides'],
        'paper_type' => (string)$o['paper_type'],
        'size_label' => (string)($o['size_label'] ?? 'A4'),
        'pages' => (int)$o['pages'],
        'copies' => (int)$o['copies'],
        'width_ft' => $o['width_ft'] !== null ? (float)$o['width_ft'] : null,
        'height_ft' => $o['height_ft'] !== null ? (float)$o['height_ft'] : null,
        'binding' => (string)($o['binding'] ?? 'none'),
        'file_url' => $o['file_url'] !== null ? (string)$o['file_url'] : null,
        'file_name' => $o['file_name'] !== null ? (string)$o['file_name'] : null,
        'file_size_kb' => $o['file_size_kb'] !== null ? (int)$o['file_size_kb'] : null,
        'estimated_price' => (float)$o['estimated_price'],
        'delivery_fee' => (float)$o['delivery_fee'],
        'total_price' => (float)$o['total_price'],
        'customer_name' => trim((string)($o['customer_name'] ?: 'Hingoli Customer')),
        'phone' => (string)$o['phone'],
        'address' => (string)$o['address'],
        'notes' => $o['notes'] !== null ? (string)$o['notes'] : null,
        'status' => (string)$o['status'],
        'assigned_partner_id' => $o['assigned_partner_id'] !== null ? (int)$o['assigned_partner_id'] : null,
        'created_at' => $o['created_at'] ?? null,
    ];
}

function hc_partner_print_orders_list(array $partner): void {
    $db = getDB();
    $pid = (int)$partner['partner_id'];

    $availStmt = $db->prepare("
        SELECT po.*, r.title_mr, r.title_en
        FROM print_orders po
        LEFT JOIN print_rate_rules r ON r.print_type = po.print_type
        WHERE po.status = 'pending'
          AND po.assigned_partner_id IS NULL
          AND NOT EXISTS (
              SELECT 1 FROM print_order_dismissals d
              WHERE d.order_id = po.order_id AND d.partner_id = ?
          )
        ORDER BY po.order_id DESC
        LIMIT 40
    ");
    $availStmt->execute([$pid]);
    $available = $availStmt->fetchAll(PDO::FETCH_ASSOC);

    $mineStmt = $db->prepare("
        SELECT po.*, r.title_mr, r.title_en
        FROM print_orders po
        LEFT JOIN print_rate_rules r ON r.print_type = po.print_type
        WHERE po.assigned_partner_id = ?
        ORDER BY FIELD(po.status, 'confirmed', 'printing', 'out_for_delivery', 'delivered', 'cancelled'), po.order_id DESC
        LIMIT 50
    ");
    $mineStmt->execute([$pid]);
    $mine = $mineStmt->fetchAll(PDO::FETCH_ASSOC);

    successResponse([
        'available_orders' => array_map('hc_format_print_order', $available),
        'my_orders' => array_map('hc_format_print_order', $mine),
    ]);
}

function hc_partner_print_order_accept(array $partner, int $orderId): void {
    $db = getDB();
    $pid = (int)$partner['partner_id'];

    $upd = $db->prepare("
        UPDATE print_orders
        SET assigned_partner_id = ?, status = 'confirmed', accepted_at = NOW()
        WHERE order_id = ? AND assigned_partner_id IS NULL AND status = 'pending'
    ");
    $upd->execute([$pid, $orderId]);
    if ($upd->rowCount() === 0) {
        errorResponse('ही प्रिंट ऑर्डर आधीच दुसऱ्या डिलिव्हरी पार्टनरने स्वीकारली आहे.', 409);
    }

    if (function_exists('hc_rtdb_sync_print_offer')) {
        hc_rtdb_sync_print_offer($orderId, null);
    }

    // Dismiss notification on all other delivery boys' phones
    if (function_exists('hc_broadcast_fcm_data')) {
        try {
            $tokStmt = $db->prepare("
                SELECT DISTINCT t.fcm_token
                FROM partner_fcm_tokens t
                JOIN partner_profiles p ON p.partner_id = t.partner_id
                WHERE p.role = 'delivery_boy' AND p.partner_id != ? AND t.fcm_token != ''
            ");
            $tokStmt->execute([$pid]);
            $otherTokens = $tokStmt->fetchAll(PDO::FETCH_COLUMN) ?: [];
            if (!empty($otherTokens)) {
                hc_broadcast_fcm_data($otherTokens, '', '', [
                    'type' => 'print_order_taken',
                    'order_id' => $orderId,
                ]);
            }
        } catch (Throwable $ignore) {}
    }

    $stmt = $db->prepare("
        SELECT po.*, r.title_mr, r.title_en
        FROM print_orders po
        LEFT JOIN print_rate_rules r ON r.print_type = po.print_type
        WHERE po.order_id = ? LIMIT 1
    ");
    $stmt->execute([$orderId]);
    $row = $stmt->fetch(PDO::FETCH_ASSOC);

    // Notify customer if logged in
    if ($row && !empty($row['user_id']) && function_exists('hc_push_to_user')) {
        $dName = (string)($partner['name'] ?: 'Delivery Partner');
        hc_push_to_user(
            $db,
            (int)$row['user_id'],
            "प्रिंट ऑर्डर #$orderId स्वीकारली!",
            "$dName तुमची प्रिंट ऑर्डर पूर्ण करत आहेत.",
            ['type' => 'print_order_status', 'order_id' => $orderId, 'status' => 'confirmed'],
            false
        );
    }

    successResponse(hc_format_print_order($row), 'प्रिंट ऑर्डर स्वीकारली!');
}

function hc_partner_print_order_decline(array $partner, int $orderId): void {
    $body = getJsonBody();
    $reason = substr(trim((string)($body['reason'] ?? 'declined')), 0, 24) ?: 'declined';
    $db = getDB();
    $pid = (int)$partner['partner_id'];
    $db->prepare("
        INSERT IGNORE INTO print_order_dismissals (order_id, partner_id, reason)
        VALUES (?, ?, ?)
    ")->execute([$orderId, $pid, $reason]);
    successResponse(['order_id' => $orderId, 'reason' => $reason], 'Print order skipped.');
}

function hc_partner_print_order_status(array $partner, int $orderId): void {
    $body = getJsonBody();
    $next = trim((string)($body['status'] ?? ''));
    $allowed = ['printing', 'out_for_delivery', 'delivered'];
    if (!in_array($next, $allowed, true)) {
        errorResponse('Invalid status transition.', 400);
    }
    $db = getDB();
    $pid = (int)$partner['partner_id'];

    $stmt = $db->prepare("SELECT * FROM print_orders WHERE order_id = ? LIMIT 1");
    $stmt->execute([$orderId]);
    $o = $stmt->fetch(PDO::FETCH_ASSOC);
    if (!$o) errorResponse('Print order not found.', 404);
    if ((int)($o['assigned_partner_id'] ?? 0) !== $pid) {
        errorResponse('This print order is not assigned to you.', 403);
    }

    $cur = (string)$o['status'];
    if ($cur === 'delivered' || $cur === 'cancelled') {
        errorResponse('Order is already finalized.', 409);
    }

    if ($next === 'delivered') {
        $fee = (float)($o['delivery_fee'] > 0 ? $o['delivery_fee'] : 20.0);
        $db->beginTransaction();
        try {
            $upd = $db->prepare("
                UPDATE print_orders
                SET status = 'delivered', delivered_at = NOW()
                WHERE order_id = ? AND assigned_partner_id = ? AND status != 'delivered'
            ");
            $upd->execute([$orderId, $pid]);
            if ($upd->rowCount() !== 1) {
                $db->rollBack();
                errorResponse('Order already marked delivered.', 409);
            }
            $db->prepare("
                INSERT INTO partner_payouts (partner_id, reference_type, reference_id, title, amount, status)
                VALUES (?, 'order', ?, ?, ?, 'completed')
            ")->execute([$pid, $orderId, 'Print Order #' . $orderId, $fee]);
            $db->prepare("UPDATE partner_profiles SET total_jobs = total_jobs + 1, total_earnings = total_earnings + ? WHERE partner_id = ?")
                ->execute([$fee, $pid]);
            $db->commit();
        } catch (Throwable $e) {
            if ($db->inTransaction()) $db->rollBack();
            errorResponse('Could not complete print order.', 500);
        }
        if (!empty($o['user_id']) && function_exists('hc_push_to_user')) {
            hc_push_to_user(
                $db,
                (int)$o['user_id'],
                "प्रिंट ऑर्डर #$orderId डिलिव्हर झाली!",
                "तुमची प्रिंट ऑर्डर यशस्वीरित्या पोहोचवली गेली आहे.",
                ['type' => 'print_order_status', 'order_id' => $orderId, 'status' => 'delivered'],
                false
            );
        }
        successResponse(['order_id' => $orderId, 'status' => 'delivered', 'earned' => $fee], 'प्रिंट ऑर्डर पूर्ण! ₹' . (int)round($fee) . ' कमाईत जमा.');
        return;
    }

    $extraSql = ($next === 'out_for_delivery') ? ', picked_up_at = COALESCE(picked_up_at, NOW())' : '';
    $db->prepare("UPDATE print_orders SET status = ? $extraSql WHERE order_id = ? AND assigned_partner_id = ?")
        ->execute([$next, $orderId, $pid]);

    if (!empty($o['user_id']) && function_exists('hc_push_to_user')) {
        $msg = $next === 'printing' ? "तुमच्या फाईलची प्रिंटिंग सुरू झाली आहे." : "तुमची प्रिंट ऑर्डर डिलिव्हरीसाठी निघाली आहे!";
        hc_push_to_user(
            $db,
            (int)$o['user_id'],
            "प्रिंट ऑर्डर #$orderId अपडेट",
            $msg,
            ['type' => 'print_order_status', 'order_id' => $orderId, 'status' => $next],
            false
        );
    }

    successResponse(['order_id' => $orderId, 'status' => $next], 'Status updated to ' . $next);
}

// ---------- PROFILE & DUTY ----------

function hc_partner_update_profile(array $partner): void {
    $body = getJsonBody();
    $db = getDB();
    $pid = (int)$partner['partner_id'];

    // FCM token updates immediately for live alerts (multi-device safe)
    if (isset($body['fcm_token']) && trim((string)$body['fcm_token']) !== '') {
        if (function_exists('hc_upsert_partner_fcm_token')) {
            hc_upsert_partner_fcm_token($db, $pid, trim((string)$body['fcm_token']));
        } else {
            $db->prepare("UPDATE partner_profiles SET fcm_token = ? WHERE partner_id = ?")
                ->execute([trim((string)$body['fcm_token']), $pid]);
        }
    }

    // Security & KYC Lock: Once registered, name, address, role & vehicle details CANNOT be edited.
    // Partners may ONLY update their UPI ID for payouts/withdrawals.
    $upiId = trim((string)($body['upi_id'] ?? ''));
    if ($upiId !== '' && !preg_match('/^[a-zA-Z0-9._-]{2,64}@[a-zA-Z]{2,32}$/', $upiId)) {
        errorResponse('कृपया वैध UPI ID टाका (उदा. mobile@ybl).', 400);
    }
    if ($upiId !== '') {
        $db->prepare("UPDATE partner_profiles SET upi_id = ?, updated_at = NOW() WHERE partner_id = ?")
            ->execute([$upiId, $pid]);
        $partner['upi_id'] = $upiId;
    }

    $out = hc_format_partner($partner);
    successResponse($out, 'UPI ID यशस्वीरित्या अपडेट केला!');
}

function hc_partner_toggle_duty(array $partner): void {
    $body = getJsonBody();
    $db = getDB();
    $pid = (int)$partner['partner_id'];
    $isOnline = isset($body['is_online']) ? ((bool)$body['is_online'] ? 1 : 0) : ($partner['is_online'] ? 0 : 1);
    $lat = isset($body['lat']) ? (float)$body['lat'] : ($partner['last_lat'] !== null ? (float)$partner['last_lat'] : 19.7157);
    $lng = isset($body['lng']) ? (float)$body['lng'] : ($partner['last_lng'] !== null ? (float)$partner['last_lng'] : 77.1494);

    if ($isOnline === 1 && in_array($partner['role'], HC_RIDER_ROLES, true)) {
        if (strtolower((string)($partner['kyc_status'] ?? '')) !== 'verified') {
            errorResponse('तुमचे खाते अद्याप व्हेरिफाय झालेले नाही. व्हेरिफिकेशन पूर्ण होताच तुम्ही आपोआप ऑनलाइन व्हाल.', 403);
        }
        if (function_exists('hc_get_rides_service_status')) {
            $rideStatus = hc_get_rides_service_status($db);
            if (!$rideStatus['enabled']) {
                errorResponse($rideStatus['message_mr'] ?: $rideStatus['message_en'], 503);
            }
        }
        $cfg = hc_partner_config_data($db, $pid);
        if (!$cfg['can_go_online']) {
            errorResponse('Daily ₹' . (int)$cfg['daily_pass_amount_inr'] . ' pass required to go online today.', 402);
        }
    }

    $stmt = $db->prepare("UPDATE partner_profiles SET is_online = ?, last_lat = ?, last_lng = ?, last_loc_at = NOW() WHERE partner_id = ?");
    $stmt->execute([$isOnline, $lat, $lng, $pid]);

    if (in_array((string)($partner['role'] ?? ''), ['bike_rider', 'auto_rider', 'cab_rider', 'tempo_driver'], true) && function_exists('hc_rtdb_sync_captain')) {
        if ($isOnline) {
            hc_rtdb_sync_captain($pid, [
                'partner_id' => $pid,
                'role' => (string)$partner['role'],
                'vehicle_type' => (string)($partner['vehicle_type'] ?? ''),
                'rating' => (float)($partner['rating'] ?? 4.8),
                'lat' => $lat,
                'lng' => $lng,
            ]);
        } else {
            hc_rtdb_sync_captain($pid, null);
        }
    }

    successResponse([
        'is_online' => (bool)$isOnline,
        'last_lat' => $lat,
        'last_lng' => $lng,
        'pass_config' => hc_partner_config_data($db, $pid),
    ], $isOnline ? 'You are now ONLINE' : 'You are now OFFLINE');
}

// Public bridge for Consumer App map markers
function hc_partner_online_captains(): void {
    $db = getDB();
    if (function_exists('hc_get_rides_service_status')) {
        $rideStatus = hc_get_rides_service_status($db);
        if (!$rideStatus['enabled']) {
            successResponse([]);
            return;
        }
    }
    $type = getQueryParam('role');
    $aliasMap = [
        'captain_bike' => 'bike_rider',
        'captain_auto' => 'auto_rider',
        'captain_cab' => 'cab_rider',
        'captain_tempo' => 'tempo_driver',
        'bike_rider' => 'bike_rider',
        'auto_rider' => 'auto_rider',
        'cab_rider' => 'cab_rider',
        'tempo_driver' => 'tempo_driver',
    ];
    $sql = "SELECT partner_id, name, role, business_name, vehicle_type, vehicle_number, last_lat, last_lng, rating
            FROM partner_profiles
            WHERE is_online = 1
              AND kyc_status = 'verified'
              AND role IN ('bike_rider', 'auto_rider', 'cab_rider', 'tempo_driver')
              AND phone NOT IN ('9000000001','9000000002','9000000003','9000000004','9000000005','9000000006','9000000007','9000000008','9000000009','9000000010','9000000011','9999999999','9595340264','9595340265')
              AND last_lat IS NOT NULL AND last_lng IS NOT NULL";
    $params = [];
    if ($type && isset($aliasMap[$type])) {
        $sql .= " AND role = ?";
        $params[] = $aliasMap[$type];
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

// ---------- ROLE-SCOPED DASHBOARD ----------

function hc_partner_dashboard(array $partner): void {
    $db = getDB();
    $pid = (int)$partner['partner_id'];
    $role = (string)$partner['role'];
    $linkedId = $partner['linked_listing_id'] ? (int)$partner['linked_listing_id'] : 0;

    $todayEarnings = (float)$db->query("SELECT COALESCE(SUM(amount), 0) FROM partner_payouts WHERE partner_id = $pid AND DATE(created_at) = CURDATE()")->fetchColumn();
    $weekEarnings = (float)$db->query("SELECT COALESCE(SUM(amount), 0) FROM partner_payouts WHERE partner_id = $pid AND created_at >= DATE_SUB(NOW(), INTERVAL 7 DAY)")->fetchColumn();

    $pendingBookings = 0;
    $pendingOrders = 0;
    $productsCount = 0;
    $fleetCount = 0;
    $enquiriesCount = 0;

    if (in_array($role, HC_RIDER_ROLES, true)) {
        $vehCat = hc_rider_vehicle_category($role);
        $st = $db->prepare("SELECT COUNT(*) FROM service_bookings WHERE booking_type='transport' AND vehicle_category=? AND status IN ('pending','confirmed') AND assigned_partner_id IS NULL");
        $st->execute([$vehCat]);
        $pendingBookings = (int)$st->fetchColumn();
    } elseif ($role === 'delivery_boy') {
        $pendingOrders = (int)$db->query("SELECT COUNT(*) FROM orders WHERE order_status='packed' AND delivery_partner_id IS NULL")->fetchColumn();
    } elseif ($role === 'shop_seller' && $linkedId > 0) {
        $st = $db->prepare("SELECT COUNT(*) FROM shop_products WHERE listing_id = ? AND is_active = 1");
        $st->execute([$linkedId]);
        $productsCount = (int)$st->fetchColumn();
        $os = $db->prepare("
            SELECT COUNT(DISTINCT o.order_id) FROM orders o
            JOIN order_items oi ON oi.order_id = o.order_id
            WHERE oi.listing_id = ? AND o.order_status IN ('pending','confirmed','processing','packed')
        ");
        $os->execute([$linkedId]);
        $pendingOrders = (int)$os->fetchColumn();
        $es = $db->prepare("SELECT COUNT(*) FROM enquiries WHERE listing_id = ?");
        $es->execute([$linkedId]);
        $enquiriesCount = (int)$es->fetchColumn();
    } elseif ($role === 'travel_agency') {
        $fleetCount = (int)$db->query("SELECT COUNT(*) FROM partner_fleet_vehicles WHERE partner_id = $pid AND is_available = 1")->fetchColumn();
        if ($linkedId > 0) {
            $st = $db->prepare("SELECT COUNT(*) FROM service_bookings WHERE listing_id = ? AND status IN ('pending','confirmed','accepted')");
            $st->execute([$linkedId]);
            $pendingBookings = (int)$st->fetchColumn();
            $es = $db->prepare("SELECT COUNT(*) FROM enquiries WHERE listing_id = ?");
            $es->execute([$linkedId]);
            $enquiriesCount = (int)$es->fetchColumn();
        }
    } elseif ($role === 'service_provider' && $linkedId > 0) {
        $st = $db->prepare("SELECT COUNT(*) FROM service_bookings WHERE listing_id = ? AND status IN ('pending','confirmed','accepted')");
        $st->execute([$linkedId]);
        $pendingBookings = (int)$st->fetchColumn();
        $es = $db->prepare("SELECT COUNT(*) FROM enquiries WHERE listing_id = ?");
        $es->execute([$linkedId]);
        $enquiriesCount = (int)$es->fetchColumn();
    } elseif ($role === 'business_directory' && $linkedId > 0) {
        $es = $db->prepare("SELECT COUNT(*) FROM enquiries WHERE listing_id = ?");
        $es->execute([$linkedId]);
        $enquiriesCount = (int)$es->fetchColumn();
    }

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

// ---------- OWN BOOKINGS (travel_agency / service_provider / business_directory) ----------

function hc_partner_get_requests(array $partner): void {
    $db = getDB();
    $role = (string)$partner['role'];
    $linkedId = $partner['linked_listing_id'] ? (int)$partner['linked_listing_id'] : 0;
    if ($linkedId <= 0) {
        successResponse([]);
        return;
    }

    $statusFilter = getQueryParam('status');
    $sql = "SELECT * FROM service_bookings WHERE listing_id = ?";
    $params = [$linkedId];
    if ($role === 'travel_agency') {
        $sql .= " AND booking_type IN ('car_rental', 'tempo_rental', 'quote')";
    } elseif ($role === 'service_provider') {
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
    $linkedId = $partner['linked_listing_id'] ? (int)$partner['linked_listing_id'] : 0;
    $db = getDB();
    $stmt = $db->prepare("SELECT * FROM service_bookings WHERE booking_id = ? LIMIT 1");
    $stmt->execute([$bookingId]);
    $row = $stmt->fetch();
    if (!$row) errorResponse('Booking not found', 404);

    // Block transport ride PIN bypass completely
    if ($row['booking_type'] === 'transport') {
        errorResponse('Live rides must be managed via the Rider PIN flow.', 403);
    }
    if ($linkedId <= 0 || (int)($row['listing_id'] ?? 0) !== $linkedId) {
        errorResponse('This booking does not belong to your listing.', 403);
    }

    $curStatus = (string)$row['status'];
    $validTransitions = [
        'pending' => ['accepted', 'cancelled'],
        'confirmed' => ['accepted', 'in_progress', 'cancelled'],
        'accepted' => ['in_progress', 'completed', 'cancelled'],
        'in_progress' => ['completed', 'cancelled'],
    ];
    if (!isset($validTransitions[$curStatus]) || !in_array($status, $validTransitions[$curStatus], true)) {
        errorResponse("Cannot transition booking from '$curStatus' to '$status'.", 409);
    }

    $pid = (int)$partner['partner_id'];
    $db->beginTransaction();
    try {
        $upd = $db->prepare("UPDATE service_bookings SET status = ? WHERE booking_id = ? AND status = ?");
        $upd->execute([$status, $bookingId, $curStatus]);
        if ($upd->rowCount() !== 1) {
            $db->rollBack();
            errorResponse('Booking status was changed concurrently. Please refresh.', 409);
        }
        if ($status === 'completed') {
            $dbAmt = max(0.0, (float)($row['estimated_amount'] ?? 0));
            $rawAmt = isset($body['final_amount']) ? (float)$body['final_amount'] : $dbAmt;
            $amount = ($rawAmt > 0.0 && $rawAmt <= max(10000.0, $dbAmt * 2.0)) ? round($rawAmt, 2) : ($dbAmt > 0.0 ? $dbAmt : 150.0);
            $db->prepare("INSERT INTO partner_payouts (partner_id, reference_type, reference_id, title, amount, status) VALUES (?, 'booking', ?, ?, ?, 'completed')")
                ->execute([$pid, $bookingId, (string)$row['listing_title'], $amount]);
            $db->prepare("UPDATE partner_profiles SET total_jobs = total_jobs + 1, total_earnings = total_earnings + ? WHERE partner_id = ?")
                ->execute([$amount, $pid]);
        }
        $db->commit();
    } catch (Throwable $e) {
        if ($db->inTransaction()) $db->rollBack();
        errorResponse('Failed to update booking status.', 500);
    }
    $stmt->execute([$bookingId]);
    successResponse(hc_format_partner_ride($stmt->fetch()), 'Status updated to ' . $status);
}

// ---------- SHOP SELLER PRODUCTS (shop_seller ONLY, strict ownership) ----------

function hc_partner_catalog_products(string $method, array $partner, string $idStr, string $subAction): void {
    $db = getDB();
    $pid = (int)$partner['partner_id'];
    $linkedId = $partner['linked_listing_id'] ? (int)$partner['linked_listing_id'] : 0;

    if ($method === 'GET') {
        if ($linkedId <= 0) {
            successResponse([]);
            return;
        }
        $search = trim((string)getQueryParam('search', ''));
        $sql = "SELECT product_id, listing_id, product_name, shop_category_id, price, discounted_price, image_url, stock_qty, sell_online, is_active
                FROM shop_products WHERE listing_id = ?";
        $params = [$linkedId];
        if ($search !== '') {
            $sql .= " AND product_name LIKE ?";
            $params[] = "%$search%";
        }
        $sql .= " ORDER BY product_id DESC LIMIT 80";
        $stmt = $db->prepare($sql);
        $stmt->execute($params);
        $rows = $stmt->fetchAll();
        successResponse(array_map(fn($r) => [
            'product_id' => (int)$r['product_id'],
            'listing_id' => (int)$r['listing_id'],
            'product_name' => $r['product_name'],
            'shop_category_id' => $r['shop_category_id'] ? (int)$r['shop_category_id'] : null,
            'price' => (float)$r['price'],
            'discounted_price' => $r['discounted_price'] !== null ? (float)$r['discounted_price'] : null,
            'image_url' => $r['image_url'],
            'stock_qty' => (int)($r['stock_qty'] ?? 10),
            'sell_online' => (bool)($r['sell_online'] ?? 0),
            'is_active' => (bool)$r['is_active'],
        ], $rows));
    } elseif ($method === 'PUT' && ctype_digit($idStr) && $subAction === 'availability') {
        // Immediate operational toggle: in-stock / out-of-stock
        if ($linkedId <= 0) {
            errorResponse('No shop listing is linked to your account.', 403);
        }
        $prodId = (int)$idStr;
        $body = getJsonBody();
        $isActive = !empty($body['is_active']) ? 1 : 0;
        $chk = $db->prepare("SELECT 1 FROM shop_products WHERE product_id = ? AND listing_id = ?");
        $chk->execute([$prodId, $linkedId]);
        if (!$chk->fetchColumn()) errorResponse('Product does not belong to your shop.', 403);
        $db->prepare("UPDATE shop_products SET is_active = ? WHERE product_id = ? AND listing_id = ?")
            ->execute([$isActive, $prodId, $linkedId]);
        successResponse(['product_id' => $prodId, 'is_active' => (bool)$isActive], $isActive ? 'Product marked In Stock' : 'Product paused');
    } elseif ($method === 'POST' && $idStr === '') {
        $body = getJsonBody();
        $name = trim((string)($body['product_name'] ?? ''));
        $price = (float)($body['price'] ?? 0);
        if ($name === '' || $price <= 0) errorResponse('Product name and price are required', 400);
        $imgUrl = !empty($body['image_base64'])
            ? hc_save_public_listing_image((string)$body['image_base64'], 'prod_' . $pid)
            : trim((string)($body['image_url'] ?? ''));
        $payload = [
            'product_name' => $name,
            'description' => trim((string)($body['description'] ?? 'Available in Hingoli')),
            'shop_category_id' => max(1, (int)($body['shop_category_id'] ?? 1)),
            'price' => $price,
            'discounted_price' => isset($body['discounted_price']) && $body['discounted_price'] !== null && (float)$body['discounted_price'] > 0 ? (float)$body['discounted_price'] : null,
            'stock_qty' => max(1, (int)($body['stock_qty'] ?? 20)),
            'sell_online' => !empty($body['sell_online']) ? 1 : 0,
            'image_url' => $imgUrl !== '' ? $imgUrl : null,
            'listing_id' => $linkedId ?: null,
        ];
        $editId = hc_queue_pending_edit($db, $pid, 'product', null, 'create', $payload);
        successResponse(['edit_id' => $editId, 'product_name' => $name, 'price' => $price, 'moderation_status' => 'pending'], 'Product submitted for Hingoli Connect verification.', 202);
    } elseif (($method === 'PUT' || $method === 'POST') && ctype_digit($idStr)) {
        $prodId = (int)$idStr;
        $chk = $db->prepare("SELECT 1 FROM shop_products WHERE product_id = ? AND listing_id = ?");
        $chk->execute([$prodId, $linkedId]);
        if (!$chk->fetchColumn()) errorResponse('Product does not belong to your shop.', 403);
        $body = getJsonBody();
        if (!$body) errorResponse('No fields to update', 400);
        $editId = hc_queue_pending_edit($db, $pid, 'product', $prodId, 'update', $body);
        successResponse(['edit_id' => $editId, 'product_id' => $prodId, 'moderation_status' => 'pending'], 'Product update submitted for Hingoli Connect verification.', 202);
    } else {
        errorResponse('Method not allowed', 405);
    }
}

// ---------- TRAVEL AGENCY FLEET (travel_agency ONLY, strict ownership) ----------

function hc_partner_catalog_fleet(string $method, array $partner, string $idStr, string $subAction): void {
    $db = getDB();
    $pid = (int)$partner['partner_id'];

    if ($method === 'GET') {
        $stmt = $db->prepare("SELECT * FROM partner_fleet_vehicles WHERE partner_id = ? ORDER BY is_tempo ASC, vehicle_id ASC");
        $stmt->execute([$pid]);
        $rows = $stmt->fetchAll(); // NO fallback to other agencies' vehicles!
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
    } elseif ($method === 'PUT' && ctype_digit($idStr) && $subAction === 'availability') {
        // Immediate operational toggle: Available / Busy
        $vid = (int)$idStr;
        $body = getJsonBody();
        $avail = !empty($body['is_available']) ? 1 : 0;
        $chk = $db->prepare("SELECT 1 FROM partner_fleet_vehicles WHERE vehicle_id = ? AND partner_id = ?");
        $chk->execute([$vid, $pid]);
        if (!$chk->fetchColumn()) errorResponse('Vehicle does not belong to your agency.', 403);
        $db->prepare("UPDATE partner_fleet_vehicles SET is_available = ? WHERE vehicle_id = ? AND partner_id = ?")->execute([$avail, $vid, $pid]);
        successResponse(['vehicle_id' => $vid, 'is_available' => (bool)$avail], $avail ? 'Vehicle marked Available' : 'Vehicle marked Busy');
    } elseif ($method === 'POST' && $idStr === '') {
        $body = getJsonBody();
        $name = trim((string)($body['vehicle_name'] ?? ''));
        if ($name === '') errorResponse('Vehicle name required', 400);
        $imgUrl = !empty($body['image_base64'])
            ? hc_save_public_listing_image((string)$body['image_base64'], 'veh_' . $pid)
            : trim((string)($body['image_url'] ?? ''));
        $payload = [
            'vehicle_name' => mb_substr($name, 0, 100),
            'seats_or_capacity' => mb_substr(trim((string)($body['seats_or_capacity'] ?? '7 Seater')), 0, 60),
            'is_tempo' => !empty($body['is_tempo']) ? 1 : 0,
            'ac_rate_per_km' => max(1, (int)($body['ac_rate_per_km'] ?? 14)),
            'non_ac_rate_per_km' => isset($body['non_ac_rate_per_km']) && $body['non_ac_rate_per_km'] !== null && (int)$body['non_ac_rate_per_km'] > 0
                ? (int)$body['non_ac_rate_per_km'] : null,
            'min_km_per_day' => max(0, (int)($body['min_km_per_day'] ?? 300)),
            'flat_price_label' => !empty($body['flat_price_label']) ? mb_substr(trim((string)$body['flat_price_label']), 0, 40) : null,
            'image_url' => $imgUrl !== '' ? $imgUrl : null,
            'listing_id' => $partner['linked_listing_id'] ? (int)$partner['linked_listing_id'] : null,
        ];
        $editId = hc_queue_pending_edit($db, $pid, 'fleet', null, 'create', $payload);
        successResponse(['edit_id' => $editId, 'vehicle_name' => $name, 'moderation_status' => 'pending'], 'Vehicle submitted for verification.', 202);
    } elseif ($method === 'PUT' && ctype_digit($idStr)) {
        $vid = (int)$idStr;
        $chk = $db->prepare("SELECT 1 FROM partner_fleet_vehicles WHERE vehicle_id = ? AND partner_id = ?");
        $chk->execute([$vid, $pid]);
        if (!$chk->fetchColumn()) errorResponse('Vehicle does not belong to your agency.', 403);
        $body = getJsonBody();
        if (!$body) errorResponse('No fields to update', 400);
        $editId = hc_queue_pending_edit($db, $pid, 'fleet', $vid, 'update', $body);
        successResponse(['edit_id' => $editId, 'vehicle_id' => $vid, 'moderation_status' => 'pending'], 'Fleet rate update submitted for verification.', 202);
    } else {
        errorResponse('Method not allowed', 405);
    }
}

// ---------- SERVICE PROVIDER PRICE CATALOG (service_provider ONLY, rich units + ownership) ----------

function hc_partner_catalog_rate_card(string $method, array $partner, string $idStr, string $subAction): void {
    $db = getDB();
    $pid = (int)$partner['partner_id'];
    $listingId = $partner['linked_listing_id'] ? (int)$partner['linked_listing_id'] : 0;

    if ($method === 'GET') {
        if ($listingId <= 0) {
            successResponse([]); // NO fallback to other providers' rate cards!
            return;
        }
        $stmt = $db->prepare("
            SELECT item_id, listing_id, item_name, item_description, price, discounted_price, price_unit, is_active
            FROM listing_price_list
            WHERE listing_id = ?
            ORDER BY sort_order ASC, item_id DESC
        ");
        $stmt->execute([$listingId]);
        $rows = $stmt->fetchAll();
        successResponse(array_map(fn($r) => [
            'id' => (int)$r['item_id'],
            'listing_id' => (int)$r['listing_id'],
            'name' => (string)$r['item_name'],
            'description' => (string)($r['item_description'] ?? ''),
            'price' => (float)($r['price'] ?? 0),
            'discounted_price' => $r['discounted_price'] !== null ? (float)$r['discounted_price'] : null,
            'price_unit' => (string)($r['price_unit'] ?? 'per_service'),
            'is_active' => (bool)$r['is_active'],
        ], $rows));
    } elseif ($method === 'PUT' && ctype_digit($idStr) && $subAction === 'availability') {
        // Immediate operational toggle: Active / Paused
        $itemId = (int)$idStr;
        $body = getJsonBody();
        $isActive = !empty($body['is_active']) ? 1 : 0;
        $chk = $db->prepare("SELECT 1 FROM listing_price_list WHERE item_id = ? AND listing_id = ?");
        $chk->execute([$itemId, $listingId]);
        if (!$chk->fetchColumn()) errorResponse('Rate item does not belong to your service listing.', 403);
        $db->prepare("UPDATE listing_price_list SET is_active = ? WHERE item_id = ? AND listing_id = ?")->execute([$isActive, $itemId, $listingId]);
        successResponse(['id' => $itemId, 'is_active' => (bool)$isActive], $isActive ? 'Service item resumed' : 'Service item paused');
    } elseif ($method === 'POST' && $idStr === '') {
        $body = getJsonBody();
        $name = trim((string)($body['name'] ?? ''));
        $price = (float)($body['price'] ?? 0);
        $unit = in_array(($body['price_unit'] ?? 'per_service'), HC_PRICE_UNITS, true) ? (string)$body['price_unit'] : 'per_service';
        $discounted = isset($body['discounted_price']) && $body['discounted_price'] !== null && (float)$body['discounted_price'] > 0
            ? (float)$body['discounted_price'] : null;
        $desc = trim((string)($body['description'] ?? ''));
        $itemCat = mb_substr(trim((string)($body['item_category'] ?? '')), 0, 100);
        $durationMins = isset($body['duration_minutes']) && is_numeric($body['duration_minutes']) && (int)$body['duration_minutes'] > 0
            ? (int)$body['duration_minutes'] : null;
        if ($name === '' || $price <= 0) errorResponse('Service name and price are required', 400);
        $editId = hc_queue_pending_edit($db, $pid, 'rate_card', $listingId > 0 ? $listingId : null, 'create', [
            'name' => $name,
            'price' => $price,
            'discounted_price' => $discounted,
            'price_unit' => $unit,
            'description' => $desc,
            'item_category' => $itemCat !== '' ? $itemCat : null,
            'duration_minutes' => $durationMins,
            'listing_id' => $listingId > 0 ? $listingId : null,
        ]);
        successResponse([
            'edit_id' => $editId,
            'name' => $name,
            'price' => $price,
            'discounted_price' => $discounted,
            'price_unit' => $unit,
            'description' => $desc,
            'moderation_status' => 'pending',
        ], 'Service rate submitted for Hingoli Connect verification.', 202);
    } elseif ($method === 'PUT' && ctype_digit($idStr)) {
        $itemId = (int)$idStr;
        $chk = $db->prepare("SELECT 1 FROM listing_price_list WHERE item_id = ? AND listing_id = ?");
        $chk->execute([$itemId, $listingId]);
        if (!$chk->fetchColumn()) errorResponse('Rate item does not belong to your service listing.', 403);
        $body = getJsonBody();
        $unit = isset($body['price_unit']) && in_array($body['price_unit'], HC_PRICE_UNITS, true) ? (string)$body['price_unit'] : 'per_service';
        $payload = [
            'item_id' => $itemId,
            'name' => trim((string)($body['name'] ?? '')),
            'price' => (float)($body['price'] ?? 0),
            'discounted_price' => isset($body['discounted_price']) && $body['discounted_price'] !== null && (float)$body['discounted_price'] > 0
                ? (float)$body['discounted_price'] : null,
            'price_unit' => $unit,
            'description' => trim((string)($body['description'] ?? '')),
        ];
        if ($payload['name'] === '' || $payload['price'] <= 0) errorResponse('Service name and valid price are required', 400);
        $editId = hc_queue_pending_edit($db, $pid, 'rate_card', $itemId, 'update', $payload);
        successResponse(['edit_id' => $editId, 'id' => $itemId, 'moderation_status' => 'pending'], 'Price update submitted for verification.', 202);
    } elseif ($method === 'DELETE' && ctype_digit($idStr)) {
        $itemId = (int)$idStr;
        $chk = $db->prepare("SELECT 1 FROM listing_price_list WHERE item_id = ? AND listing_id = ?");
        $chk->execute([$itemId, $listingId]);
        if (!$chk->fetchColumn()) errorResponse('Rate item does not belong to your service listing.', 403);
        $editId = hc_queue_pending_edit($db, $pid, 'rate_card', $itemId, 'delete', ['item_id' => $itemId]);
        successResponse(['edit_id' => $editId, 'id' => $itemId, 'moderation_status' => 'pending'], 'Rate removal submitted for verification.', 202);
    } else {
        errorResponse('Method not allowed', 405);
    }
}

// ---------- SHOP SELLER ORDERS (shop_seller ONLY, scoped to own shop products) ----------

function hc_partner_get_orders(array $partner): void {
    $db = getDB();
    $linkedId = $partner['linked_listing_id'] ? (int)$partner['linked_listing_id'] : 0;
    if ($linkedId <= 0) {
        successResponse([]);
        return;
    }
    $stmt = $db->prepare("
        SELECT DISTINCT o.order_id, o.order_number, o.total_amount, o.payment_method, o.payment_status,
               o.order_status, o.delivery_earnings, o.delivery_partner_id, o.created_at,
               u.username AS customer_name, u.phone AS customer_phone,
               a.address_line1, a.city, a.pincode AS postal_code
        FROM orders o
        JOIN order_items oi ON oi.order_id = o.order_id
        LEFT JOIN users u ON o.user_id = u.user_id
        LEFT JOIN user_addresses a ON o.address_id = a.address_id
        WHERE oi.listing_id = ?
        ORDER BY o.order_id DESC
        LIMIT 40
    ");
    $stmt->execute([$linkedId]);
    $rows = $stmt->fetchAll();

    successResponse(array_map(fn($o) => [
        'order_id' => (int)$o['order_id'],
        'order_number' => (string)$o['order_number'],
        'total_amount' => (float)$o['total_amount'],
        'payment_method' => (string)$o['payment_method'],
        'payment_status' => (string)$o['payment_status'],
        'order_status' => (string)$o['order_status'],
        'delivery_earnings' => (float)($o['delivery_earnings'] ?? 40.0),
        'delivery_partner_id' => $o['delivery_partner_id'] ? (int)$o['delivery_partner_id'] : null,
        'customer_name' => $o['customer_name'] ?? 'Hingoli Customer',
        'customer_phone' => $o['customer_phone'] ?? '',
        'delivery_address' => trim(($o['address_line1'] ?? '') . ', ' . ($o['city'] ?? 'Hingoli') . ' ' . ($o['postal_code'] ?? '')),
        'created_at' => $o['created_at'],
    ], $rows));
}

function hc_partner_update_order_status(array $partner, int $orderId): void {
    $body = getJsonBody();
    $status = trim((string)($body['status'] ?? ''));
    // Shop seller manages packing & cancellation; once 'packed', delivery_boy handles pickup & drop!
    $allowed = ['confirmed', 'packed', 'cancelled'];
    if (!in_array($status, $allowed, true)) {
        errorResponse('Shop sellers can mark orders confirmed, packed, or cancelled. Delivery Boy completes pickup & delivery.', 403);
    }
    $linkedId = $partner['linked_listing_id'] ? (int)$partner['linked_listing_id'] : 0;
    $db = getDB();
    $own = $db->prepare("
        SELECT o.order_id, o.order_status
        FROM orders o
        JOIN order_items oi ON oi.order_id = o.order_id
        WHERE o.order_id = ? AND oi.listing_id = ?
        LIMIT 1
    ");
    $own->execute([$orderId, $linkedId]);
    $ordRow = $own->fetch();
    if (!$ordRow) {
        errorResponse('This order does not belong to your shop.', 403);
    }

    $curOrdStatus = (string)$ordRow['order_status'];
    $validOrderTransitions = [
        'pending' => ['confirmed', 'packed', 'cancelled'],
        'confirmed' => ['packed', 'cancelled'],
        'processing' => ['packed', 'cancelled'],
        'packed' => ['cancelled'],
    ];
    if (!isset($validOrderTransitions[$curOrdStatus]) || !in_array($status, $validOrderTransitions[$curOrdStatus], true)) {
        errorResponse("Cannot transition order from '$curOrdStatus' to '$status'.", 409);
    }

    if ($status === 'packed') {
        $db->prepare("UPDATE orders SET order_status = 'packed', delivery_offer_expires_at = DATE_ADD(NOW(), INTERVAL 90 SECOND) WHERE order_id = ?")
            ->execute([$orderId]);
        $ord = $db->prepare("SELECT order_number, delivery_earnings FROM orders WHERE order_id = ? LIMIT 1");
        $ord->execute([$orderId]);
        $ordData = $ord->fetch();
        $fee = (int)round((float)($ordData['delivery_earnings'] ?? 40));
        $onum = (string)($ordData['order_number'] ?? $orderId);
        if (function_exists('hc_rtdb_sync_delivery_offer')) {
            hc_rtdb_sync_delivery_offer($orderId, [
                'order_id' => $orderId,
                'order_number' => $onum,
                'delivery_fee' => $fee,
            ]);
        }
        // Push instant FCM delivery offer to online delivery_boy devices in PARALLEL (non-blocking curl_multi)
        if (function_exists('hc_broadcast_fcm_data')) {
            $boys = $db->query("
                SELECT DISTINCT t.fcm_token
                FROM partner_profiles p
                JOIN partner_fcm_tokens t ON t.partner_id = p.partner_id
                WHERE p.role = 'delivery_boy' AND p.is_online = 1
                LIMIT 40
            ")->fetchAll(PDO::FETCH_COLUMN);
            if (!empty($boys)) {
                hc_broadcast_fcm_data($boys, "New Delivery #$onum • ₹$fee", "Ready for pickup at Hingoli Bazaar shop", [
                    'type' => 'new_delivery',
                    'order_id' => (string)$orderId,
                    'order_number' => $onum,
                    'delivery_fee' => (string)$fee,
                ]);
            }
        }
    } else {
        $db->prepare("UPDATE orders SET order_status = ? WHERE order_id = ?")->execute([$status, $orderId]);
        if (in_array($status, ['cancelled', 'delivered'], true) && function_exists('hc_rtdb_sync_delivery_offer')) {
            hc_rtdb_sync_delivery_offer($orderId, null);
        }
    }
    successResponse(['order_id' => $orderId, 'order_status' => $status], $status === 'packed' ? 'Order packed! Dispatched to online Delivery Boys.' : 'Order updated to ' . $status);
}

// ---------- EARNINGS & KYC ----------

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
    $existingRaw = (string)($partner['kyc_doc_ref'] ?? '');
    $existingJson = json_decode($existingRaw, true);
    if (is_array($existingJson)) {
        $existingJson['manual_doc_ref'] = $docRef;
        $existingJson['resubmitted_at'] = date('c');
        $storedRef = json_encode($existingJson, JSON_UNESCAPED_UNICODE);
    } else {
        $storedRef = json_encode([
            'identity_type' => 'manual',
            'identity_number' => substr($docRef, 0, 64),
            'submitted_at' => date('c'),
        ], JSON_UNESCAPED_UNICODE);
    }
    $db->prepare("UPDATE partner_profiles SET kyc_doc_ref = ?, kyc_status = 'pending' WHERE partner_id = ?")->execute([$storedRef, $pid]);
    successResponse(['kyc_status' => 'pending', 'kyc_doc_ref' => $storedRef], 'KYC submitted for Hingoli Connect verification');
}

function hc_save_public_listing_image(string $b64, string $prefix): string {
    $b64 = trim($b64);
    if ($b64 === '') return '';
    if (str_contains($b64, ',')) {
        $b64 = substr($b64, strpos($b64, ',') + 1);
    }
    $bin = base64_decode($b64, true);
    if ($bin === false || strlen($bin) <= 100 || strlen($bin) > 3_500_000) return '';
    $ext = '';
    if (substr($bin, 0, 3) === "\xFF\xD8\xFF") $ext = 'jpg';
    elseif (substr($bin, 0, 8) === "\x89PNG\r\n\x1a\n") $ext = 'png';
    if ($ext === '') return '';
    $dir = '/var/www/hingoliconnect/uploads/listings';
    if (!is_dir($dir)) {
        @mkdir($dir, 0755, true);
    }
    $fname = $prefix . '_' . time() . '_' . bin2hex(random_bytes(4)) . '.' . $ext;
    if (@file_put_contents($dir . '/' . $fname, $bin) === false) return '';
    @chmod($dir . '/' . $fname, 0644);
    return 'https://hingoliconnect.in/uploads/listings/' . $fname;
}

// ---------- REAL ESTATE PARTNER ENDPOINTS (always saved as pending for admin approval) ----------
function hc_partner_real_estate(string $method, array $partner, string $idStr, string $subAction): void {
    $db = getDB();
    $pid = (int)$partner['partner_id'];

    if ($method === 'GET' && $idStr === '') {
        $stmt = $db->prepare("SELECT * FROM real_estate_listings WHERE partner_id = ? ORDER BY property_id DESC LIMIT 100");
        $stmt->execute([$pid]);
        $rows = $stmt->fetchAll(PDO::FETCH_ASSOC);
        successResponse(array_map('hc_format_real_estate_row', $rows));
        return;
    }

    if ($method === 'POST' && $idStr === '') {
        // Anti-spam limit: unverified partners can hold max 10 active+pending listings
        if (strtolower((string)($partner['kyc_status'] ?? 'unverified')) !== 'verified') {
            $cntSt = $db->prepare("SELECT COUNT(*) FROM real_estate_listings WHERE partner_id = ? AND status IN ('pending','active')");
            $cntSt->execute([$pid]);
            if ((int)$cntSt->fetchColumn() >= 10) {
                errorResponse('पडताळणी नसलेल्या खात्यावर कमाल 10 प्रॉपर्टी जोडता येतात. अमर्याद लिस्टिंगसाठी खाते टॅबवरून ऐच्छिक पडताळणी (Verified ✓) करा.', 403);
            }
        }
        $body = getJsonBody();
        $propType = in_array(($body['property_type'] ?? ''), ['plot', 'house', 'farm', 'shop'], true) ? $body['property_type'] : 'plot';
        $dealType = in_array(($body['deal_type'] ?? ''), ['sale', 'rent'], true) ? $body['deal_type'] : 'sale';
        $title = mb_substr(trim((string)($body['title'] ?? '')), 0, 180);
        $desc = trim((string)($body['description'] ?? ''));
        $price = (float)($body['price'] ?? 0);
        $areaText = mb_substr(trim((string)($body['area_text'] ?? '')), 0, 80);
        $location = mb_substr(trim((string)($body['location'] ?? ($partner['address'] ?: 'Hingoli'))), 0, 180);
        $city = mb_substr(trim((string)($body['city'] ?? 'Hingoli')), 0, 80);
        $ownerName = mb_substr(trim((string)($partner['name'] ?: 'Hingoli Owner')), 0, 120);
        $phone = trim((string)($partner['phone'] ?? ''));
        $callMode = ($partner['call_mode'] ?? 'direct') === 'inapp' ? 'inapp' : 'direct';

        if (mb_strlen($title) < 3) errorResponse('Property title is required.', 400);
        if ($price <= 0) errorResponse('Please enter a valid price.', 400);

        $mainUrl = hc_save_public_listing_image((string)($body['main_image_base64'] ?? ''), 're_' . $pid);
        if ($mainUrl === '') errorResponse('प्रॉपर्टीचा मुख्य फोटो आवश्यक आहे.', 400);
        $extras = [];
        if (!empty($body['extra_images_base64']) && is_array($body['extra_images_base64'])) {
            foreach (array_slice($body['extra_images_base64'], 0, 3) as $xb64) {
                $u = hc_save_public_listing_image((string)$xb64, 'rex_' . $pid);
                if ($u !== '') $extras[] = $u;
            }
        }
        $extrasJson = empty($extras) ? null : json_encode($extras);

        $lat = isset($body['latitude']) && is_numeric($body['latitude']) ? (float)$body['latitude'] : null;
        $lng = isset($body['longitude']) && is_numeric($body['longitude']) ? (float)$body['longitude'] : null;
        if ($lat === null || $lng === null || $lat < -90 || $lat > 90 || $lng < -180 || $lng > 180 || ($lat == 0.0 && $lng == 0.0)) {
            $lat = null;
            $lng = null;
        }
        $ins = $db->prepare("
            INSERT INTO real_estate_listings
                (partner_id, user_id, property_type, deal_type, title, description, price, area_text, location, city, latitude, longitude, main_image_url, additional_images, owner_name, phone, call_mode, status)
            VALUES (?, NULL, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'pending')
        ");
        $ins->execute([
            $pid, $propType, $dealType, $title, $desc, $price, $areaText, $location, $city,
            $lat, $lng,
            $mainUrl !== '' ? $mainUrl : null, $extrasJson, $ownerName, $phone, $callMode
        ]);
        $newId = (int)$db->lastInsertId();
        $row = $db->query("SELECT * FROM real_estate_listings WHERE property_id = " . $newId)->fetch(PDO::FETCH_ASSOC);
        successResponse(hc_format_real_estate_row($row), 'प्रॉपर्टी पडताळणीसाठी पाठवली आहे! अ‍ॅडमिन मंजुरीनंतर लगेच दिसेल.', 201);
        return;
    }

    if ($method === 'PUT' && ctype_digit($idStr) && $subAction === 'status') {
        $propId = (int)$idStr;
        $body = getJsonBody();
        $newStatus = in_array(($body['status'] ?? ''), ['paused', 'sold', 'pending'], true) ? $body['status'] : '';
        if ($newStatus === '') errorResponse('Invalid status', 400);
        $chk = $db->prepare("SELECT property_id FROM real_estate_listings WHERE property_id = ? AND partner_id = ? LIMIT 1");
        $chk->execute([$propId, $pid]);
        if (!$chk->fetchColumn()) errorResponse('Property not found or access denied.', 403);
        $db->prepare("UPDATE real_estate_listings SET status = ? WHERE property_id = ?")->execute([$newStatus, $propId]);
        successResponse(['property_id' => $propId, 'status' => $newStatus], 'Status updated.');
        return;
    }

    errorResponse('Endpoint not found', 404);
}

// ---------- SELL OLD PARTNER ENDPOINTS (always saved as pending for admin approval) ----------
function hc_partner_old_products(string $method, array $partner, string $idStr, string $subAction): void {
    $db = getDB();
    $pid = (int)$partner['partner_id'];

    if ($method === 'GET' && $idStr === '') {
        $stmt = $db->prepare("
            SELECT op.*, oc.name AS old_cat_name, oc.name_mr AS old_cat_name_mr,
                   pp.name AS partner_name, pp.phone AS partner_phone, pp.call_mode AS partner_call_mode, pp.kyc_status AS partner_kyc
            FROM old_products op
            LEFT JOIN old_categories oc ON oc.id = op.old_category_id
            LEFT JOIN partner_profiles pp ON pp.partner_id = op.partner_id
            WHERE op.partner_id = ? AND op.status != 'deleted'
            ORDER BY op.product_id DESC
            LIMIT 100
        ");
        $stmt->execute([$pid]);
        $rows = $stmt->fetchAll(PDO::FETCH_ASSOC);
        successResponse(array_map('hc_format_sell_old_row', $rows));
        return;
    }

    if ($method === 'POST' && $idStr === '') {
        // Anti-spam limit: unverified partners can hold max 10 active+pending used items
        if (strtolower((string)($partner['kyc_status'] ?? 'unverified')) !== 'verified') {
            $cntSt = $db->prepare("SELECT COUNT(*) FROM old_products WHERE partner_id = ? AND status IN ('pending','active')");
            $cntSt->execute([$pid]);
            if ((int)$cntSt->fetchColumn() >= 10) {
                errorResponse('पडताळणी नसलेल्या खात्यावर कमाल 10 जुन्या वस्तू जोडता येतात. अमर्याद वस्तूंसाठी खाते टॅबवरून ऐच्छिक पडताळणी (Verified ✓) करा.', 403);
            }
        }
        $body = getJsonBody();
        $name = mb_substr(trim((string)($body['product_name'] ?? '')), 0, 200);
        $desc = trim((string)($body['description'] ?? ''));
        $price = (float)($body['price'] ?? 0);
        $oldCatId = isset($body['category_id']) && is_numeric($body['category_id']) ? (int)$body['category_id'] : 3;
        $condition = in_array(($body['condition'] ?? ''), ['like_new', 'good', 'fair', 'poor'], true) ? $body['condition'] : 'good';
        $ageMonths = isset($body['age_months']) && is_numeric($body['age_months']) ? max(0, min(240, (int)$body['age_months'])) : null;
        $brand = mb_substr(trim((string)($body['brand'] ?? '')), 0, 100);
        $city = mb_substr(trim((string)($body['city'] ?? ($partner['address'] ?: 'Hingoli'))), 0, 100);
        $hasBill = !empty($body['has_bill']) ? 1 : 0;

        if (mb_strlen($name) < 2) errorResponse('Product name is required.', 400);
        if ($price <= 0) errorResponse('Please enter a valid price.', 400);

        $mainUrl = hc_save_public_listing_image((string)($body['main_image_base64'] ?? ''), 'old_' . $pid);
        if ($mainUrl === '') errorResponse('वस्तूचा मुख्य फोटो आवश्यक आहे.', 400);
        $extras = [];
        if (!empty($body['extra_images_base64']) && is_array($body['extra_images_base64'])) {
            foreach (array_slice($body['extra_images_base64'], 0, 3) as $xb64) {
                $u = hc_save_public_listing_image((string)$xb64, 'oldx_' . $pid);
                if ($u !== '') $extras[] = $u;
            }
        }
        $extrasJson = empty($extras) ? null : json_encode($extras);

        $lat = isset($body['latitude']) && is_numeric($body['latitude']) ? (float)$body['latitude'] : null;
        $lng = isset($body['longitude']) && is_numeric($body['longitude']) ? (float)$body['longitude'] : null;
        if ($lat === null || $lng === null || $lat < -90 || $lat > 90 || $lng < -180 || $lng > 180 || ($lat == 0.0 && $lng == 0.0)) {
            $lat = null;
            $lng = null;
        }
        $ins = $db->prepare("
            INSERT INTO old_products
                (user_id, partner_id, product_name, description, old_category_id, price, image_url, additional_images, `condition`, age_months, has_bill, brand, city, latitude, longitude, show_phone, status, listing_fee, listing_fee_status)
            VALUES (NULL, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 1, 'pending', 0.00, 'waived')
        ");
        $ins->execute([
            $pid, $name, $desc, $oldCatId, $price,
            $mainUrl !== '' ? $mainUrl : null, $extrasJson, $condition, $ageMonths, $hasBill, $brand, $city, $lat, $lng
        ]);
        $newId = (int)$db->lastInsertId();
        $rowStmt = $db->prepare("
            SELECT op.*, oc.name AS old_cat_name, oc.name_mr AS old_cat_name_mr,
                   pp.name AS partner_name, pp.phone AS partner_phone, pp.call_mode AS partner_call_mode, pp.kyc_status AS partner_kyc
            FROM old_products op
            LEFT JOIN old_categories oc ON oc.id = op.old_category_id
            LEFT JOIN partner_profiles pp ON pp.partner_id = op.partner_id
            WHERE op.product_id = ? LIMIT 1
        ");
        $rowStmt->execute([$newId]);
        $row = $rowStmt->fetch(PDO::FETCH_ASSOC);
        successResponse(hc_format_sell_old_row($row), 'जुनी वस्तू पडताळणीसाठी पाठवली आहे! अ‍ॅडमिन मंजुरीनंतर लगेच दिसेल.', 201);
        return;
    }

    if ($method === 'PUT' && ctype_digit($idStr) && $subAction === 'status') {
        $prodId = (int)$idStr;
        $body = getJsonBody();
        $newStatus = in_array(($body['status'] ?? ''), ['sold', 'deleted', 'pending'], true) ? $body['status'] : '';
        if ($newStatus === '') errorResponse('Invalid status', 400);
        $chk = $db->prepare("SELECT product_id FROM old_products WHERE product_id = ? AND partner_id = ? LIMIT 1");
        $chk->execute([$prodId, $pid]);
        if (!$chk->fetchColumn()) errorResponse('Item not found or access denied.', 403);
        $db->prepare("UPDATE old_products SET status = ? WHERE product_id = ?")->execute([$newStatus, $prodId]);
        successResponse(['product_id' => $prodId, 'status' => $newStatus], 'Status updated.');
        return;
    }

    errorResponse('Endpoint not found', 404);
}

// ---------- STRICTLY SCOPED INBOX, LISTINGS, JOBS, REVIEWS ----------

function hc_partner_get_inbox(array $partner): void {
    $db = getDB();
    $linkedId = $partner['linked_listing_id'] ? (int)$partner['linked_listing_id'] : 0;
    if ($linkedId <= 0) {
        successResponse(['enquiries' => [], 'bookings' => []]);
        return;
    }

    $eStmt = $db->prepare("
        SELECT e.enquiry_id, e.listing_id, e.enquiry_type, e.name, e.phone, e.message, e.created_at,
               l.title AS listing_title, u.username AS customer_name
        FROM enquiries e
        LEFT JOIN listings l ON e.listing_id = l.listing_id
        LEFT JOIN users u ON e.user_id = u.user_id
        WHERE e.listing_id = ?
        ORDER BY e.enquiry_id DESC
        LIMIT 25
    ");
    $eStmt->execute([$linkedId]);
    $enquiries = $eStmt->fetchAll();

    $bStmt = $db->prepare("
        SELECT booking_id, listing_id, listing_title, booking_type, selected_items, status, created_at
        FROM service_bookings
        WHERE listing_id = ?
        ORDER BY booking_id DESC
        LIMIT 20
    ");
    $bStmt->execute([$linkedId]);
    $bookings = $bStmt->fetchAll();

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

function hc_partner_listings(string $method, array $partner, string $idStr, string $subAction): void {
    $db = getDB();
    $pid = (int)$partner['partner_id'];
    $userId = $partner['user_id'] ? (int)$partner['user_id'] : 0;
    $linkedId = $partner['linked_listing_id'] ? (int)$partner['linked_listing_id'] : 0;

    if ($method === 'GET' && $idStr === '') {
        $conds = ['l.partner_id = ?'];
        $params = [$pid];
        if ($linkedId > 0) { $conds[] = 'l.listing_id = ?'; $params[] = $linkedId; }
        if ($userId > 0) { $conds[] = 'l.user_id = ?'; $params[] = $userId; }

        $sql = "SELECT l.listing_id, l.listing_type, l.title, l.description, l.location, l.city,
                       l.main_image_url, l.status, l.is_verified, l.view_count, l.review_count, l.avg_rating,
                       c.name AS category_name, bl.business_phone, sl.availability, sl.hourly_rate
                FROM listings l
                LEFT JOIN categories c ON l.category_id = c.category_id
                LEFT JOIN business_listings bl ON l.listing_id = bl.listing_id
                LEFT JOIN services_listings sl ON l.listing_id = sl.listing_id
                WHERE (" . implode(' OR ', $conds) . ") AND l.listing_type IN ('business', 'services')
                ORDER BY l.updated_at DESC, l.listing_id DESC LIMIT 20";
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
    } elseif ($method === 'PUT' && ctype_digit($idStr) && $subAction === 'availability') {
        $lid = (int)$idStr;
        $chk = $db->prepare("SELECT 1 FROM listings WHERE listing_id = ? AND (listing_id = ? OR partner_id = ?) LIMIT 1");
        $chk->execute([$lid, $linkedId, $pid]);
        if (!$chk->fetchColumn()) errorResponse('Listing does not belong to you.', 403);
        $body = getJsonBody();
        $status = !empty($body['is_active']) ? 'active' : 'inactive';
        $db->prepare("UPDATE listings SET status = ? WHERE listing_id = ?")->execute([$status, $lid]);
        successResponse(['listing_id' => $lid, 'status' => $status], $status === 'active' ? 'Listing is now OPEN' : 'Listing paused');
    } elseif ($method === 'POST' && $idStr === '') {
        $body = getJsonBody();
        $title = trim((string)($body['title'] ?? ''));
        $rawType = strtolower(trim((string)($body['listing_type'] ?? '')));
        $type = in_array($rawType, ['services', 'business'], true)
            ? $rawType
            : ($partner['role'] === 'service_provider' ? 'services' : 'business');
        if ($title === '') errorResponse('Business or service title is required', 400);
        $requestedCatId = (int)($body['subcategory_id'] ?? 0);
        if ($requestedCatId <= 0) {
            $requestedCatId = (int)($body['category_id'] ?? 0);
        }
        $parentCatId = (int)($body['parent_category_id'] ?? 0);
        $defaultCatId = $type === 'business' ? 150088 : 120001;
        $finalCatId = $requestedCatId > 0 ? $requestedCatId : $defaultCatId;
        if ($requestedCatId > 0) {
            $cChk = $db->prepare("SELECT listing_type, parent_id FROM categories WHERE category_id = ? LIMIT 1");
            $cChk->execute([$requestedCatId]);
            $catRow = $cChk->fetch(PDO::FETCH_ASSOC);
            if (!$catRow) {
                errorResponse('Selected category not found.', 400);
            }
            if ((string)$catRow['listing_type'] !== $type) {
                errorResponse('Selected category does not match listing type (' . $type . ').', 400);
            }
            if ($parentCatId <= 0 && !empty($catRow['parent_id'])) {
                $parentCatId = (int)$catRow['parent_id'];
            }
        }
        $payload = [
            'title' => $title,
            'listing_type' => $type,
            'description' => trim((string)($body['description'] ?? '')),
            'location' => trim((string)($body['location'] ?? ($partner['address'] ?: 'Hingoli'))),
            'city' => trim((string)($body['city'] ?? 'Hingoli')),
            'phone' => trim((string)($body['phone'] ?? $partner['phone'])),
            'availability' => trim((string)($body['availability'] ?? '9 AM - 9 PM')),
            'category_id' => $parentCatId > 0 ? $parentCatId : $finalCatId,
            'subcategory_id' => ($parentCatId > 0 && $finalCatId !== $parentCatId) ? $finalCatId : null,
            'partner_id' => $pid,
            'user_id' => $userId > 0 ? $userId : null,
        ];
        $editId = hc_queue_pending_edit($db, $pid, 'listing', null, 'create', $payload);
        successResponse(['edit_id' => $editId, 'title' => $title, 'listing_type' => $type, 'moderation_status' => 'pending'], 'Listing submitted for Hingoli Connect verification.', 202);
    } elseif (($method === 'PUT' || $method === 'POST') && ctype_digit($idStr)) {
        $lid = (int)$idStr;
        $chk = $db->prepare("SELECT 1 FROM listings WHERE listing_id = ? AND (listing_id = ? OR partner_id = ?) LIMIT 1");
        $chk->execute([$lid, $linkedId, $pid]);
        if (!$chk->fetchColumn()) errorResponse('Listing does not belong to you.', 403);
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
    $pid = (int)$partner['partner_id'];
    $userId = $partner['user_id'] ? (int)$partner['user_id'] : 0;

    if ($method === 'GET' && $idStr === '') {
        $stmt = $db->prepare("
            SELECT l.listing_id, l.title, l.description, l.location, l.city, l.status, l.created_at,
                   j.job_title, j.employment_type, j.salary_min, j.salary_max, j.vacancies, j.education_required
            FROM listings l
            LEFT JOIN job_listings j ON l.listing_id = j.listing_id
            WHERE l.listing_type = 'jobs' AND (l.partner_id = ? OR (? > 0 AND l.user_id = ?))
            ORDER BY l.listing_id DESC
            LIMIT 25
        ");
        $stmt->execute([$pid, $userId, $userId]);
        $rows = $stmt->fetchAll();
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
        $empType = in_array(($body['employment_type'] ?? ''), ['full_time', 'part_time', 'contract', 'internship', 'freelance'], true)
            ? $body['employment_type'] : 'full_time';
        $salPeriod = in_array(($body['salary_period'] ?? ''), ['hourly', 'daily', 'weekly', 'monthly', 'yearly'], true)
            ? $body['salary_period'] : 'monthly';
        $remoteOpt = in_array(($body['remote_option'] ?? ''), ['on_site', 'remote', 'hybrid'], true)
            ? $body['remote_option'] : 'on_site';
        $payload = [
            'title' => $title,
            'listing_type' => 'jobs',
            'description' => trim((string)($body['description'] ?? '')),
            'location' => trim((string)($body['location'] ?? ($partner['address'] ?: 'Hingoli'))),
            'city' => trim((string)($body['city'] ?? 'Hingoli')),
            'employment_type' => $empType,
            'salary_period' => $salPeriod,
            'remote_option' => $remoteOpt,
            'salary_min' => isset($body['salary_min']) ? (float)$body['salary_min'] : 10000.0,
            'salary_max' => isset($body['salary_max']) ? (float)$body['salary_max'] : 18000.0,
            'vacancies' => max(1, (int)($body['vacancies'] ?? 1)),
            'experience_required_years' => max(0, (int)($body['experience_required'] ?? 0)),
            'education_required' => trim((string)($body['education_required'] ?? 'Any Graduate / 12th')),
            'partner_id' => $pid,
            'user_id' => $userId > 0 ? $userId : null,
        ];
        $editId = hc_queue_pending_edit($db, $pid, 'listing', null, 'create', $payload);
        successResponse(['edit_id' => $editId, 'title' => $title, 'moderation_status' => 'pending'], 'Job post submitted for Hingoli Connect verification.', 202);
    } elseif ($method === 'DELETE' && ctype_digit($idStr)) {
        $stmt = $db->prepare("UPDATE listings SET status = 'inactive' WHERE listing_id = ? AND listing_type = 'jobs' AND (partner_id = ? OR (? > 0 AND user_id = ?))");
        $stmt->execute([(int)$idStr, $pid, $userId, $userId]);
        if ($stmt->rowCount() === 0) errorResponse('Job not found or not owned by you.', 403);
        successResponse(['listing_id' => (int)$idStr], 'Job closed');
    } else {
        errorResponse('Method not allowed', 405);
    }
}

function hc_partner_reviews(string $method, array $partner, string $idStr, string $action): void {
    $db = getDB();
    $linkedId = $partner['linked_listing_id'] ? (int)$partner['linked_listing_id'] : 0;

    if ($method === 'GET') {
        if ($linkedId <= 0) {
            successResponse([]); // NO global fallback!
            return;
        }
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
        $upd = $db->prepare("UPDATE reviews SET seller_response = ?, seller_response_at = NOW() WHERE review_id = ? AND listing_id = ?");
        $upd->execute([$reply, (int)$idStr, $linkedId]);
        if ($upd->rowCount() === 0) errorResponse('Review does not belong to your listing.', 403);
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
        WHERE " . ($isTempo ? "p.role = 'tempo_driver'" : "p.role IN ('travel_agency', 'cab_rider')") . "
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

    $photosByListing = [];
    $listingIds = array_values(array_filter(array_map(fn($a) => $a['linked_listing_id'] ? (int)$a['linked_listing_id'] : 0, $agencies)));
    if (!empty($listingIds)) {
        $inList = implode(',', array_unique($listingIds));
        $imgRows = $db->query("
            SELECT listing_id, image_url, alt_text
            FROM listing_images
            WHERE listing_id IN ($inList)
              AND image_url IS NOT NULL AND image_url != ''
              AND image_url NOT LIKE '%/assets/travel/%'
            ORDER BY sort_order ASC, image_id ASC
        ")->fetchAll(PDO::FETCH_ASSOC);
        foreach ($imgRows as $img) {
            $photosByListing[(int)$img['listing_id']][] = [
                'url' => (string)$img['image_url'],
                'title' => trim((string)($img['alt_text'] ?? '')),
            ];
        }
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
        'photos' => $a['linked_listing_id'] ? ($photosByListing[(int)$a['linked_listing_id']] ?? []) : [],
    ], $agencies));
}
