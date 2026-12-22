<?php
declare(strict_types=1);

/**
 * Hingoli Connect Real-time 2-Way Chat & WebRTC Voice Call Signaling API v1
 * Shared across Consumer App (com.hingoli.hub) and Partner App (com.hellohingoli.info).
 */

function hc_resolve_partner_for_listing(PDO $db, ?int $listingId, ?int $ownerUserId = null): ?array {
    if ($listingId && $listingId > 0) {
        $stmt = $db->prepare("SELECT * FROM partner_profiles WHERE linked_listing_id = ? LIMIT 1");
        $stmt->execute([$listingId]);
        $row = $stmt->fetch();
        if ($row) return $row;

        $lStmt = $db->prepare("SELECT user_id FROM listings WHERE listing_id = ? LIMIT 1");
        $lStmt->execute([$listingId]);
        $lu = (int)$lStmt->fetchColumn();
        if ($lu > 0) {
            $ownerUserId = $lu;
        }
    }
    if ($ownerUserId && $ownerUserId > 0) {
        $stmt = $db->prepare("SELECT * FROM partner_profiles WHERE user_id = ? LIMIT 1");
        $stmt->execute([$ownerUserId]);
        $row = $stmt->fetch();
        if ($row) return $row;
    }
    // Return null instead of silently routing unrelated shops/services to Tuljai (partner_id=1)
    return null;
}

function hc_resolve_call_mode(string $method): void {
    if ($method !== 'GET') errorResponse('Method not allowed', 405);
    $db = getDB();
    $listingId = isset($_GET['listing_id']) && $_GET['listing_id'] !== '' ? (int)$_GET['listing_id'] : null;
    $ownerUserId = isset($_GET['owner_user_id']) && $_GET['owner_user_id'] !== '' ? (int)$_GET['owner_user_id'] : null;
    $partnerId = isset($_GET['partner_id']) && $_GET['partner_id'] !== '' ? (int)$_GET['partner_id'] : null;

    $partner = null;
    if ($partnerId && $partnerId > 0) {
        $st = $db->prepare("SELECT * FROM partner_profiles WHERE partner_id = ? LIMIT 1");
        $st->execute([$partnerId]);
        $partner = $st->fetch() ?: null;
    }
    if (!$partner) {
        $partner = hc_resolve_partner_for_listing($db, $listingId, $ownerUserId);
    }

    $callMode = 'direct';
    $ownerName = 'Business Owner';
    $resolvedPartnerId = $partner ? (int)$partner['partner_id'] : 0;

    if ($partner) {
        $callMode = ($partner['call_mode'] ?? 'direct') === 'inapp' ? 'inapp' : 'direct';
        $ownerName = (string)($partner['business_name'] ?: $partner['name']);
    } elseif ($ownerUserId && $ownerUserId > 0) {
        $uStmt = $db->prepare("SELECT call_mode, username FROM users WHERE user_id = ? LIMIT 1");
        $uStmt->execute([$ownerUserId]);
        $u = $uStmt->fetch();
        if ($u && ($u['call_mode'] ?? 'direct') === 'inapp') {
            $callMode = 'inapp';
            $ownerName = (string)($u['username'] ?: $ownerName);
        }
    }

    if (function_exists('hc_apply_global_call_mode')) {
        $callMode = hc_apply_global_call_mode($db, $callMode);
    }

    successResponse([
        'call_mode' => $callMode, // 'inapp' or 'direct'
        'global_call_mode' => function_exists('hc_get_global_call_mode') ? hc_get_global_call_mode($db) : 'auto',
        'partner_id' => $resolvedPartnerId,
        'owner_name' => $ownerName,
    ]);
}

