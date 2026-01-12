#!/bin/bash

# Quick test to populate the dashboard
API_KEY="test-key-123"
BASE_URL="http://localhost:8080"

echo " Generating test data for dashboard..."
echo ""

# Request 1
echo " Request 1/5 - Cache MISS expected..."
curl -s -H "Authorization: Bearer ${API_KEY}" \
  -H "Content-Type: application/json" \
  -d '{
    "model": "gemini-1.5-flash",
    "messages": [{"role": "user", "content": "What is 2+2?"}]
  }' \
  "${BASE_URL}/v1/chat/completions" > /dev/null
echo " Done"

sleep 1

# Request 2 - Same (Redis hit)
echo " Request 2/5 - Redis cache HIT expected..."
curl -s -H "Authorization: Bearer ${API_KEY}" \
  -H "Content-Type: application/json" \
  -d '{
    "model": "gemini-1.5-flash",
    "messages": [{"role": "user", "content": "What is 2+2?"}]
  }' \
  "${BASE_URL}/v1/chat/completions" > /dev/null
echo " Done"

sleep 1

# Request 3 - Different
echo " Request 3/5 - New request (cache MISS)..."
curl -s -H "Authorization: Bearer ${API_KEY}" \
  -H "Content-Type: application/json" \
  -d '{
    "model": "gemini-1.5-flash",
    "messages": [{"role": "user", "content": "Explain Python in one sentence."}]
  }' \
  "${BASE_URL}/v1/chat/completions" > /dev/null
echo " Done"

sleep 1

# Request 4 - Similar (Semantic hit)
echo " Request 4/5 - Semantic cache HIT expected..."
curl -s -H "Authorization: Bearer ${API_KEY}" \
  -H "Content-Type: application/json" \
  -d '{
    "model": "gemini-1.5-flash",
    "messages": [{"role": "user", "content": "What is two plus two?"}]
  }' \
  "${BASE_URL}/v1/chat/completions" > /dev/null
echo " Done"

sleep 1

# Request 5 - Different model
echo " Request 5/5 - Different model..."
curl -s -H "Authorization: Bearer ${API_KEY}" \
  -H "Content-Type: application/json" \
  -d '{
    "model": "gemini-1.5-pro",
    "messages": [{"role": "user", "content": "Hello!"}]
  }' \
  "${BASE_URL}/v1/chat/completions" > /dev/null
echo " Done"

echo ""
echo " Test data generated!"
echo ""
echo " Dashboard should now show:"
echo "  - 5 total requests"
echo "  - ~40-60% cache hit rate"
echo "  - Some cost (probably < $0.001)"
echo "  - 2 different models"
echo ""
echo " Refresh your browser at: ${BASE_URL}"
echo "   (or wait 30 seconds for auto-refresh)"
echo ""
