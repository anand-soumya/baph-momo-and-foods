from flask import Flask, send_from_directory, jsonify
from pathlib import Path
import os

app = Flask(__name__, static_folder="static")
ROOT = Path(__file__).resolve().parent

@app.get("/")
def home():
    return send_from_directory(ROOT, "index.html")

@app.get("/health")
def health():
    return jsonify({"status": "ok", "app": "Bhaph Momo & Foods"})

@app.get("/<path:filename>")
def public_files(filename):
    candidate = ROOT / filename
    if candidate.is_file() and ROOT in candidate.resolve().parents:
        return send_from_directory(ROOT, filename)
    return jsonify({"error": "Not found"}), 404

if __name__ == "__main__":
    port = int(os.environ.get("PORT", "5000"))
    app.run(host="0.0.0.0", port=port)
