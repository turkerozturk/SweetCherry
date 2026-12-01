# URL kaynak önizlemesi ve içerik güncelleme

Başlığı URL olan salt okunur düğüm, içerik boşsa canlı ve etkisiz bir önizleme; doluysa kaydedilmiş içeriğini gösterir. Yazılabilir veritabanında ADMIN kullanıcısı için başlıkta **URL’den güncelle** düğmesi bulunur. Boş içerik de bu düğmeyle açıkça kaydedilebilir; GET sırasında veritabanına yazılmaz. Tree ve mobil okuyucu desteklenir, kompakt tree görünümünde düğmenin metni gizlenir.

Onaydan sonra kaynak indirilir ve mevcut içerik **nesneleriyle birlikte** değiştirilir. Resimler PNG, tablolar CherryTree tablosu olarak kaydedilir. Büyük tablolar parçalara ayrılır; CTB metin tabloları resim içeremediği için hücre içindeki resimler tablonun ardından gösterilir. İndirme sırasında düğüm değişmişse kayıt reddedilir. Hata durumunda eski içerik ve nesneler korunur. Kilit, ad, ikon, tag ve başlık stilleri korunur; modified tarihi güncellenir. Normal editörler kilitli düğümü düzenleyemez. Shared referansta asıl düğüm güncellenir. CTBLOGS açıksa değişiklik geçmişe kaydedilir.

HTTP(S), anonim FTP ve file:// desteklenir. RSS/feed HTTP(S) adreslerine yönlendirilir; düz metin ve XML beslemeleri metin olarak gösterilir. FTPS/SFTP veya WebDAV’a özgü taşıma desteği eklenmemiştir. Tarayıcı çerezleri, kimlik bilgileri ve proxy ayarları aktarılmaz; JavaScript çalıştırılmaz. Alınamayan resimlerin alternatif metni korunur ve kayıt sonrası adet bildirilir.

## Ayarlar

`/settings` sayfasındaki **Web User-Agent** boşsa her isteği yapan tarayıcının User-Agent başlığı kullanılır. Özel değer etkin harici application.yml dosyasına revizyon kontrolüyle yazılır ve hemen uygulanır. `/system/settings` üzerinden yapılan değişiklikler diğer ayarlar gibi yeniden başlatmayla uygulanır.

```yaml
myapp.web-import.user-agent: ''
myapp.web-bookmarks.allow-local: true
myapp.web-bookmarks.file-root: ''
```

ADMIN kullanıcısı localhost/yerel ağ ve farklı HTTP portlarındaki kaynakları görüntüleyebilir. `allow-local: false` bunu kapatır. Diğer okuyucular yalnız genel internet adreslerini kullanır. Link-local/metadata, multicast ve belirsiz adresler engellenir; DNS sonucu bağlantıya sabitlenir ve yönlendirmeler kontrol edilir. Yapıştırılan HTML bu yerel erişim kapsamını açamaz.

Boş file-root artık uygulamanın çalışma klasörünü kullanır. Örneğin `C:/Notes/web-pages` gibi başka bir kök klasör, yerel yol veya file:// adresiyle seçilebilir. Klasörlerde alt klasörlere inmeden sınırlı bir metadata tablosu gösterilir; desteklenen dosyaların normal önizlemesi korunur. Dosya ve göreli resim yolları bu klasörün gerçek yolu içinde kalır; uzak dosya sunucusu yetkileri ve klasörden kaçış engellenir. Dosya okuma yalnız ADMIN içindir; kaynak klasöre yazılmaz.

Editörün **URL’den içerik ekle** aracı ve onaylanan HTML yapıştırması aynı resim/tablo alma ve temizleme akışını kullanır. Mevcut byte/piksel/süre/toplam boyut sınırları korunur; yeni bir resim adedi sınırı yoktur. JavaScript ile sonradan oluşan içerik veya oturum çerezi gerektiren kaynaklar tarayıcı gibi yüklenmez. Kendinden imzalı HTTPS sertifikaları için doğrulama devre dışı bırakılmaz.

Ayırıcı düğmesi `~~~` etiketiyle nesne araç grubunun en solundadır; mevcut 33 karakterlik ayırıcıyı ekler. Düğüm özelliklerindeki **Salt okunur** kutusunun kilit ikonu seçime göre değişir.
