#!/usr/bin/env python3
"""
Windroid: cambia la ruta grabada /data/data/com.winlator/... por /data/data/com.windroid/...
dentro de los assets .tzst (rootfs, Box64, drivers gráficos...) ANTES de compilar el APK.

"com.winlator" y "com.windroid" miden lo mismo (12 caracteres), así que el reemplazo es byte a byte
y no cambia el tamaño ni la estructura de ningún archivo (ELF, ld.so.cache, etc.).

Uso:  python3 tools/patch_assets.py app/src/main/assets
Requiere: tar y zstd (vienen en ubuntu-latest de GitHub Actions).
"""
import os, shutil, stat, subprocess, sys, tempfile

OLD = b"com.winlator"
NEW = b"com.windroid"
assert len(OLD) == len(NEW)


def patch_tree(root):
    changed = 0
    for dirpath, _dirs, files in os.walk(root):            # no sigue enlaces simbólicos
        for name in files:
            path = os.path.join(dirpath, name)
            if os.path.islink(path):
                target = os.readlink(path)
                if OLD.decode() in target:
                    os.unlink(path)
                    os.symlink(target.replace(OLD.decode(), NEW.decode()), path)
                    changed += 1
                continue
            if not os.path.isfile(path):
                continue
            with open(path, "rb") as f:
                data = f.read()
            if OLD in data:
                mode = os.stat(path).st_mode
                os.chmod(path, mode | stat.S_IWUSR)
                with open(path, "r+b") as f:
                    f.write(data.replace(OLD, NEW))
                os.chmod(path, mode)
                changed += 1
    return changed


def patch_asset(asset):
    work = tempfile.mkdtemp(prefix="windroid_")
    try:
        subprocess.run(["tar", "--zstd", "-xpf", asset, "-C", work], check=True)
        changed = patch_tree(work)
        if changed == 0:
            print(f"  sin cambios: {asset}")
            return 0
        out = asset + ".new"
        # --hard-dereference: la app solo entiende enlaces simbólicos, no enlaces duros
        cmd = (f'tar --numeric-owner --owner=0 --group=0 --hard-dereference -C "{work}" -cf - . '
               f'| zstd -T0 -12 -q -f -o "{out}"')
        subprocess.run(cmd, shell=True, check=True, executable="/bin/bash",
                       env={**os.environ, "SHELLOPTS": "pipefail"})
        os.replace(out, asset)
        print(f"  parcheado ({changed} archivos): {asset}")
        return changed
    finally:
        shutil.rmtree(work, ignore_errors=True)


def main():
    root = sys.argv[1] if len(sys.argv) > 1 else "app/src/main/assets"
    total = 0
    for dirpath, _dirs, files in os.walk(root):
        for name in sorted(files):
            if name.endswith(".tzst"):
                total += patch_asset(os.path.join(dirpath, name))
    print(f"Listo. Archivos modificados en total: {total}")


if __name__ == "__main__":
    main()
