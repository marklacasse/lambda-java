# Contrast IAST on AWS Lambda - Demo Application

A minimal Java Lambda application for testing Contrast IAST integration. JAR-based deployment with embedded Jetty HTTP server for request routing.

## Quick Start

**See [QUICK_INTEGRATION_GUIDE.md](QUICK_INTEGRATION_GUIDE.md) for step-by-step setup (5 steps, ~30 minutes).**

Or start with [00_START_HERE.md](00_START_HERE.md) for navigation.

## What This Does

- **Lambda Handler**: Accepts Lambda invocations and routes HTTP requests to embedded Jetty server
- **HTTP Endpoints**:
  - `GET /health` - Health check
  - `GET /users` - User list (HTML form)
  - `POST /users` - Create user
  - `GET /admin` - Admin endpoint (simulates backend access)
- **Contrast IAST**: Agent traces all requests, detects XSS/SQL injection patterns
- **Performance**: 7.6s cold start, <500ms warm invoke, ~350MB memory usage

## Build

```bash
mvn clean package
```

Output: `target/lambda-iast-demo.jar` (19 MB)

## Deploy

1. Download Contrast agent JAR
2. Create Lambda layer with agent
3. Set credentials in Lambda environment variables
4. Redeploy Lambda code
5. Test and verify in Contrast TeamServer

**Full instructions:** [QUICK_INTEGRATION_GUIDE.md](QUICK_INTEGRATION_GUIDE.md)

## Structure

```
src/main/java/com/contrast/demo/
  LambdaHandler.java       # Lambda entry point + Jetty setup
  AppServlet.java          # HTTP request routing
  DataAccessService.java   # Backend sink examples
```

## Key Files

- `pom.xml` - Maven config (Java 21, Jetty, Jakarta Servlet)
- `scripts/contrast-wrapper.sh` - Agent injection wrapper
- `scripts/complete-setup-and-test.sh` - Automated testing script

## Testing

```bash
# Unit tests
mvn test

# Integration test (manual Lambda invoke)
aws lambda invoke --function-name demo-iast-app response.json
```

## Notes

- Agent adds ~2-3 seconds to cold start (one-time per day typically)
- Requires 512MB Lambda memory minimum
- CloudWatch logs show agent initialization: "Contrast agent loaded"
- Findings appear in Contrast TeamServer within 1-5 minutes of traffic
- Dynatrace coexistence documented in integration guide

## Support

- Questions about setup? → See QUICK_INTEGRATION_GUIDE.md troubleshooting
- Code issues? → Check src/ comments
- Agent issues? → Review CloudWatch logs
