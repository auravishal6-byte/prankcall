# Vivo dialer reference — measured from his screenshot (/downloads/25406-8396e60b-7cb4dee4.jpg, 1080x2408)

All values are ratios of screen width (W) or height (H) so they scale to any phone.

## Colours sampled from the image
- yellow band:      rgb(254, 218, 96)   -> #FEDA60
- panel grey:       rgb(241, 241, 241)  -> #F1F1F1
- white:            rgb(255, 255, 255)
- number / labels:  near black #000000..#111 (text is pure black in the reference)
- VoLTE tag:        near black #000105 with white text
- red end button:   sampled red ~ rgb(240, 70, 62)  -> #F0463E

## Yellow band polygon (x/W, y/H)
(0.226, 0) -> (1.0, 0) -> (1.0, 0.373) -> (0.556, 0.373) -> (0.152, 0.204) -> close
- left edge slopes from x=0.226W at y=0 down-left to x=0.152W at y=0.204H
- bottom edge: diagonal from (0.152W, 0.204H) to (0.556W, 0.373H), then flat to the right edge at y=0.373H

## Grey panel polygon (x/W, y/H)
(0, 0.418) -> (0.20, 0.390) -> (0.70, 0.585) -> (1.0, 0.60) -> (1.0, 1.0) -> (0, 1.0) -> close
- white wedge stays visible above the panel on the right, between it and the band

## Text
- big number: cap bbox y 356..418 (cap height 0.026H), left edge x=180 (0.167W), font size ~0.0796W, heavy (sans-serif black / bold)
- sub line ("+91 88718 39311   Madhya Pradesh Mobile…"): centred under the number at y~0.185H, regular weight, ~0.35x the number size
- VoLTE tag + "SIM 1 Ringing": y centre 0.209H, tag is a small dark rounded rect with white 9sp-ish text
- in the reference the number block is CENTRED horizontally, but he asked for LEFT alignment starting from the same left margin
- the caller name (his own request) is not in the reference: keep the number as the first line

## Grid (in-call)
- row 1 icons: y 1422..1544 (icon glyph ~0.11W tall), row 2 icons y 1676..1798
- columns (icon centres): col1 x~0.19W, col2 x~0.50W, col3 x~0.81W
- labels sit ~0.02H under each icon, ~0.033W text size, regular weight
- bottom row (keypad / end / speaker) icons at y 2076..2136, centres x~0.19W, 0.50W, 0.81W
- red end button: bbox x 458..620, y 2024..2186 -> 0.15W wide, squircle radius ~0.055W, white handset inside
- reference bottom row has no labels

## Status bar
- reference strip is white on the left (black time "6:52 m") and sits over the yellow on the right (black VoLTE/4G/signal/battery icons)
- our v1.1 drew a black strip: wrong. Draw the strip transparent over the shapes, black text/icons, left clock + right icon row.

## Fixes he asked for in v1.2 (from his phone screenshot /downloads/25408-2e38b669-541624c0.jpg)
1. remove the avatar circle entirely
2. left-align number, sub line and VoLTE line to one left margin
3. status strip: white/black like the reference, not a black bar
4. band shape/angle/reach per the polygon above
5. Answer and Decline same shape and size, same label spacing
