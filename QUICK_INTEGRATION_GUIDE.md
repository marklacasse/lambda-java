# Contrast IAST on AWS Lambda - Quick Integration Guide

Deploy Contrast agent to Lambda in 5 straightforward steps.

---

## Prerequisites

- AWS CLI configured
- Maven installed
- Java 21+ Lambda function (JAR-based)
- Contrast credentials (API Key, Service Key, User, TeamServer URL)

---

## Step 1: Get the Contrast Agent

```bash
# Download agent from Maven Central
wget https://repo1.maven.org/maven2/com/contrastsecurity/contrast-agent/5.11.0/contrast-agent-5.11.0.jar

# Or if you prefer curl
curl -O https://repo1.maven.org/maven2/com/contrastsecurity/contrast-agent/5.11.0/contrast-agent-5.11.0.jar
```

---

## Step 2: Create Lambda Layer

```bash
# Create layer directory structure
mkdir -p contrast-layer/opt
cp contrast-agent-5.11.0.jar contrast-layer/opt/contrast-agent.jar

# Create wrapper script
cat > contrast-layer/opt/contrast-wrapper.sh << 'WRAPPER'
#!/bin/bash
export JAVA_TOOL_OPTIONS="-javaagent:/opt/contrast-agent.jar"
exec "$@"
WRAPPER

chmod +x contrast-layer/opt/contrast-wrapper.sh

# Create layer ZIP
cd contrast-layer
zip -r ../contrast-layer.zip .
cd ..

# Publish to AWS
aws lambda publish-layer-version \
  --layer-name contrast-agent-layer \
  --zip-file fileb://contrast-layer.zip \
  --region us-east-1 \
  --profile YOUR_PROFILE
```

Save the layer ARN from output (looks like: `arn:aws:lambda:us-east-1:123456789:layer:contrast-agent-layer:1`)

---

## Step 3: Update Lambda Function

Set environment variables with your Contrast credentials:

```bash
LAYER_ARN="arn:aws:lambda:us-east-1:123456789:layer:contrast-agent-layer:1"
FUNCTION_NAME="your-function-name"
REGION="us-east-1"

aws lambda update-function-configuration \
  --function-name $FUNCTION_NAME \
  --layers $LAYER_ARN \
  --environment Variables='{
    CONTRAST_APP_NAME=your-app-name,
    CONTRAST_APP_VERSION=1.0.0,
    CONTRAST_API_KEY=YOUR_API_KEY,
    CONTRAST_API_USER=YOUR_USER,
    CONTRAST_SERVICE_KEY=YOUR_SERVICE_KEY,
    CONTRAST_API_URL=https://teamserver-staging-agents.contsec.com/Contrast,
    CONTRAST_SERVER_ENVIRONMENT=development
  }' \
  --region $REGION \
  --profile YOUR_PROFILE
```

**Get your credentials from Contrast TeamServer:**
- Login → Account → Organization Settings → API
- Or ask your Contrast account manager

---

## Step 4: Redeploy Lambda Code (if needed)

If you changed code or pom.xml:

```bash
# Build
mvn clean package

# Update function code
aws lambda update-function-code \
  --function-name $FUNCTION_NAME \
  --zip-file fileb://target/lambda-iast-demo.jar \
  --region $REGION \
  --profile YOUR_PROFILE
```

---

## Step 5: Test and Verify

**Invoke the function:**

```bash
aws lambda invoke \
  --function-name $FUNCTION_NAME \
  --payload '{"path": "/", "httpMethod": "GET"}' \
  --region $REGION \
  --profile YOUR_PROFILE \
  response.json

cat response.json
```

**Check CloudWatch logs for agent initialization:**

```bash
# Get log stream name
STREAM=$(aws logs describe-log-streams \
  --log-group-name /aws/lambda/$FUNCTION_NAME \
  --region $REGION \
  --profile YOUR_PROFILE \
  --query 'logStreams[0].logStreamName' \
  --output text)

# View logs
aws logs get-log-events \
  --log-group-name /aws/lambda/$FUNCTION_NAME \
  --log-stream-name $STREAM \
  --region $REGION \
  --profile YOUR_PROFILE \
  --query 'events[*].message' \
  --output text
```

Look for: "Contrast agent loaded" or "PolicyServer connected"

**Check Contrast TeamServer:**
- Login → Applications
- Look for your app name (appears within 1-5 minutes)
- Send test traffic with XSS payloads to trigger findings

---

## Send Test Traffic

```bash
# Test endpoint with XSS payload
aws lambda invoke \
  --function-name $FUNCTION_NAME \
  --payload '{"path": "/api/users", "httpMethod": "POST", "body": "<script>alert(1)</script>"}' \
  --region $REGION \
  --profile YOUR_PROFILE \
  response.json

# Check response
cat response.json
```

