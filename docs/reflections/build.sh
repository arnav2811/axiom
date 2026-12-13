#!/bin/sh
set -eu
cd "$(dirname "$0")"
pandoc Journey.md --lua-filter=figures.lua --template=Journey.tex --pdf-engine=pdflatex -o Development_Journey.pdf
