#!/bin/bash
# Contrast Lambda Wrapper Script
# This script is executed before the Lambda handler
# It injects the Contrast agent into the JVM and configures it

set -euo pipefail

# Set default values for Contrast configuration
export CONTRAST_APP_NAME="${CONTRAST_APP_NAME:-demo-iast-app}"
export CONTRAST_APP_VERSION="${CONTRAST_APP_VERSION:-1.0.0}"
export CONTRAST_SERVER_ENVIRONMENT="${CONTRAST_SERVER_ENVIRONMENT:-development}"
export CONTRAST_AGENT_LOGGER_LEVEL="${CONTRAST_AGENT_LOGGER_LEVEL:-INFO}"

# Add Contrast agent to JVM options with configuration via system properties
# Note: The agent JAR is located at /opt/contrast-agent.jar when deployed via Lambda Layer
if [ -f /opt/contrast-agent.jar ]; then
    # Use AWS Lambda environment variables to set server name
    # AWS_LAMBDA_FUNCTION_NAME is automatically set by Lambda runtime
    SERVER_NAME="lambda-${AWS_REGION:-us-east-1}-${AWS_LAMBDA_FUNCTION_NAME:-demo-iast-app}"
    
    # Use /tmp for Contrast workspace and Java temp (only writable dir in Lambda)
    CONTRAST_PROPS="-Dcontrast.api.token=ewogICJhcGlfa2V5IiA6ICIzbjNaNU5PZ3pLeVlKVGpqbUFJUTA0eW03VW9OeHVMNiIsCiAgInNlcnZpY2Vfa2V5IiA6ICJBUzRaRUtRU1BJR041QTJDIiwKICAidXJsIiA6ICJodHRwczovL3RlYW1zZXJ2ZXItc3RhZ2luZy1hZ2VudHMuY29udHNlYy5jb20vQ29udHJhc3QiLAogICJ1c2VyX25hbWUiIDogImFnZW50X2ViNDViNjUxLWFiNWYtNGJiYi05Y2MwLTk2MWIzYzZkODE5Y19hd3MtbGFtYmRhIgp9 -Dcontrast.agent.java.standalone_app_name=demo-iast-standalone -Dcontrast.application.version=1.0.0 -Dcontrast.server.name=${SERVER_NAME} -Dcontrast.server.environment=development -Dcontrast.agent.logger.level=INFO -Dcontrast.agent.logger.stdout=true -Dcontrast.dir=/tmp/contrast -Djava.io.tmpdir=/tmp"
    export JAVA_TOOL_OPTIONS="${JAVA_TOOL_OPTIONS:-} -javaagent:/opt/contrast-agent.jar ${CONTRAST_PROPS}"
    echo "Contrast agent enabled: /opt/contrast-agent.jar with server name: ${SERVER_NAME}"
else
    echo "WARNING: Contrast agent JAR not found at /opt/contrast-agent.jar"
fi

# Execute the Lambda handler with the modified JVM options
exec "$@"
