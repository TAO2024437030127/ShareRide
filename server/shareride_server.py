import json
import os
import re
import socket
import sys
import threading
import time
import uuid
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.parse import urlparse, parse_qs

BASE_DIR = os.path.dirname(os.path.abspath(__file__))
DATA_FILE = os.path.join(BASE_DIR, "rides.json")
LOCK = threading.Lock()

EMPTY_STORE = {"tables": {}}


def load_store():
    if not os.path.exists(DATA_FILE):
        return json.loads(json.dumps(EMPTY_STORE))
    try:
        with open(DATA_FILE, "r", encoding="utf-8") as handle:
            data = json.load(handle)
    except Exception:
        return json.loads(json.dumps(EMPTY_STORE))
    if not isinstance(data, dict) or "tables" not in data:
        return json.loads(json.dumps(EMPTY_STORE))
    return data


def save_store(data):
    with open(DATA_FILE, "w", encoding="utf-8") as handle:
        json.dump(data, handle, ensure_ascii=False, indent=2)


def now_text():
    return time.strftime("%Y-%m-%d %H:%M:%S", time.localtime())


def table_of(data, name):
    tables = data.setdefault("tables", {})
    if name not in tables:
        tables[name] = []
    return tables[name]


def find_object(data, name, object_id):
    for item in table_of(data, name):
        if item.get("objectId") == object_id:
            return item
    return None


def sort_objects(items, order):
    if not order:
        return items
    field = order[1:] if order.startswith("-") else order
    reverse = order.startswith("-")
    try:
        return sorted(items, key=lambda item: str(item.get(field, "")), reverse=reverse)
    except Exception:
        return items


class Handler(BaseHTTPRequestHandler):
    server_version = "ShareRideCloud/2.0"

    def log_message(self, fmt, *args):
        sys.stdout.write("%s %s\n" % (self.address_string(), fmt % args))
        sys.stdout.flush()

    def send_json(self, code, payload):
        body = json.dumps(payload, ensure_ascii=False).encode("utf-8")
        self.send_response(code)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(body)))
        self.send_header("Cache-Control", "no-store")
        self.end_headers()
        self.wfile.write(body)

    def read_body(self):
        try:
            length = int(self.headers.get("Content-Length") or 0)
        except Exception:
            length = 0
        if length <= 0:
            return {}
        raw = self.rfile.read(length)
        try:
            value = json.loads(raw.decode("utf-8"))
        except Exception:
            return {}
        return value if isinstance(value, dict) else {}

    def do_GET(self):
        parsed = urlparse(self.path)
        path = parsed.path
        query = parse_qs(parsed.query)
        if path == "/1/timestamp":
            self.send_json(200, {"timestamp": int(time.time() * 1000)})
            return
        if path == "/":
            body = (
                "<html><head><meta charset='utf-8'><title>ShareRide cloud</title></head>"
                "<body style='font-family:sans-serif;padding:24px'>"
                "<h2>ShareRide local cloud is running</h2>"
                "<p>GET /1/timestamp</p>"
                "<p>GET /1/classes/ShareRideRide</p>"
                "</body></html>"
            ).encode("utf-8")
            self.send_response(200)
            self.send_header("Content-Type", "text/html; charset=utf-8")
            self.send_header("Content-Length", str(len(body)))
            self.end_headers()
            self.wfile.write(body)
            return
        match = re.match(r"^/1/classes/([A-Za-z0-9_]+)(?:/([A-Za-z0-9]+))?$", path)
        if match:
            name = match.group(1)
            object_id = match.group(2)
            with LOCK:
                data = load_store()
                if object_id:
                    item = find_object(data, name, object_id)
                    if item is None:
                        self.send_json(404, {"code": 101, "error": "object not found"})
                        return
                    self.send_json(200, item)
                    return
                items = list(table_of(data, name))
            order = query.get("order", [""])[0]
            items = sort_objects(items, order)
            try:
                limit = int(query.get("limit", ["100"])[0])
            except Exception:
                limit = 100
            self.send_json(200, {"results": items[:max(1, limit)]})
            return
        self.send_json(404, {"code": 404, "error": "unknown path"})

    def do_POST(self):
        parsed = urlparse(self.path)
        path = parsed.path
        body = self.read_body()
        match = re.match(r"^/1/classes/([A-Za-z0-9_]+)$", path)
        if not match:
            self.send_json(404, {"code": 404, "error": "unknown path"})
            return
        name = match.group(1)
        with LOCK:
            data = load_store()
            item = dict(body)
            item["objectId"] = uuid.uuid4().hex[:10]
            item["createdAt"] = now_text()
            item["updatedAt"] = item["createdAt"]
            table_of(data, name).append(item)
            save_store(data)
        self.send_json(201, {"objectId": item["objectId"], "createdAt": item["createdAt"]})

    def do_PUT(self):
        parsed = urlparse(self.path)
        path = parsed.path
        body = self.read_body()
        match = re.match(r"^/1/classes/([A-Za-z0-9_]+)/([A-Za-z0-9]+)$", path)
        if not match:
            self.send_json(404, {"code": 404, "error": "unknown path"})
            return
        name = match.group(1)
        object_id = match.group(2)
        with LOCK:
            data = load_store()
            item = find_object(data, name, object_id)
            if item is None:
                self.send_json(404, {"code": 101, "error": "object not found"})
                return
            for key, value in body.items():
                if key in ("objectId", "createdAt"):
                    continue
                item[key] = value
            item["updatedAt"] = now_text()
            save_store(data)
        self.send_json(200, {"updatedAt": item["updatedAt"]})

    def do_DELETE(self):
        parsed = urlparse(self.path)
        match = re.match(r"^/1/classes/([A-Za-z0-9_]+)/([A-Za-z0-9]+)$", parsed.path)
        if not match:
            self.send_json(404, {"code": 404, "error": "unknown path"})
            return
        name = match.group(1)
        object_id = match.group(2)
        with LOCK:
            data = load_store()
            items = table_of(data, name)
            kept = [item for item in items if item.get("objectId") != object_id]
            if len(kept) == len(items):
                self.send_json(404, {"code": 101, "error": "object not found"})
                return
            data["tables"][name] = kept
            save_store(data)
        self.send_json(200, {})


