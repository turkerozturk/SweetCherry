# Yerel dosya ve klasör düğümleri

`/settings` sayfasındaki **Dosya URL kök klasörü** alanına `C:\tmp`, `C:/tmp` veya `file:///C:/tmp` yazılabilir. Boş bırakılırsa SweetCherry'nin çalışma klasörü kullanılır. Etkin mutlak yol aynı sayfada gösterilir. Bu sayfadan kaydetme hemen uygulanır ve ayar dosyasına yazılır. `/system/settings` sayfasında aynı değişken `myapp.web-bookmarks.file-root` adıyla bulunur; oradan değişiklikler normal yeniden başlatma akışını kullanır.

Düğümü **Salt okunur** yapın ve içeriğini boş bırakın. Başlığa yerel mutlak yol veya file URL yazın. Yol, tarayıcının değil SweetCherry'nin çalıştığı bilgisayara aittir.

| Amaç | Kök ayarı | Düğüm başlığı |
| --- | --- | --- |
| Uygulama klasörü | Uygulama kendi klasöründe çalıştırıldıysa boş | `file:///C:/PROJELERIM/GITHUBSWEETCHERRY/SweetCherry` |
| Başka bir klasör | `C:/tmp` | `C:\tmp` veya `file:///C:/tmp` |
| Bir dosya | `C:/tmp` | `file:///C:/tmp/page.html` veya `C:\tmp\page.html` |

Yerel yollardaki boşluk, Unicode ve dosya adındaki # otomatik kodlanır. Hazır file URL içindeki kodlama korunur. Unix mutlak yolları da desteklenir. Uzak UNC/sunucu yetkileri desteklenmez.

Klasörler ad, tür, dosya boyutu ve değiştirilme tarihiyle tablo olarak listelenir. Alt klasörlere inilip dosya içerikleri okunmaz; satırlar çalıştırılabilir bağlantı değildir. Kök dışına çıkan bağlantıların hedef metadata bilgileri gösterilmez. Boş klasör için bilgi satırı vardır. Varsayılan 1000 kayıt sınırı, `myapp.web-bookmarks.max-directory-entries` ayarıyla 1–10000 arasında değiştirilebilir. Daha fazla kayıt varsa kesilme bilgisi gösterilir. Gösterilenler klasörler önce, ardından ada göre sıralanır.

Yerel erişim varsayılan kökte de yalnız ADMIN içindir. Kanonik kök sınırı korunur: uygulama klasörü dışında kalan `C:/tmp` için kökü değiştirmek gerekir. Birbirinden ayrı iki konumun ikisini de kapsamak için ortak üst klasör bilinçli olarak seçilmelidir; boş ayar tüm diske erişim anlamına gelmez.

Boş içerikli düğümde her ziyaret/yenilemede güncel liste gösterilir. **URL’den güncelle**, onayla listeyi CTB içine kaydeder; bundan sonra kayıtlı liste yeniden açıkça güncellenene kadar sabit kalır. Düğüm başlığı ve kilidi değiştirilmez. URL İçerikleri listesi yerel Windows/Unix yol başlıklarını da tanır.
