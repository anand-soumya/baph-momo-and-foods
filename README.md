# Bhaph Momo & Foods

Python Flask website with a responsive black-and-gold storefront.

## Run locally
1. Install Python 3.10 or newer.
2. Run `pip install -r requirements.txt`.
3. Run `python app.py`.
4. Open http://127.0.0.1:5000

## Deploy
This repository includes `render.yaml` for deployment on Render. Connect this GitHub repository in Render and deploy the detected web service.

Flask serves the storefront from `index.html`. The existing browser-side checkout still connects to the configured Supabase project, so verify database permissions and order handling before accepting real orders.
