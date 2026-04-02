package com.example.consumer;

import au.com.dius.pact.consumer.dsl.PactDslJsonBody;
import au.com.dius.pact.consumer.dsl.PactDslWithProvider;
import au.com.dius.pact.consumer.junit5.PactConsumerTestExt;
import au.com.dius.pact.consumer.junit5.PactTestFor;
import au.com.dius.pact.core.model.RequestResponsePact;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import io.restassured.RestAssured;
import io.restassured.response.Response;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.*;

@ExtendWith(PactConsumerTestExt.class)
public class PaymentConsumerPactTest {

  @au.com.dius.pact.consumer.junit5.Pact(consumer = "billing-client", provider = "billing-api")
  public RequestResponsePact processPaymentPact(PactDslWithProvider builder) {
    PactDslJsonBody request = new PactDslJsonBody()
      .stringType("invoice_id", "inv_0001")
      .numberType("amount", 150.00)
      .stringType("currency", "USD")
      .stringType("payment_method", "credit_card");

    PactDslJsonBody response = new PactDslJsonBody()
      .stringType("id", "pay_0002")
      .stringType("invoice_id", "inv_0001")
      .numberType("amount", 150.00)
      .stringType("currency", "USD")
      .stringType("status", "completed")
      .stringType("transaction_id", "txn_def456");

    return builder
      .given("invoice ready for payment")
      .uponReceiving("a request to process a payment")
        .path("/payments")
        .method("POST")
        .headers("Content-Type", "application/json")
        .body(request)
      .willRespondWith()
        .status(201)
        .headers("Content-Type", "application/json")
        .body(response)
      .toPact();
  }

  @Test
  @PactTestFor(pactMethod = "processPaymentPact")
  void testProcessPayment(MockServer mockServer) {
    String url = mockServer.getUrl() + "/payments";
    Response resp = RestAssured.given()
      .header("Authorization", "Bearer test-token")
      .contentType("application/json")
      .body("{\"invoice_id\":\"inv_0001\",\"amount\":150.00,\"currency\":\"USD\",\"payment_method\":\"credit_card\"}")
      .when().post(url)
      .then().statusCode(201).extract().response();

    assertThat(resp.jsonPath().getString("id"), startsWith("pay_"));
    assertThat(resp.jsonPath().getString("status"), is("completed"));
  }
}