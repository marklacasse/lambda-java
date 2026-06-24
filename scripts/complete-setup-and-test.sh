#!/bin/bash
# Complete Contrast IAST Lambda POC Setup & Test Script
# For Java 21 plain RequestHandler Lambda + Jetty embedded HTTP server
# Usage: ./complete-setup-and-test.sh <aws-profile> <function-name> <region>

set -e

# ============================================================================
# CONFIGURATION
# ============================================================================

AWS_PROFILE="${1:-771960604435_OktaSandboxEngineer}"
FUNCTION_NAME="${2:-demo-iast-app}"
REGION="${3:-us-east-1}"
PROJECT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

# Contrast credentials (from env or hardcoded for demo)
CONTRAST_API_KEY="${CONTRAST_API_KEY:-3n3Z5NOgzKyYJTjjmAIQ04ym7UoNxuL6}"
CONTRAST_SERVICE_KEY="${CONTRAST_SERVICE_KEY:-AS4ZEKQSPIGN5A2C}"
CONTRAST_API_USER="${CONTRAST_API_USER:-agent_eb45b651-ab5f-4bbb-9cc0-961b3c6d819c_aws-lambda}"
CONTRAST_API_URL="${CONTRAST_API_URL:-https://teamserver-staging-agents.contsec.com/Contrast}"
CONTRAST_APP_NAME="${CONTRAST_APP_NAME:-demo-iast-app}"

# Create base64-encoded token JSON for Contrast
TOKEN_JSON=$(cat <<EOF
{
  "api_key" : "$CONTRAST_API_KEY",
  "service_key" : "$CONTRAST_SERVICE_KEY",
  "url" : "$CONTRAST_API_URL",
  "user_name" : "$CONTRAST_API_USER"
}
EOF
)
CONTRAST_API_TOKEN=$(echo -n "$TOKEN_JSON" | base64)

echo "=========================================="
echo "Contrast IAST Lambda POC - Complete Setup"
echo "=========================================="
echo "AWS Profile:       $AWS_PROFILE"
echo "Function Name:     $FUNCTION_NAME"
echo "Region:            $REGION"
echo "App Name:          $CONTRAST_APP_NAME"
echo "Project Dir:       $PROJECT_DIR"
echo ""

# ============================================================================
# STEP 1: Build JAR
# ============================================================================

echo "[1/6] Building application JAR..."
cd "$PROJECT_DIR"
mvn clean package -q -DskipTests 2>/dev/null
JAR_FILE="$PROJECT_DIR/target/lambda-iast-demo.jar"
if [ ! -f "$JAR_FILE" ]; then
    echo "❌ JAR build failed"
    exit 1
fi
JAR_SIZE=$(ls -lh "$JAR_FILE" | awk '{print $5}')
echo "✓ JAR built ($JAR_SIZE)"

# ============================================================================
# STEP 2: Create agent layer (if not exists)
# ============================================================================

echo "[2/6] Preparing Contrast agent layer..."
AGENT_JAR="/tmp/contrast-agent.jar"
AGENT_LAYER_DIR="/tmp/contrast-agent-layer"

if [ ! -f "$AGENT_JAR" ]; then
    echo "❌ Contrast agent not found at $AGENT_JAR"
    echo "   Place contrast-agent-6.30.1.jar in /tmp/ and re-run"
    exit 1
fi

rm -rf "$AGENT_LAYER_DIR"
mkdir -p "$AGENT_LAYER_DIR/opt"
cp "$AGENT_JAR" "$AGENT_LAYER_DIR/opt/contrast-agent.jar"
AGENT_LAYER_ZIP="/tmp/contrast-agent-layer.zip"
cd "$AGENT_LAYER_DIR" && zip -q -r "$AGENT_LAYER_ZIP" . && cd -
echo "✓ Agent layer prepared"

# ============================================================================
# STEP 3: Publish agent layer
# ============================================================================

echo "[3/6] Publishing agent layer to Lambda..."
AGENT_LAYER_ARN=$(aws lambda publish-layer-version \
    --layer-name "$FUNCTION_NAME-contrast-agent" \
    --zip-file "fileb://$AGENT_LAYER_ZIP" \
    --region "$REGION" \
    --profile "$AWS_PROFILE" \
    --query 'LayerVersionArn' \
    --output text 2>/dev/null)
