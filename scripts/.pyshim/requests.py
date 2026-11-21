"""极简 requests 兼容层（仅 stdlib）。

本机 pip 无法联网安装 requests，因此为内置图像处理技能提供一个最小替身：
只实现脚本用到的 post / get 与 exceptions.RequestException / Timeout。
"""
import json as _json
import urllib.error
import urllib.request


class _Exceptions:
    class RequestException(Exception):
        pass

    class Timeout(RequestException):
        pass


exceptions = _Exceptions


class Response:
    def __init__(self, status_code, content, headers=None, url=""):
        self.status_code = status_code
        self.content = content
        self.headers = headers or {}
        self.url = url

    def json(self):
        return _json.loads(self.content.decode("utf-8"))

    @property
    def text(self):
        return self.content.decode("utf-8", "replace")

    def iter_content(self, chunk_size=8192):
        for i in range(0, len(self.content), chunk_size):
            yield self.content[i:i + chunk_size]

    def close(self):
        return None

    def raise_for_status(self):
        if self.status_code >= 400:
            raise exceptions.RequestException(f"HTTP {self.status_code}")
        return None

    @property
    def ok(self):
        return self.status_code < 400

    def __enter__(self):
        return self

    def __exit__(self, *exc):
        return False


def _request(method, url, headers=None, json=None, data=None, timeout=60, stream=False):
    body = None
    hdrs = dict(headers or {})
    if json is not None:
        body = _json.dumps(json).encode("utf-8")
        hdrs.setdefault("Content-Type", "application/json")
    elif data is not None:
        body = data if isinstance(data, bytes) else str(data).encode("utf-8")
    req = urllib.request.Request(url, data=body, headers=hdrs, method=method)
    try:
        with urllib.request.urlopen(req, timeout=timeout) as resp:
            return Response(resp.status, resp.read(), dict(resp.headers), url)
    except urllib.error.HTTPError as e:
        return Response(e.code, e.read(), dict(e.headers or {}), url)
    except urllib.error.URLError as e:
        raise exceptions.RequestException(str(e))
    except TimeoutError as e:
        raise exceptions.Timeout(str(e))


def post(url, headers=None, json=None, data=None, timeout=60):
    return _request("POST", url, headers=headers, json=json, data=data, timeout=timeout)


def get(url, headers=None, timeout=60, stream=False):
    return _request("GET", url, headers=headers, timeout=timeout, stream=stream)
