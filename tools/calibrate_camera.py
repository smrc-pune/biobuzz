#!/usr/bin/env python3
"""
calibrate_camera.py - works out the webcam's four lens numbers from pictures (laptop only).

It does what 3DF Zephyr's "Camera Calibration" does, on a Mac, Windows or Linux laptop, and
prints lines to paste into TeamCode .../biobuzz/configurations/CameraConfig.java.
How to take the pictures: docs/CAMERA_GUIDE.md, step 5.

Usage (needs: pip install opencv-python numpy):
    calibrate_camera.py --pattern pattern.png      make the checkerboard: print it, or show it full screen
    calibrate_camera.py PICTURES_FOLDER            work out the lens numbers from the pictures in the folder
    calibrate_camera.py PICTURES_FOLDER --show OUT also save each picture with the corners it found, in OUT

The size of the squares does not matter for the lens numbers: print it at any size, but keep it
FLAT, and do not stretch it (the squares must be square).
"""
import argparse
import glob
import os
import sys

import cv2
import numpy as np

# The pattern has 10 x 7 squares. The program looks for the corners BETWEEN squares: 9 x 6.
CORNERS = (9, 6)

MIN_PICTURES = 10           # fewer usable pictures than this: no answer
MAX_PICTURE_ERROR_PX = 1.0  # a picture that fits worse than this is left out ...
BLUR_FACTOR = 3             # ... and so is one that fits this many times worse than our sharp ones
SHARP_ERROR_PX = 0.2        # (but a picture that fits better than this always stays)
GOOD_ERROR_PX = 0.5         # the whole calibration should fit better than this
MAX_LEFT_OUT = 0.33         # more than this part of the pictures left out: the set is not good
MIN_COVERAGE = 0.6          # part of the picture (in a 4 x 4 grid) where the pattern was seen
MIN_TILT_DEG = 15           # a picture counts as "tilted" from here
MIN_TILTED = 5              # we need this many tilted pictures: flat ones cannot tell size from distance


def make_pattern(path):
    """A 10 x 7 checkerboard on a white A4 page (landscape, 300 dots per inch, 25 mm squares)."""
    page = np.full((2480, 3508), 255, np.uint8)
    square = 295
    left = (page.shape[1] - 10 * square) // 2
    top = (page.shape[0] - 7 * square) // 2
    for row in range(7):
        for column in range(10):
            if (row + column) % 2 == 0:
                x, y = left + column * square, top + row * square
                page[y:y + square, x:x + square] = 0
    if not cv2.imwrite(path, page):
        sys.exit("Could not write " + path + " (the name must end in .png)")
    print("Wrote " + path + ". Print it and tape it to something flat, or show it full screen.")


def find_corners(gray):
    """The 9 x 6 corners in one picture, or None."""
    found, corners = cv2.findChessboardCornersSB(
        gray, CORNERS, flags=cv2.CALIB_CB_EXHAUSTIVE | cv2.CALIB_CB_ACCURACY)
    if not found:
        return None
    return corners.reshape(-1, 1, 2).astype(np.float32)


def load_pictures(folder, show_folder):
    """Read every picture. Returns (names, corners of each, (width, height))."""
    paths = []
    for ending in ("*.png", "*.jpg", "*.jpeg", "*.PNG", "*.JPG", "*.JPEG"):
        paths += glob.glob(os.path.join(glob.escape(folder), ending))
    paths = sorted(set(paths))
    if not paths:
        sys.exit("No .png or .jpg pictures in " + folder)
    if show_folder:
        os.makedirs(show_folder, exist_ok=True)

    names, all_corners, size = [], [], None
    for path in paths:
        name = os.path.basename(path)
        picture = cv2.imread(path)
        if picture is None:
            print("  skipped  " + name + "  (not a readable picture)")
            continue
        this_size = (picture.shape[1], picture.shape[0])
        if size is None:
            size = this_size
        if this_size != size:
            sys.exit("%s is %d x %d but the first picture is %d x %d. Use pictures of ONE size: "
                     "the one in CameraConfig." % ((name,) + this_size + size))
        corners = find_corners(cv2.cvtColor(picture, cv2.COLOR_BGR2GRAY))
        if show_folder:
            if corners is not None:
                cv2.drawChessboardCorners(picture, CORNERS, corners, True)
            cv2.imwrite(os.path.join(show_folder, os.path.splitext(name)[0] + "_corners.png"), picture)
        if corners is None:
            print("  skipped  " + name + "  (whole pattern not found: blur, glare, or a corner cut off?)")
            continue
        print("  ok       " + name)
        names.append(name)
        all_corners.append(corners)
    return names, all_corners, size


def calibrate(all_corners, size):
    """OpenCV's calibration. Returns (error, matrix, plus-minus of each number, tilts, error of each picture)."""
    board = np.zeros((CORNERS[0] * CORNERS[1], 3), np.float32)
    board[:, :2] = np.mgrid[0:CORNERS[0], 0:CORNERS[1]].T.reshape(-1, 2)
    # K3 fixed at 0: our lens bends the picture very little, and a free K3 makes the answer jumpy.
    error, matrix, _, turns, _, deviations, _, picture_errors = cv2.calibrateCameraExtended(
        [board] * len(all_corners), all_corners, size, None, None, flags=cv2.CALIB_FIX_K3)
    tilts = []
    for turn in turns:
        rotation, _ = cv2.Rodrigues(turn)
        tilts.append(np.degrees(np.arccos(min(1.0, abs(rotation[2, 2])))))
    return error, matrix, deviations.ravel()[:4], tilts, picture_errors.ravel()


