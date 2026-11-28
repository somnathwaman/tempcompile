<?php
declare(strict_types=1);

require_once dirname(__DIR__) . '/db_connect.php';

/**
 * Compatibility wrapper for apiv5 handlers backed by Oracle MySQL hingoliconnect_v1.
 */
function getDB(): PDO {
    return hingoli_get_pdo();
}
