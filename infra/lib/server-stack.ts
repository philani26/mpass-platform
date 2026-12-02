import * as path from 'node:path';

import {CfnOutput, Fn, RemovalPolicy, Size, Stack, StackProps, Tags} from 'aws-cdk-lib';
import * as dlm from 'aws-cdk-lib/aws-dlm';
import * as ec2 from 'aws-cdk-lib/aws-ec2';
import {DockerImageAsset, Platform} from 'aws-cdk-lib/aws-ecr-assets';
import * as iam from 'aws-cdk-lib/aws-iam';
import * as logs from 'aws-cdk-lib/aws-logs';
import {Asset} from 'aws-cdk-lib/aws-s3-assets';
import * as secretsmanager from 'aws-cdk-lib/aws-secretsmanager';
import * as ssm from 'aws-cdk-lib/aws-ssm';
import {Construct} from 'constructs';

export interface ServerStackProps extends StackProps {
  adminEmail: string;
  /** Public portal URL (https://xxxx.cloudfront.net), known after OrbitWeb's first deploy. Used for CORS and reset links. */
  portalUrl?: string;
  /**
   * Temporary mode while CloudFront is unavailable: the server itself serves the portal and the API over HTTPS on
   * https://<ip-with-dashes>.sslip.io (Caddy + Let's Encrypt), with ports 80/443 open to the internet.
   * Requires a fresh portal build (npm run build:web). Turn off once OrbitWeb (CloudFront) is deployed.
   */
  temporaryPublicHttps?: boolean;
}

/** Angular build output, used only in temporary public HTTPS mode. */
const PORTAL_DIST = path.join(__dirname, '../../orbit-portal/dist/orbit-portal/browser');

/**
 * The backend on a budget: one Graviton server (t4g.small) running the API and PostgreSQL in Docker.
 *
 * - The database and uploads live on a separate encrypted data volume with daily snapshots, so they survive the server.
 * - Releases go out through an SSM State Manager association that runs infra/server/deploy.sh whenever the image or
 *   settings change; the server itself is never replaced by a release.
 * - Port 80 accepts CloudFront only (OrbitWeb routes /orbit-api/* here). No SSH: use SSM Session Manager.
 */
export class ServerStack extends Stack {
  /** Public DNS name of the server's Elastic IP, used as CloudFront's origin. */
  readonly originDomain: string;
  /** https://<ip>.sslip.io while temporaryPublicHttps is on. */
  readonly publicUrl?: string;

