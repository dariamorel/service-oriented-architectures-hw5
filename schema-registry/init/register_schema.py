import json
import sys
import time
from pathlib import Path
from urllib.error import HTTPError, URLError
from urllib.request import Request, urlopen

registry_url = "http://schema-registry:8081"
subject = "movie-events-value"
schema = Path("/schemas/movie_event.avsc").read_text()

for _ in range(60):
    try:
        urlopen(f"{registry_url}/subjects", timeout=2).read()
        break
    except URLError:
        time.sleep(2)
else:
    sys.exit("Schema Registry is not available")

payload = json.dumps({"schemaType": "AVRO", "schema": schema}).encode()
request = Request(
    f"{registry_url}/subjects/{subject}/versions",
    data=payload,
    headers={"Content-Type": "application/vnd.schemaregistry.v1+json"},
    method="POST",
)

try:
    urlopen(request, timeout=10).read()
except HTTPError as error:
    body = error.read().decode()
    if error.code != 409:
        sys.exit(body)

latest = urlopen(f"{registry_url}/subjects/{subject}/versions/latest", timeout=10).read()
version = json.loads(latest.decode())["version"]
print(f"registered {subject} version {version}")
