import * as path from 'node:path';

import {CfnOutput, Duration, RemovalPolicy, Stack, StackProps} from 'aws-cdk-lib';
import * as cloudfront from 'aws-cdk-lib/aws-cloudfront';
import * as origins from 'aws-cdk-lib/aws-cloudfront-origins';
import * as s3 from 'aws-cdk-lib/aws-s3';
import * as s3deploy from 'aws-cdk-lib/aws-s3-deployment';
import {Construct} from 'constructs';

export interface WebStackProps extends StackProps {
  /** Public DNS name of the backend server; CloudFront forwards /orbit-api/* to it over HTTP (port 80). */
  apiOriginDomain: string;
}

/** Angular build output (run `npm run build` in orbit-portal first; `npm run deploy:web` does it). */
const PORTAL_DIST = path.join(__dirname, '../../orbit-portal/dist/orbit-portal/browser');

/**
 * Viewer-request rewrite for the single-page app: any path without a file extension (e.g. /login, /mini-app/3)
 * is served /index.html so Angular's router can take over. Applied only to the default (S3) behavior, so API
 * responses - including their 403/404s - pass through untouched.
 */
const SPA_REWRITE = `
function handler(event) {
  var request = event.request;
  var uri = request.uri;
  var last = uri.substring(uri.lastIndexOf('/') + 1);
  if (last.indexOf('.') === -1) {
    request.uri = '/index.html';
  }
  return request;
}`;

/**
 * The frontend: the Angular portal in a private S3 bucket, served over HTTPS by CloudFront.
 * CloudFront also routes /orbit-api/* to the backend, so the portal and API share one origin (no CORS, no mixed content).
 */
export class WebStack extends Stack {
  constructor(scope: Construct, id: string, props: WebStackProps) {
    super(scope, id, props);

    const bucket = new s3.Bucket(this, 'Site', {
      blockPublicAccess: s3.BlockPublicAccess.BLOCK_ALL,
      encryption: s3.BucketEncryption.S3_MANAGED,
      enforceSSL: true,
      // Only build output lives here; it is re-uploaded on every deploy.
      removalPolicy: RemovalPolicy.DESTROY,
      autoDeleteObjects: true,
    });

    const spaRewrite = new cloudfront.Function(this, 'SpaRewrite', {
      runtime: cloudfront.FunctionRuntime.JS_2_0,
      code: cloudfront.FunctionCode.fromInline(SPA_REWRITE),
      comment: 'Serve index.html for Angular routes',
    });

    const distribution = new cloudfront.Distribution(this, 'Distribution', {
      comment: 'Orbit portal + API',
      defaultRootObject: 'index.html',
      priceClass: cloudfront.PriceClass.PRICE_CLASS_ALL,
      httpVersion: cloudfront.HttpVersion.HTTP2_AND_3,
      defaultBehavior: {
        origin: origins.S3BucketOrigin.withOriginAccessControl(bucket),
        viewerProtocolPolicy: cloudfront.ViewerProtocolPolicy.REDIRECT_TO_HTTPS,
        cachePolicy: cloudfront.CachePolicy.CACHING_OPTIMIZED,
        responseHeadersPolicy: cloudfront.ResponseHeadersPolicy.SECURITY_HEADERS,
        compress: true,
        functionAssociations: [{function: spaRewrite, eventType: cloudfront.FunctionEventType.VIEWER_REQUEST}],
      },
      additionalBehaviors: {
        '/orbit-api/*': {
          origin: new origins.HttpOrigin(props.apiOriginDomain, {
            protocolPolicy: cloudfront.OriginProtocolPolicy.HTTP_ONLY,
            readTimeout: Duration.seconds(60),
          }),
          viewerProtocolPolicy: cloudfront.ViewerProtocolPolicy.HTTPS_ONLY,
          allowedMethods: cloudfront.AllowedMethods.ALLOW_ALL,
          cachePolicy: cloudfront.CachePolicy.CACHING_DISABLED,
          originRequestPolicy: cloudfront.OriginRequestPolicy.ALL_VIEWER_EXCEPT_HOST_HEADER,
          compress: true,
        },
      },
    });

    // Hashed bundles and static assets: cache for a day at the edge and in browsers.
    const assets = new s3deploy.BucketDeployment(this, 'DeployAssets', {
      sources: [s3deploy.Source.asset(PORTAL_DIST, {exclude: ['index.html']})],
      destinationBucket: bucket,
      exclude: ['index.html'],
      cacheControl: [s3deploy.CacheControl.fromString('public, max-age=86400')],
      prune: true,
      memoryLimit: 512,
    });
    // index.html: always revalidate so a new release is picked up immediately; then invalidate the CDN.
    const index = new s3deploy.BucketDeployment(this, 'DeployIndex', {
      sources: [s3deploy.Source.asset(PORTAL_DIST, {exclude: ['*', '!index.html']})],
      destinationBucket: bucket,
      cacheControl: [s3deploy.CacheControl.fromString('no-cache')],
      prune: false,
      distribution,
      distributionPaths: ['/*'],
      memoryLimit: 512,
    });
    index.node.addDependency(assets);

    new CfnOutput(this, 'PortalUrl', {value: `https://${distribution.distributionDomainName}`});
    new CfnOutput(this, 'DistributionId', {value: distribution.distributionId});
  }
}
