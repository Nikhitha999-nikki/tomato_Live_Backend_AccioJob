import json
import random
import urllib.request
import time

BASE = "http://localhost:18080"


def post(path, body, token=None, idempotency_key=None):
    headers = {"Content-Type": "application/json"}
    if token:
        headers["Authorization"] = "Bearer " + token
    if idempotency_key:
        headers["Idempotency-Key"] = idempotency_key
    request = urllib.request.Request(
        BASE + path,
        data=json.dumps(body).encode("utf-8"),
        headers=headers,
        method="POST",
    )
    last_error = None
    for attempt in range(5):
        try:
            with urllib.request.urlopen(request, timeout=60) as response:
                return json.loads(response.read().decode("utf-8"))
        except Exception as error:
            last_error = error
            time.sleep(2)
    raise last_error


actors = post("/api/eval/actors", {
    "riders": 100,
    "restaurants": 20,
    "customers": 200,
    "near": {"lat": 12.9716, "lng": 77.5946},
    "rider_capacity": 2,
})

for rider in actors["riders"]:
    post("/api/riders/" + rider["id"] + "/location", {
        "lat": 12.9716 + random.uniform(-0.02, 0.02),
        "lng": 77.5946 + random.uniform(-0.02, 0.02),
    }, rider["token"])

for index in range(300):
    customer = actors["customers"][index % len(actors["customers"])]
    restaurant = actors["restaurants"][index % len(actors["restaurants"])]
    post("/api/orders", {
        "restaurantId": restaurant["id"],
        "items": [{"name": "meal", "quantity": 1}],
        "total": 350,
        "restaurantLocation": {"lat": 12.9716, "lng": 77.5946},
        "deliveryLocation": {"lat": 12.9816, "lng": 77.6046},
    }, customer["token"], "sim-order-" + str(index))
