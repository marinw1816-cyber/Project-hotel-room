#!/bin/sh
# Integration test for hotel-app (Assignment 5, step 3)
# Runs in a curl container inside the Compose network of the test stack,
# so the app is reached by its service name "hotel-app".
# The 9 calls of test-compose.ps1 from Assignment 4, now with the admin login (HTTP Basic),
# plus two checks of the roles: no login -> 401, receptionist -> 403.
BASE="http://hotel-app:8080"
API="$BASE/api/rooms"
# Start accounts of the test stack; the values come from ci.env (random passwords, made by Jenkins)
ADMIN="$APP_ADMIN_USERNAME:$APP_ADMIN_PASSWORD"
RECEPTION="$APP_RECEPTION_USERNAME:$APP_RECEPTION_PASSWORD"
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

check "GET rooms without login"   401 "$API"
check "GET rooms as receptionist" 403 -u "$RECEPTION" "$API"
check "POST room 201"             201 -u "$ADMIN" -X POST -H "$JSON" --data '{"roomNumber": 201, "capacity": 2, "pricePerNight": 70.00}' "$API"
check "POST room 201 again"       409 -u "$ADMIN" -X POST -H "$JSON" --data '{"roomNumber": 201, "capacity": 2, "pricePerNight": 70.00}' "$API"
check "POST capacity 0"           400 -u "$ADMIN" -X POST -H "$JSON" --data '{"roomNumber": 202, "capacity": 0, "pricePerNight": 70.00}' "$API"
check "PUT room 201"              200 -u "$ADMIN" -X PUT  -H "$JSON" --data '{"roomNumber": 201, "capacity": 4, "pricePerNight": 120.00}' "$API/201"
check "GET all rooms"             200 -u "$ADMIN" "$API"
check "GET room 201"              200 -u "$ADMIN" "$API/201"
check "GET room 999"              404 -u "$ADMIN" "$API/999"
check "DELETE room 201"           204 -u "$ADMIN" -X DELETE "$API/201"
check "GET room 201 after DELETE" 404 -u "$ADMIN" "$API/201"

echo ""
if [ "$failed" -eq 0 ]; then
    echo "All tests passed"
else
    echo "$failed test(s) failed"
    exit 1
fi
