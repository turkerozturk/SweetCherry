# Word ve LibreOffice Writer dışa aktarımı

Düğümün **Export / Dışa aktar** menüsünde **Word / LibreOffice Writer** grubundan **Düğümü dışa aktar…** veya **Düğümü ve alt düğümleri dışa aktar…** seçilir. PDF ile ortak sihirbazda **Word (.docx)** ve **LibreOffice Writer (.odt)** biçimleri vardır. Writer metin belgesinin uzantısı `.odt` olur; `.odf` değildir.

Kağıt/yön, renkler, düğüm başlıkları, başlıklarla gezinme, dosya adı üstbilgisi, sayfa numaraları, metadata, nesne seçimi, bağlantıları içerik olarak gösterme ve sürekli/yeni sayfa akışı PDF ile ortaktır. Alt düğümlü belgede bağlantılı içindekiler listesi eklenebilir. Yalnız başarılı dışa aktarımın seçenekleri hatırlanır; tercihler PDF/Word/Writer arasında paylaşılır. Veritabanı ve kaynak dosyalar değiştirilmez.

Metin ve tablolar düzenlenebilir. Temel yazı biçimleri, başlık stilleri, yazı/zemin renkleri, hizalama, listeler, kod metni, boşluklar ve satır sonları korunur. Listelerin madde işaretleri/sayıları görünür metin olarak yazılır. Resimler ve LaTeX önizlemeleri PNG olarak gömülür. CherryTree ve Font Awesome sembolleri de resme dönüştürüldüğünden okuyucuya ikon fontu kurmak gerekmez; normal Unicode sembolleri metin olarak kalır. Belge içi bağlantılar yer imleriyle çalışır. Web bağlantıları tıklanabilir; betikler, uzak resimler, dosya bağlantıları, makrolar veya çalıştırılabilir ekler alınmaz/indirilmez. Bilinmeyen sembol placeholder'ları mevcut PDF davranışı gibi metin kalır.

Rich text, Markdown, HTML ve düz/kod metni PDF ile aynı hazırlama akışını kullanır. Shared occurrence asıl düğümün içeriğini alırken kendi alt düğüm hiyerarşisi ve sırası korunur. Bağlantılı içerik kaynak etiketi olmadan inline açılır ve PDF ile aynı özyineleme sınırlarına tabidir. Resim, kod kutusu, tablo ve LaTeX seçimleri uygulanır. Ek dosyalar çalıştırılabilir belge nesnesi olarak gömülmez; mevcut etiketleriyle gösterilir.

DOCX varolan Apache POI bağımlılığıyla, ODT yerel ODF 1.3 paketi olarak oluşturulur. Sunucuda Word/LibreOffice, çevrimiçi dönüştürücü veya yeni bağımlılık gerekmez. `myapp.pdf` sınırları ve aynı anda tek dışa aktarım izni PDF ile paylaşılır.

Amaç düzenlenebilir belge üretmektir; PDF ile birebir sayfalama beklenmemelidir. Karmaşık CSS, tipografi, iç içe liste stilleri ve tablo yerleşimi farklı olabilir. İçindekiler bağlantı listesi statiktir. Sayfa numarası alanlarını Word/Writer açılışta veya alanlar güncellendiğinde hesaplar. Uzun içerik sayfalara akar; temel tablo satır/sütun birleştirmeleri korunur. Normal metin fontları gömülmez; okuyucuda gerekli Unicode karakterlerini kapsayan fontlar kullanılmalıdır.

Testler DOCX'i yeniden açmayı ve OOXML belge şemasını, ODT ZIP/XML yapısını, gömülü resimleri, tabloları, bağlantı/yer imlerini, boşlukları, sayfa ayarlarını, tenant/CSRF korumasını, shared düğümleri ve sınırları kapsar. ODT örneğinin içerik/stil/metadata/manifest dosyaları ayrıca resmi ODF 1.3 şemalarıyla doğrulandı. Masaüstü Word/Writer görünümünü kendi belgelerinizle kontrol edebilirsiniz.

Ek yapısal sınırlar: 256 düzeyden derin içerik, 1000 sütunu veya birleştirmeler açıldığında 100.000 hücreyi aşan tablolar reddedilir. Hatalı ve üst üste binen tablo birleştirmeleri sınırsız döngüye neden olmaz.
