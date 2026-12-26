"""End-to-end gateway check. Needs `docker compose up`, plus ADMIN_EMAIL and ADMIN_PASSWORD."""
import json, os, secrets, sys, urllib.request, urllib.error

BASE = os.environ.get("APIHUB_URL", "http://localhost:8080")

def call(method, path, body=None, token=None, key=None, expect=(200, 201, 204)):
    headers = {"Content-Type": "application/json"}
    if token: headers["Authorization"] = "Bearer " + token
    if key: headers["X-API-Key"] = key
    request = urllib.request.Request(BASE + path, json.dumps(body).encode() if body else None, headers, method=method)
    try:
        with urllib.request.urlopen(request, timeout=20) as r: status, raw = r.status, r.read()
    except urllib.error.HTTPError as e: status, raw = e.code, e.read()
    if status not in expect: sys.exit(f"FAIL {method} {path}: {status} {raw[:300]!r}")
    print("PASS", method, path, status)
    return json.loads(raw) if raw else None

def login(email, password):
    return call("POST", "/api/v1/auth/login", {"email": email, "password": password})["accessToken"]

def account(role):
    email, password = f"{role.lower()}-{secrets.token_hex(4)}@example.com", secrets.token_urlsafe(16)
    call("POST", "/api/v1/auth/register", {"name": role, "email": email, "password": password, "role": role})
    token = login(email, password)
    org = call("POST", "/api/v1/organizations", {"name": role + " org"}, token)["id"]
    return token, org

provider, provider_org = account("PROVIDER")
consumer, consumer_org = account("CONSUMER")
admin = login(os.environ["ADMIN_EMAIL"], os.environ["ADMIN_PASSWORD"])
slug = "weather-" + secrets.token_hex(3)
category = next(c["id"] for c in call("GET", "/api/v1/marketplace/categories") if c["name"] == "Weather")
api = call("POST", "/api/v1/apis", {"organizationId": provider_org, "categoryId": category, "slug": slug,
    "name": "Weather", "description": "Demo"}, provider)["id"]
version = call("POST", f"/api/v1/apis/{api}/versions", {"version": "v1", "baseUrl": "http://demo-api:9000"}, provider)["id"]
call("POST", f"/api/v1/apis/{api}/versions/{version}/endpoints", {"method": "GET", "path": "/weather/current"}, provider)
call("POST", f"/api/v1/apis/{api}/plans", {"name": "Tiny", "priceCents": 0, "monthlyQuota": 3, "ratePerMinute": 100}, provider)
call("POST", f"/api/v1/apis/{api}/publish", token=provider)
call("PATCH", f"/api/v1/admin/apis/{api}/approval", {"approve": True}, admin)
plan = call("GET", f"/api/v1/marketplace/apis/{api}/plans")[0]["id"]
call("POST", f"/api/v1/apis/{api}/subscribe", {"organizationId": consumer_org, "planId": plan}, consumer)
subscription = call("GET", "/api/v1/subscriptions", token=consumer)[0]["id"]
key = call("POST", "/api/v1/api-keys", {"subscriptionId": subscription}, consumer)["key"]

url = f"/gateway/{slug}/v1/weather/current?city=Ahmedabad"
call("GET", url, expect=(401,))
call("GET", url, key="ah_live_wrong", expect=(401,))
assert call("GET", url, key=key)["source"] == "APIHub Demo Weather API"
call("GET", url, key=key)
call("GET", url, key=key)
call("GET", url, key=key, expect=(429,))
key_id = call("GET", "/api/v1/api-keys", token=consumer)[0]["id"]
call("POST", f"/api/v1/api-keys/{key_id}/revoke", token=consumer)
call("GET", url, key=key, expect=(401,))
print("END TO END PASSED")
