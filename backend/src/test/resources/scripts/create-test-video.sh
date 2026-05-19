#!/bin/bash
#
# Test video generation script for E2E testing
# Creates a 1-minute test video using ffmpeg
#

set -e

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
OUTPUT_DIR="${SCRIPT_DIR}/../audio"
OUTPUT_FILE="${OUTPUT_DIR}/test-video-1min.mp4"

# Create output directory if it doesn't exist
mkdir -p "${OUTPUT_DIR}"

echo "Generating 1-minute test video..."

# Generate a 1-minute test video with ffmpeg
# Uses testsrc filter to create synthetic video with some motion
ffmpeg -y \
    -f lavfi -i testsrc=duration=60:size=640x480:rate=30 \
    -f lavfi -i sine=frequency=1000:duration=60 \
    -pix_fmt yuv420p \
    -c:v libx264 -preset ultrafast -crf 28 \
    -c:a aac -b:a 128k \
    "${OUTPUT_FILE}" 2>/dev/null || {
        echo "Error: ffmpeg failed to generate test video"
        echo "Please ensure ffmpeg is installed: sudo apt-get install ffmpeg"
        exit 1
    }

# Verify the video was created and has correct duration
if [ ! -f "${OUTPUT_FILE}" ]; then
    echo "Error: Output file was not created"
    exit 1
fi

FILE_SIZE=$(stat -c%s "${OUTPUT_FILE}" 2>/dev/null || stat -f%z "${OUTPUT_FILE}" 2>/dev/null)
if [ "$FILE_SIZE" -eq 0 ]; then
    echo "Error: Output file is empty"
    exit 1
fi

# Verify duration using ffprobe if available
if command -v ffprobe &> /dev/null; then
    DURATION=$(ffprobe -v error -show_entries format=duration -of csv=p=0 "${OUTPUT_FILE}" | cut -d. -f1)
    if [ "$DURATION" -lt 59 ] || [ "$DURATION" -gt 61 ]; then
        echo "Warning: Video duration is ${DURATION}s, expected ~60s"
    else
        echo "✓ Video duration verified: ${DURATION}s"
    fi
fi

echo "✓ Test video created: ${OUTPUT_FILE}"
echo "  Size: $(du -h "${OUTPUT_FILE}" | cut -f1)"
