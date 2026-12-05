# Resimler üzerine çizim

**Resim galerisi** içinde yazılabilir bağlantı kullanan ADMIN, gömülü PNG, JPEG veya BMP resim ya da ek üzerindeki **Resim üzerine çiz** düğmesini açabilir. Sunucu ayrıca resmin gerçek, kilitsiz ve sistem yardımcı düğümü olmayan bir düğüme ait olduğunu kontrol eder. Galerideki diğer biçimlerdeki gömülü resimler de düğme gösterebilir; desteklenmeyen biçimde çizim açılmaz.

Editör CDN veya ek çizim kütüphanesi bağımlılığı olmadan tarayıcının yerel Canvas desteğini kullanır. Ok, dikdörtgen, elips, çizgi, serbest çizim, renk/kalınlık seçimi, geri/ileri alma ve sıfırlama vardır. Ekranda küçültülmüş gösterilse de koordinatlar ve çıktı özgün piksel boyutlarıyla çalışır. Canvas odaktayken Ctrl/Cmd+Z, Ctrl/Cmd+Y veya Shift+Z çizim geçmişini kullanır.

**Özgün resmi indir** ile düzenleme öncesi kopya alınabilir. **Kaydetmeden önce önizle** birleştirilmiş PNG'yi gösterir. Yalnız **Onayla ve resmin üzerine yaz** değiştirmeyi sunucuya gönderir; çizmek, önizlemeyi iptal etmek, devam etmek veya geri almak CTB'ye yazmaz. Sonuç, aynı `(node_id, offset)` kaydının `image.png` verisini değiştirir. PNG/gömülü resim dosya adı, anchor, justification, link ve resim zamanı korunur; adlı JPEG/BMP eklerin uzantısı `.png` olur; sahibi olan düğümün `ts_lastsave` değeri güncellenir. Shared occurrence görünümleri yeniden yüklenince aynı güncel resmi gösterir.

Kaydetmek çizimleri piksellerle birleştirir. Çizim katmanları ve editörün geri alma geçmişi kayıt/yeniden açma sonrasında korunmaz. Otomatik özgün resim arşivi oluşturulmaz; geri dönüş için indirilmiş özgün resmi veya CTB yedeğini koruyun. CTBLOGS açıksa nesne fingerprint'leriyle içerik düzenleme kaydı tutulur; eski binary resim arşivlenmez. Başarılı kayıttan sonra yeniden çizmek için **Editörü yeniden yükle**, galeriye/düğüme dönmek için ilgili bağlantı kullanılabilir.

Değiştirme için ADMIN, CSRF, güncel veritabanı belirteci, yazılabilir bağlantı, kilitsiz düğüm, açık onay ve değişmemiş revision gerekir. Revision kaynak resim verisini, ilgili resim metadata'sını ve düğüm içerik durumunu kapsar. Kaynak veritabanı kilidi/compare-and-swap ile tekrar kontrol edilir; resim ve düğüm zamanı tek transaction içinde güncellenir. Eski editör veya taşınmış/silinmiş/değişmiş resim üzerine yazılmaz. Hata sonrasında kaydedilmemiş çizim görünür kalır.

Yalnız 16 MiB, kenar başına 8192 piksel ve toplam 12 milyon piksel sınırlarındaki statik PNG, JPEG ve BMP kaynaklar kabul edilir. APNG, GIF/WebP/TIFF/SVG ve diğer biçimler, anchor, LaTeX/resim dışı ek, boyut değişikliği ve korumalı yardımcı düğümler reddedilir. PNG sunucuda decode edilip yeniden encode edilir; aynı anda açma/kayıt sayısı sınırlıdır. İlk sürümde metin etiketi, nesne seçip taşıma, kırpma ve boyutlandırma yoktur. Sıfırlama yalnız henüz kaydedilmemiş çizimleri kaldırır; açılmış resmin içine önceden birleşmiş pikselleri silmez.

JPEG/BMP kaynak açılırken PNG’ye dönüştürülür; kayıt daima PNG olur. Böylece yeniden kayıplı JPEG sıkıştırması yapılmaz ve çözülmüş pikseller korunur; dosya boyutu büyüyebilir. JPEG EXIF yönü (aynalama dahil) düzenlemeden önce uygulanır; dönüşüm diğer kaynak metadata’sını korumaz. Çıktı mevcut `image.png` BLOB alanında tutulur; şema değişmez.


## Okuma görünümündeki resimler

İçerik resmine tıklamak veya odaklanıp Enter/Space tuşuna basmak, ekranı kaplayan önizlemeyi açar. Kapat veya Escape aynı içerikte kalır ve odağı özgün resme döndürür. Araç çubuğunda özgün resmi yeni sekmede açma ve yazılabilir düğümlerde yönetici için yerel CTB resmini düzenleme seçenekleri bulunur. İkon placeholder’ları ve editör resimleri bu davranışa dahil değildir. Aynı origin içindeki split bölmesi önizlemeyi ana çalışma alanı üzerinde açar.

Düzenleme bağlantısı, başka düğümden gömülü resimler dahil gerçek kaynak resmini hedefler; dönüş adresi ise görüntülenen düğüm konumunu korur. Editörde düğümden gelindiyse **İçeriğe dön**, aksi halde galeri bağlantısı görünür. Başarılı kayıt otomatik olarak bu adrese döner; başarısız kayıt editörde kalır. Kaydedilmemiş değişiklik onayı, tenant/revision/CSRF kontrolleri ve salt okunur koruması sürer. Dönüş adresi yalnız bilinen yerel görünüm türleri ve sayısal düğüm kimlikleriyle oluşturulur; keyfi URL kabul edilmez.
