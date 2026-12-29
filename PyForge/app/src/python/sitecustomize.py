"""PyForge startup hook.

CPython on Android redirects sys.stdout/stderr to logcat. PyForge reads the
process pipes, so the streams are re-bound to file descriptors 1 and 2.
"""
import io
import signal
import sys


def _bind(fd):
    raw = io.FileIO(fd, "w", closefd=False)
    return io.TextIOWrapper(io.BufferedWriter(raw), encoding="utf-8",
                            errors="backslashreplace", line_buffering=True,
                            write_through=True)


def _interrupt(signum, frame):
    raise KeyboardInterrupt


try:
    sys.stdout = sys.__stdout__ = _bind(1)
    sys.stderr = sys.__stderr__ = _bind(2)
except OSError:
    pass

try:
    # Stop buttons send SIGINT/SIGTERM: both unwind through finally/with blocks.
    signal.signal(signal.SIGINT, signal.default_int_handler)
    signal.signal(signal.SIGTERM, _interrupt)
except (ValueError, OSError):
    pass
