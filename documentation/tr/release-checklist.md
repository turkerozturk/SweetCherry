# SweetCherry 1.16.0 yayın adımları — 1 Aralık 2026

Sürüm **1.16.0**, etiket **v1.16.0**. Hazırlık yaması `47e102c` üzerine uygulanır. Java tabanı **17** ve CTB şeması korunur. Bu belge komutları tarif eder; commit, push, etiket veya yayın oluşturmaz. Önceki `v1.15.0` etiketi/release'i değiştirilmez.

## 1. Hazırlık yaması ve kaynak doğrulaması

Çalışan uygulamayı durdurun. Temiz ve güncel `main` üzerinde, yama depo klasöründeyse:

```bat
git switch main
git pull --ff-only
git apply --check sweetcherry-47e102c-release-1.16.0.patch
git apply sweetcherry-47e102c-release-1.16.0.patch
git diff --check
node --test src/test/js/*.test.cjs
python -m unittest discover -s packaging -p "test_*.py"
powershell -NoProfile -ExecutionPolicy Bypass -File packaging/windows/test-launcher-config.ps1
powershell -NoProfile -ExecutionPolicy Bypass -File packaging/windows/test-runtime-policy.ps1
powershell -NoProfile -ExecutionPolicy Bypass -File packaging/windows/test-runtime-metadata.ps1
mvnw.cmd clean package
python packaging/verify-viewer-resources.py
python packaging/update-jar-notices.py --check
```