def coverage(all_corners, size):
    """How much of the picture the pattern visited: the part of a 4 x 4 grid with a corner in it."""
    cells = set()
    for x, y in np.concatenate(all_corners).reshape(-1, 2):
        cells.add((min(3, int(4 * x / size[0])), min(3, int(4 * y / size[1]))))
    return len(cells) / 16.0


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("folder", nargs="?", help="folder with the calibration pictures")
    parser.add_argument("--pattern", metavar="FILE.png", help="make the checkerboard picture and stop")
    parser.add_argument("--show", metavar="FOLDER", help="save the pictures with the corners drawn on them")
    args = parser.parse_args()

    if args.pattern:
        make_pattern(args.pattern)
        return
    if not args.folder or not os.path.isdir(args.folder):
        parser.error("give the folder with the pictures, or --pattern FILE.png")
    if args.show and os.path.abspath(args.show) == os.path.abspath(args.folder):
        parser.error("--show needs another folder than the pictures")

    names, all_corners, size = load_pictures(args.folder, args.show)
    if len(names) < MIN_PICTURES:
        sys.exit("Only %d usable pictures: take more, at least %d (15 to 20 is better)." % (len(names), MIN_PICTURES))

    error, matrix, plus_minus, tilts, picture_errors = calibrate(all_corners, size)

    # Leave out the pictures that fit badly, once, and work it out again.
    # The sharp ones: the best quarter, so this works even if most of the pictures are blurred.
    sharp = np.percentile(picture_errors, 25)
    limit = min(MAX_PICTURE_ERROR_PX, max(SHARP_ERROR_PX, BLUR_FACTOR * sharp))
    keep = [i for i in range(len(names)) if picture_errors[i] <= limit]
    if len(keep) < len(names):
        for i in range(len(names)):
            if i not in keep:
                print("  left out %s  (fits badly, %.2f px: blurred?)" % (names[i], picture_errors[i]))
        if len(keep) < MIN_PICTURES:
            sys.exit("Only %d good pictures left: take a new set." % len(keep))
        all_corners = [all_corners[i] for i in keep]
        error, matrix, plus_minus, tilts, picture_errors = calibrate(all_corners, size)

    fx, fy, cx, cy = matrix[0, 0], matrix[1, 1], matrix[0, 2], matrix[1, 2]
    seen = coverage(all_corners, size)
    tilted = sum(1 for tilt in tilts if tilt >= MIN_TILT_DEG)

    problems = []
    if len(names) - len(keep) > MAX_LEFT_OUT * len(names):
        problems.append("%d of %d pictures fit badly: hold still for each one, and take a new set"
                        % (len(names) - len(keep), len(names)))
    if error > GOOD_ERROR_PX:
        problems.append("the pictures fit badly (%.2f px, want under %.1f): blur, or a pattern that is not flat"
                        % (error, GOOD_ERROR_PX))
    if seen < MIN_COVERAGE:
        problems.append("the pattern was seen in only %.0f%% of the picture: also take some near the edges and corners"
                        % (100 * seen))
    if tilted < MIN_TILTED:
        problems.append("only %d tilted pictures (want %d): tilt the pattern left, right, up and down"
                        % (tilted, MIN_TILTED))
    if abs(fx - fy) > 0.03 * fx:
        problems.append("the two focal numbers differ by more than 3%: was the pattern stretched?")
    if abs(cx - size[0] / 2) > 0.1 * size[0] or abs(cy - size[1] / 2) > 0.1 * size[1]:
        problems.append("the centre is far from the middle of the picture")

    print()
    print("%d pictures of %d x %d, fit %.2f px, pattern seen in %.0f%% of the picture, %d tilted"
          % (len(all_corners), size[0], size[1], error, 100 * seen, tilted))
    print("focal %.1f +/- %.1f, %.1f +/- %.1f    centre %.1f +/- %.1f, %.1f +/- %.1f"
          % (fx, plus_minus[0], fy, plus_minus[1], cx, plus_minus[2], cy, plus_minus[3]))
    print()
    if problems:
        print("DO NOT USE THESE YET:")
        for problem in problems:
            print("  - " + problem)
        sys.exit(1)
    print("For CameraConfig.java (WEBCAM_WIDTH_PX = %d, WEBCAM_HEIGHT_PX = %d):" % size)
    print("    public static double WEBCAM_FOCAL_X_PX = %.1f;" % fx)
    print("    public static double WEBCAM_FOCAL_Y_PX = %.1f;" % fy)
    print("    public static double WEBCAM_CENTRE_X_PX = %.1f;   // the middle of the picture" % cx)
    print("    public static double WEBCAM_CENTRE_Y_PX = %.1f;" % cy)
    print("Then check with a tape measure (docs/CAMERA_GUIDE.md, step 5) before WEBCAM_CALIBRATED = true.")


if __name__ == "__main__":
    main()