echo "✓ Agent layer published ($AGENT_LAYER_ARN)"

# ============================================================================
# STEP 4: Update Lambda code
# ============================================================================

echo "[4/6] Updating Lambda function code..."
aws lambda update-function-code \
    --function-name "$FUNCTION_NAME" \
    --zip-file "fileb://$JAR_FILE" \
    --region "$REGION" \
    --profile "$AWS_PROFILE" > /dev/null 2>&1
sleep 2
echo "✓ Function code updated"

# ============================================================================
# STEP 5: Update Lambda configuration
# ============================================================================

echo "[5/6] Configuring Lambda with Contrast agent..."
aws lambda update-function-configuration \
    --function-name "$FUNCTION_NAME" \
    --runtime java21 \
    --layers "$AGENT_LAYER_ARN" \
    --environment "Variables={JAVA_TOOL_OPTIONS=-javaagent:/opt/contrast-agent.jar -Dcontrast.api.token=$CONTRAST_API_TOKEN -Dcontrast.application.name=$CONTRAST_APP_NAME -Dcontrast.application.version=1.0.0 -Dcontrast.server.environment=development -Dcontrast.agent.contrast_working_dir=/tmp/contrast -Dcontrast.agent.logger.level=INFO -Dcontrast.agent.logger.stdout=true}" \
    --region "$REGION" \
    --profile "$AWS_PROFILE" > /dev/null 2>&1
sleep 2
echo "✓ Lambda configured with Contrast agent"

# ============================================================================
# STEP 6: Run tests
# ============================================================================

echo "[6/6] Running tests..."
echo ""

TESTS_PASSED=0
TESTS_FAILED=0

test_endpoint() {
    local name="$1"
    local path="$2"
    local method="$3"
    local body="${4:-}"
    
    local payload="{\"path\":\"$path\",\"httpMethod\":\"$method\",\"headers\":{}$([ -n "$body" ] && echo ",\"body\":$body")}"
    
    local response_file="/tmp/lambda-test-$RANDOM.json"
    local start_time=$(date +%s%N)
    
    timeout 10 aws lambda invoke \
        --function-name "$FUNCTION_NAME" \
        --payload "$payload" \
        --cli-binary-format raw-in-base64-out \
        --region "$REGION" \
        --profile "$AWS_PROFILE" \
        "$response_file" > /dev/null 2>&1
    
    local end_time=$(date +%s%N)
    local duration_ms=$(( (end_time - start_time) / 1000000 ))
    
    local status=$(jq -r '.statusCode // .StatusCode' "$response_file" 2>/dev/null)
    
    if [ "$status" = "200" ]; then
        echo "  ✓ $name ($method $path) - ${duration_ms}ms"
        TESTS_PASSED=$((TESTS_PASSED + 1))
    else
        echo "  ❌ $name ($method $path) - Status: $status"
        TESTS_FAILED=$((TESTS_FAILED + 1))
    fi
    
    rm -f "$response_file"
}

test_endpoint "Health Check" "/health" "GET"
test_endpoint "List Users" "/users" "GET"
test_endpoint "Create User (XSS)" "/users" "POST" '"{\"name\":\"<script>alert(1)</script>\",\"email\":\"test@example.com\"}"'
test_endpoint "Health Again" "/health" "GET"

echo ""
echo "=========================================="
echo "Results: $TESTS_PASSED passed, $TESTS_FAILED failed"
echo "=========================================="
echo ""

if [ $TESTS_FAILED -eq 0 ]; then
    echo "✅ POC SETUP COMPLETE"
    echo ""
    echo "Next steps:"
    echo "  1. Check Contrast TeamServer dashboard for app 'demo-iast-app'"
    echo "  2. Verify HTTP routes appear in Route Coverage"
    echo "  3. Look for findings in the Assess tab"
    echo "  4. Check logs: aws logs tail /aws/lambda/$FUNCTION_NAME --follow"
    echo ""
    exit 0
else
    echo "⚠️  Some tests failed. Check logs:"
    echo "  aws logs tail /aws/lambda/$FUNCTION_NAME --follow --region $REGION --profile $AWS_PROFILE"
    echo ""
    exit 1
fi
