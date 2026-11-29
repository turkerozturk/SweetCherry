# Düğüm başlığı stilleri ve shared işaretleri

Düğüm özelliklerinde Kalın, İtalik, Altı çizili ve Üstü çizili seçenekleri bağımsız olarak veya birlikte kullanılabilir. İçerik yerine düğüm adı biçimlendirilir. Shared düğümler asıl düğümün biçimini gösterir; özellikleri asıl düğümden düzenleyin.

Ağaçta shared referanslar çerçeveli küçük `ref`, referansları bulunan asıl düğümler `orig` üst simgesiyle belirtilir. Açıklamalar hover ve ekran okuyucular için çevrilmiştir. İşaretler temanın metin rengini kullanır; mor `#` tag işareti ve başlık içindeki `{{...}}` sembollerinden ayrıdır. Kaydedilen ada veya dışa aktarılan dosya adına eklenmezler. Gezinme yolu tercihi asıl düğümün tıklanabilir shared-ID listesini kontrol etmeye devam eder.

Stiller ağaçta, kayıtlı arama dallarında, okuma başlıklarında, standart kardeş/çocuk gezinmesinde, yer imlerinde, gelişmiş aramada, Mermaid/Markmap hızlı haritalarında, düğüm/alt ağaç PDF başlıklarında ve Freeplane çıktısında gösterilir.

CTB şeması değişmez. CherryTree ile aynı `is_richtxt` bitleri kullanılır: kalın 1, italik 27, altı çizili 28, üstü çizili 29. Diğer özellikler değiştirilirken yeni stiller korunur. Bu desteği içermeyen eski CherryTree sürümleri stilleri göstermez ve özellik kaydında silebilir. Aynı stilleri düzenlemek için upstream 4902af4 değişikliğini içeren bir CherryTree sürümü kullanın.
