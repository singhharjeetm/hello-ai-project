#!/usr/bin/env bash
# Start a Prism mock server in Docker that serves /workspaces/hello-ai-project/openapi.yaml
set -euo pipefail

SPEC_HOST_PATH="$(pwd)/openapi.yaml"
if [ ! -f "$SPEC_HOST_PATH" ]; then
  echo "Spec not found at $SPEC_HOST_PATH"
  exit 1
fi

PORT="${PORT:-4010}"
IMAGE="stoplight/prism:4"

echo "Pulling Prism image ($IMAGE) (may take a minute)..."
docker pull "$IMAGE" >/dev/null

echo "Starting Prism mock server on http://0.0.0.0:${PORT} using spec: $SPEC_HOST_PATH"
docker run --rm -it \
  -p "${PORT}:4010" \
  -v "${SPEC_HOST_PATH}:/tmp/openapi.yaml:ro" \
  "$IMAGE" mock /tmp/openapi.yaml -h 0.0.0.0 -p 4010

# GET /invoices (should return the sample page defined in openapi.yaml)
curl -sS -H "Accept: application/json" "http://localhost:4010/invoices?limit=20&offset=0" | jq .

# POST /invoices using the sample create-invoice request from openapi.yaml
curl -sS -X POST "http://localhost:4010/invoices" \
  -H "Content-Type: application/json" \
  -d '{
    "customer_id":"cust_1234",
    "amount":150.00,
    "currency":"USD",
    "description":"Consulting services - February",
    "due_date":"2026-04-30",
    "line_items":[{"description":"Hourly work","quantity":10,"unit_price":15.0}]
  }' | jq .