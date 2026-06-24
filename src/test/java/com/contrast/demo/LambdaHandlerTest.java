package com.contrast.demo;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyRequestEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyResponseEvent;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

public class LambdaHandlerTest {

    private LambdaHandler handler;
    private Context context;

    @Before
    public void setUp() {
        handler = new LambdaHandler();
        context = new MockLambdaContext();
    }

    @Test
    public void testHealthCheck() {
        APIGatewayProxyRequestEvent event = new APIGatewayProxyRequestEvent();
        event.setPath("/health");
        event.setHttpMethod("GET");

        APIGatewayProxyResponseEvent response = handler.handleRequest(event, context);

        assertEquals(200, response.getStatusCode().intValue());
        assertNotNull(response.getBody());
        assertTrue(response.getBody().contains("Lambda Application Health"));
    }

    @Test
    public void testListUsers() {
        APIGatewayProxyRequestEvent event = new APIGatewayProxyRequestEvent();
        event.setPath("/users");
        event.setHttpMethod("GET");

        APIGatewayProxyResponseEvent response = handler.handleRequest(event, context);

        assertEquals(200, response.getStatusCode().intValue());
        assertNotNull(response.getBody());
        assertTrue(response.getBody().contains("User Directory"));
    }

    @Test
    public void testNotFound() {
        APIGatewayProxyRequestEvent event = new APIGatewayProxyRequestEvent();
        event.setPath("/nonexistent");
        event.setHttpMethod("GET");

        APIGatewayProxyResponseEvent response = handler.handleRequest(event, context);

        assertEquals(404, response.getStatusCode().intValue());
        assertTrue(response.getBody().contains("404 Not Found"));
    }

    @Test
    public void testCreateUserMissingName() {
        APIGatewayProxyRequestEvent event = new APIGatewayProxyRequestEvent();
        event.setPath("/users");
        event.setHttpMethod("POST");
        event.setBody("email=test@example.com");

        APIGatewayProxyResponseEvent response = handler.handleRequest(event, context);

        assertEquals(400, response.getStatusCode().intValue());
        assertTrue(response.getBody().contains("Name is required"));
    }

    @Test
    public void testGetUser() {
        APIGatewayProxyRequestEvent event = new APIGatewayProxyRequestEvent();
        event.setPath("/users/1");
        event.setHttpMethod("GET");

        APIGatewayProxyResponseEvent response = handler.handleRequest(event, context);

        assertEquals(200, response.getStatusCode().intValue());
        assertTrue(response.getBody().contains("User Details"));
    }

    // Mock context for testing
    private static class MockLambdaContext implements Context {
        @Override
        public String getAwsRequestId() {
            return "test-request-id";
        }

        @Override
        public String getLogGroupName() {
            return "/aws/lambda/demo";
        }

        @Override
        public String getLogStreamName() {
            return "2024/01/01/[$LATEST]test";
        }

        @Override
        public String getFunctionName() {
            return "lambda-iast-demo";
        }

        @Override
        public String getFunctionVersion() {
            return "$LATEST";
        }

        @Override
        public String getInvokedFunctionArn() {
            return "arn:aws:lambda:us-east-1:123456789012:function:lambda-iast-demo";
        }

        @Override
        public int getMemoryLimitInMB() {
            return 512;
        }

        @Override
        public int getRemainingTimeInMillis() {
            return 60000;
        }

        @Override
        public com.amazonaws.services.lambda.runtime.LambdaLogger getLogger() {
            return new com.amazonaws.services.lambda.runtime.LambdaLogger() {
                @Override
                public void log(String message) {
                    System.out.println(message);
                }

                @Override
                public void log(byte[] message) {
                    System.out.println(new String(message));
                }
            };
        }

        @Override
        public com.amazonaws.services.lambda.runtime.ClientContext getClientContext() {
            return null;
        }

        @Override
        public com.amazonaws.services.lambda.runtime.CognitoIdentity getIdentity() {
            return null;
        }
    }
}
