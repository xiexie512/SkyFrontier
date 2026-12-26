#!/usr/bin/env python3
"""Krita MCP 调用辅助（标准库 urllib，无第三方依赖）。

链路：本脚本 -> http://127.0.0.1:3850/mcp (adapter) -> Krita 插件 :3848。
业务工具均为异步 job：tools/call 返回 core_job_id，再用 jobs_get_status 轮询到 completed。

CLI:
  python3 krita_mcp.py status                 # 桥接健康检查
  python3 krita_mcp.py list                   # 列出当前文档
  python3 krita_mcp.py call <tool> '<json>'   # 通用调用（自动轮询 job）
"""
from __future__ import annotations

import json
import sys
import time
import urllib.request
from typing import Any, Optional

MCP_URL = "http://127.0.0.1:3850/mcp"
_HEADERS = {
    "Content-Type": "application/json",
    "Accept": "application/json, text/event-stream",
}
_initialized = False
_req_id = 0


def _post(payload: dict[str, Any]) -> dict[str, Any]:
    body = json.dumps(payload).encode("utf-8")
    req = urllib.request.Request(MCP_URL, data=body, headers=_HEADERS, method="POST")
    with urllib.request.urlopen(req, timeout=30) as resp:
        raw = resp.read().decode("utf-8")
    # 兼容 SSE 包裹（data: ...）
    if raw.lstrip().startswith(("event:", "data:")):
        for line in raw.splitlines():
            if line.startswith("data:"):
                raw = line[5:].strip()
                break
    return json.loads(raw)


def _next_id() -> int:
    global _req_id
    _req_id += 1
    return _req_id


def initialize() -> None:
    global _initialized
    if _initialized:
        return
    _post({
        "jsonrpc": "2.0",
        "id": _next_id(),
        "method": "initialize",
        "params": {
            "protocolVersion": "2025-03-26",
            "capabilities": {},
            "clientInfo": {"name": "sfbridge-mcp", "version": "1.0"},
        },
    })
    _initialized = True


def load_skill(skill_name: str = "krita-document-authoring") -> dict[str, Any]:
    return call_tool("load_skill", {"skill_name": skill_name})


def _extract(result: dict[str, Any]) -> dict[str, Any]:
    sc = result.get("structuredContent") or {}
    return sc


def wait_job(job_id: str, timeout: float = 60.0) -> dict[str, Any]:
    deadline = time.time() + timeout
    while time.time() < deadline:
        resp = _post({
            "jsonrpc": "2.0",
            "id": _next_id(),
            "method": "tools/call",
            "params": {
                "name": "jobs_get_status",
                "arguments": {"job_id": job_id, "include_result": True},
            },
        })
        sc = _extract(resp.get("result", {}))
        status = sc.get("status")
        if status in {"completed", "failed", "error", "cancelled"}:
            if status != "completed":
                raise RuntimeError(f"job {job_id} {status}: {sc.get('error')}")
            return sc.get("result") or sc
        time.sleep(0.4)
    raise TimeoutError(f"job {job_id} 轮询超时")


def call_tool(name: str, arguments: Optional[dict[str, Any]] = None) -> dict[str, Any]:
    initialize()
    resp = _post({
        "jsonrpc": "2.0",
        "id": _next_id(),
        "method": "tools/call",
        "params": {"name": name, "arguments": arguments or {}},
    })
    if "error" in resp:
        raise RuntimeError(f"RPC error: {resp['error']}")
    result = resp.get("result", {})
    sc = _extract(result)
    # 异步 job：返回 core_job_id / job_id
    job_id = sc.get("core_job_id") or sc.get("job_id")
    if job_id and sc.get("status") in {None, "pending", "running", "queued"}:
        return wait_job(job_id)
    # 同步返回：尝试从 content text 解析
    content = result.get("content") or []
    if content and isinstance(content[0], dict) and content[0].get("type") == "text":
        try:
            return json.loads(content[0]["text"])
        except (json.JSONDecodeError, KeyError):
            return {"text": content[0]["text"]}
    return sc or result


# ---- 高层封装 ----

def create_document(name: str, width: int, height: int) -> dict[str, Any]:
    return call_tool("create_document", {"name": name, "width": width, "height": height})


def create_layer(doc_id: str, name: str) -> dict[str, Any]:
    return call_tool("create_paint_layer", {"document_id": doc_id, "name": name})


def fill(doc_id: str, node_id: str, x: int, y: int, w: int, h: int,
         color: list[int]) -> dict[str, Any]:
    return call_tool("fill_rectangle", {
        "document_id": doc_id, "node_id": node_id,
        "x": x, "y": y, "width": w, "height": h, "color": color,
    })


def export(doc_id: str, path: str, overwrite: bool = True) -> dict[str, Any]:
    return call_tool("export_document", {
        "document_id": doc_id, "path": path, "overwrite": overwrite, "alpha": True,
    })


def close_document(doc_id: str, discard: bool = True) -> dict[str, Any]:
    return call_tool("close_document", {"document_id": doc_id, "discard_changes": discard})


def _main(argv: list[str]) -> None:
    if len(argv) < 2:
        print(__doc__)
        return
    cmd = argv[1]
    if cmd == "status":
        load_skill()
        print(json.dumps(call_tool("get_status", {}), ensure_ascii=False, indent=2))
    elif cmd == "list":
        load_skill()
        print(json.dumps(call_tool("list_documents", {}), ensure_ascii=False, indent=2))
    elif cmd == "call":
        name = argv[2]
        args = json.loads(argv[3]) if len(argv) > 3 else {}
        load_skill()
        print(json.dumps(call_tool(name, args), ensure_ascii=False, indent=2))
    else:
        print(f"未知命令: {cmd}")
        sys.exit(1)


if __name__ == "__main__":
    _main(sys.argv)
