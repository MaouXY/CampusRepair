"""本地假的火山方舟 endpoint，用来给 check-ai.ps1 做回归测试。

用法：python fake-ark.py overdue   # 两个接口都返回 403 AccountOverdueError
      python fake-ark.py ok        # 两个接口都返回 200，embedding 是 2560 维
"""
import json
import sys
import http.server

MODE = sys.argv[1] if len(sys.argv) > 1 else "overdue"
OVERDUE = {
    "error": {
        "code": "AccountOverdueError",
        "message": "The request failed because your account has an overdue balance.",
        "param": "",
        "type": "Forbidden",
    }
}


class Handler(http.server.BaseHTTPRequestHandler):
    def _send(self, status, obj):
        body = json.dumps(obj).encode("utf-8")
        self.send_response(status)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def do_POST(self):
        length = int(self.headers.get("Content-Length") or 0)
        self.rfile.read(length)

        if MODE == "overdue":
            self._send(403, OVERDUE)
            return

        if self.path.endswith("/embeddings"):
            self._send(200, {
                "object": "list",
                "data": [{"object": "embedding", "index": 0, "embedding": [0.01] * 2560}],
                "model": "doubao-embedding-text-240715",
                "usage": {"prompt_tokens": 7, "total_tokens": 7},
            })
        else:
            self._send(200, {
                "id": "fake",
                "object": "chat.completion",
                "choices": [{"index": 0, "message": {"role": "assistant", "content": "hi"}, "finish_reason": "stop"}],
                "usage": {"prompt_tokens": 3, "completion_tokens": 1, "total_tokens": 4},
            })

    def log_message(self, *args):
        pass


if __name__ == "__main__":
    port = 18080
    print(f"fake ark on 127.0.0.1:{port} mode={MODE}", flush=True)
    http.server.HTTPServer(("127.0.0.1", port), Handler).serve_forever()
