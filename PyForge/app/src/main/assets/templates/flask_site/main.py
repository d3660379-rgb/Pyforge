# Flask site. Terminal: pip install flask
import sys

try:
    from flask import Flask, jsonify
except ImportError:
    sys.exit("Run in the terminal: pip install flask")

app = Flask(__name__)


@app.get("/")
def index():
    return "<h1>PyForge + Flask</h1><a href='/api'>/api</a>"


@app.get("/api")
def api():
    return jsonify(status="ok")


app.run(host="127.0.0.1", port=8000)
