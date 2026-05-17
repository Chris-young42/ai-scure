# Aegis Agent Gateway

## Run

```bash
python -m venv .venv
. .venv/Scripts/activate
pip install -e .
uvicorn app.main:app --reload --port 8090
```