function hc_support_chat_config(PDO $db): array {
    $rows = $db->query("
        SELECT config_key, config_value FROM app_config
        WHERE config_key IN ('support_chat_partner_id', 'support_chat_phone', 'support_chat_name', 'support_chat_user_id')
    ")->fetchAll(PDO::FETCH_KEY_PAIR);
    return [
        'partner_id' => (int)($rows['support_chat_partner_id'] ?? 0),
        'phone' => trim((string)($rows['support_chat_phone'] ?? '')),
        'name' => trim((string)($rows['support_chat_name'] ?? 'Hingoli Connect Support')),
        'user_id' => (int)($rows['support_chat_user_id'] ?? 0),
    ];
}

function handleRtcChatApi(string $method, array $segments): void {
    $db = getDB();
    $section = $segments[0] ?? '';
    $sub = $segments[1] ?? '';

    if ($section === 'threads') {
        if ($method === 'GET' && $sub === '') {
            // List threads for Partner or Customer
            $role = getQueryParam('role') ?: 'partner';
            if ($role === 'partner') {
                $partner = hc_partner_auth();
                $pid = (int)$partner['partner_id'];
                $sup = hc_support_chat_config($db);
                $supPid = $sup['partner_id'];
                $partnerUid = !empty($partner['user_id']) ? (int)$partner['user_id'] : (int)preg_replace('/\D/', '', (string)($partner['phone'] ?? ''));
                $isSupportOp = $supPid > 0 && ($pid === $supPid || ($sup['phone'] !== '' && trim((string)($partner['phone'] ?? '')) === $sup['phone']));

                if ($isSupportOp) {
                    $stmt = $db->prepare("
                        SELECT * FROM partner_chat_threads
                        WHERE partner_id = ? OR partner_id = ?
                        ORDER BY updated_at DESC, thread_id DESC
                        LIMIT 60
                    ");
                    $stmt->execute([$pid, $supPid]);
                } elseif ($supPid > 0 && $partnerUid > 0) {
                    $stmt = $db->prepare("
                        SELECT * FROM partner_chat_threads
                        WHERE partner_id = ? OR (partner_id = ? AND user_id = ?)
                        ORDER BY updated_at DESC, thread_id DESC
                        LIMIT 60
                    ");
                    $stmt->execute([$pid, $supPid, $partnerUid]);
                } else {
                    $stmt = $db->prepare("
                        SELECT * FROM partner_chat_threads
                        WHERE partner_id = ?
                        ORDER BY updated_at DESC, thread_id DESC
                        LIMIT 50
                    ");
                    $stmt->execute([$pid]);
                }
                $rows = $stmt->fetchAll();
            } else {
                $authUser = requireAuth();
                $uid = (int)$authUser['user_id'];
                $stmt = $db->prepare("
                    SELECT t.*, p.name AS partner_name, p.business_name AS partner_business_name, p.phone AS partner_phone
                    FROM partner_chat_threads t
                    LEFT JOIN partner_profiles p ON t.partner_id = p.partner_id
                    WHERE t.user_id = ?
                    ORDER BY t.updated_at DESC, t.thread_id DESC
                    LIMIT 50
                ");
                $stmt->execute([$uid]);
                $rows = $stmt->fetchAll();
            }
            successResponse($rows);
            return;
        }

        if ($method === 'POST' && $sub === 'send') {
            $body = getJsonBody();
            $senderType = in_array(($body['sender_type'] ?? 'customer'), ['customer', 'partner'], true)
                ? (string)$body['sender_type'] : 'customer';
            $text = trim((string)($body['message_text'] ?? ($body['message'] ?? '')));
            if ($text === '') errorResponse('Message cannot be empty', 400);

            $threadId = !empty($body['thread_id']) ? (int)$body['thread_id'] : 0;
            $senderName = trim((string)($body['sender_name'] ?? ''));

            if ($senderType === 'partner') {
                $partner = hc_partner_auth();
                $pid = (int)$partner['partner_id'];
                $sup = hc_support_chat_config($db);
                $supPid = $sup['partner_id'];
                $partnerUid = !empty($partner['user_id']) ? (int)$partner['user_id'] : (int)preg_replace('/\D/', '', (string)($partner['phone'] ?? ''));
                $isSupportOp = $supPid > 0 && ($pid === $supPid || ($sup['phone'] !== '' && trim((string)($partner['phone'] ?? '')) === $sup['phone']));
                $reqPartnerId = !empty($body['partner_id']) ? (int)$body['partner_id'] : 0;

                if ($senderName === '') $senderName = (string)($partner['business_name'] ?: $partner['name']);
                if ($threadId <= 0 && $supPid > 0 && $reqPartnerId === $supPid && $partnerUid > 0) {
                    // Partner starting/reusing a support thread with Hingoli Connect Support
                    $find = $db->prepare("
                        SELECT * FROM partner_chat_threads
                        WHERE partner_id = ? AND user_id = ? AND listing_id IS NULL
                        LIMIT 1
                    ");
                    $find->execute([$supPid, $partnerUid]);
                    $thread = $find->fetch();
                    if (!$thread) {
                        $db->prepare("
                            INSERT INTO partner_chat_threads
                                (partner_id, user_id, customer_name, customer_phone, listing_id, listing_title, last_message, last_sender, unread_partner, unread_user)
                            VALUES (?, ?, ?, ?, NULL, ?, ?, 'customer', 0, 0)
                        ")->execute([$supPid, $partnerUid, $senderName, (string)($partner['phone'] ?? '') ?: null, $sup['name'], mb_substr($text, 0, 480)]);
                        $threadId = (int)$db->lastInsertId();
                        $thread = $db->query("SELECT * FROM partner_chat_threads WHERE thread_id = $threadId")->fetch();
                    } else {
                        $threadId = (int)$thread['thread_id'];
                    }
                    $senderType = 'customer'; // route unread badge/push to support operator
                } else {
                    if ($threadId <= 0) errorResponse('thread_id required for partner reply', 400);
                    $chk = $db->prepare("SELECT * FROM partner_chat_threads WHERE thread_id = ? LIMIT 1");
                    $chk->execute([$threadId]);
                    $cand = $chk->fetch();
                    if (!$cand) errorResponse('Thread not found', 404);
                    $tPid = (int)$cand['partner_id'];
                    $tUid = (int)($cand['user_id'] ?? 0);
                    $allowedAsOwner = ($tPid === $pid) || ($isSupportOp && $tPid === $supPid);
                    $allowedAsRequester = ($supPid > 0 && $tPid === $supPid && $partnerUid > 0 && $tUid === $partnerUid);
                    if (!$allowedAsOwner && !$allowedAsRequester) {
                        errorResponse('Thread not found', 404);
                    }
                    $thread = $cand;
                    if ($allowedAsRequester && !$allowedAsOwner) {
                        $senderType = 'customer';
                    }
                }
            } else {
                // Customer / Book Now message (require verified consumer JWT!)
                $authUser = requireAuth();
                $uid = (int)$authUser['user_id'];
                $custName = trim((string)($body['customer_name'] ?? $senderName));
                $custPhone = trim((string)($body['customer_phone'] ?? ''));
                if ($custName === '' || $custName === 'Hingoli Customer' || $custPhone === '') {
                    $uStmt = $db->prepare("SELECT username, phone FROM users WHERE user_id = ? LIMIT 1");
                    $uStmt->execute([$uid]);
                    $uRow = $uStmt->fetch();
                    if ($uRow) {
                        if (($custName === '' || $custName === 'Hingoli Customer') && !empty($uRow['username'])) $custName = (string)$uRow['username'];
                        if ($custPhone === '' && !empty($uRow['phone'])) $custPhone = (string)$uRow['phone'];
                    }
                }
                if ($custName === '') $custName = 'Hingoli Customer';
                $senderName = $custName;

                if ($threadId > 0) {
                    $chk = $db->prepare("SELECT * FROM partner_chat_threads WHERE thread_id = ? AND user_id = ? LIMIT 1");
                    $chk->execute([$threadId, $uid]);
                    $thread = $chk->fetch();
                    if (!$thread) errorResponse('Thread not found', 404);
                } else {
                    $listingId = !empty($body['listing_id']) ? (int)$body['listing_id'] : null;
                    $listingTitle = trim((string)($body['listing_title'] ?? 'Direct Booking'));
                    $partnerIdParam = !empty($body['partner_id']) ? (int)$body['partner_id'] : null;
                    $targetPartner = null;
                    if ($partnerIdParam) {
                        $ps = $db->prepare("SELECT * FROM partner_profiles WHERE partner_id = ? LIMIT 1");
                        $ps->execute([$partnerIdParam]);
                        $targetPartner = $ps->fetch() ?: null;
                    }
                    if (!$targetPartner) {
                        $targetPartner = hc_resolve_partner_for_listing($db, $listingId, !empty($body['owner_user_id']) ? (int)$body['owner_user_id'] : null);
                    }
                    if (!$targetPartner) {
                        errorResponse('This listing owner is not registered on Hingoli Connect Partner yet. Please call directly.', 404);
                    }
                    $pid = (int)$targetPartner['partner_id'];

                    $find = $db->prepare("
                        SELECT * FROM partner_chat_threads
                        WHERE partner_id = ? AND user_id = ? AND ((listing_id IS NULL AND ? IS NULL) OR listing_id = ?)
                        LIMIT 1
                    ");
                    $find->execute([$pid, $uid, $listingId, $listingId]);
                    $thread = $find->fetch();

                    if (!$thread) {
                        $db->prepare("
                            INSERT INTO partner_chat_threads
                                (partner_id, user_id, customer_name, customer_phone, listing_id, listing_title, last_message, last_sender, unread_partner, unread_user)
                            VALUES (?, ?, ?, ?, ?, ?, ?, 'customer', 0, 0)
                        ")->execute([$pid, $uid, $custName, $custPhone ?: null, $listingId, $listingTitle, mb_substr($text, 0, 480)]);
                        $threadId = (int)$db->lastInsertId();
                        $thread = $db->query("SELECT * FROM partner_chat_threads WHERE thread_id = $threadId")->fetch();
                    } else {
                        $threadId = (int)$thread['thread_id'];
                    }
                }
            }

            $db->prepare("
                INSERT INTO partner_chat_messages (thread_id, sender_type, sender_name, message_text, is_read)
                VALUES (?, ?, ?, ?, 0)
            ")->execute([$threadId, $senderType, $senderName, $text]);
            $msgId = (int)$db->lastInsertId();

            if (function_exists('hc_rtdb_sync_chat_event')) {
                hc_rtdb_sync_chat_event(
                    $threadId,
                    (int)($thread['partner_id'] ?? 0),
                    (int)($thread['user_id'] ?? 0),
                    [
                        'message_id' => $msgId,
                        'thread_id' => $threadId,
                        'sender_type' => $senderType,
                        'sender_name' => $senderName,
                        'message_text' => $text,
                        'is_read' => 0,
                        'created_at' => gmdate('Y-m-d H:i:s'),
                    ],
                    $text,
                    $senderType
                );
            }

            if ($senderType === 'customer') {
                $db->prepare("
                    UPDATE partner_chat_threads
                    SET last_message = ?, last_sender = 'customer', customer_name = ?, unread_partner = unread_partner + 1, updated_at = NOW()
                    WHERE thread_id = ?
                ")->execute([mb_substr($text, 0, 480), $senderName, $threadId]);
                if (function_exists('hc_push_to_partner')) {
                    $targetPid = (int)($thread['partner_id'] ?? 0);
                    $sup = hc_support_chat_config($db);
                    $pushPid = $targetPid;
                    if ($sup['partner_id'] > 0 && $targetPid === $sup['partner_id'] && $sup['phone'] !== '') {
                        $opSt = $db->prepare("SELECT partner_id FROM partner_profiles WHERE phone = ? LIMIT 1");
                        $opSt->execute([$sup['phone']]);
                        $opPid = (int)$opSt->fetchColumn();
                        if ($opPid > 0) $pushPid = $opPid;
                    }
                    $lt = (string)($thread['listing_title'] ?? '');
                    hc_push_to_partner(
                        $db,
                        $pushPid,
                        $lt !== '' ? "$senderName • $lt" : "Message from $senderName",
                        mb_substr($text, 0, 140),
                        [
                            'type' => 'new_chat',
                            'thread_id' => $threadId,
                            'sender_name' => $senderName,
                            'listing_title' => $lt,
                            'message_text' => mb_substr($text, 0, 200),
                        ],
                        true
                    );
                }
            } else {
                $db->prepare("
                    UPDATE partner_chat_threads
                    SET last_message = ?, last_sender = 'partner', unread_user = unread_user + 1, updated_at = NOW()
                    WHERE thread_id = ?
                ")->execute([mb_substr($text, 0, 480), $threadId]);
                if (function_exists('hc_push_to_user')) {
                    $targetUid = (int)($thread['user_id'] ?? 0);
                    $lt = (string)($thread['listing_title'] ?? '');
                    hc_push_to_user(
                        $db,
                        $targetUid,
                        "Reply from $senderName",
                        mb_substr($text, 0, 140),
                        [
                            'type' => 'new_chat',
                            'thread_id' => $threadId,
                            'conversationId' => 'rtc_' . $threadId,
                            'sender_name' => $senderName,
                            'listing_title' => $lt,
                            'message_text' => mb_substr($text, 0, 200),
                        ],
                        true
                    );
                }
            }

            successResponse([
                'message_id' => $msgId,
                'thread_id' => $threadId,
                'sender_type' => $senderType,
                'sender_name' => $senderName,
                'message_text' => $text,
            ], 'Message sent', 201);
            return;
        }

        if ($method === 'GET' && ctype_digit($sub) && ($segments[2] ?? '') === 'messages') {
            $tid = (int)$sub;
            $afterId = isset($_GET['after_id']) ? (int)$_GET['after_id'] : 0;
            $role = getQueryParam('role') ?: 'partner';

            if ($role === 'partner') {
                $partner = hc_partner_auth();
                $pid = (int)$partner['partner_id'];
                $sup = hc_support_chat_config($db);
                $supPid = $sup['partner_id'];
                $partnerUid = !empty($partner['user_id']) ? (int)$partner['user_id'] : (int)preg_replace('/\D/', '', (string)($partner['phone'] ?? ''));
                $isSupportOp = $supPid > 0 && ($pid === $supPid || ($sup['phone'] !== '' && trim((string)($partner['phone'] ?? '')) === $sup['phone']));
                $chk = $db->prepare("SELECT thread_id, partner_id, user_id FROM partner_chat_threads WHERE thread_id = ? LIMIT 1");
                $chk->execute([$tid]);
                $tRow = $chk->fetch();
                $ok = $tRow && (
                    (int)$tRow['partner_id'] === $pid ||
                    ($isSupportOp && (int)$tRow['partner_id'] === $supPid) ||
                    ($supPid > 0 && (int)$tRow['partner_id'] === $supPid && $partnerUid > 0 && (int)($tRow['user_id'] ?? 0) === $partnerUid)
                );
                if (!$ok) {
                    errorResponse('Thread not found', 404);
                }
            } else {
                $authUser = requireAuth();
                $chk = $db->prepare("SELECT thread_id FROM partner_chat_threads WHERE thread_id = ? AND user_id = ? LIMIT 1");
                $chk->execute([$tid, (int)$authUser['user_id']]);
                if (!$chk->fetchColumn()) {
                    errorResponse('Thread not found', 404);
                }
            }

            $stmt = $db->prepare("
                SELECT message_id, thread_id, sender_type, sender_name, message_text, is_read, created_at
                FROM partner_chat_messages
                WHERE thread_id = ? AND message_id > ?
                ORDER BY message_id ASC
                LIMIT 100
            ");
            $stmt->execute([$tid, $afterId]);
            $msgs = $stmt->fetchAll();

            // Mark opposite side messages read
            if ($role === 'partner') {
                $db->prepare("UPDATE partner_chat_threads SET unread_partner = 0 WHERE thread_id = ?")->execute([$tid]);
                $db->prepare("UPDATE partner_chat_messages SET is_read = 1 WHERE thread_id = ? AND sender_type = 'customer'")->execute([$tid]);
            } else {
                $db->prepare("UPDATE partner_chat_threads SET unread_user = 0 WHERE thread_id = ?")->execute([$tid]);
                $db->prepare("UPDATE partner_chat_messages SET is_read = 1 WHERE thread_id = ? AND sender_type = 'partner'")->execute([$tid]);
            }
            successResponse($msgs);
            return;
        }
    }

    errorResponse('Chat endpoint not found', 404);
}

function handleWebRtcCallsApi(string $method, array $segments): void {
    $db = getDB();
    $action = $segments[0] ?? '';
    $sub = $segments[1] ?? '';

    // POST /calls/initiate (supports BOTH customer->partner AND partner->customer!)
    if ($action === 'initiate' && $method === 'POST') {
        $body = getJsonBody();
        $callerType = in_array(($body['caller_type'] ?? 'customer'), ['customer', 'partner'], true) ? ($body['caller_type'] ?? 'customer') : 'customer';
        $calleeType = in_array(($body['callee_type'] ?? ($callerType === 'partner' ? 'customer' : 'partner')), ['customer', 'partner'], true)
            ? ($body['callee_type'] ?? ($callerType === 'partner' ? 'customer' : 'partner'))
            : 'partner';
        if ($callerType === 'partner') {
            $callerPartner = hc_partner_auth();
            $callerId = (int)$callerPartner['partner_id'];
            $callerName = trim((string)($body['caller_name'] ?? ($callerPartner['business_name'] ?: $callerPartner['name'])));
        } else {
            $callerUser = requireAuth();
            $callerId = (int)$callerUser['user_id'];
            $callerName = trim((string)($body['caller_name'] ?? ($callerUser['username'] ?? 'Hingoli Customer')));
        }
        $listingId = !empty($body['listing_id']) ? (int)$body['listing_id'] : null;
        $listingTitle = trim((string)($body['listing_title'] ?? 'Direct Call'));
        $sdpOffer = (string)($body['sdp_offer'] ?? '');

        if ($calleeType === 'customer') {
            $calleeUser = null;
            if (!empty($body['callee_id'])) {
                $us = $db->prepare("SELECT user_id, username, phone, COALESCE(call_mode, 'inapp') AS call_mode FROM users WHERE user_id = ? LIMIT 1");
                $us->execute([(int)$body['callee_id']]);
                $calleeUser = $us->fetch() ?: null;
            }
            if (!$calleeUser && !empty($body['callee_phone'])) {
                $digits = preg_replace('/\D+/', '', (string)$body['callee_phone']);
                $last10 = substr($digits, -10);
                if (strlen($last10) === 10) {
                    $us = $db->prepare("SELECT user_id, username, phone, COALESCE(call_mode, 'inapp') AS call_mode FROM users WHERE RIGHT(REPLACE(REPLACE(phone, '+91', ''), ' ', ''), 10) = ? LIMIT 1");
                    $us->execute([$last10]);
                    $calleeUser = $us->fetch() ?: null;
                }
            }
            if (!$calleeUser) {
                errorResponse('Customer is not reachable on in-app call. Use direct phone call.', 404);
                return;
            }
            $effectiveCustomerCallMode = function_exists('hc_apply_global_call_mode')
                ? hc_apply_global_call_mode($db, (string)($calleeUser['call_mode'] ?? 'inapp'))
                : (string)($calleeUser['call_mode'] ?? 'inapp');
            if ($effectiveCustomerCallMode === 'direct') {
                errorResponse('Direct phone call mode is active.', 409);
                return;
            }

            $calleeId = (int)$calleeUser['user_id'];
            $calleeName = trim((string)($calleeUser['username'] ?: ($body['callee_name'] ?? 'Customer')));

            $ins = $db->prepare("
                INSERT INTO webrtc_calls
                    (caller_type, caller_id, caller_name, callee_type, callee_id, callee_name, listing_id, listing_title, status, sdp_offer)
                VALUES (?, ?, ?, 'customer', ?, ?, ?, ?, 'ringing', ?)
            ");
            $ins->execute([$callerType, $callerId, $callerName, $calleeId, $calleeName, $listingId, $listingTitle, $sdpOffer ?: null]);
            $callId = (int)$db->lastInsertId();

            if (function_exists('hc_rtdb_sync_call')) {
                hc_rtdb_sync_call($callId, [
                    'call_id' => $callId,
                    'status' => 'ringing',
                    'caller_type' => $callerType,
                    'caller_id' => (string)$callerId,
                    'caller_name' => $callerName,
                    'callee_type' => 'customer',
                    'callee_id' => (string)$calleeId,
                    'callee_name' => $calleeName,
                    'listing_title' => $listingTitle,
                    'sdp_offer' => $sdpOffer ?: '',
                    'max_duration_seconds' => 300,
                ]);
            }
            if (function_exists('hc_rtdb_sync_incoming_call')) {
                hc_rtdb_sync_incoming_call('customer', $calleeId, $callId, [
                    'call_id' => $callId,
                    'caller_type' => $callerType,
                    'caller_id' => $callerId,
                    'caller_name' => $callerName,
                    'callee_id' => $calleeId,
                    'callee_name' => $calleeName,
                    'listing_id' => $listingId,
                    'listing_title' => $listingTitle,
                    'status' => 'ringing',
                    'sdp_offer' => $sdpOffer ?: '',
                    'created_at_ms' => (int)(microtime(true) * 1000),
                ]);
            }

            $pushed = false;
            if (function_exists('hc_push_to_user')) {
                $pushed = hc_push_to_user(
                    $db,
                    $calleeId,
                    "Incoming Call: $callerName",
                    $listingTitle,
                    [
                        'type' => 'incoming_call',
                        'call_id' => $callId,
                        'caller_name' => $callerName,
                        'listing_title' => $listingTitle,
                    ],
                    true
                );
            }

            successResponse([
                'call_id' => $callId,
                'status' => 'ringing',
                'callee_id' => $calleeId,
                'callee_name' => $calleeName,
                'fcm_pushed' => $pushed,
            ], 'Calling customer in-app...', 201);
            return;
        }

        $calleePartner = null;
        if (!empty($body['callee_id'])) {
            $ps = $db->prepare("SELECT * FROM partner_profiles WHERE partner_id = ? LIMIT 1");
            $ps->execute([(int)$body['callee_id']]);
            $calleePartner = $ps->fetch() ?: null;
        }
        if (!$calleePartner) {
            $calleePartner = hc_resolve_partner_for_listing($db, $listingId, !empty($body['owner_user_id']) ? (int)$body['owner_user_id'] : null);
        }
        if (!$calleePartner) {
            errorResponse('Owner is not registered for in-app calls yet. Use direct phone call.', 404);
            return;
        }
        if (function_exists('hc_get_global_call_mode') && hc_get_global_call_mode($db) === 'direct') {
            errorResponse('Direct phone call mode is active.', 409);
            return;
        }
        $calleeId = (int)$calleePartner['partner_id'];
        $calleeName = (string)($calleePartner['business_name'] ?: $calleePartner['name']);

        $ins = $db->prepare("
            INSERT INTO webrtc_calls
                (caller_type, caller_id, caller_name, callee_type, callee_id, callee_name, listing_id, listing_title, status, sdp_offer)
            VALUES (?, ?, ?, 'partner', ?, ?, ?, ?, 'ringing', ?)
        ");
        $ins->execute([$callerType, $callerId, $callerName, $calleeId, $calleeName, $listingId, $listingTitle, $sdpOffer ?: null]);
        $callId = (int)$db->lastInsertId();

        if (function_exists('hc_rtdb_sync_call')) {
            hc_rtdb_sync_call($callId, [
                'call_id' => $callId,
                'status' => 'ringing',
                'caller_type' => $callerType,
                'caller_id' => (string)$callerId,
                'caller_name' => $callerName,
                'callee_type' => 'partner',
                'callee_id' => (string)$calleeId,
                'callee_name' => $calleeName,
                'listing_title' => $listingTitle,
                'sdp_offer' => $sdpOffer ?: '',
                'max_duration_seconds' => 300,
            ]);
        }
        if (function_exists('hc_rtdb_sync_incoming_call')) {
            hc_rtdb_sync_incoming_call('partner', $calleeId, $callId, [
                'call_id' => $callId,
                'caller_type' => $callerType,
                'caller_id' => $callerId,
                'caller_name' => $callerName,
                'callee_id' => $calleeId,
                'callee_name' => $calleeName,
                'listing_id' => $listingId,
                'listing_title' => $listingTitle,
                'status' => 'ringing',
                'sdp_offer' => $sdpOffer ?: '',
                'created_at_ms' => (int)(microtime(true) * 1000),
            ]);
        }

        // Instant high-priority FCM push wakes Partner phone immediately (0 idle polling!)
        $pushed = false;
        if (function_exists('hc_push_to_partner')) {
            $pushed = hc_push_to_partner(
                $db,
                $calleeId,
                "Incoming Call: $callerName",
                $listingTitle,
                [
                    'type' => 'incoming_call',
                    'call_id' => $callId,
                    'caller_name' => $callerName,
                    'listing_title' => $listingTitle,
                ],
                true
            );
        }

        successResponse([
            'call_id' => $callId,
            'status' => 'ringing',
            'callee_id' => $calleeId,
            'callee_name' => $calleeName,
            'fcm_pushed' => $pushed,
        ], 'Calling owner in-app...', 201);
        return;
    }

    // GET /calls/incoming (supports partner JWT or customer ?for=customer&user_id=...)
    if ($action === 'incoming' && $method === 'GET') {
        // Expire stale ringing calls (>90s) and enforce 5-minute (300s) hard cap on connected calls
        $staleRows = $db->query("
            SELECT call_id, callee_type, callee_id FROM webrtc_calls
            WHERE status = 'ringing' AND created_at < DATE_SUB(NOW(), INTERVAL 90 SECOND)
        ")->fetchAll(PDO::FETCH_ASSOC);
        if (!empty($staleRows)) {
            $db->exec("UPDATE webrtc_calls SET status = 'missed', ended_at = NOW() WHERE status = 'ringing' AND created_at < DATE_SUB(NOW(), INTERVAL 90 SECOND)");
            foreach ($staleRows as $sr) {
                if (function_exists('hc_rtdb_sync_call')) {
                    hc_rtdb_sync_call((int)$sr['call_id'], ['status' => 'missed', 'ended_at_ms' => (int)(microtime(true) * 1000)]);
                }
                if (function_exists('hc_rtdb_sync_incoming_call')) {
                    hc_rtdb_sync_incoming_call((string)$sr['callee_type'], (int)$sr['callee_id'], (int)$sr['call_id'], null);
                }
            }
        }
        $db->exec("UPDATE webrtc_calls SET status = 'ended', ended_at = NOW() WHERE status = 'connected' AND answered_at IS NOT NULL AND answered_at < DATE_SUB(NOW(), INTERVAL 300 SECOND)");
        if ((getQueryParam('for') ?: '') === 'customer') {
            $authUser = requireAuth();
            $uid = (int)$authUser['user_id'];
            $stmt = $db->prepare("
                SELECT call_id, caller_type, caller_id, caller_name, callee_id, callee_name,
                       listing_id, listing_title, status, sdp_offer, created_at
                FROM webrtc_calls
                WHERE callee_type = 'customer' AND callee_id = ? AND status = 'ringing'
                ORDER BY call_id DESC
                LIMIT 3
            ");
            $stmt->execute([$uid]);
            successResponse($stmt->fetchAll());
            return;
        }
        $partner = hc_partner_auth();
        $pid = (int)$partner['partner_id'];
        $stmt = $db->prepare("
            SELECT call_id, caller_type, caller_id, caller_name, callee_id, callee_name,
                   listing_id, listing_title, status, sdp_offer, created_at
            FROM webrtc_calls
            WHERE callee_type = 'partner' AND callee_id = ? AND status = 'ringing'
            ORDER BY call_id DESC
            LIMIT 3
        ");
        $stmt->execute([$pid]);
        successResponse($stmt->fetchAll());
        return;
    }

    if (ctype_digit($action)) {
        $callId = (int)$action;
        $jwt = getAuthUser();
        if (!$jwt) {
            errorResponse('Unauthorized', 401);
        }
        $isPartnerJwt = ($jwt['scope'] ?? '') === 'partner';
        $actorType = $isPartnerJwt ? 'partner' : 'customer';
        $actorId = $isPartnerJwt ? (int)($jwt['partner_id'] ?? 0) : (int)($jwt['user_id'] ?? 0);
        if ($actorId <= 0 || ($jwt['type'] ?? 'access') === 'refresh') {
            errorResponse('Unauthorized', 401);
        }
        $ownStmt = $db->prepare("
            SELECT *,
                   CASE
                       WHEN status = 'connected' AND answered_at IS NOT NULL
                           THEN TIMESTAMPDIFF(SECOND, answered_at, NOW())
                       ELSE 0
                   END AS elapsed_seconds
            FROM webrtc_calls
            WHERE call_id = ?
            LIMIT 1
        ");
        $ownStmt->execute([$callId]);
        $callRow = $ownStmt->fetch();
        if (!$callRow) {
            errorResponse('Call not found', 404);
        }
        $isCaller = ($callRow['caller_type'] === $actorType && (int)$callRow['caller_id'] === $actorId);
        $isCallee = ($callRow['callee_type'] === $actorType && (int)$callRow['callee_id'] === $actorId);
        if (!$isCaller && !$isCallee) {
            errorResponse('Not authorized for this call', 403);
        }

        // Enforce 5-minute (300s) server-side hard limit on all in-app calls
        $maxCallSeconds = 300;
        $elapsedSeconds = max(0, (int)($callRow['elapsed_seconds'] ?? 0));
        if ($callRow['status'] === 'connected' && !empty($callRow['answered_at']) && $elapsedSeconds >= $maxCallSeconds) {
            $endUpd = $db->prepare("UPDATE webrtc_calls SET status = 'ended', ended_at = NOW() WHERE call_id = ? AND status = 'connected'");
            $endUpd->execute([$callId]);
            $callRow['status'] = 'ended';
            if (function_exists('hc_rtdb_sync_call')) {
                hc_rtdb_sync_call($callId, ['status' => 'ended', 'reason' => 'max_duration']);
            }
            if ($endUpd->rowCount() > 0) {
                $limitData = ['type' => 'call_ended', 'call_id' => $callId, 'status' => 'ended', 'reason' => 'max_duration'];
                if ($callRow['callee_type'] === 'partner' && function_exists('hc_push_to_partner')) {
                    hc_push_to_partner($db, (int)$callRow['callee_id'], 'Call ended (5-min limit)', '', $limitData, true);
                } elseif ($callRow['callee_type'] === 'customer' && function_exists('hc_push_to_user')) {
                    hc_push_to_user($db, (int)$callRow['callee_id'], 'Call ended (5-min limit)', '', $limitData, true);
                }
                if ($callRow['caller_type'] === 'partner' && function_exists('hc_push_to_partner')) {
                    hc_push_to_partner($db, (int)$callRow['caller_id'], 'Call ended (5-min limit)', '', $limitData, true);
                } elseif ($callRow['caller_type'] === 'customer' && function_exists('hc_push_to_user')) {
                    hc_push_to_user($db, (int)$callRow['caller_id'], 'Call ended (5-min limit)', '', $limitData, true);
                }
            }
        }

        // POST /calls/{id}/answer
        if ($sub === 'answer' && $method === 'POST') {
            $body = getJsonBody();
            $sdpAnswer = (string)($body['sdp_answer'] ?? '');
            $db->prepare("UPDATE webrtc_calls SET sdp_answer = ?, status = 'connected', answered_at = NOW() WHERE call_id = ?")
                ->execute([$sdpAnswer, $callId]);
            if (function_exists('hc_rtdb_sync_call')) {
                hc_rtdb_sync_call($callId, [
                    'status' => 'connected',
                    'sdp_answer' => $sdpAnswer,
                    'answered_at_ms' => (int)(microtime(true) * 1000),
                    'max_duration_seconds' => $maxCallSeconds,
                ]);
            }
            if (function_exists('hc_rtdb_sync_incoming_call')) {
                hc_rtdb_sync_incoming_call((string)$callRow['callee_type'], (int)$callRow['callee_id'], $callId, null);
            }
            successResponse([
                'call_id' => $callId,
                'status' => 'connected',
                'max_duration_seconds' => $maxCallSeconds,
                'remaining_seconds' => $maxCallSeconds,
            ], 'Call connected');
            return;
        }

        // POST /calls/{id}/ice
        if ($sub === 'ice' && $method === 'POST') {
            if ($callRow['status'] !== 'ringing' && $callRow['status'] !== 'connected') {
                errorResponse('Call has ended', 410);
            }
            $body = getJsonBody();
            $side = $isCallee ? 'callee' : 'caller';
            $cand = (string)($body['candidate_sdp'] ?? '');
            if ($cand === '') errorResponse('candidate_sdp required', 400);
            $db->prepare("
                INSERT INTO webrtc_ice_candidates (call_id, sender_side, sdp_mid, sdp_mline_index, candidate_sdp)
                VALUES (?, ?, ?, ?, ?)
            ")->execute([$callId, $side, $body['sdp_mid'] ?? null, (int)($body['sdp_mline_index'] ?? 0), $cand]);
            successResponse(['ok' => true]);
            return;
        }

        // GET /calls/{id}/state?for_side=caller|callee&after_ice_id=0
        if ($sub === 'state' && $method === 'GET') {
            $forSide = $isCallee ? 'callee' : 'caller';
            $peerSide = $forSide === 'caller' ? 'callee' : 'caller';
            $afterIce = isset($_GET['after_ice_id']) ? (int)$_GET['after_ice_id'] : 0;

            $iStmt = $db->prepare("
                SELECT candidate_id, sdp_mid, sdp_mline_index, candidate_sdp
                FROM webrtc_ice_candidates
                WHERE call_id = ? AND sender_side = ? AND candidate_id > ?
                ORDER BY candidate_id ASC
                LIMIT 50
            ");
            $iStmt->execute([$callId, $peerSide, $afterIce]);
            $ice = $iStmt->fetchAll();

            $remaining = $callRow['status'] === 'connected'
                ? max(0, $maxCallSeconds - $elapsedSeconds)
                : $maxCallSeconds;

            successResponse([
                'call_id' => (int)$callRow['call_id'],
                'status' => (string)$callRow['status'],
                'sdp_offer' => $callRow['sdp_offer'],
                'sdp_answer' => $callRow['sdp_answer'],
                'caller_name' => $callRow['caller_name'],
                'callee_name' => $callRow['callee_name'],
                'listing_title' => $callRow['listing_title'],
                'max_duration_seconds' => $maxCallSeconds,
                'remaining_seconds' => $remaining,
                'peer_ice' => $ice,
            ]);
            return;
        }

        // POST /calls/{id}/end (routes call_ended push cleanly in BOTH customer->partner and partner->customer directions!)
        if ($sub === 'end' && $method === 'POST') {
            $body = getJsonBody();
            $endStatus = in_array(($body['status'] ?? 'ended'), ['ended', 'rejected', 'missed'], true) ? $body['status'] : 'ended';
            $db->prepare("UPDATE webrtc_calls SET status = ?, ended_at = NOW() WHERE call_id = ?")->execute([$endStatus, $callId]);
            if (function_exists('hc_rtdb_sync_call')) {
                hc_rtdb_sync_call($callId, [
                    'status' => $endStatus,
                    'ended_at_ms' => (int)(microtime(true) * 1000),
                ]);
            }
            if (function_exists('hc_rtdb_sync_incoming_call')) {
                hc_rtdb_sync_incoming_call((string)$callRow['callee_type'], (int)$callRow['callee_id'], $callId, null);
            }
            $endData = ['type' => 'call_ended', 'call_id' => $callId, 'status' => $endStatus];
            if ($callRow['callee_type'] === 'partner' && function_exists('hc_push_to_partner')) {
                hc_push_to_partner($db, (int)$callRow['callee_id'], 'Call ended', '', $endData, true);
            } elseif ($callRow['callee_type'] === 'customer' && function_exists('hc_push_to_user')) {
                hc_push_to_user($db, (int)$callRow['callee_id'], 'Call ended', '', $endData, true);
            }
            if ($callRow['caller_type'] === 'partner' && function_exists('hc_push_to_partner')) {
                hc_push_to_partner($db, (int)$callRow['caller_id'], 'Call ended', '', $endData, true);
            } elseif ($callRow['caller_type'] === 'customer' && function_exists('hc_push_to_user')) {
                hc_push_to_user($db, (int)$callRow['caller_id'], 'Call ended', '', $endData, true);
            }
            successResponse(['call_id' => $callId, 'status' => $endStatus], 'Call ended');
            return;
        }
    }

    errorResponse('Call endpoint not found', 404);
}
