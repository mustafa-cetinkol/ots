package com.example.proje.data

import com.example.proje.model.BookAnswer

/**
 * 10. sınıf derslerine yardımcı, ÖTS için özgün hazırlanmış soru-cevap bankası.
 *
 * Buradaki sorular ve cevaplar MEB ders kitaplarının birebir kopyası değildir;
 * konu sırasına göre yazılmış özgün çalışma sorularıdır. Sayfa aralıkları konu
 * sırasına göre yaklaşık olarak verilmiştir, kitap baskısına göre değişebilir.
 * Öğrenciler kendi kitaplarındaki sayfa ve cevapları "Cevap Ekle" ile ekleyebilir.
 */

private fun unitAnswers(
    prefix: String,
    book: String,
    unit: String,
    page: String,
    vararg items: Pair<String, String>,
): List<BookAnswer> = items.mapIndexed { index, (question, answer) ->
    BookAnswer(
        id = "$prefix-${index + 1}",
        book = book,
        unit = unit,
        page = page,
        question = question,
        answer = answer,
        custom = false,
    )
}

val kGrade10AnswerBank: List<BookAnswer> = buildList {
    // ------------------------------------------------------------- Matematik
    addAll(
        unitAnswers(
            "mat-u1", "Matematik", "1. Ünite: Sayma ve Olasılık", "s. 12-26",
            "5 farklı kalem arasından 2'si kaç farklı şekilde seçilebilir?" to
                "Sıra önemli olmadığı için kombinasyon kullanılır: C(5,2) = 5·4 / (2·1) = 10 farklı seçim.",
            "4 kişi yan yana kaç farklı şekilde sıralanabilir?" to
                "Sıralama önemli olduğundan permütasyon kullanılır: 4! = 4·3·2·1 = 24 farklı sıralama.",
            "Hilesiz bir zar iki kez atılıyor. Üst yüzlerin aynı gelme olasılığı kaçtır?" to
                "Tüm durumlar 6·6 = 36'dır. Aynı gelen durumlar (1,1), (2,2), ..., (6,6) olmak üzere 6 tanedir. Olasılık = 6/36 = 1/6.",
        ),
    )
    addAll(
        unitAnswers(
            "mat-u2", "Matematik", "2. Ünite: Fonksiyonlar", "s. 44-60",
            "f(x) = 2x - 3 ise f(4) + f(-1) kaçtır?" to
                "f(4) = 2·4 - 3 = 5, f(-1) = 2·(-1) - 3 = -5 olur. Toplam 5 + (-5) = 0'dır.",
            "f(x) = 3x + 2 ve g(x) = x - 4 ise (f ∘ g)(5) kaçtır?" to
                "Önce g(5) = 5 - 4 = 1 bulunur. Sonra f(1) = 3·1 + 2 = 5 olur.",
            "f(x) = 2x + 1 fonksiyonunun tersi nedir?" to
                "y = 2x + 1 yazılıp x yalnız bırakılır: x = (y - 1)/2. x ile y yer değiştirilirse f⁻¹(x) = (x - 1)/2 olur.",
        ),
    )
    addAll(
        unitAnswers(
            "mat-u3", "Matematik", "3. Ünite: Polinomlar", "s. 78-94",
            "P(x) = x² - 3x + 4 polinomu için P(2) kaçtır?" to
                "x yerine 2 yazılır: P(2) = 2² - 3·2 + 4 = 4 - 6 + 4 = 2.",
            "P(x) = x³ + 2x² - 5x + 1 polinomunun x - 1 ile bölümünden kalan kaçtır?" to
                "Kalan teoremine göre kalan P(1)'dir: P(1) = 1 + 2 - 5 + 1 = -1.",
            "(x + 2)² ifadesinin açılımı nedir?" to
                "Özdeşlik (a + b)² = a² + 2ab + b² kullanılır: x² + 2·x·2 + 2² = x² + 4x + 4.",
        ),
    )
    addAll(
        unitAnswers(
            "mat-u4", "Matematik", "4. Ünite: İkinci Dereceden Denklemler", "s. 114-130",
            "x² - 5x + 6 = 0 denkleminin kökleri nedir?" to
                "Çarpanlara ayırma ile (x - 2)(x - 3) = 0 yazılır. Buradan x = 2 veya x = 3 bulunur.",
            "x² - 4x + 4 = 0 denkleminin diskriminantı ve kökü nedir?" to
                "Δ = b² - 4ac = (-4)² - 4·1·4 = 16 - 16 = 0'dır. Çift katlı kök x = -b/(2a) = 4/2 = 2'dir.",
            "Kökleri 2 ve -3 olan ikinci dereceden denklem nedir?" to
                "Kökler toplamı 2 + (-3) = -1, çarpımı 2·(-3) = -6'dır. Denklem x² - (toplam)x + çarpım = x² + x - 6 = 0 olur.",
        ),
    )

    // ---------------------------------------------------------------- Fizik
    addAll(
        unitAnswers(
            "fiz-u1", "Fizik", "1. Ünite: Elektrik ve Manyetizma", "s. 14-34",
            "6 V gerilim altındaki 2 Ω dirençten geçen akım kaç amperdir?" to
                "Ohm yasası I = V / R'dir. I = 6 / 2 = 3 A bulunur.",
            "3 Ω ve 6 Ω'luk iki direnç paralel bağlanırsa eşdeğer direnç kaç ohm olur?" to
                "1/R_e = 1/3 + 1/6 = 2/6 + 1/6 = 3/6 = 1/2 olduğundan R_e = 2 Ω olur.",
            "220 V gerilimle çalışan 1100 W gücündeki ütünün çektiği akım kaç amperdir?" to
                "P = V·I olduğundan I = P / V = 1100 / 220 = 5 A bulunur.",
        ),
    )
    addAll(
        unitAnswers(
            "fiz-u2", "Fizik", "2. Ünite: Dalgalar", "s. 52-72",
            "Frekansı 4 Hz, dalga boyu 0,5 m olan dalganın yayılma hızı kaç m/s'dir?" to
                "Dalga hızı v = λ·f bağıntısıyla bulunur: v = 0,5·4 = 2 m/s.",
            "Periyodu 0,02 s olan bir ses dalgasının frekansı kaç hertzdir?" to
                "Frekans periyodun tersidir: f = 1/T = 1/0,02 = 50 Hz.",
            "Bir yayda ilerleyen dalganın hızı neye bağlıdır?" to
                "İdeal bir yayda dalga hızı yalnızca yayın gerginliğine ve birim uzunluktaki kütlesine bağlıdır; kaynağın frekansına bağlı değildir.",
        ),
    )
    addAll(
        unitAnswers(
            "fiz-u3", "Fizik", "3. Ünite: Optik", "s. 86-108",
            "Düz aynada oluşan görüntünün özellikleri nelerdir?" to
                "Görüntü sanaldır, düzdür, cisimle aynı boydadır ve aynanın arkasında cisme eşit uzaklıkta oluşur; sağ-sol yer değiştirmiş görünür.",
            "Işık neden kırılmaya uğrar?" to
                "Işık farklı ortamlara geçerken ortamın kırıcılık indisine bağlı olarak hızı değişir; bu nedenle yüzey normaline göre yön değiştirir. Bu olaya kırılma denir.",
            "Odak uzaklığı 10 cm olan ince kenarlı merceğin önüne 30 cm uzaklığa bir cisim konuluyor. Görüntü mercekten kaç cm uzakta oluşur?" to
                "1/f = 1/d_o + 1/d_i bağıntısı kullanılır: 1/10 = 1/30 + 1/d_i, 1/d_i = 1/15, d_i = 15 cm bulunur.",
        ),
    )
    addAll(
        unitAnswers(
            "fiz-u4", "Fizik", "4. Ünite: Basınç ve Kaldırma Kuvveti", "s. 124-144",
            "Katı bir cismin yüzeye uyguladığı basınç nasıl hesaplanır?" to
                "Basınç P = F / A ile hesaplanır. Burada F dik kuvvet, A temas yüzey alanıdır; birimi pascal (Pa = N/m²) olur.",
            "Sıvı içindeki bir cisme etki eden kaldırma kuvveti neye bağlıdır?" to
                "Kaldırma kuvveti cismin yer değiştirdiği sıvının ağırlığına eşittir; sıvının yoğunluğuna ve cismin sıvı içindeki batan hacmine bağlıdır. Cismin kendi yoğunluğuna bağlı değildir.",
            "Deniz seviyesinden yükseldikçe açık hava basıncı nasıl değişir?" to
                "Yükseldikçe üstteki hava sütununun ağırlığı azaldığı için açık hava basıncı azalır.",
        ),
    )

    // ---------------------------------------------------------------- Kimya
    addAll(
        unitAnswers(
            "kim-u1", "Kimya", "1. Ünite: Temel Kanunlar ve Hesaplamalar", "s. 12-32",
            "Kütlenin korunumu kanununu kısaca açıklar mısın?" to
                "Bir kimyasal tepkimede tepkimeye giren maddelerin toplam kütlesi, oluşan ürünlerin toplam kütlesine eşittir. Atomlar yok olmaz, sadece yeniden düzenlenir.",
            "0,5 mol H₂O kaç gramdır? (H = 1, O = 16)" to
                "Su için molar kütle M = 2·1 + 16 = 18 g/mol'dür. Kütle = mol × molar kütle = 0,5·18 = 9 gramdır.",
            "2 mol CO₂ molekülünde toplam kaç mol oksijen atomu bulunur?" to
                "Her CO₂ molekülünde 2 oksijen atomu vardır. 2 mol CO₂'de 2·2 = 4 mol oksijen atomu bulunur.",
        ),
    )
    addAll(
        unitAnswers(
            "kim-u2", "Kimya", "2. Ünite: Karışımlar", "s. 50-72",
            "Homojen ve heterojen karışım arasındaki fark nedir?" to
                "Homojen karışımlarda bileşenler her noktada aynı özelliktedir ve tek faz gibi görünür (tuzlu su). Heterojen karışımlarda ise farklı fazlar vardır ve bileşenler gözle ayırt edilebilir (kumlu su).",
            "20 g tuz 180 g suda tamamen çözünüyor. Çözeltinin kütlece yüzde derişimi kaçtır?" to
                "Çözelti kütlesi 20 + 180 = 200 g'dır. Yüzde derişim = (20/200)·100 = %10 olur.",
            "Tuzlu suyu suyundan ayırmak için hangi yöntem kullanılır?" to
                "Kaynama noktası farkından yararlanılan basit damıtma kullanılır. Su buharlaştırılıp yoğunlaştırılır, kapta tuz kalır.",
        ),
    )
    addAll(
        unitAnswers(
            "kim-u3", "Kimya", "3. Ünite: Asitler, Bazlar ve Tuzlar", "s. 92-112",
            "pH değeri 3 olan bir çözelti asidik midir, bazik midir?" to
                "25 °C'de pH < 7 olan çözeltiler asidik, pH > 7 olanlar baziktir. pH = 3 olduğu için çözelti asidiktir.",
            "Asit ile baz tepkimesine ne denir ve hangi ürünler oluşur?" to
                "Bu tepkimeye nötrleşme (nötralleşme) denir. Genellikle tuz ve su oluşur.",
            "Turnusol kâğıdı asit ve baz çözeltilerinde hangi rengi alır?" to
                "Asidik çözeltide kırmızıya, bazik çözeltide maviye döner. Nötr çözeltide belirgin değişim olmaz.",
        ),
    )
    addAll(
        unitAnswers(
            "kim-u4", "Kimya", "4. Ünite: Kimya Her Yerde", "s. 130-148",
            "Sabun ve deterjanlar kiri nasıl temizler?" to
                "Amfifilik yapıları sayesinde bir uçları suyla, diğer uçları yağ/kirle etkileşir. Kir parçacıklarını sarıp misel oluşturarak suda uzaklaştırılmasını sağlarlar.",
            "Polimer nedir? İki örnek ver." to
                "Küçük monomer birimlerinin birbirine bağlanmasıyla oluşan çok büyük moleküllere polimer denir. Polietilen ve PVC örnek verilebilir.",
            "Sert suyun evde ve sanayide ne gibi zararları vardır?" to
                "Kireç tortusu oluşturur, sabunun temizleme verimini düşürür, ısıtıcı ve kazanlarda verim kaybına yol açar. İyon değiştirici veya kireç-soda yöntemiyle yumuşatılabilir.",
        ),
    )

    // -------------------------------------------------------------- Biyoloji
    addAll(
        unitAnswers(
            "bio-u1", "Biyoloji", "1. Ünite: Hücre Bölünmeleri", "s. 14-36",
            "Mitoz bölünmenin temel görevi nedir?" to
                "Vücut hücrelerinde kromozom sayısını koruyarak büyümeyi, yaraların onarılmasını ve doku yenilenmesini sağlar. Sonuçta ana hücreyle genetik olarak özdeş iki hücre oluşur.",
            "Mayoz bölünmede kromozom sayısı nasıl değişir?" to
                "DNA bir kez eşlenir, hücre iki kez bölünür. Kromozom sayısı yarıya iner (2n → n) ve dört farklı üreme hücresi oluşur.",
            "Krossing-over hangi evrede gerçekleşir ve neden önemlidir?" to
                "Mayoz I'in profaz I evresinde homolog kromozomların kardeş olmayan kromatitleri arasında parça değişimi olur. Bu olay genetik çeşitliliği artırır.",
        ),
    )
    addAll(
        unitAnswers(
            "bio-u2", "Biyoloji", "2. Ünite: Kalıtımın Genel İlkeleri", "s. 54-78",
            "Aa × Aa çaprazlamasında Aa genotipli birey oluşma olasılığı nedir?" to
                "Punnett karesinde AA, Aa, Aa, aa oluşur. Aa genotipi 4 durumdan 2'sinde görülür; olasılık 2/4 = %50'dir.",
            "Mendel'in ayrılma ilkesini kısaca açıklar mısın?" to
                "Bir karakteri belirleyen aleller mayoz sırasında birbirinden ayrılarak farklı gametlere gider. Döllenmede her ebeveynden bir alel gelir.",
            "X'e bağlı çekinik bir hastalık neden erkeklerde daha sık görülür?" to
                "Erkeklerde cinsiyet kromozomları XY olduğundan hastalık geni taşıyan tek bir X bile hastalığın görülmesine yeter. Kadınlarda XX olduğu için ikinci X sağlıklı gen taşıyabilir.",
        ),
    )
    addAll(
        unitAnswers(
            "bio-u3", "Biyoloji", "3. Ünite: Ekosistem Ekolojisi", "s. 96-118",
            "Besin zincirinde üst basamaklara doğru enerji neden azalır?" to
                "Her basamakta canlıların solunumla enerji tüketmesi ve ısı kaybı nedeniyle enerjinin önemli bir kısmı kaybolur. Bu yüzden üst basamaklara aktarılan enerji yaklaşık onda bire düşer.",
            "Üretici, tüketici ve ayrıştırıcıya birer örnek ver." to
                "Üretici: yeşil bitkiler ve algler. Tüketici: otçul veya etçil hayvanlar (geyik, kurt). Ayrıştırıcı: bakteri ve mantarlar.",
            "Karbon döngüsünde fotosentez ve solunumun rolü nedir?" to
                "Fotosentez atmosferdeki CO₂'yi kullanarak organik madde üretir. Solunum, yanma ve ayrışma ise organik maddelerdeki karbonu CO₂ olarak atmosfere geri verir.",
        ),
    )
    addAll(
        unitAnswers(
            "bio-u4", "Biyoloji", "4. Ünite: Güncel Çevre Sorunları", "s. 130-146",
            "Sera etkisi nedir?" to
                "Atmosferdeki gazların Dünya'dan yayılan ısının bir kısmını tutmasıdır. Doğal sera etkisi yaşam için gereklidir; sera gazlarının artışı küresel ısınmaya yol açar.",
            "Asit yağmurlarının oluşumunda hangi gazlar etkilidir?" to
                "Fosil yakıtların yakılmasıyla salınan kükürt dioksit (SO₂) ve azot oksitler (NOₓ) havadaki su buharıyla tepkimeye girerek sülfürik ve nitrik asit oluşturur; yağışlarla yeryüzüne iner.",
            "Geri dönüşümün çevreye katkıları nelerdir?" to
                "Atık miktarını azaltır, ham madde ve enerji tüketimini düşürür, doğal kaynakların korunmasına yardımcı olur ve çevre kirliliğini azaltır.",
        ),
    )

    // ------------------------------------------------- Türk Dili ve Edebiyatı
    addAll(
        unitAnswers(
            "tde-u1", "Türk Dili ve Edebiyatı", "1. Ünite: Hikâye", "s. 12-30",
            "Hikâyede olay örgüsü ne demektir?" to
                "Olayların neden-sonuç ilişkisi içinde giriş, gelişme ve sonuç bölümlerine göre düzenlenmesidir. Kişiler arasındaki çatışmalar olay örgüsünü ilerletir.",
            "Hikâye ile roman arasındaki temel fark nedir?" to
                "Hikâye daha kısa bir türdür ve genellikle tek bir olay ya da çatışma çevresinde yoğunlaşır. Roman daha uzundur; daha çok kişi, mekân, zaman ve yan olay içerir.",
            "Durum hikâyesi ile olay hikâyesi arasındaki farkı açıkla." to
                "Olay (Maupassant) hikâyesinde merak uyandıran belirgin bir olay örgüsü ve genellikle çarpıcı bir son vardır. Durum (Çehov) hikâyesinde belirli bir an, atmosfer ve duygu öne çıkar; son kesin olarak bağlanmayabilir.",
        ),
    )
    addAll(
        unitAnswers(
            "tde-u2", "Türk Dili ve Edebiyatı", "2. Ünite: Şiir", "s. 42-62",
            "Şiirde ahengi sağlayan unsurlar nelerdir?" to
                "Ölçü, uyak, redif, aliterasyon, asonans, kelime tekrarları ve dizeler arasındaki ses akışı ahengi oluşturan başlıca unsurlardır.",
            "Redif nedir?" to
                "Dize sonlarında uyaktan sonra aynen tekrarlanan ek, kelime veya kelime gruplarına redif denir. Redif tek başına uyak sayılmaz; uyakla birlikte değerlendirilir.",
            "Metafor (istiare) sanatı nasıl yapılır?" to
                "Bir kavramı, benzerlik ilgisi kurarak başka bir kavramın adıyla anlatma sanatıdır. Örneğin ömrü anlatırken \"yol\" kelimesini kullanmak bir metafor olabilir.",
        ),
    )
    addAll(
        unitAnswers(
            "tde-u3", "Türk Dili ve Edebiyatı", "3. Ünite: Roman", "s. 74-96",
            "Romanın yapı unsurları nelerdir?" to
                "Konu, tema, olay örgüsü, kişiler, mekân, zaman, anlatıcı ve bakış açısı romanın temel yapı unsurlarıdır.",
            "Romanlarda anlatıcı bakış açıları nasıl sınıflandırılır?" to
                "İlahi (her şeyi bilen), kahraman (birinci ağız), gözlemci (dışarıdan izleyen) ve çoğul bakış açısı gibi türlerle sınıflandırılır.",
            "Realizm akımının roman anlayışı nedir?" to
                "Gerçeğin gözleme dayanarak, olağanüstü ögelerden uzak, kişilerin toplumsal çevresiyle birlikte yansıtılmasını savunur. Olaylar arasında neden-sonuç bağı kurulur.",
        ),
    )
    addAll(
        unitAnswers(
            "tde-u4", "Türk Dili ve Edebiyatı", "4. Ünite: Tiyatro", "s. 108-128",
            "Trajedi ile komedi arasındaki temel fark nedir?" to
                "Trajedide ciddi ve soylu konular, yüce duygular ve genellikle acıklı bir son işlenir. Komedide insanların ve toplumun gülünç yanları eleştirel bir bakışla sahneye taşınır.",
            "Tiyatroda dramatik yapıyı oluşturan temel unsurlar nelerdir?" to
                "Serim, düğüm ve çözüm bölümleri ile oyun kişileri, diyaloglar, sahne, dekor, kostüm, ışık ve ses gibi sahne ögeleri dramatik yapıyı oluşturur.",
            "Bir metnin sahnelenmesi sırasında hangi görevler vardır?" to
                "Yönetmen oyunun yorumunu ve sahne düzenini belirler; oyuncular rolleri canlandırır; dekor, kostüm, ışık ve ses ekipleri sahne atmosferini hazırlar.",
        ),
    )

    // ---------------------------------------------------------------- Tarih
    addAll(
        unitAnswers(
            "tar-u1", "Tarih", "1. Ünite: Tarih ve Zaman", "s. 10-24",
            "Birinci el kaynak nedir? İki örnek ver." to
                "Olayın yaşandığı döneme ait, o dönemden kalan kaynaklardır. Kitabe, sikke, ferman, mektup ve günlük örnek verilebilir.",
            "Tarih araştırmalarında kronoloji neden önemlidir?" to
                "Olayları zaman sırasına koymak, hangi olayın hangisinden önce gerçekleştiğini ve olaylar arasındaki neden-sonuç ilişkilerini doğru kurmayı sağlar.",
            "Tarih bilimi başka hangi bilimlerden yararlanır? İki örnek açıkla." to
                "Arkeoloji, kazı ve buluntularla maddi kültürü inceler. Coğrafya ise olayların geçtiği yerin iklim ve yer şekli özelliklerini anlamaya yardımcı olur. Nümismatik para, epigrafi yazıtlar konusunda tarihçiye katkı sağlar.",
        ),
    )
    addAll(
        unitAnswers(
            "tar-u2", "Tarih", "2. Ünite: İlk ve Orta Çağlarda Türk Dünyası", "s. 38-58",
            "Orhun Yazıtları'nın tarihî önemi nedir?" to
                "Göktürklerden kalan ilk yazılı Türkçe belgelerdir. Devlet anlayışı, halka sesleniş, savaşlar ve yönetim hakkında doğrudan bilgi verir.",
            "Göktürk Devleti'nin kuruluşu ve önemi hakkında bilgi ver." to
                "552'de Bumin Kağan tarafından kurulmuştur. Türk adının bir devlet adı olarak kullanıldığı ilk Türk devleti kabul edilir.",
            "Uygurların yerleşik hayata geçişteki rolü nedir?" to
                "Mani dini etkisiyle yerleşik hayata geçmiş, şehirler kurmuş, tarım ve ticareti geliştirmişlerdir. Matbaa ve kâğıt kullanımında da ilerlemişlerdir.",
        ),
    )
    addAll(
        unitAnswers(
            "tar-u3", "Tarih", "3. Ünite: İslam Dünyası ve Türkler", "s. 70-90",
            "Talas Savaşı'nın (751) Türk tarihi açısından sonucu nedir?" to
                "Abbasilerle Karluklar arasında kurulan yakınlık Türklerin İslamiyet'i tanıma ve kabul etme sürecini hızlandırdı. Savaş sonrası kâğıt yapımı İslam dünyasına yayıldı.",
            "Karahanlıların Türk-İslam kültürüne katkıları nelerdir?" to
                "İslamiyet'i benimseyen ilk büyük Türk devletidir. Türkçeyi resmî dil olarak kullanmış, Türk-İslam sentezinin ilk örneklerini vermiş; Kutadgu Bilig gibi eserler bu dönemde yazılmıştır.",
            "Büyük Selçuklu Devleti nasıl kuruldu?" to
                "Tuğrul ve Çağrı Beyler 1037'de Merv merkezli olarak devleti kurdular. 1040 Dandanakan Savaşı'nda Gaznelileri yenerek bağımsız ve güçlü bir devlet hâline geldiler.",
        ),
    )
    addAll(
        unitAnswers(
            "tar-u4", "Tarih", "4. Ünite: Beylikten Devlete Osmanlı", "s. 104-124",
            "Osmanlı Beyliği'nin kurulduğu bölgenin avantajları nelerdi?" to
                "Bizans sınırında olması gaza ve fetih imkânı sağlıyordu. Göç yolları üzerindeydi; ahiler, Türkmenler ve dervişlerle dayanışma içindeydi. Coğrafi konumu savunmaya elverişliydi.",
            "Rumeli'ye geçiş Osmanlılar için neden önemlidir?" to
                "Balkanlarda geniş topraklar kazanıldı; iskân politikasıyla elde edilen yerler kalıcı hâle getirildi. Tımar sistemi ve vergi düzeniyle askerî ve ekonomik güç arttı.",
            "İstanbul'un fethinin dünya tarihi açısından sonucu nedir?" to
                "Orta Çağ'ın sonu ve Yeni Çağ'ın başlangıcı kabul edilir. Bizans İmparatorluğu yıkılmış, Osmanlı Devleti imparatorluk hâline gelmiş ve ticaret yollarının önemi değişmiştir.",
        ),
    )

    // -------------------------------------------------------------- Coğrafya
    addAll(
        unitAnswers(
            "cog-u1", "Coğrafya", "1. Ünite: Doğal Sistemler", "s. 12-36",
            "Litosfer, atmosfer, hidrosfer ve biyosfer neyi ifade eder?" to
                "Sırasıyla yer kabuğunu (taş küre), hava örtüsünü, su küreyi ve canlıların yaşadığı canlılar küresini ifade eder. Bu küreler birbiriyle etkileşim hâlindedir.",
            "İzohips haritalarında eğrilerin sıklaşması neyi gösterir?" to
                "Eş yükselti eğrileri birbirine yaklaştığında yükseltinin kısa mesafede değiştiği, yani eğimin arttığı anlaşılır. Eğrilerin seyrekleşmesi ise eğimin azaldığını gösterir.",
            "Dünya'nın şeklinin sonuçlarına iki örnek ver." to
                "Ekvatorda güneş ışınları daha dik geldiği için iklim kuşakları oluşur. Yer çekimi kutuplarda daha fazladır; ayrıca aynı anda farklı yerlerde farklı yerel saatler yaşanır.",
        ),
    )
    addAll(
        unitAnswers(
            "cog-u2", "Coğrafya", "2. Ünite: Beşerî Sistemler", "s. 50-72",
            "Aritmetik nüfus yoğunluğu nasıl hesaplanır?" to
                "Toplam nüfus, ülkenin veya bölgenin yüzölçümüne (km²) bölünür. Sonuç km² başına düşen kişi sayısını verir.",
            "Göçlere yol açan itici ve çekici nedenler nelerdir?" to
                "İtici nedenler işsizlik, savaş, doğal afet ve baskı gibi insanları bulunduğu yerden ayrılmaya iten etkenlerdir. Çekici nedenler iş, eğitim, sağlık, güvenlik ve daha iyi yaşam olanaklarıdır.",
            "Kır ve kent yerleşmeleri arasındaki temel farklar nelerdir?" to
                "Kır yerleşmelerinde nüfus azdır, tarım ve hayvancılık öne çıkar, doğal çevreyle ilişki güçlüdür. Kentlerde nüfus yoğundur; sanayi, ticaret ve hizmet sektörleri gelişmiştir.",
        ),
    )
    addAll(
        unitAnswers(
            "cog-u3", "Coğrafya", "3. Ünite: Ekonomik Faaliyetler", "s. 88-108",
            "Tarım faaliyetlerini etkileyen doğal faktörler nelerdir?" to
                "İklim (sıcaklık ve yağış), toprağın verimliliği, yer şekilleri ve eğim, sulama için su kaynaklarının varlığı tarımı etkileyen başlıca doğal faktörlerdir.",
            "Sanayinin kuruluş yerini etkileyen faktörler nelerdir?" to
                "Hammaddeye yakınlık, ulaşım imkânları, enerji kaynakları, iş gücü, pazar, sermaye ve devlet teşvikleri sanayi tesislerinin yer seçiminde etkilidir.",
            "Turizmin ülke ekonomisine katkıları nelerdir?" to
                "Döviz girdisi sağlar, istihdam oluşturur, ulaşım ve konaklama gibi altyapı yatırımlarını artırır. Ayrıca ülkenin kültürel ve doğal değerlerinin tanıtımına katkı sunar.",
        ),
    )
    addAll(
        unitAnswers(
            "cog-u4", "Coğrafya", "4. Ünite: Türkiye'de Doğal Afetler", "s. 122-140",
            "Deprem öncesinde alınabilecek önlemler nelerdir?" to
                "Sağlam zemin seçilmeli, yapı denetimi yapılmalı, binalar güçlendirilmeli, tahliye planı ve afet çantası hazırlanmalıdır. Halk deprem anında nasıl davranacağı konusunda eğitilmelidir.",
            "Erozyonu artıran insan etkinlikleri nelerdir?" to
                "Eğimli arazilerde ormanların tahrip edilmesi, aşırı otlatma, yanlış sürüm yöntemleri ve anız yakma toprağın bitki örtüsünden yoksun kalmasına ve erozyonun hızlanmasına yol açar.",
            "Sel ve taşkın zararlarını azaltmak için neler yapılabilir?" to
                "Dere yatakları yapılaşmadan korunmalı, havzalarda ağaçlandırma yapılmalı, baraj, kanal ve menfez gibi düzenlemelerle suyun akışı kontrol edilmeli ve erken uyarı sistemleri kurulmalıdır.",
        ),
    )

    // --------------------------------------------------------------- İngilizce
    addAll(
        unitAnswers(
            "eng-u1", "İngilizce", "1. Ünite: School Life", "s. 10-24",
            "\"What do you do after school?\" sorusuna nasıl cevap verilir?" to
                "Örnek: \"I usually do my homework and then play basketball with my friends.\" Rutin anlatıldığı için geniş zaman kullanılır.",
            "Present simple ile present continuous arasındaki fark nedir?" to
                "Present simple alışkanlıkları, rutinleri ve genel doğruları anlatır. Present continuous ise konuşma anında süren ya da geçici olan eylemleri anlatır.",
            "\"She ... (study) for the exam now.\" cümlesindeki boşluğu doldur." to
                "\"is studying\" gelmelidir. \"now\" zaman ifadesi ve öznenin \"she\" olması present continuous gerektirir.",
        ),
    )
    addAll(
        unitAnswers(
            "eng-u2", "İngilizce", "2. Ünite: Plans and Dreams", "s. 32-46",
            "\"be going to\" yapısı hangi durumlarda kullanılır?" to
                "Önceden kararlaştırılmış planlar ve elimizdeki kanıtlara dayanan tahminler için kullanılır. Örnek: \"We are going to visit our grandparents this weekend.\"",
            "\"I think it ... (rain) tomorrow.\" cümlesini tamamla." to
                "\"will rain\" kullanılır. \"I think\" ifadesi kişisel tahmin bildirdiği için \"will\" uygundur.",
            "\"What are you going to be when you grow up?\" sorusuna örnek bir cevap ver." to
                "Örnek: \"I'm going to be a computer engineer because I love coding and technology.\"",
        ),
    )
    addAll(
        unitAnswers(
            "eng-u3", "İngilizce", "3. Ünite: Legendary Figures", "s. 54-68",
            "Past simple ve past continuous aynı cümlede nasıl kullanılır?" to
                "Arka planda süren eylem past continuous, onu kesen kısa eylem past simple ile anlatılır. Örnek: \"While I was reading, the phone rang.\"",
            "\"Nasreddin Hodja ... (live) in Akşehir.\" cümlesini tamamla." to
                "\"lived\" gelmelidir. Geçmişte tamamlanmış bir durum anlatıldığı için past simple kullanılır.",
            "Bir efsanevi kişiyi tanıtırken hangi bilgiler verilir?" to
                "Kişinin adı, yaşadığı dönem ve yer, bilinen özellikleri, önemli başarıları ve onunla ilgili kısa bir hikâye ya da anekdot anlatılır.",
        ),
    )
    addAll(
        unitAnswers(
            "eng-u4", "İngilizce", "4. Ünite: Ancient Civilizations", "s. 76-90",
            "\"used to\" yapısı neyi anlatır?" to
                "Geçmişte düzenli olarak yapılan ancak artık yapılmayan alışkanlık ve durumları anlatır. Örnek: \"People used to write on clay tablets.\"",
            "\"The pyramids ... (build) in ancient Egypt.\" cümlesini edilgen çatıyla tamamla." to
                "\"were built\" gelmelidir. Geçmişte yapılmış edilgen bir eylem için \"was/were + past participle\" kullanılır.",
            "\"Ancient\" kelimesinin anlamı nedir?" to
                "Çok eski çağlara ait, antik, tarih öncesi ya da ilk çağlardan kalmış anlamına gelir. Örnek: \"ancient civilizations\" = antik uygarlıklar.",
        ),
    )

    // --------------------------------------------------------------- Felsefe
    addAll(
        unitAnswers(
            "fel-u1", "Felsefe", "1. Ünite: Felsefeyi Tanıma", "s. 10-26",
            "Felsefe nedir?" to
                "Gerçekliği, bilgiyi, değerleri ve insanın varoluşunu akla dayalı, sistemli ve eleştirel biçimde sorgulayan düşünme etkinliğidir.",
            "Felsefe ile bilim arasındaki temel farklar nelerdir?" to
                "Felsefe daha genel ve kavramsal sorular sorar; yanıtlarını akıl yürütme ve tutarlılıkla arar. Bilim ise deney ve gözlemle sınanabilen sınırlı olayları inceler ve sonuçlarını olgulara dayandırır.",
            "Felsefenin alt dallarından üçünü yaz." to
                "Ontoloji (varlık felsefesi), epistemoloji (bilgi felsefesi), etik (ahlak felsefesi), estetik, siyaset felsefesi ve mantık alt dallardan bazılarıdır.",
        ),
    )
    addAll(
        unitAnswers(
            "fel-u2", "Felsefe", "2. Ünite: Felsefenin Temel Konuları", "s. 38-58",
            "Ontoloji hangi soruları inceler?" to
                "Varlığın ne olduğu, hangi varlık türlerinin bulunduğu, varlığın temel nitelikleri ve oluş-değişim sorunlarını inceler.",
            "Bilginin oluşumunda akıl ve deneyin rolü nedir?" to
                "Rasyonalistler bilginin kaynağı olarak akla öncelik verir. Empiristler duyu ve deneyi esas alır. Kritisistler ise bilginin hem akıl hem deneyle sınırlar içinde kurulduğunu savunur.",
            "Etikte ödev ahlakı ile fayda ahlakı arasındaki fark nedir?" to
                "Ödev ahlakı bir eylemi niyetine ve evrensel ilkeye uygunluğuna göre değerlendirir. Fayda ahlakı ise eylemin sonuçlarını ve sağladığı yararı ölçüt alır.",
        ),
    )
    addAll(
        unitAnswers(
            "fel-u3", "Felsefe", "3. Ünite: Felsefi Akımlar", "s. 70-90",
            "Rasyonalizm ve empirizmin önemli temsilcileri kimlerdir?" to
                "Rasyonalizmin önemli temsilcileri Descartes, Spinoza ve Leibniz'dir. Empirizmin önemli temsilcileri Locke, Berkeley ve Hume'dur.",
            "Varoluşçuluğun temel sorusu nedir?" to
                "İnsanın önce var olup sonra kendi özünü özgür seçimleriyle oluşturduğu düşüncesinden hareketle yaşamın anlamı, özgürlük ve sorumluluk sorularını ele alır.",
            "Kuşkuculuk (septisizm) nedir?" to
                "Kesin bilgiye ulaşmanın mümkün olup olmadığını sorgulayan, her yargıdan şüphe edilebileceğini ve kesinlik iddialarının temellendirilmesi gerektiğini savunan yaklaşımdır.",
        ),
    )

    // ------------------------------------------- Din Kültürü ve Ahlak Bilgisi
    addAll(
        unitAnswers(
            "din-u1", "Din Kültürü ve Ahlak Bilgisi", "1. Ünite: Allah'ın Varlığı ve Birliği", "s. 12-28",
            "Tevhid inancı ne demektir?" to
                "Allah'ın tek olduğuna, eşi ve benzeri bulunmadığına, yaratmada ve ibadette ortağı olmadığına inanmaktır. İslam inancının en temel ilkesidir.",
            "Evrendeki düzenin Allah'ın varlığına işaret etmesi hangi delil türüyle açıklanır?" to
                "Evrendeki ölçü, uyum ve amaçlılıktan hareket eden düzen ve amaç (teleolojik) deliliyle açıklanır. Kâinattaki hassas dengeler bir düzenleyicinin varlığına işaret eder.",
            "Fıtrat kavramı neyi ifade eder?" to
                "İnsanın doğuştan sahip olduğu yaratılış özelliklerini ve özellikle inanma, iyiyi arama eğilimini ifade eder.",
        ),
    )
    addAll(
        unitAnswers(
            "din-u2", "Din Kültürü ve Ahlak Bilgisi", "2. Ünite: Hz. Muhammed ve Gençlik", "s. 40-56",
            "Hz. Muhammed'in gençlere verdiği önem hakkında neler söylenebilir?" to
                "Genç sahabeleri eğitmiş, onlara görev ve sorumluluk vermiştir. Gençlere güvenmeyi, cesaretli olmayı, merhameti ve istişareyi öğütlemiştir.",
            "Gençlerin zararlı alışkanlıklardan korunmasında aile ve çevrenin rolü nedir?" to
                "Aile sevgi, güven ve tutarlı örnek davranışla genci desteklemeli; arkadaş çevresi ve okul iş birliğiyle zararlı alışkanlıklara karşı bilinç kazandırılmalıdır.",
            "\"Emr-i bi'l-ma'ruf nehy-i ani'l-münker\" ifadesi ne anlama gelir?" to
                "İyiliği emredip kötülükten sakındırmak demektir. Müslümanların toplumda iyiliğin yayılması ve kötülüğün önlenmesi için sorumluluk almasını ifade eder.",
        ),
    )
    addAll(
        unitAnswers(
            "din-u3", "Din Kültürü ve Ahlak Bilgisi", "3. Ünite: İslam Düşüncesinde Yorumlar", "s. 68-86",
            "İslam düşüncesinde fıkhî yorumların ortaya çıkış nedenleri nelerdir?" to
                "İslamiyet'in yayıldığı yeni coğrafyalarda karşılaşılan kültürler ve yeni hukuki meseleler, Kur'an ve sünnet ışığında çözüm arayışlarını gerekli kılmıştır.",
            "Tasavvufi yorumun temel amacı nedir?" to
                "İnsanın nefsini arındırıp kalbini Allah sevgisiyle doldurmasını, iç disiplin kazanarak manevi olgunluğa ulaşmasını amaçlar.",
            "İslam düşüncesindeki yorum farklılıklarının nedenleri nelerdir?" to
                "Ayet ve hadislerin anlaşılmasında farklı yöntemler kullanılması, hadislerin kabul ölçütlerinin değişmesi ve bölgesel-kültürel koşullar yorum farklılıklarına yol açmıştır.",
        ),
    )
    addAll(
        unitAnswers(
            "din-u4", "Din Kültürü ve Ahlak Bilgisi", "4. Ünite: Aile ve Din", "s. 96-112",
            "İslam dininde ailenin önemi nedir?" to
                "Aile toplumun temel yapı taşıdır. Sevgi, sadakat, karşılıklı hak ve sorumluluk bilinciyle huzurlu bireyler ve sağlıklı bir nesil yetişir.",
            "Komşuluk haklarından üçünü yaz." to
                "Komşunun selamını almak, ihtiyaç duyduğunda yardımına koşmak, hastalandığında ziyaret etmek, gıybetini yapmamak ve onu rahatsız etmemek komşuluk haklarındandır.",
            "Kul hakkı kavramını açıkla." to
                "İnsanların birbirleri üzerinde doğuştan ya da karşılıklı ilişkilerden doğan haklarıdır. İslam'a göre kul hakkı ihlali, hak sahibi helal etmedikçe affa uğramaz; bu yüzden özen gösterilmelidir.",
        ),
    )
}