Yama deponun yanındaysa ilk iki yama komutuna `..\` öneki ekleyin. Python yalnız derleme/doğrulama araçları içindir; uygulama runtime bağımlılığı değildir. Önceki feature testleri yeni hazırlık commit'inin veya son paketlerin doğrulaması sayılmaz.

Yerel EXE'yi denemek için, paketleme sonrasında:

```bat
powershell -NoProfile -ExecutionPolicy Bypass -File packaging/windows/build-launcher.ps1
```

`release/SweetCherry/` altında JAR, `documentation/releases/v1.16.0.md`, yeni Word/Writer, başlık stilleri, URL kaynakları ve yerel dosya kılavuzları, yerel viewer/font kaynakları ve yardımcı araçlar bulunmalı. `saved-filters/` ve `backup/` klasörleri yoksa oluşturulur; mevcut dosyalara dokunulmaz.

Yayın ürünü için temiz checkout/staging kullanın. Kendi kayıtlı aramalarınızı, yedeklerinizi, kimlik bilgilerinizi ve özel Draw.io resimlerinizi dağıtmayın. Temiz staging'de `python packaging/verify-viewer-resources.py --clean` geçmeli; kişisel çalışma klasörünüzdeki dosyaları bu amaçla silmeyin.

Kopya CTB ile kısa kontrol:

- Başlık bold/italic/underline/strikethrough kombinasyonları, shared `ref/orig` işaretleri, etiket simgesi ve kaydetme sonrası CherryTree uyumluluğu.
- Gelişmiş aramada dört stil için Any/Yes/No; kayıtlı arama ve sanal ağaç dalında aynı sonuçlar.
- Shared nodes ve URL Contents listeleri; original/shared bağlantısıyla geçişte seçili ağaç satırının görünmesi.
- Boş read-only URL'de önizleme; dolu düğümde mevcut snapshot; Update from URL onay/iptal, metin-resim-tablo aktarımı, modified tarihi ve başarısız aktarımda eski içeriğin korunması.
- Web User-Agent ayarının boş/browser ve özel değerleri. Kullanılıyorsa ADMIN localhost/LAN izni; USER ve genel clipboard yolunun özel erişim kazanmadığı kontrolü.
- Yerel Windows yolu/file URL ile klasör ve dosya önizleme; boş kökün uygulama çalışma dizini olması; kök dışındaki yolun reddi. Linux kullanıyorsanız native Unix yollarını ayrıca deneyebilirsiniz.
- Tek düğüm ve alt düğümlerle DOCX/ODT/PDF: resim, tablo, sembol, içindekiler, bağlantılar, inline içerik, sürekli/yeni sayfa. DOCX'i Word, ODT'yi Writer ile açıp Türkçe karakterleri ve düzenlenebilir içeriği kontrol edin.
- `/tree` okuma düzeni, inline editör ve split view için önceki davranışların kısa kontrolü.

Java paketleme politikası korunur: workflow güncel Temurin Windows x64 JRE metadata'sını okur, arşiv SHA-256'sını ve çıkarılmış runtime'ı doğrular, mevcut Kasım 2026 tabanı **17.0.21.1** altını reddeder. Bu taban gelecekteki tüm güvenlik açıklarının yokluğu anlamına gelmez. Sistem Java'sı/eski runtime otomatik güncellenmez; [SECURITY.md](../../SECURITY.md) geçerlidir.

## 2. Hazırlık commit'i ve etiket

Yalnız hazırlık yamasındaki dosyaları inceleyip stage edin:

```bat
git diff --check
git add pom.xml README.md CHANGELOG.md
git add documentation/en/setup-and-run.md documentation/tr/installation.md documentation/tr/setup-and-run.md
git add documentation/tr/release-checklist.md documentation/releases/v1.16.0.md
git add packaging/verify-viewer-resources.py packaging/windows/smoke-test.ps1
git diff --cached --stat
git commit -m "Prepare SweetCherry 1.16.0 release"
git push origin main
```

CI başarılı olduktan ve çalışma ağacı temiz olduktan sonra:

```bat
git status --short
git log -1 --oneline
git tag -l v1.16.0
git tag -a v1.16.0 -m "SweetCherry 1.16.0"
git push origin v1.16.0
```

`git tag -l` çıktı veriyorsa varolan etiketi tekrar oluşturmayın/taşımayın. Force push kullanmayın.

## 3. Etiketli kaynaktan paketleri oluştur

Actions → **Portable distribution (Windows builder)** → **Run workflow**:

- **Use workflow from:** `main` (hazırlık commit'i ve güncel paketleme tanımı).
- **source_ref:** `v1.16.0` (derlenecek kesin uygulama kaynağı).

Workflow özeti kaynak ve workflow commit'lerini ayrı gösterir. Uygulama kaynağı, POM ve JAR build bilgisi 1.16.0 olmalıdır. Başarılı görevin **sweetcherry-release-assets** artifact'ini indirin:

- `sweetcherry_1.16.0_all_os_portable.zip`
- `sweetcherry_1.16.0_all_os_portable_with_java_and_setup.exe`
- `sweetcherry-1.16.0-third_party_licences.zip`
- `sha256sums.txt`

Java'sız ZIP'te `runtime/` olmamalı; setup çıkarıldığında Windows runtime bulunmalı. `build-info.json` sürümü **1.16.0**, `packageRuntimeIncluded` ZIP için **false**, setup için **true** olmalı. Kaynak commit alanını `git rev-parse "v1.16.0^{commit}"` ile karşılaştırın. Yeni kılavuzlar, offline kaynaklar, filtre aracı ve lisanslar iki üründe de bulunmalı. Workflow'un gerçek kurucu/launcher smoke testi de başarılı olmalı.

## 4. Checksum ve son ürün kontrolü

Dört asset'in bulunduğu klasörde PowerShell:

```powershell
Get-Content .\sha256sums.txt | ForEach-Object {
    if ($_ -match '^([0-9a-fA-F]{64})\s+(.+)$') {
        $expected = $matches[1]; $file = $matches[2]
        if ((Get-FileHash -LiteralPath $file -Algorithm SHA256).Hash -ne $expected) { throw "SHA-256 mismatch: $file" }
        Write-Host "OK: $file"
    } else { throw "Invalid checksum line: $_" }
}
```

İki ürünü ayrı, yeni ve yazılabilir klasörlerde demo/kopya CTB ile deneyin. Login, veri kaynağı seçimi, restart, Word/Writer/PDF export ve yeni listeler/önizlemeleri kontrol edin. Özel veriyi taşırken aynı kullanıcı/tenant ve göreli CTB yollarını koruyun; mutlak yolları yeni konuma göre güncelleyin. Eski hash isimli filtreler için [taşınabilirlik kılavuzu](../en/portable-launching-and-saved-filters.md) geçerlidir.

Setup'ın çıkardığı klasörde:

```bat
runtime\bin\java.exe -version
```

Gerçek runtime sürümünü workflow özeti ve `build-info.json` ile karşılaştırın; mevcut politika en az `17.0.21.1` ister. Runtime klasörünü eski dosyalarla birleştirmeyin. Java'sız ZIP uygun ve güvenlik yamalı sistem Java'sı gerektirir. macOS/i386 için test edilmiş destek iddiası eklemeyin.

## 5. GitHub Release

Releases → **Draft a new release**:

- Tag: **v1.16.0**
- Title: **SweetCherry 1.16.0**
- Description: `documentation/releases/v1.16.0.md` içeriği.
- Assets: yukarıdaki dört dosya; kaynak yaması ürün asset'i değildir.

Son ürün kontrollerinden sonra **Set as a pre-release** kapalı, **Set as the latest release** açık → **Publish release**. İndirme bağlantılarını, etiket/commit eşleşmesini ve checksum'ları tekrar kontrol edin. Önceki release/etiketler değiştirilmez.
