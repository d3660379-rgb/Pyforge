# Web server on localhost:3000, standard library only
from functools import partial
from http.server import SimpleHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path

PORT = 3000
handler = partial(SimpleHTTPRequestHandler, directory=str(Path(__file__).parent / "."))
# 127.0.0.1 = this phone only. "0.0.0.0" exposes the server (and this folder) to your Wi-Fi.
server = ThreadingHTTPServer(("127.0.0.1", PORT), handler)
print(f"Serving on http://localhost:{PORT}")
try:
    server.serve_forever()
except KeyboardInterrupt:
    pass
finally:
    server.server_close()
    print("Server stopped")
