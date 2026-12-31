# shellcheck shell=bash
# Kohai: how install.sh, update.sh and the kohai command write to the terminal. Sourced, not run.
# Colors and the moving mark only in a real terminal; in a log or a pipe the same lines come out plain.
# KOHAI_PLAIN=1 turns the colors off on purpose.

if [ -t 1 ] && [ -z "${KOHAI_PLAIN:-}" ] && [ "${TERM:-dumb}" != dumb ]; then
  C_B=$'\e[1;38;5;75m' C_G=$'\e[1;38;5;78m' C_Y=$'\e[1;33m' C_R=$'\e[1;31m' C_D=$'\e[2m' C_W=$'\e[1m' C_OFF=$'\e[0m'
  UI_TTY=1
else
  C_B="" C_G="" C_Y="" C_R="" C_D="" C_W="" C_OFF=""
  UI_TTY=0
fi
COLS="$( { tput cols 2>/dev/null || echo 80; } )"; [ "$COLS" -gt 100 ] 2>/dev/null && COLS=100
UI_LOG="${UI_LOG:-/dev/null}"

# wrap INDENT TEXT: fold to the terminal width, the next lines start under the first
wrap() { local w=$((COLS - $1 - 1)); printf '%s' "$2" | fold -s -w "$w" | sed "2,\$s/^/$(printf '%*s' "$1" '')/"; }

step() { UI_STEP=$((${UI_STEP:-0} + 1)); printf '\n%s%s%s %s%s%s\n' "$C_B" "${UI_TOTAL:+$UI_STEP/$UI_TOTAL}" "$C_OFF" "$C_W" "$*" "$C_OFF"; }
ok()   { printf '  %s✔%s %s\n' "$C_G" "$C_OFF" "$(wrap 4 "$*")"; }
warn() { printf '  %s!%s %s\n' "$C_Y" "$C_OFF" "$(wrap 4 "$*")"; }
note() { printf '    %s%s%s\n' "$C_D" "$(wrap 4 "$*")" "$C_OFF"; }
die()  { printf '\n  %s✘ %s%s\n' "$C_R" "$(wrap 4 "$*")" "$C_OFF" >&2; exit 1; }

# run "WHAT" command...: the command's own output goes to the log; on screen one line that turns into ✔ or ✘
# run --soft ...: a step that may fail (the language model with no internet): ✘ and return 1, the install goes on
run() {
  local soft=0; [ "$1" = --soft ] && { soft=1; shift; }
  local what="$1"; shift
  local t0=$SECONDS
  printf '\n== %s\n' "$what" >>"$UI_LOG"
  if [ "$UI_TTY" = 1 ]; then
    "$@" >>"$UI_LOG" 2>&1 &
    local pid=$! i=0 f=(⠋ ⠙ ⠹ ⠸ ⠼ ⠴ ⠦ ⠧ ⠇ ⠏)
    while kill -0 "$pid" 2>/dev/null; do
      printf '\r  %s%s%s %s %s%ss%s ' "$C_B" "${f[i++ % 10]}" "$C_OFF" "$what" "$C_D" "$((SECONDS - t0))" "$C_OFF"
      sleep 0.12
    done
    if wait "$pid"; then printf '\r\e[K'; ok "$what $(ui_took $t0)"; return 0; fi
    printf '\r\e[K'
  else
    if "$@" >>"$UI_LOG" 2>&1; then ok "$what $(ui_took $t0)"; return 0; fi
  fi
  printf '  %s✘%s %s\n' "$C_R" "$C_OFF" "$what"
  [ "$soft" = 1 ] && return 1
  if [ "$UI_LOG" != /dev/null ]; then tail -n 15 "$UI_LOG" | sed 's/^/    /'; note "The whole output: $UI_LOG"; fi
  exit 1
}
ui_took() { local s=$((SECONDS - $1)); [ $s -ge 5 ] && printf '%s(%d:%02d)%s' "$C_D" $((s / 60)) $((s % 60)) "$C_OFF"; }

# kv LABEL VALUE [NOTE]: one line of the summary card, the values in one column
kv() { printf '  %s%-13s%s %s\n' "$C_D" "$1" "$C_OFF" "$(wrap 16 "$2")"; [ -n "${3:-}" ] && printf '  %-13s %s%s%s\n' "" "$C_D" "$(wrap 16 "$3")" "$C_OFF"; return 0; }

# ask "QUESTION" DEFAULT: an answer from the keyboard, the default on Enter
ask() { local a; printf '  %s?%s %s%s ' "$C_B" "$C_OFF" "$1" "${2:+ ${C_D}[$2]${C_OFF}}" >&2; read -r a </dev/tty || a=""; printf '%s' "${a:-$2}"; }

# the Kohai tile beside the name, as on the sign-in page. Plain consoles get the name only.
show_logo() {
  local ver="$1" sub="${2:-}"
  local art=() text=("${C_W}Kohai${C_OFF} ${C_D}$ver${C_OFF}" "${C_B}Fixed it? Forward it.${C_OFF}" "" "${C_D}github.com/vestacorelabs/kohai${C_OFF}" "${C_D}by Vesta Core Labs${C_OFF}" "" "$sub")
  local colors; colors="$(tput colors 2>/dev/null || echo 0)"
  # PuTTY says TERM=xterm and tput reports 8 colors, but it draws 24-bit color (an xterm,
  # PuTTY, tmux or screen terminal gets the tile; only the Linux console and plain terminals get the name alone
  case "${TERM:-}" in xterm*|putty*|screen*|tmux*|rxvt*|alacritty|foot*|kitty*|wezterm) colors=256 ;; esac
  if [ "$UI_TTY" != 1 ] || [ "${colors:-0}" -lt 256 ] || [ "${TERM:-}" = linux ] || [ ! -f brand/logo.ans ]; then
    printf '\nKohai %s, by Vesta Core Labs\n%s\n' "$ver" "$sub"; return 0
  fi
  mapfile -t art < brand/logo.ans
  echo
  local i t n=${#art[@]}
  for ((i = 0; i < n; i++)); do
    t=""; [ $i -ge 1 ] && t="${text[$((i - 1))]:-}"
    if [ "$COLS" -ge 56 ]; then printf '  %s   %s\n' "${art[$i]}" "$t"; else printf '  %s\n' "${art[$i]}"; fi
  done
  [ "$COLS" -lt 56 ] && printf '  %s\n' "${text[0]}" "${text[1]}" "$sub"
  return 0
}
