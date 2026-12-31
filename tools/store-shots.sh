#!/usr/bin/env bash
# Makes the Play Store pictures from the emulator screenshots: 1080x1920, a caption on top, the app below.
# usage: store-shots.sh <folder with ci-shots-36> <output folder> [bold font file]
set -euo pipefail
IN=$1 OUT=$2 FONT=${3:-/usr/share/fonts/opentype/inter/Inter-ExtraBold.otf}
mkdir -p "$OUT"; T=$(mktemp -d)
one() { # number, screenshot, caption, top crop
  local w=780 h=1500
  convert "$IN/$2.png" -crop "1080x2300+0+$4" +repage -resize "${w}x" -crop "${w}x${h}+0+0" +repage \
    \( +clone -alpha extract -fill black -colorize 100 -fill white -draw "roundrectangle 0,0 $((w-1)),$((h+80)) 44,44" \) \
    -alpha off -compose CopyOpacity -composite "$T/$1.png"
  convert -size 1080x1920 gradient:'#232760'-'#10122B' \
    -fill '#3B4085' -draw "roundrectangle 142,412 938,2000 52,52" "$T/$1.png" -geometry "+150+420" -compose over -composite \
    \( -background none -fill '#F4F2FF' -font "$FONT" -size 940x260 -gravity center caption:"$3" \) -gravity north -geometry +0+90 -composite \
    -alpha off -strip "$OUT/shot-$1.png"
}
one 1 30-home      "Scroll less, and Timtim glows" 80 &
one 2 12-blocked   "Your chosen apps stay shut" 80 &
one 3 10-focus     "Focus sessions that hold" 80 &
one 4 32-me        "Earn outfits with your streak" 80 &
one 5 34-lock-setup "Lock it. Finish and pay nothing" 80 &
wait
