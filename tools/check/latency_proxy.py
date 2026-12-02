#!/usr/bin/env python3
"""TCP proxy that adds network latency (both directions) between a Minecraft client and a server.

    python3 tools/check/latency_proxy.py --listen 25782 --target 25781 --delay 100 --jitter 40

Every chunk of bytes is held for delay +- jitter milliseconds before it is forwarded. Order is kept (a chunk never
overtakes an earlier one), so jitter shows up the way it does on a real connection: packets arrive in bunches.
Used by the landing-shake reproduction (docs/TESTING.md, hotfix 0.5.1).
"""
import argparse
import asyncio
import random
import time


async def pump(reader, writer, delay, jitter, label, stats):
    queue = asyncio.Queue()
    last = [0.0]

    async def sender():
        while True:
            item = await queue.get()
            if item is None:
                break
            due, data = item
            wait = due - time.monotonic()
            if wait > 0:
                await asyncio.sleep(wait)
            writer.write(data)
            await writer.drain()
        writer.close()

    task = asyncio.create_task(sender())
    try:
        while True:
            data = await reader.read(65536)
            if not data:
                break
            stats[label] += len(data)
            due = time.monotonic() + (delay + random.uniform(-jitter, jitter)) / 1000.0
            due = max(due, last[0])  # keep order
            last[0] = due
            await queue.put((due, data))
    finally:
        await queue.put(None)
        await task


async def handle(client_reader, client_writer, args):
    server_reader, server_writer = await asyncio.open_connection("127.0.0.1", args.target)
    stats = {"up": 0, "down": 0}
    print(f"[proxy] connection: delay {args.delay} +- {args.jitter} ms each way", flush=True)
    await asyncio.gather(
        pump(client_reader, server_writer, args.delay, args.jitter, "up", stats),
        pump(server_reader, client_writer, args.delay, args.jitter, "down", stats),
        return_exceptions=True,
    )
    print(f"[proxy] closed: {stats['up']} bytes up, {stats['down']} bytes down", flush=True)


async def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--listen", type=int, default=25782)
    ap.add_argument("--target", type=int, default=25781)
    ap.add_argument("--delay", type=float, default=100, help="one-way delay in ms")
    ap.add_argument("--jitter", type=float, default=30, help="+- ms")
    args = ap.parse_args()
    server = await asyncio.start_server(lambda r, w: handle(r, w, args), "127.0.0.1", args.listen)
    print(f"[proxy] listening on {args.listen} -> {args.target}", flush=True)
    async with server:
        await server.serve_forever()


if __name__ == "__main__":
    asyncio.run(main())
