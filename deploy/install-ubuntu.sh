#!/usr/bin/env bash
# Fresh install on a dedicated Ubuntu 26.04 machine.
set -Eeuo pipefail
umask 022
cd -- "$(dirname -- "$0")"
fail() { echo "RTC: $*" >&2; exit 1; }
trap 'echo "RTC: installation stopped at line $LINENO. Correct the error and retry in this directory." >&2' ERR

[[ $EUID == 0 && $# == 1 ]] || fail "Usage as root: bash install-ubuntu.sh your.domain"
source /etc/os-release
[[ $ID == ubuntu && $VERSION_ID == 26.04 ]] || fail "Expected Ubuntu 26.04"
domain=$1
[[ $domain =~ ^([a-z0-9][a-z0-9-]*\.)+[a-z]{2,63}$ ]] || fail "Expected a domain without https:// or a path"
exec 9>/run/rtc-install.lock
flock -n 9 || fail "Another RTC installer is running"
sha256sum --quiet -c SHA256SUMS

init=/root/rtc-init
base=/opt/rtc
site=/etc/nginx/conf.d/rtc.conf
acme=/var/www/rtc-acme
kafka=/opt/rtc/kafka
release=$(sha256sum SHA256SUMS | cut -c1-16)
identity="$domain $release"
if [[ -f $init/installation ]]; then
    [[ $(cat "$init/installation") == "$identity" ]] || fail "Different release or domain already configured"
else
    for path in "$init" "$base" /etc/rtc "$site" /var/lib/rtc-kafka /etc/rtc-kafka.properties /etc/systemd/system/{rtc,rtc-kafka}.service; do
        [[ ! -e $path && ! -L $path ]] || fail "Existing installation at $path"
    done
    if systemctl is-active --quiet kafka || getent passwd rtc >/dev/null || getent passwd rtc-kafka >/dev/null; then
        fail "Existing Kafka or RTC account detected"
    fi
fi

if [[ ! -f $init/packages-ready ]]; then
    export DEBIAN_FRONTEND=noninteractive
    apt-get update
    apt-get install -y --no-install-recommends openjdk-17-jdk-headless mysql-server nginx certbot curl ca-certificates
    systemctl enable --now mysql nginx
    mysql --protocol=socket -NBe 'SELECT VERSION()' | grep -Eq '^8\.' || fail "Expected MySQL 8"
    if [[ ! -f $init/installation ]]; then
        existing=$(mysql --protocol=socket -NBe "SELECT COUNT(*) FROM information_schema.schemata WHERE schema_name='collab'")
        accounts=$(mysql --protocol=socket -NBe "SELECT COUNT(*) FROM mysql.user WHERE user='rtc_app'")
        [[ $existing == 0 && $accounts == 0 ]] || fail "Existing collab database or rtc_app user"
        temp=$(mktemp -d /root/rtc-setup.XXXXXXXX)
        (umask 077
         java -cp jbcrypt.jar Setup.java fresh "$domain" "$temp/config"
         echo "$identity" > "$temp/config/installation")
        mv -T "$temp/config" "$init"
        rmdir "$temp"
    fi
    touch "$init/packages-ready"
fi

echo "Setting up the local database"
if [[ ! -f $init/db-ready ]]; then
    install -d /etc/mysql/mysql.conf.d
    cat > /etc/mysql/mysql.conf.d/zz-rtc.cnf <<'MYSQL'
[mysqld]
bind-address=127.0.0.1
mysqlx=0
innodb_buffer_pool_size=128M
max_connections=32
performance_schema=OFF
MYSQL
    systemctl restart mysql
    # Only resume creation of this installer's own fresh database.
    sed '/^CREATE TABLE IF NOT EXISTS/!s/^CREATE TABLE /CREATE TABLE IF NOT EXISTS /' sql/schema.sql |
        mysql --protocol=socket --default-character-set=utf8mb4
    mysql --protocol=socket --default-character-set=utf8mb4 < "$init/data.sql"
    sed 's/^CREATE USER /CREATE USER IF NOT EXISTS /' "$init/grant.sql" | mysql --protocol=socket
    tables=$(mysql --protocol=socket -NBe "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema='collab'")
    [[ $tables == 16 ]] || fail "Expected 16 tables, found $tables"
    touch "$init/db-ready"
fi

install -d -m 755 "$base"
for account in rtc rtc-kafka; do
    if ! getent passwd "$account" >/dev/null; then
        useradd --system --user-group --no-create-home --home-dir /nonexistent --shell /usr/sbin/nologin "$account"
    fi
done

if [[ ! -d $kafka ]]; then
    echo "Downloading Kafka 4.2.2"
    archive=kafka_2.13-4.2.2.tgz
    hash=acb9961f7ec72f5ff1544afdfbcca39030f2c9ca0d80e8466cf961bd83ae2030bafc28d2577f3f1a099b39c06e6252b8886c1eaf6477f2a2aca8be8b68c0b25e
    for mirror in https://dlcdn.apache.org/kafka https://archive.apache.org/dist/kafka; do
        if curl -fSL --connect-timeout 15 --max-time 600 --retry 2 "$mirror/4.2.2/$archive" -o "$init/$archive" &&
           echo "$hash  $init/$archive" | sha512sum -c -; then
            unpack=$(mktemp -d "$base/kafka.XXXXXXXX")
            tar xzf "$init/$archive" -C "$unpack" --strip-components=1 --no-same-owner
            chmod 755 "$unpack"
            mv -T "$unpack" "$kafka"
            break
        fi
    done
    [[ -d $kafka ]] || fail "Kafka download or verification failed"
fi

install -m 644 kafka.properties /etc/rtc-kafka.properties
install -m 644 rtc-kafka.service /etc/systemd/system/
install -d -m 750 -o rtc-kafka -g rtc-kafka /var/lib/rtc-kafka /var/log/rtc-kafka
if [[ ! -f /var/lib/rtc-kafka/data/meta.properties ]]; then
    if [[ ! -s $init/cluster-id ]]; then
        "$kafka/bin/kafka-storage.sh" random-uuid > "$init/cluster-id"
    fi
    (cd "$kafka"
    runuser -u rtc-kafka -- env LOG_DIR=/var/log/rtc-kafka KAFKA_HEAP_OPTS=-Xmx192m \
        "$kafka/bin/kafka-storage.sh" format --standalone -t "$(cat "$init/cluster-id")" -c /etc/rtc-kafka.properties)
fi

if [[ ! -d $base/current ]]; then
    if [[ ! -d $base/$release ]]; then
        app=$(mktemp -d "$base/app.XXXXXXXX")
        install -m 644 rtc.jar "$app/"
        cp -R web "$app/"
        chmod -R u=rwX,go=rX "$app"
        mv -T "$app" "$base/$release"
    fi
    ln -s "$base/$release" "$base/current"
fi
install -d -m 750 -o root -g rtc /etc/rtc
install -m 600 "$init/rtc.env" /etc/rtc/rtc.env
install -m 644 rtc.service /etc/systemd/system/
install -d /etc/systemd/system/rtc.service.d
printf '[Unit]\nAfter=rtc-kafka.service\nWants=rtc-kafka.service\n' > /etc/systemd/system/rtc.service.d/kafka.conf
systemctl daemon-reload
systemctl enable --now rtc-kafka
timeout 120 bash -c 'until : > /dev/tcp/127.0.0.1/9092 2>/dev/null; do sleep 2; done' 2>/dev/null ||
    fail "Check journalctl -u rtc-kafka -n 40"
systemctl enable --now rtc
ready=false
for attempt in {1..90}; do
    status=$(curl -s --max-time 3 -o /dev/null -w '%{http_code}' http://127.0.0.1:8080/api/auth/info || true)
    if [[ $status == 401 ]]; then
        ready=true
        break
    fi
    sleep 2
done
$ready || fail "Check journalctl -u rtc -n 40"
curl -fsS --max-time 10 http://127.0.0.1:8080/api/auth/captcha -o /dev/null

echo "Configuring HTTPS for $domain"
install -d -m 755 "$acme"
if [[ ! -s /etc/letsencrypt/live/$domain/fullchain.pem ]]; then
    printf 'server { listen 80; server_name %s; root %s; location / { try_files $uri =404; } }\n' "$domain" "$acme" > "$site"
    nginx -t
    systemctl reload nginx
    certbot certonly --webroot -w "$acme" --cert-name "$domain" -d "$domain"
fi
install -d /etc/letsencrypt/renewal-hooks/deploy
printf '#!/bin/sh\nnginx -t && systemctl reload nginx\n' > /etc/letsencrypt/renewal-hooks/deploy/rtc-nginx
chmod 755 /etc/letsencrypt/renewal-hooks/deploy/rtc-nginx
if systemctl cat certbot.timer >/dev/null 2>&1; then
    systemctl enable --now certbot.timer
elif [[ ! -f /etc/cron.d/certbot ]]; then
    fail "Check Certbot renewal scheduling"
fi
install -m 644 "$init/rtc.conf" "$site"
nginx -t
systemctl reload nginx

echo "Testing origin and public access"
timing='HTTP %{http_code} TTFB=%{time_starttransfer}s total=%{time_total}s\n'
for path in / /api/auth/captcha; do
    echo "Origin $path"
    curl -fsS --retry 3 --retry-connrefused --resolve "$domain:443:127.0.0.1" --max-time 10 -o /dev/null -w "$timing" "https://$domain$path"
    echo "Public $path"
    curl -fsS --max-time 15 -o /dev/null -w "$timing" "https://$domain$path" || echo "Check public DNS and firewall"
done
free -h
echo "RTC origin ready: https://$domain/ | admin password: $init/admin-password"
