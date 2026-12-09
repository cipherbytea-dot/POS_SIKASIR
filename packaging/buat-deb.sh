#!/usr/bin/env bash
# Membangun paket .deb SIKASIR-STOK dengan jpackage (PLAN §3.9 / F4.5).
#
# Hasil: target/dist/sikasir-stok_<versi>_<arsitektur>.deb
# Prasyarat host Debian/Ubuntu: openjdk-21-jdk, maven, dpkg, dpkg-deb, fakeroot.
# (jpackage memakai dpkg-deb + fakeroot untuk merakit arsip .deb.)
set -euo pipefail

AKAR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$AKAR"

VERSI="1.0.0"
NAMA_APLIKASI="SIKASIR-STOK"
NAMA_PAKET="sikasir-stok"
JAR_UTAMA="sikasir-stok-${VERSI}.jar"
STAGING="$AKAR/target/jpackage-input"
KELUARAN="$AKAR/target/dist"

pesan() {
    printf '[kemas] %s\n' "$*"
}

gagal() {
    printf '[kemas] GAGAL: %s\n' "$*" >&2
    exit 1
}

command -v java >/dev/null 2>&1 || gagal "java tidak ditemukan (butuh OpenJDK 21)."
command -v mvn >/dev/null 2>&1 || gagal "mvn tidak ditemukan (butuh Maven 3.9+)."
command -v jpackage >/dev/null 2>&1 || gagal "jpackage tidak ditemukan (bagian dari OpenJDK 21)."
for alat in dpkg dpkg-deb fakeroot; do
    command -v "$alat" >/dev/null 2>&1 \
        || gagal "alat '$alat' tidak ditemukan. Di Debian/Ubuntu: sudo apt install dpkg fakeroot."
done

# 1) Bangun fat-jar terkunci (satu-satunya artefak yang masuk paket; bukan target/classes).
pesan "membangun fat-jar (mvn clean package)..."
mvn -q clean package

[ -f "target/$JAR_UTAMA" ] || gagal "fat-jar target/$JAR_UTAMA tidak terbentuk."

# 2) Staging hanya berisi fat-jar. Tanpa ini jpackage ikut menyalin target/classes,
#    target/test-classes, dan original-*.jar sehingga paket membengkak dan classpath ganda.
pesan "menyiapkan staging $STAGING..."
rm -rf "$STAGING"
mkdir -p "$STAGING"
cp "target/$JAR_UTAMA" "$STAGING/"

# 3) Rakit .deb dengan runtime Java 21 yang dibundel (aplikasi berjalan tanpa JDK host).
rm -rf "$KELUARAN"
mkdir -p "$KELUARAN"

pesan "merakit paket .deb dengan jpackage..."
jpackage \
    --type deb \
    --name "$NAMA_APLIKASI" \
    --app-version "$VERSI" \
    --vendor "Kantin Masjid Baiturrahman" \
    --description "Sistem Kasir & Stok offline-first Kantin Masjid Baiturrahman" \
    --input "$STAGING" \
    --main-jar "$JAR_UTAMA" \
    --main-class com.sikasir.stok.Main \
    --dest "$KELUARAN" \
    --linux-package-name "$NAMA_PAKET" \
    --linux-shortcut \
    --linux-menu-group Office \
    --linux-deb-maintainer "kantin@localhost"

PAKET="$(find "$KELUARAN" -maxdepth 1 -name '*.deb' -print -quit)"
[ -n "$PAKET" ] || gagal "jpackage tidak menghasilkan berkas .deb."

# 4) Jaga isi paket: hanya fat-jar yang boleh berada di lib/app (tanpa classes/test-classes/original-*.jar).
if dpkg-deb -c "$PAKET" | grep -qE '/lib/app/(classes|test-classes)|/original-sikasir-stok'; then
    gagal "isi paket memuat classes/test-classes/original-*.jar — periksa staging."
fi

pesan "selesai: $PAKET"
ls -lh "$PAKET"
