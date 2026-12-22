import os

# no background threads in the tests (mail sender, backups, videos, the hourly and weekly loops): see _load_services
# in app/main.py. A test that needs one starts it itself.
os.environ["KOHAI_BACKGROUND"] = "0"
