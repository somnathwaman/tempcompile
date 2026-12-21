<?php
declare(strict_types=1);

/**
 * Silent, zero-PII in-app search logger.
 * Skips queries < 2 chars, skips pagination (page > 1), and never fails the user request.
 */
function hc_log_search(PDO $db, string $scope, string $rawQuery, int $resultCount, ?string $city = null): void
{
    try {
        $q = trim($rawQuery);
        if ($q === '' || mb_strlen($q, 'UTF-8') < 2) {
            return;
        }
        $page = isset($_GET['page']) ? (int)$_GET['page'] : 1;
        if ($page > 1) {
            return;
        }
        // Collapse repeated whitespace & normalize lowercase for grouping
        $cleanRaw = mb_substr(preg_replace('/\s+/u', ' ', $q) ?? $q, 0, 160, 'UTF-8');
        $cleanNorm = mb_substr(mb_strtolower($cleanRaw, 'UTF-8'), 0, 120, 'UTF-8');
        $cleanScope = preg_replace('/[^a-z0-9_]/', '', strtolower($scope)) ?: 'other';
        $cleanCity = $city ? mb_substr(trim($city), 0, 60, 'UTF-8') : null;

        $stmt = $db->prepare('
            INSERT INTO search_logs (scope, query_norm, query_raw, result_count, city)
            VALUES (?, ?, ?, ?, ?)
        ');
        $stmt->execute([$cleanScope, $cleanNorm, $cleanRaw, max(0, $resultCount), $cleanCity]);
    } catch (Throwable $e) {
        // Never break search responses due to analytics logging
    }
}