Then check Contrast TeamServer for findings (usually within 1-5 minutes).

---

## Troubleshooting

**Agent not starting?**
- Check CloudWatch logs: `aws logs tail /aws/lambda/$FUNCTION_NAME --follow`
- Look for "Contrast agent" or "PolicyServer" in output
- If missing, verify `CONTRAST_API_KEY` and `CONTRAST_API_URL` are correct

**Findings not appearing?**
- Wait 1-5 minutes after sending test traffic
- Verify function is actually running: Check invocation count in Lambda console
- Check if agent is initialized in logs

**Cold start too slow?**
- Agent + Lambda init is ~7-10 seconds on cold start
- Warm invokes are <500ms
- This is normal and documented

---

## Done

Your Lambda function now has Contrast IAST agent installed. Monitor TeamServer for findings.

To update credentials later:
```bash
aws lambda update-function-configuration \
  --function-name $FUNCTION_NAME \
  --environment Variables='{...new vars...}' \
  --region $REGION \
  --profile YOUR_PROFILE
```

---

## Dynatrace + Contrast Coexistence

If your Lambda already has Dynatrace running, you need to chain both wrapper scripts since Lambda only supports one `AWS_LAMBDA_EXEC_WRAPPER` value.

**Step 1: Identify Dynatrace wrapper location**

Ask your DevOps team or check Lambda configuration:
```bash
aws lambda get-function-configuration --function-name $FUNCTION_NAME --query 'Environment.Variables.AWS_LAMBDA_EXEC_WRAPPER'
```

Example output: `/opt/dynatrace/wrapper.sh` or `/opt/dtrace-wrapper.sh`

**Step 2: Create chaining wrapper**

Create a new wrapper that calls both (Contrast first, Dynatrace second):

```bash
cat > chained-wrapper.sh << 'CHAIN'
#!/bin/bash
set -euo pipefail

# Contrast agent setup
export JAVA_TOOL_OPTIONS="-javaagent:/opt/contrast-agent.jar"

# Call Dynatrace wrapper (adjust path if different)
if [ -f /opt/dynatrace/wrapper.sh ]; then
    exec /opt/dynatrace/wrapper.sh "$@"
elif [ -f /opt/dtrace-wrapper.sh ]; then
    exec /opt/dtrace-wrapper.sh "$@"
else
    # No Dynatrace found, proceed normally
    exec "$@"
fi
CHAIN

chmod +x chained-wrapper.sh
```

**Step 3: Create layer with chained wrapper**

```bash
mkdir -p chained-layer/opt
cp chained-wrapper.sh chained-layer/opt/
cd chained-layer
zip -r ../chained-wrapper-layer.zip .
cd ..

aws lambda publish-layer-version \
  --layer-name chained-wrapper \
  --zip-file fileb://chained-wrapper-layer.zip \
  --region $REGION \
  --profile YOUR_PROFILE
```

**Step 4: Update Lambda with chained wrapper**

```bash
CHAINED_LAYER_ARN="arn:aws:lambda:us-east-1:123456789:layer:chained-wrapper:1"

aws lambda update-function-configuration \
  --function-name $FUNCTION_NAME \
  --layers \
    "arn:aws:lambda:us-east-1:123456789:layer:contrast-agent-layer:1" \
    "arn:aws:lambda:us-east-1:123456789:layer:dynatrace-layer:N" \
    $CHAINED_LAYER_ARN \
  --environment Variables='{
    AWS_LAMBDA_EXEC_WRAPPER=/opt/chained-wrapper.sh,
    CONTRAST_APP_NAME=your-app-name,
    CONTRAST_APP_VERSION=1.0.0,
    CONTRAST_API_KEY=YOUR_API_KEY,
    CONTRAST_API_USER=YOUR_USER,
    CONTRAST_SERVICE_KEY=YOUR_SERVICE_KEY,
    CONTRAST_API_URL=https://teamserver-staging-agents.contsec.com/Contrast,
    CONTRAST_SERVER_ENVIRONMENT=development
  }' \
  --region $REGION \
  --profile YOUR_PROFILE
```

**Key points:**
- Order matters: Contrast loads first, then Dynatrace
- Both agents will initialize on first invoke (adds ~3-5 seconds cold start)
- Warm invokes remain <500ms
- Both agents report independently to their respective servers

**Troubleshooting:**
- Check logs for both "Contrast agent" and Dynatrace initialization messages
- If only one agent appears, verify layer order and wrapper paths
- Test with: `aws lambda invoke --function-name $FUNCTION_NAME response.json`

---

Questions? Contact your Contrast account manager.
