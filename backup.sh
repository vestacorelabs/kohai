#!/usr/bin/env bash
# Kohai backups, from the installed folder. Separate from install.sh, so a backup is one short command
# and can go in cron.
#
#   sudo ./backup.sh                 make a backup now (into the backup folder from .env)
#   sudo ./backup.sh list            list the backups that exist, newest last
#   sudo ./backup.sh restore FILE    put a backup back (install.sh takes a backup of the current data first).
#                                    FILE is a name from the list, or a path to a file anywhere else
#   sudo ./backup.sh verify          check that the signed activity log was not changed
#
# The backup folder, how often an automatic backup runs, how many are kept, and whether the files
# (pictures, files, videos) go in, are all set in the app under Settings, Backup.
set -euo pipefail
cd "$(dirname "$(readlink -f "$0")")"
if [ "$(id -u)" -ne 0 ]; then echo "Run with sudo: sudo ./backup.sh $*"; exit 1; fi

BACKUPS="$(sed -n 's/^BACKUP_DIR=//p' .env 2>/dev/null)"; BACKUPS="${BACKUPS:-/var/backups/kohai}"
cmd="${1:-now}"

case "$cmd" in
  now|"")
    echo "Backing up..."
    out="$(docker compose run --rm -T app python -m app.cli backup | tr -d '\r')"
    # the path printed is the one inside the container (/backups/...); show the matching path on the machine
    echo "Done: $BACKUPS/$(basename "$out")"
    ;;
  list)
    if [ -d "$BACKUPS" ]; then
      # zip and kbak in one listing: one pattern with no file must not hide the other
      # shellcheck disable=SC2010
      found="$(ls -1 "$BACKUPS" 2>/dev/null | grep -E '^kohai-.*\.(zip|kbak)$' || true)"
      if [ -n "$found" ]; then (cd "$BACKUPS" && echo "$found" | xargs ls -1sh); else echo "No backups yet in $BACKUPS"; fi
    else
      echo "No backup folder yet: $BACKUPS"
    fi
    ;;
  restore)
    file="${2:-}"
    [ -n "$file" ] || { echo "Which file? sudo ./backup.sh restore kohai-....zip (the names: sudo ./backup.sh list)"; exit 1; }
    # the list shows names only, so a name alone is looked up in the backup folder
    case "$file" in */*) ;; *) [ -f "$BACKUPS/$file" ] && file="$BACKUPS/$file" ;; esac
    [ -f "$file" ] || { echo "Not found: $file"; exit 1; }
    exec ./install.sh --restore "$file"
    ;;
  verify)
    docker compose run --rm -T app python -m app.cli verify-log
    ;;
  *)
    echo "Use: sudo ./backup.sh [now|list|restore FILE|verify]"; exit 1 ;;
esac
