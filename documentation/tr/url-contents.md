# URL İçerikleri

**Görünüm modu → Notları keşfet → URL İçerikleri**, salt okunur olan ve başlığı HTTP(S), RSS/feed, FTP(S), SFTP ya da WebDAV(S) protokolüyle başlayan düğümleri listeler. Protokol karşılaştırması büyük/küçük harf duyarsızdır. Shared referansların ID ve üst düğüm konumu kendilerine; ad, metin ve salt okunur bilgisi asıl düğüme aittir.

Son eklenen/değiştirilenler tablosu, satır sınırı, sıralama ve bilgi çekmecesi kullanılır. Liste açılırken URL'lere bağlanılmaz. Mevcut güvenli HTTP(S) web önizlemesi değişmez; diğer protokoller için yeni önizleme desteği eklenmez.

Ağaçta seçilen satır görünür alanın dışındaysa ağaç o satıra kaydırılır. Asıl/shared kısayolları, tarayıcı geçmişi ve etkin split bölmesi bunu kullanır. İçerikteki odak ve kaydırma konumu bağımsız kalır. Zaten görünür satır için dikey kaydırma yapılmaz.

Liste artık boş ve dolu kaynak düğümlerini birlikte gösterir. **İçerik var mı?** sütunu, kayıtlı `node.txt` içinde boşluk dışı metin bulunup bulunmadığını belirtir; sonuçlara metnin veya eklerin kendisi yüklenmez. `http:example.org Açıklama` biçimindeki HTTP/HTTPS kısaltmaları da listelenir. Diğer listeleme, sıralama, satır sınırı ve shared occurrence kuralları korunur.
