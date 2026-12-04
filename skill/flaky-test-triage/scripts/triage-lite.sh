#!/bin/sh
# Lite triage: rules SK091-R01 to SK091-R03 with awk, no build needed.
# Usage: sh triage-lite.sh <path>...   (a folder or a .java file)
# Prints file:line: RULE message. Exit 0 no findings, 1 findings, 2 usage error.

if [ "$#" -eq 0 ]; then
  echo "usage: triage-lite.sh <path>..." >&2
  exit 2
fi

script_dir=$(dirname "$0")

for target in "$@"; do
  if [ ! -e "$target" ]; then
    echo "not found: $target" >&2
    exit 2
  fi
done

report=$(
  for target in "$@"; do
    if [ -d "$target" ]; then
      find "$target" -type f -name '*Test.java' | sort | while IFS= read -r file; do
        awk -v file="$file" -f "$script_dir/triage-lite.awk" "$file"
      done
    else
      awk -v file="$target" -f "$script_dir/triage-lite.awk" "$target"
    fi
  done
)

if [ -n "$report" ]; then
  echo "$report"
  exit 1
fi
exit 0