  constructor(scope: Construct, id: string, props: ServerStackProps) {
    super(scope, id, props);

    // One AZ, public subnet only, no NAT gateway.
    const vpc = new ec2.Vpc(this, 'Vpc', {
      maxAzs: 1,
      natGateways: 0,
      subnetConfiguration: [{name: 'public', subnetType: ec2.SubnetType.PUBLIC, cidrMask: 24}],
    });
    const subnet = vpc.publicSubnets[0];

    const securityGroup = new ec2.SecurityGroup(this, 'ServerSg', {vpc, description: 'Orbit server: HTTP from CloudFront only'});
    const cloudFront = ec2.PrefixList.fromLookup(this, 'CloudFrontOriginFacing', {
      prefixListName: 'com.amazonaws.global.cloudfront.origin-facing',
    });
    securityGroup.addIngressRule(ec2.Peer.prefixList(cloudFront.prefixListId), ec2.Port.tcp(80), 'CloudFront only');

    // Secrets (generated; read by the deploy script on the server).
    const dbPassword = new secretsmanager.Secret(this, 'DbPassword', {
      secretName: 'orbit/db-password',
      description: 'Password of the orbit PostgreSQL user',
      generateSecretString: {passwordLength: 32, excludePunctuation: true},
      // The database on the data volume keeps using this password; never delete it with the stack.
      removalPolicy: RemovalPolicy.RETAIN,
    });
    const jwtSecret = new secretsmanager.Secret(this, 'JwtSecret', {
      secretName: 'orbit/jwt-secret',
      description: 'HMAC key for Orbit API tokens',
      generateSecretString: {passwordLength: 64, excludePunctuation: true},
    });
    const adminPassword = new secretsmanager.Secret(this, 'AdminPassword', {
      secretName: 'orbit/admin-password',
      description: 'Password of the first Orbit administrator (created on first start)',
      // Must pass the API's rule: upper- and lower-case letters and a digit, 8+ characters.
      generateSecretString: {passwordLength: 24, excludePunctuation: true, requireEachIncludedType: true},
    });

    const logGroup = new logs.LogGroup(this, 'Logs', {
      logGroupName: '/orbit/server',
      retention: logs.RetentionDays.ONE_MONTH,
      removalPolicy: RemovalPolicy.DESTROY,
    });

    // API image for Arm64, pushed to the CDK bootstrap ECR repository.
    const image = new DockerImageAsset(this, 'ApiImage', {
      directory: path.join(__dirname, '../../orbit-api'),
      platform: Platform.LINUX_ARM64,
    });
    const deployScript = new Asset(this, 'DeployScript', {path: path.join(__dirname, '../server/deploy.sh')});

    const role = new iam.Role(this, 'ServerRole', {
      assumedBy: new iam.ServicePrincipal('ec2.amazonaws.com'),
      description: 'Orbit server: SSM management, pull the API image, read its secrets, write logs',
      managedPolicies: [iam.ManagedPolicy.fromAwsManagedPolicyName('AmazonSSMManagedInstanceCore')],
    });
    image.repository.grantPull(role);
    deployScript.grantRead(role);
    for (const s of [dbPassword, jwtSecret, adminPassword]) {
      s.grantRead(role);
    }
    logGroup.grantWrite(role);

    const server = new ec2.Instance(this, 'Server', {
      vpc,
      vpcSubnets: {subnets: [subnet]},
      instanceType: ec2.InstanceType.of(ec2.InstanceClass.T4G, ec2.InstanceSize.SMALL),
      // Pinned in cdk.context.json so a newer AMI never replaces the server on a later deploy.
      machineImage: ec2.MachineImage.latestAmazonLinux2023({cpuType: ec2.AmazonLinuxCpuType.ARM_64, cachedInContext: true}),
      securityGroup,
      role,
      associatePublicIpAddress: true,
      requireImdsv2: true,
      // Standard credits: never bills surplus CPU (T4g defaults to unlimited).
      creditSpecification: ec2.CpuCredits.STANDARD,
      blockDevices: [{deviceName: '/dev/xvda', volume: ec2.BlockDeviceVolume.ebs(16, {volumeType: ec2.EbsDeviceVolumeType.GP3, encrypted: true})}],
      detailedMonitoring: false,
    });
    Tags.of(server).add('Name', 'orbit-server');

    // Data volume: PostgreSQL data + uploads. Snapshotted on stack deletion and daily by DLM.
    const data = new ec2.Volume(this, 'DataVolume', {
      availabilityZone: subnet.availabilityZone,
      size: Size.gibibytes(20),
      volumeType: ec2.EbsDeviceVolumeType.GP3,
      encrypted: true,
      removalPolicy: RemovalPolicy.SNAPSHOT,
    });
    Tags.of(data).add('Name', 'orbit-data');
    Tags.of(data).add('orbit-backup', 'daily');
    const attachment = new ec2.CfnVolumeAttachment(this, 'DataAttachment', {
      instanceId: server.instanceId,
      volumeId: data.volumeId,
      device: '/dev/sdf',
    });

    // Fixed public IP; its public DNS name is CloudFront's origin.
    const ip = new ec2.CfnEIP(this, 'Ip', {domain: 'vpc', tags: [{key: 'Name', value: 'orbit-server'}]});
    const ipAssociation = new ec2.CfnEIPAssociation(this, 'IpAssociation', {allocationId: ip.attrAllocationId, instanceId: server.instanceId});
    this.originDomain = Fn.join('', ['ec2-', Fn.join('-', Fn.split('.', ip.ref)), `.${this.region}.compute.amazonaws.com`]);

    const snapshotRole = new iam.Role(this, 'SnapshotRole', {
      assumedBy: new iam.ServicePrincipal('dlm.amazonaws.com'),
      managedPolicies: [iam.ManagedPolicy.fromAwsManagedPolicyName('service-role/AWSDataLifecycleManagerServiceRole')],
    });
    new dlm.CfnLifecyclePolicy(this, 'DailySnapshots', {
      description: 'Orbit data volume daily snapshots - keep 7',
      state: 'ENABLED',
      executionRoleArn: snapshotRole.roleArn,
      policyDetails: {
        resourceTypes: ['VOLUME'],
        targetTags: [{key: 'orbit-backup', value: 'daily'}],
        schedules: [{
          name: 'daily',
          createRule: {interval: 24, intervalUnit: 'HOURS', times: ['01:00']},
          retainRule: {count: 7},
          copyTags: true,
        }],
      },
    });

    // Temporary public HTTPS (no CloudFront yet): open 80 (certificate challenge, redirect) and 443 to everyone.
    let publicHost: string | undefined;
    let webZip: Asset | undefined;
    if (props.temporaryPublicHttps) {
      securityGroup.addIngressRule(ec2.Peer.anyIpv4(), ec2.Port.tcp(80), 'Temporary public HTTP (redirect + ACME)');
      securityGroup.addIngressRule(ec2.Peer.anyIpv4(), ec2.Port.tcp(443), 'Temporary public HTTPS');
      publicHost = Fn.join('', [Fn.join('-', Fn.split('.', ip.ref)), '.sslip.io']);
      this.publicUrl = `https://${publicHost}`;
      webZip = new Asset(this, 'PortalBuild', {path: PORTAL_DIST});
      webZip.grantRead(role);
    }
    const portalUrl = props.portalUrl ?? this.publicUrl;

    // Release: runs deploy.sh on the server when it first registers with SSM and again whenever these values change
    // (new image, new script, new settings). CloudFormation waits for it and fails the deploy if it fails.
    const env: Record<string, string> = {
      IMAGE: image.imageUri,
      VOLUME_ID: data.volumeId,
      REGION: this.region,
      LOG_GROUP: logGroup.logGroupName,
      DB_SECRET: dbPassword.secretArn,
      JWT_SECRET: jwtSecret.secretArn,
      ADMIN_SECRET: adminPassword.secretArn,
      ADMIN_EMAIL: props.adminEmail,
      PORTAL_URL: portalUrl ?? '',
      PUBLIC_HOST: publicHost ?? '',
      WEB_ZIP: webZip?.s3ObjectUrl ?? '',
    };
    const exports = Object.entries(env).map(([k, v]) => `${k}='${v}'`).join(' ');
    const release = new ssm.CfnAssociation(this, 'Release', {
      name: 'AWS-RunShellScript',
      associationName: 'orbit-release',
      targets: [{key: 'InstanceIds', values: [server.instanceId]}],
      parameters: {
        commands: [
          `aws s3 cp ${deployScript.s3ObjectUrl} /usr/local/bin/orbit-deploy.sh --region ${this.region}`,
          'chmod 755 /usr/local/bin/orbit-deploy.sh',
          `env ${exports} /usr/local/bin/orbit-deploy.sh`,
        ],
        executionTimeout: ['1800'],
      },
      waitForSuccessTimeoutSeconds: 1800,
    });
    release.addResourceDependency(attachment);
    release.addResourceDependency(ipAssociation);

    new CfnOutput(this, 'OriginDomain', {value: this.originDomain});
    if (this.publicUrl) {
      new CfnOutput(this, 'PublicUrl', {value: this.publicUrl, description: 'Temporary public HTTPS address (portal + API)'});
    }
    new CfnOutput(this, 'InstanceId', {value: server.instanceId, description: 'aws ssm start-session --target <this>'});
    new CfnOutput(this, 'LogGroup', {value: logGroup.logGroupName});
    new CfnOutput(this, 'AdminPasswordSecret', {value: adminPassword.secretName});
  }
}
