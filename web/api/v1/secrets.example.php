<?php
/**
 * Hingoli Connect API v1 - Runtime Secrets Template
 * Copy to /var/www/hingoliconnect/secrets.php (outside web root) on the server.
 * NEVER commit real database passwords or API keys to Git.
 */

declare(strict_types=1);

return [
    'db_host'    => '127.0.0.1',
    'db_port'    => '29333',
    'db_name'    => 'hingoliconnect_v1',
    'db_user'    => 'avnadmin',
    'db_pass'    => 'CHANGE_ME_AT_DEPLOY',
    'db_charset' => 'utf8mb4',
    'api_base'   => 'https://mpscabhyas.in/hingoliconnect/api/v1/',
];