def lan_addresses():
    found = []
    probe = None
    try:
        probe = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
        probe.settimeout(0.3)
        probe.connect(("8.8.8.8", 80))
        found.append(probe.getsockname()[0])
    except Exception:
        pass
    finally:
        if probe is not None:
            probe.close()
    try:
        for item in socket.gethostbyname_ex(socket.gethostname())[2]:
            if not item.startswith("127.") and item not in found:
                found.append(item)
    except Exception:
        pass
    return [item for item in found if not item.startswith("127.")]


def write_address_file(port, addresses):
    lines = ["Use this address as API domain on real phones (same Wi-Fi):"]
    if addresses:
        lines.append("http://%s:%d" % (addresses[0], port))
        if len(addresses) > 1:
            lines.append("")
            lines.append("Other network adapters on this PC:")
            for item in addresses[1:]:
                lines.append("http://%s:%d" % (item, port))
    else:
        lines.append("http://<your-pc-lan-ip>:%d" % port)
    lines.append("")
    lines.append("Emulator address: http://10.0.2.2:%d" % port)
    try:
        with open(os.path.join(BASE_DIR, "address.txt"), "w", encoding="utf-8") as handle:
            handle.write("\n".join(lines) + "\n")
    except Exception:
        pass


def main():
    port = 8080
    if len(sys.argv) > 1:
        try:
            port = int(sys.argv[1])
        except Exception:
            port = 8080
    server = ThreadingHTTPServer(("0.0.0.0", port), Handler)
    addresses = lan_addresses()
    write_address_file(port, addresses)
    print("ShareRide local cloud")
    print("  listening on 0.0.0.0:%d" % port)
    print("  data file: %s" % DATA_FILE)
    print("  emulator API domain: http://10.0.2.2:%d" % port)
    if addresses:
        for item in addresses:
            print("  phone API domain   : http://%s:%d" % (item, port))
    else:
        print("  phone API domain   : http://<your-pc-lan-ip>:%d" % port)
    print("  press Ctrl+C to stop")
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        pass
    finally:
        server.server_close()


if __name__ == "__main__":
    main()
