#!/usr/bin/env python3
"""
Sync live Hingoli weather from free Open-Meteo API into hingoliconnect_v1.city_live_rates.
Zero API key required. Scheduled every 30 min via hc-weather-sync.timer.
"""
import json
import subprocess
import urllib.request

WMO_MR = {
    0: "स्वच्छ आकाश",
    1: "मुख्यतः स्वच्छ",
    2: "अंशतः ढगाळ",
    3: "ढगाळ",
    45: "धुके",
    48: "धुके",
    51: "हलकी रिमझिम",
    53: "रिमझिम पाऊस",
    55: "पाऊस",
    61: "हलका पाऊस",
    63: "मध्यम पाऊस",
    65: "मुसळधार पाऊस",
    80: "सरींचा पाऊस",
    81: "मध्यम सरी",
    82: "जोरदार सरी",
    95: "वादळी पाऊस",
    96: "गारांसह पाऊस",
}

def main() -> None:
    url = (
        "https://api.open-meteo.com/v1/forecast"
        "?latitude=19.7157&longitude=77.1494"
        "&current=temperature_2m,relative_humidity_2m,weather_code,wind_speed_10m"
        "&timezone=Asia%2FKolkata"
    )
    req = urllib.request.Request(url, headers={"User-Agent": "HingoliConnect/1.0"})
    with urllib.request.urlopen(req, timeout=15) as r:
        data = json.loads(r.read().decode("utf-8"))
    cur = data["current"]
    temp = round(float(cur["temperature_2m"]))
    hum = round(float(cur["relative_humidity_2m"]))
    wind = round(float(cur["wind_speed_10m"]))
    cond = WMO_MR.get(int(cur.get("weather_code", 0)), "स्वच्छ")
    price_text = f"{temp}°C"
    note = f"{cond} • आर्द्रता {hum}% • वारा {wind} km/h"

    php_runner = (
        "$c = require '/var/www/hingoliconnect/secrets.php';"
        "if (($c['db_name'] ?? '') !== 'hingoliconnect_v1') exit(1);"
        "$pdo = new PDO(\"mysql:host={$c['db_host']};port={$c['db_port']};dbname={$c['db_name']};charset=utf8mb4\", $c['db_user'], $c['db_pass'], [PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION]);"
        "$stmt = $pdo->prepare(\"UPDATE city_live_rates SET price_text = ?, change_text = ?, extra_note = ?, source = 'open_meteo', updated_at = NOW() WHERE code = 'hingoli_weather'\");"
        "$stmt->execute([$argv[1], $argv[2], $argv[3]]);"
        "echo \"WEATHER_UPDATED: {$argv[1]} | {$argv[2]} | {$argv[3]}\\n\";"
    )
    r2 = subprocess.run(["php8.3", "-r", php_runner, price_text, cond, note], capture_output=True, text=True, check=True)
    print(r2.stdout.strip())

if __name__ == "__main__":
    main()
