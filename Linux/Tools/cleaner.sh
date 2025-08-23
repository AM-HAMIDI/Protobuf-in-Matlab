#!/bin/bash

# Set List of folders to delete
FOLDERS_TO_DELETE=(
  # ADD Packages to delete here
)

# Set Base Directory
BASE_DIR="."

for DIR_NAME in "${FOLDERS_TO_DELETE[@]}"; do
  TARGET="$BASE_DIR/$DIR_NAME"
  if [ -d "$TARGET" ]; then
    echo "Deleting: $TARGET"
    rm -rf "$TARGET"
  else
    echo "Not found: $TARGET"
  fi
done

echo "Done!"
