# Read a faction snapshot

This example reads your own faction's status with Python 3 and the standard library. The plugin sends updates outbound to [AtlasGateway](gateway.md). Your client talks to the gateway and needs only an approved read key.

## Before the first request

1. Ask the operator for the gateway's HTTPS hostname. The operator can use [panel setup](gateway.md#pterodactyl) without environment variables.
2. As the faction leader, [create your own key](gateway.md#approve-a-key) with `POST /v1/keys` in a trusted private client. Run `/f api read <fingerprint>` in game using the fingerprint from that response. **Never approve someone else's fingerprint.** Approval grants access to whoever holds the matching token. Keep both values private.
3. Replace `api.example.org` below with the trusted gateway hostname. Run the script in a terminal and enter the token at the hidden prompt. Keep the key on a trusted backend if you build a website.

```python
from getpass import getpass
from http.client import HTTPSConnection
import json

token = getpass("Read token: ")
connection = HTTPSConnection("api.example.org", timeout=5)
try:
    connection.request("GET", "/v1/faction",
                       headers={"Authorization": "Bearer " + token})
    response = connection.getresponse()
    if response.status != 200:
        raise SystemExit(f"Gateway returned HTTP {response.status}")
    faction = json.load(response)
    print(faction["tag"], faction["members"], faction["points"])
finally:
    connection.close()
```

The response contains the sample time in `time` (Unix milliseconds). It also includes `description`, `open`, `shield` and `raiding`. Test for optional fields before displaying checks, contributions or progression. Treat player text as untrusted when rendering it.

## Handle failures

| HTTP status | Client action |
| --- | --- |
| 400, 413, 415 | Check the [route](gateway.md#http-api), request size and JSON content type. Omit query strings. |
| 401 | Confirm the key was approved and synced. Replace an expired or revoked key. |
| 403 | Management of webhook subscriptions requires an approved hooks key. |
| 409 | Check existing subscriptions before creating another one. |
| 429 | Back off. Share a cached response between repeated views of the same faction. |
| 503 | Mark the data unavailable until a fresh snapshot arrives. Retry with a delay. |

For wall checks or other time-sensitive events, use [notifications](gateway.md#discord-and-developer-notifications) instead of a tight polling loop. Verify signatures on developer deliveries before processing the payload. Retire a test key with `DELETE /v1/key`.
