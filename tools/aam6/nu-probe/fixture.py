"""Local-only synthetic media catalog. No external data or account."""
import json
import re
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path

clip = (Path(__file__).parents[1] / "catalog/src/main/res/raw/pattern.mp4").read_bytes()
movie = dict(id="aam6:1", type="movie", name="AAM6 Test Pattern", description="Local test clip", year=2026)
manifest = dict(id="dev.aam.local", name="AAM6 Local", version="1.0.0", types=["movie"],
                catalogs=[dict(id="test", name="Test Clips", type="movie")],
                resources=["catalog", "meta", "stream"], idPrefixes=["aam6:"])


class Handler(BaseHTTPRequestHandler):
    def do_GET(self):
        route = self.path.split("/")[1].split(".")[0]
        if route == "clip":
            match = re.fullmatch(r"bytes=(\d+)-(\d*)", self.headers.get("Range", ""))
            start = int(match[1]) if match else 0
            end = min(len(clip), int(match[2])+1) if match and match[2] else len(clip)
            if start >= end:
                return self.send_error(416)
            data = clip[start:end]
            self.send_response(206 if match else 200)
            if match:
                self.send_header("Content-Range", f"bytes {start}-{end-1}/{len(clip)}")
            self.send_header("Accept-Ranges", "bytes")
            self.send_header("Content-Type", "video/mp4")
        else:
            routes = dict(manifest=manifest, catalog={"metas": [movie]}, meta={"meta": movie},
                          stream={"streams": [dict(name="Local test", title="Pattern",
                                                   url="http://127.0.0.1:18939/clip.mp4")]})
            if route not in routes:
                return self.send_error(404)
            data = json.dumps(routes[route]).encode()
            self.send_response(200)
            self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(data)))
        self.end_headers()
        self.wfile.write(data)


server = ThreadingHTTPServer(("127.0.0.1", 18939), Handler)
print("Fixture running", flush=True)
server.serve_forever()
