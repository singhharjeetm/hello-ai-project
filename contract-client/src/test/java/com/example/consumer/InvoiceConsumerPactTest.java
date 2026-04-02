package com.example.consumer;

import au.com.dius.pact.consumer.dsl.PactDslJsonArray;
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
public class InvoiceConsumerPactTest {

  @au.com.dius.pact.consumer.junit5.Pact(consumer = "billing-client", provider = "billing-api")
  public RequestResponsePact invoiceListPact(PactDslWithProvider builder) {
    PactDslJsonBody invoice = new PactDslJsonBody()
      .stringType("id", "inv_0001")
      .stringType("customer_id", "cust_1234")
      .numberType("amount", 150.00)
      .stringType("currency", "USD")
      .stringType("status", "sent")
      .stringType("description", "Consulting services - February")
      .stringType("due_date", "2026-04-30")
      .stringType("created_at", "2026-03-01T10:00:00Z")
      .stringType("updated_at", "2026-03-02T12:00:00Z");

    PactDslJsonArray invoices = new PactDslJsonArray();
    invoices.object(invoice);

    PactDslJsonBody body = new PactDslJsonBody()
      .array("invoices").object()
        .stringType("id", "inv_0001")
        .stringType("customer_id", "cust_1234")
        .numberType("amount", 150.00)
        .stringType("currency", "USD")
        .stringType("status", "sent")
      .closeObject().closeArray()
      .integerType("total", 1)
      .integerType("limit", 20)
      .integerType("offset", 0);

    return builder
      .given("invoices exist")
      .uponReceiving("a request to list invoices")
        .path("/invoices")
        .method("GET")
        .query("limit=20&offset=0")
      .willRespondWith()
        .status(200)
        .body(body)
      .toPact();
  }

  @Test
  @PactTestFor(pactMethod = "invoiceListPact")
  void testListInvoices(MockServer mockServer) {
    String url = mockServer.getUrl() + "/invoices?limit=20&offset=0";
    Response resp = RestAssured.given()
      .header("Authorization", "Bearer test-token")
      .when().get(url)
      .then().statusCode(200).extract().response();

    assertThat(resp.jsonPath().getList("invoices"), is(not(empty())));
    assertThat(resp.jsonPath().getInt("total"), is(1));
  }

  @au.com.dius.pact.consumer.junit5.Pact(consumer = "billing-client", provider = "billing-api")
  public RequestResponsePact createInvoicePact(PactDslWithProvider builder) {
    PactDslJsonBody request = new PactDslJsonBody()
      .stringType("customer_id", "cust_1234")
      .numberType("amount", 150.00)
      .stringType("currency", "USD")
      .stringType("description", "Consulting services - February");

    PactDslJsonBody response = new PactDslJsonBody()
      .stringType("id", "inv_0002")
      .stringType("customer_id", "cust_1234")
      .numberType("amount", 150.00)
      .stringType("currency", "USD")
      .stringType("status", "draft");

    return builder
      .given("can create invoice")
      .uponReceiving("a request to create an invoice")
        .path("/invoices")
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
  @PactTestFor(pactMethod = "createInvoicePact")
  void testCreateInvoice(MockServer mockServer) {
    String url = mockServer.getUrl() + "/invoices";
    Response resp = RestAssured.given()
      .header("Authorization", "Bearer test-token")
      .contentType("application/json")
      .body("{\"customer_id\":\"cust_1234\",\"amount\":150.00,\"currency\":\"USD\",\"description\":\"Consulting services - February\"}")
      .when().post(url)
      .then().statusCode(201).extract().response();

    assertThat(resp.jsonPath().getString("id"), startsWith("inv_"));
    assertThat(resp.jsonPath().getString("status"), is("draft"));
  }
}