#!/bin/bash
# Orbit server deploy script. Run as root by the SSM State Manager association (OrbitServer stack) on first boot and
# whenever the API image or settings change. Idempotent: safe to run again.
#
# Inputs (environment): IMAGE, VOLUME_ID, REGION, LOG_GROUP, DB_SECRET, JWT_SECRET, ADMIN_SECRET, ADMIN_EMAIL,
#                       PORTAL_URL (optional),
#                       PUBLIC_HOST + WEB_ZIP (optional: temporary public HTTPS mode - Caddy serves the portal from
#                       WEB_ZIP and proxies /orbit-api to the API on https://PUBLIC_HOST, with a Let's Encrypt certificate)
set -euo pipefail
exec > >(tee -a /var/log/orbit-deploy.log) 2>&1
echo "== $(date -Is) deploying ${IMAGE}"

# --- Docker -------------------------------------------------------------------------------------------------------
if ! command -v docker >/dev/null 2>&1; then
  dnf install -y docker
fi
systemctl enable --now docker

# --- 1 GB swap: headroom for the JVM + PostgreSQL on 2 GB of RAM ----------------------------------------------------
if [ ! -f /swapfile ]; then
  dd if=/dev/zero of=/swapfile bs=1M count=1024 status=none
  chmod 600 /swapfile && mkswap /swapfile && swapon /swapfile
  echo '/swapfile none swap sw 0 0' >> /etc/fstab
fi

# --- Data volume (database + uploads), mounted at /data -------------------------------------------------------------
DEV="/dev/disk/by-id/nvme-Amazon_Elastic_Block_Store_${VOLUME_ID//-/}"
for _ in $(seq 1 60); do [ -e "$DEV" ] && break; sleep 5; done
[ -e "$DEV" ] || { echo "Data volume ${VOLUME_ID} is not attached"; exit 1; }
if ! blkid "$DEV" >/dev/null 2>&1; then
  echo "Formatting new data volume ${VOLUME_ID}"
  mkfs.xfs "$DEV"
fi
UUID=$(blkid -s UUID -o value "$DEV")
mkdir -p /data
grep -q "UUID=${UUID}" /etc/fstab || echo "UUID=${UUID} /data xfs defaults,nofail 0 2" >> /etc/fstab
mountpoint -q /data || mount /data
mkdir -p /data/pgdata /data/uploads
chown 10001:10001 /data/uploads   # API container user (orbit-api/Dockerfile)

# --- Settings and secrets (root-only files, outside the data volume) ------------------------------------------------
secret() { aws secretsmanager get-secret-value --region "$REGION" --secret-id "$1" --query SecretString --output text; }
DB_PASSWORD=$(secret "$DB_SECRET")
mkdir -p /etc/orbit && chmod 700 /etc/orbit
umask 077
cat > /etc/orbit/db.env <<EOF
POSTGRES_DB=orbit
POSTGRES_USER=orbit
POSTGRES_PASSWORD=${DB_PASSWORD}
PGDATA=/var/lib/postgresql/data/pgdata
EOF
cat > /etc/orbit/api.env <<EOF
PORT=8090
DB_URL=jdbc:postgresql://orbit-db:5432/orbit
DB_USERNAME=orbit
DB_PASSWORD=${DB_PASSWORD}
JWT_SECRET=$(secret "$JWT_SECRET")
ADMIN_EMAIL=${ADMIN_EMAIL}
ADMIN_PASSWORD=$(secret "$ADMIN_SECRET")
STORAGE_DIR=/data/uploads
EOF
if [ -n "${PORTAL_URL:-}" ]; then
  printf 'CORS_ORIGINS=%s\nRESET_PASSWORD_URL=%s/update-password/{otp}\n' "$PORTAL_URL" "$PORTAL_URL" >> /etc/orbit/api.env
fi
umask 022

logs() { echo --log-driver awslogs --log-opt "awslogs-region=${REGION}" --log-opt "awslogs-group=${LOG_GROUP}" --log-opt "awslogs-stream=$1"; }
docker network inspect orbit >/dev/null 2>&1 || docker network create orbit

