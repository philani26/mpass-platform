#!/usr/bin/env node
import {App, Tags} from 'aws-cdk-lib';

import {ServerStack} from '../lib/server-stack';
import {WebStack} from '../lib/web-stack';

const app = new App();
const env = {
  account: process.env.CDK_DEFAULT_ACCOUNT,
  // The project's selected Region; all Regional resources must live there.
  region: app.node.tryGetContext('region') ?? 'eu-north-1',
};

/** Backend: API + PostgreSQL in Docker on one Graviton server, data on a snapshotted volume. */
const server = new ServerStack(app, 'OrbitServer', {
  env,
  description: 'Orbit: backend server (EC2 t4g.small, API + PostgreSQL in Docker)',
  terminationProtection: true,
  adminEmail: app.node.tryGetContext('adminEmail') ?? 'admin@orbit.local',
  portalUrl: app.node.tryGetContext('portalUrl'),
  // Context values from -c arrive as strings.
  temporaryPublicHttps: String(app.node.tryGetContext('temporaryPublicHttps')) === 'true',
});

/** Frontend: Angular portal on S3 + CloudFront (routes /orbit-api/* to the backend). */
new WebStack(app, 'OrbitWeb', {
  env,
  description: 'Orbit: portal (S3 + CloudFront)',
  apiOriginDomain: server.originDomain,
});

Tags.of(app).add('project', 'orbit');
