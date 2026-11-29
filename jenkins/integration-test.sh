#!/bin/sh
# Integration test for hotel-app (Assignment 5, step 3)
# Runs in a curl container inside the Compose network of the test stack,
# so the app is reached by its service name "hotel-app".
# Same 9 calls as test-compose.ps1 from Assignment 4.
BASE="http://hotel-app:8080"
API="$BASE/api/rooms"
JSON="Content-Type: application/json"

# Wait until the app is ready (max. 120 s)
i=0
until curl -s "$BASE/actuator/health" | grep -q '"status":"UP"'; do
    i=$((i + 1))
    if [ "$i" -ge 60 ]; then
        echo "App not ready after 120 s"
        exit 1
    fi
    sleep 2
done
echo "Health: UP"
echo ""

failed=0
# check <label> <expected status> <curl arguments...>
check() {
    label=$1
    expected=$2
    shift 2
    code=$(curl -s -o /tmp/out.json -w "%{http_code}" "$@")
    body=$(cat /tmp/out.json 2>/dev/null)
    if [ "$code" = "$expected" ]; then
        result="OK  "
    else
        result="FAIL"
        failed=$((failed + 1))
    fi
    echo "$result $label -> $code (expected $expected) $body"
}

check "POST room 201"             201 -X POST -H "$JSON" --data '{"roomNumber": 201, "capacity": 2, "pricePerNight": 70.00}' "$API"
check "POST room 201 again"       409 -X POST -H "$JSON" --data '{"roomNumber": 201, "capacity": 2, "pricePerNight": 70.00}' "$API"
check "POST capacity 0"           400 -X POST -H "$JSON" --data '{"roomNumber": 202, "capacity": 0, "pricePerNight": 70.00}' "$API"
check "PUT room 201"              200 -X PUT  -H "$JSON" --data '{"roomNumber": 201, "capacity": 4, "pricePerNight": 120.00}' "$API/201"
check "GET all rooms"             200 "$API"
check "GET room 201"              200 "$API/201"
check "GET room 999"              404 "$API/999"
check "DELETE room 201"           204 -X DELETE "$API/201"
check "GET room 201 after DELETE" 404 "$API/201"

echo ""
if [ "$failed" -eq 0 ]; then
    echo "All tests passed"
else
    echo "$failed test(s) failed"
    exit 1
fi
