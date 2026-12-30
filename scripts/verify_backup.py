"""Check that a firmware backup of a MediaTek device is complete, and remember what it held.

    python scripts/verify_backup.py <folder>

The folder is what `mtk.py rl <folder> --skip userdata,cache` writes, with boot1.bin and boot2.bin
next to it. The backup tool can report success after failing to read a partition, so every file is
compared with the partition table. The first run that passes writes SHA256SUMS.txt; later runs
compare against it, which shows whether the backup has changed since.
"""
import argparse
import hashlib
import os
import struct
import sys

SECTOR = 512
SUMS = "SHA256SUMS.txt"

# What the start of a partition must look like: name -> (offset, bytes it may be)
EXPECTED = {
    "boot": (0, [b"ANDROID!"]),
    "recovery": (0, [b"ANDROID!"]),
    "system": (1080, [b"\x53\xef"]),  # ext4
    "vendor": (1080, [b"\x53\xef"]),
    "boot1": (0, [b"EMMC_BOOT"]),  # holds the preloader
}


def partitions(table):
    """(name, size in bytes) for every entry of a GPT dump."""
    header = table.find(b"EFI PART")
    if header < 0:
        raise ValueError("gpt.bin holds no partition table")
    entries_lba, count, size = struct.unpack_from("<QII", table, header + 72)
    start = header + (entries_lba - 1) * SECTOR
    found = []
    for i in range(count):
        entry = table[start + i * size:start + (i + 1) * size]
        if len(entry) < size or entry[:16] == bytes(16):
            continue
        first, last = struct.unpack_from("<QQ", entry, 32)
        name = entry[56:128].decode("utf-16le").rstrip("\0")
        found.append((name, (last - first + 1) * SECTOR))
    return found


def sha256(path):
    digest = hashlib.sha256()
    with open(path, "rb") as file:
        for block in iter(lambda: file.read(1 << 20), b""):
            digest.update(block)
    return digest.hexdigest()


def looks_wrong(name, path):
    if name not in EXPECTED:
        return None
    offset, allowed = EXPECTED[name]
    with open(path, "rb") as file:
        file.seek(offset)
        start = file.read(max(len(a) for a in allowed))
    if not any(start.startswith(a) for a in allowed):
        return "does not start like a %s partition" % name
    return None


def main():
    parser = argparse.ArgumentParser(description="Check a firmware backup.")
    parser.add_argument("folder")
    parser.add_argument("--skip", default="userdata,cache", help="partitions left out of the backup")
    args = parser.parse_args()
    skip = set(args.skip.split(","))

    try:
        with open(os.path.join(args.folder, "gpt.bin"), "rb") as file:
            wanted = [(n, s) for n, s in partitions(file.read()) if n not in skip]
    except (OSError, ValueError, struct.error) as error:
        print("FAIL: no partition table to check against (%s). Do not flash anything." % error)
        return 1
    wanted += [("boot1", None), ("boot2", None)]  # not in the table

    problems, checked = [], []
    for name, size in wanted:
        path = os.path.join(args.folder, name + ".bin")
        if not os.path.isfile(path):
            problems.append("%s: missing" % name)
            continue
        held = os.path.getsize(path)
        if (size is not None and held != size) or held == 0:
            problems.append("%s: %d bytes, the table says %s" % (name, held, size or "not empty"))
            continue
        wrong = looks_wrong(name, path)
        if wrong:
            problems.append("%s: %s" % (name, wrong))
            continue
        checked.append(name + ".bin")

    if not problems:
        sums = {name: sha256(os.path.join(args.folder, name)) for name in checked + ["gpt.bin"]}
        record = os.path.join(args.folder, SUMS)
        if os.path.isfile(record):
            with open(record, encoding="ascii") as file:
                before = {line.split()[1]: line.split()[0] for line in file if line.strip()}
            problems = ["%s: changed since it was recorded" % n for n in before if sums.get(n) != before[n]]
        else:
            with open(record, "w", encoding="ascii", newline="\n") as file:
                file.writelines("%s  %s\n" % (sums[n], n) for n in sorted(sums))

    for problem in problems:
        print("BAD  " + problem)
    if problems:
        print("FAIL: %d problem(s). Do not flash anything." % len(problems))
        return 1
    print("PASS: %d partitions are complete; %s lists their hashes." % (len(checked), SUMS))
    return 0


if __name__ == "__main__":
    sys.exit(main())
