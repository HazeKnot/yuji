@echo off
cd /d c:\desktop\20261102201632\yuji\ai-service
python -m uvicorn main:app --host 0.0.0.0 --port 8000 > c:\desktop\20261102201632\ai-service.log 2>&1