# --- PostgreSQL (started once; data in /data/pgdata) ----------------------------------------------------------------
if [ "$(docker inspect -f '{{.State.Running}}' orbit-db 2>/dev/null)" != "true" ]; then
  docker rm -f orbit-db >/dev/null 2>&1 || true
  # shellcheck disable=SC2046
  docker run -d --name orbit-db --network orbit --restart unless-stopped --memory 384m \
    --env-file /etc/orbit/db.env -v /data/pgdata:/var/lib/postgresql/data \
    $(logs db) public.ecr.aws/docker/library/postgres:16-alpine
fi
for _ in $(seq 1 30); do docker exec orbit-db pg_isready -U orbit -d orbit >/dev/null 2>&1 && break; sleep 2; done
docker exec orbit-db pg_isready -U orbit -d orbit

# --- API (replaced on every deploy) ---------------------------------------------------------------------------------
# Always reachable on 127.0.0.1:8090 (health check). Port 80 goes to the API directly (CloudFront mode) or to Caddy
# (temporary public HTTPS mode).
if [ -n "${PUBLIC_HOST:-}" ]; then
  PORTS=(-p 127.0.0.1:8090:8090)
else
  docker rm -f orbit-web >/dev/null 2>&1 || true
  PORTS=(-p 80:8090 -p 127.0.0.1:8090:8090)
fi
aws ecr get-login-password --region "$REGION" | docker login --username AWS --password-stdin "${IMAGE%%/*}"
docker pull "$IMAGE"
docker rm -f orbit-api >/dev/null 2>&1 || true
# shellcheck disable=SC2046
docker run -d --name orbit-api --network orbit --restart unless-stopped --memory 1200m \
  --env-file /etc/orbit/api.env -v /data/uploads:/data/uploads "${PORTS[@]}" \
  $(logs api) "$IMAGE"

healthy=false
for _ in $(seq 1 60); do
  if curl -fs -o /dev/null http://127.0.0.1:8090/orbit-api/public/catalogue; then healthy=true; break; fi
  sleep 5
done
if [ "$healthy" != true ]; then
  echo "== API did not become healthy within 5 minutes"
  docker logs --tail 100 orbit-api || true
  exit 1
fi
echo "== API healthy"

# --- Temporary public HTTPS: Caddy serves the portal and proxies /orbit-api -----------------------------------------
if [ -n "${PUBLIC_HOST:-}" ]; then
  command -v unzip >/dev/null 2>&1 || dnf install -y unzip
  aws s3 cp "$WEB_ZIP" /tmp/orbit-web.zip --region "$REGION" --only-show-errors
  rm -rf /opt/orbit/www.new && mkdir -p /opt/orbit/www.new
  unzip -q /tmp/orbit-web.zip -d /opt/orbit/www.new && rm -f /tmp/orbit-web.zip
  rm -rf /opt/orbit/www && mv /opt/orbit/www.new /opt/orbit/www
  mkdir -p /data/caddy
  cat > /etc/orbit/Caddyfile <<'EOF'
{$SITE_HOST} {
	encode gzip
	request_body /orbit-api/* {
		max_size 60MB
	}
	handle /orbit-api/* {
		reverse_proxy orbit-api:8090
	}
	handle {
		root * /srv
		header /index.html Cache-Control "no-cache"
		try_files {path} /index.html
		file_server
	}
}
EOF
  chmod 644 /etc/orbit/Caddyfile
  docker rm -f orbit-web >/dev/null 2>&1 || true
  # shellcheck disable=SC2046
  docker run -d --name orbit-web --network orbit --restart unless-stopped --memory 128m \
    -e "SITE_HOST=${PUBLIC_HOST}" -p 80:80 -p 443:443 \
    -v /etc/orbit/Caddyfile:/etc/caddy/Caddyfile:ro -v /opt/orbit/www:/srv:ro -v /data/caddy:/data \
    $(logs web) public.ecr.aws/docker/library/caddy:2
  echo "== Portal served at https://${PUBLIC_HOST}"
fi

docker image prune -af --filter "until=24h" >/dev/null || true
exit 0
