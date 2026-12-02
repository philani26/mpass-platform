# Orbit on AWS (CDK)

Two stacks in the project's Region, **eu-north-1** (Stockholm), deployed separately with the `orbit` AWS CLI profile
(set in `cdk.json`):

| Stack | What | AWS |
|---|---|---|
| `OrbitServer` | **Backend**: `orbit-api` + PostgreSQL 16 in Docker on one server | EC2 t4g.small (Graviton, Amazon Linux 2023), Elastic IP, 20 GB encrypted data volume with daily snapshots (keep 7), Secrets Manager, CloudWatch Logs |
| `OrbitWeb` | **Frontend**: `orbit-portal` build | Private S3 bucket + CloudFront (HTTPS) |

```
Browser ──HTTPS──► CloudFront ─┬─ /*            ──► S3 (Angular build)
                               └─ /orbit-api/*  ──HTTP──► EC2 :80 (CloudFront-only) ──► API container ──► PostgreSQL container
                                                                                         uploads + database on /data (EBS)
```

- CloudFront serves the portal and forwards `/orbit-api/*` to the server, so both share one HTTPS origin (no CORS, no
  mixed content, no build-time API URL).
- The server's port 80 only accepts CloudFront's IP ranges; there is no SSH. Shell access is through SSM Session Manager.
- Releases run [server/deploy.sh](server/deploy.sh) on the server through an SSM State Manager association
  (`orbit-release`). It runs whenever the image, script or settings change, and CloudFormation fails the deploy if the
  API doesn't come up healthy. The server itself is not replaced by a release.

## Temporary public HTTPS (until CloudFront is verified)

New AWS projects must be verified by AWS Support before they can create CloudFront distributions (error: "Your account
must be verified before you can add new CloudFront resources"). Until then `cdk.json` has
`"temporaryPublicHttps": true`: the server serves the portal and the API itself at `https://<ip-with-dashes>.sslip.io`
through a Caddy container with a Let's Encrypt certificate, and ports 80/443 are open to the internet. `npm run
deploy:server` then also uploads the current portal build (run `npm run build:web` first).

Once Support has verified the project:

1. `npm run deploy:web` → note `PortalUrl`.
2. In `cdk.json` set `"temporaryPublicHttps": false` and `"portalUrl": "<PortalUrl>"`, then `npm run deploy:server`
   (removes Caddy and the public ports; port 80 is CloudFront-only again).

## Cost

About **$18/month**: t4g.small ~$12 (standard CPU credits, so no surplus charges), Elastic IP ~$3.65, EBS ~$3, snapshots,
S3, CloudFront, Secrets Manager (3 × $0.40) and logs make up the rest. The project is on the free plan; check remaining
credits with `aws freetier get-account-plan-state --profile orbit --region us-east-1`.

## Deploy

Prerequisites: `aws login --profile orbit` (sessions last 12 hours), Docker Desktop running (the Arm64 API image is
built locally), Node 20+, and `npm install` in this folder. CDK is already bootstrapped in eu-north-1.

```bash
cd infra
npm run deploy:server   # backend (~10-15 min the first time)
npm run deploy:web      # builds the portal, uploads it, creates CloudFront (~5-10 min) -> prints PortalUrl
```

Then give the backend the portal URL (for password-reset links and CORS) and keep it in `cdk.json` under `context`:

```bash
npx cdk deploy OrbitServer -c portalUrl=https://xxxx.cloudfront.net
```

Releasing changes: `npm run deploy:server` for the API (a few seconds of downtime while the container restarts),
`npm run deploy:web` for the portal. Run `npm run diff` first for infrastructure changes.

## Signing in

The first administrator is `admin@orbit.local` (set `adminEmail` in `cdk.json` before the first deploy). Its generated
password is in Secrets Manager as `orbit/admin-password` (AWS Console → Secrets Manager → Retrieve secret value).
Change it after the first sign-in.

## Operations

- Logs: CloudWatch log group `/orbit/server` (streams `api` and `db`); the deploy log is `/var/log/orbit-deploy.log` on the
  server. Notifications, including password-reset links, are only logged for now - the API has no e-mail/SMS sender.
- Shell: `aws ssm start-session --target <InstanceId> --profile orbit` (needs the Session Manager plugin).
- Backups: daily EBS snapshots of the data volume at 01:00 UTC, 7 kept (crash-consistent; PostgreSQL recovers from its
  WAL on restore).
- Single server: restarts and releases cause brief downtime. Upgrade path: move PostgreSQL to RDS and the API to
  ECS Fargate behind a load balancer.

## Tearing down

```bash
npx cdk destroy OrbitWeb
# OrbitServer has termination protection; disable it in the CloudFormation console first, then:
npx cdk destroy OrbitServer
```

The data volume is snapshotted on delete and the `orbit/db-password` secret is retained (the snapshot's database
needs it); delete them by hand if you want nothing left.
