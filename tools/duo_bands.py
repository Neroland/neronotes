#!/usr/bin/env python3
"""DEV ONLY: two games on one stage, the second over a slow line. Linux, with xvfb.

    python3 tools/duo_bands.py <file with the command line of a runClientGameTest game> [delay ms] [jitter ms]

Take the command line from /proc/<pid>/cmdline while `./gradlew :fabric:26.4.1:testBands` runs. What both games heard is
written to neronotes-duo/host.log and guest.log in the temp folder, and compared at the end.
"""
import os
import random
import re
import shutil
import socket
import subprocess
import sys
import tempfile
import threading
import time

ROOM = os.path.join(tempfile.gettempdir(), "neronotes-duo")


def pump(source, target, delay, jitter):
    """Hands on what arrives after a delay, in order."""
    queue, ready = [], threading.Condition()

    def send():
        while True:
            with ready:
                while not queue:
                    ready.wait()
                due, data = queue.pop(0)
            time.sleep(max(0.0, due - time.time()))
            if not data:
                target.close()
                return
            try:
                target.sendall(data)
            except OSError:
                return

    threading.Thread(target=send, daemon=True).start()
    while True:
        try:
            data = source.recv(65536)
        except OSError:
            data = b""
        with ready:
            queue.append((time.time() + (delay + random.uniform(-jitter, jitter)) / 1000, data))
            ready.notify()
        if not data:
            return


def line(delay, jitter):
    door = socket.create_server(("127.0.0.1", 25598))
    while True:
        near, _ = door.accept()
        far = socket.create_connection(("127.0.0.1", 25599))
        for end in (near, far):
            end.setsockopt(socket.IPPROTO_TCP, socket.TCP_NODELAY, 1)
        threading.Thread(target=pump, args=(near, far, delay, jitter), daemon=True).start()
        threading.Thread(target=pump, args=(far, near, delay, jitter), daemon=True).start()


def read(name):
    phases, phase = {}, None
    for row in open(os.path.join(ROOM, name + ".log")):
        at, kind, rest = (row.strip() + "  ").split(" ", 2)
        if kind == "phase":
            phase = phases.setdefault(rest.strip(), [])
        elif phase is not None:
            phase.append((int(at), kind, rest.strip()))
    return phases


def main():
    command = [part for part in open(sys.argv[1], "rb").read().decode().split("\0") if part]
    command = command[:command.index("--username")] if "--username" in command else command
    delay = float(sys.argv[2]) if len(sys.argv) > 2 else 150
    jitter = float(sys.argv[3]) if len(sys.argv) > 3 else 40
    shutil.rmtree(ROOM, ignore_errors=True)
    threading.Thread(target=line, args=(delay, jitter), daemon=True).start()
    games = []
    for role in ("host", "guest"):
        folder = os.path.join(ROOM, role)
        os.makedirs(folder)
        # A test server asks for this. Running the script means you agree to the Minecraft EULA (https://aka.ms/MinecraftEULA).
        open(os.path.join(folder, "eula.txt"), "w").write("eula=true")
        os.makedirs(os.path.join(folder, "config"))
        for mod in ("neronotes", "nerolandcore"):
            open(os.path.join(folder, "config", mod + ".properties"), "w").write("telemetryEnabled=false\n")
        call = ["xvfb-run", "-a"] + command + ["--username", role, "--gameDir", folder]
        games.append(subprocess.Popen(call, cwd=folder, env=dict(os.environ, NN_BANDS="duo-" + role),
                                      stdout=open(os.path.join(ROOM, role + ".out"), "w"), stderr=subprocess.STDOUT))
    games[0].wait(560)
    try:
        games[1].wait(20)
    except subprocess.TimeoutExpired:
        games[1].terminate()
    host, guest = read("host"), read("guest")
    for phase in ("song", "jam"):
        clocks = [[at - float(rest) for at, kind, rest in side.get(phase, []) if kind == "clock" and float(rest) > 0]
                  for side in (host, guest)]
        for name, zero in zip(("host", "guest"), clocks):
            if zero:
                print(f"{phase}: {name} clock zero spread {max(zero) - min(zero):.0f} ms")
        if all(clocks):
            middle = [sorted(zero)[len(zero) // 2] for zero in clocks]
            print(f"{phase}: guest is {middle[1] - middle[0]:+.0f} ms from the host")
    for name, side in (("host", host), ("guest", guest)):
        for phase, rows in side.items():
            sounds = [rest for _, kind, rest in rows if kind == "sound"]
            tally = [rest for _, kind, rest in rows if kind == "tally"]
            print(name, phase, "presses", sum(kind == "press" for _, kind, _ in rows), "sounds", len(sounds), tally,
                  {voice: sum(voice in sound for sound in sounds) for voice in sorted(
                      {re.split(r"[ /]", sound)[0].rsplit(".", 1)[0] for sound in sounds})})


if __name__ == "__main__":
    main()
