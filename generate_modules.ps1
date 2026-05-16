$modules = @(
    @("cara-daftar-floq", "Cara Daftar Floq", "plankton", 5, "Pelajari cara daftar akun di Floq, verifikasi identitas, dan mulai transaksi."),
    @("apa-itu-altcoin", "Apa Itu Altcoin?", "plankton", 5, "Mengenal jenis-jenis koin selain Bitcoin."),
    @("apa-itu-crypto-pair", "Apa Itu Crypto Pair", "plankton", 5, "Memahami pasangan perdagangan di pasar kripto."),
    @("apa-itu-cryptocurrency", "Apa Itu Cryptocurrency?", "plankton", 5, ""),
    @("apa-itu-bitcoin", "Apa Itu Bitcoin?", "plankton", 5, ""),
    @("panduan-lengkap-menggunakan-floq", "Panduan Lengkap Menggunakan Floq", "plankton", 5, ""),
    @("spot-trading-vs-futures-trading", "Spot Trading vs Futures Trading", "plankton", 5, ""),
    @("apa-itu-trading", "Apa Itu Trading", "plankton", 5, ""),
    @("jenis-order-dalam-trading-kriptopto", "Jenis Order dalam Trading Kripto", "plankton", 5, ""),
    @("sumber-riset-trading", "Sumber Riset Trading", "plankton", 5, ""),
    @("mengenal-trading-view", "Mengenal TradingView", "plankton", 5, ""),
    @("keamanan-aset-kripto", "Keamanan Aset Kripto", "plankton", 5, ""),

    @("memahami-market-bubble", "Memahami Market Bubble", "dolphin", 5, ""),
    @("memahami-rasio-risiko-dan-imbal-hasil", "Memahami Rasio Risiko dan Imbal Hasil", "dolphin", 7, ""),
    @("memahami-price-action", "Memahami Price Action", "dolphin", 7, ""),
    @("mental-game-dalam-trading", "Mental Game dalam Trading", "dolphin", 6, ""),
    @("mindset-trading", "Mindset Trading", "dolphin", 7, ""),
    @("mengelola-emosi-saat-trading", "Mengelola Emosi Saat Trading", "dolphin", 6, ""),
    @("memahami-psikologi-pasar", "Memahami Psikologi Pasar", "dolphin", 7, ""),
    @("memahami-bull-market-dan-bear-market", "Memahami Bull Market dan Bear Market", "dolphin", 8, ""),
    @("memahami-market-cap-circulating-supply-max-supply", "Memahami Market Cap & Supply", "dolphin", 8, ""),
    @("perbedaan-antara-currency-asset-token-dan-unique-crypto", "Perbedaan Currency, Asset, Token", "dolphin", 7, ""),
    @("istilah-dan-jargon-dalam-dunia-cryptocurrency", "Istilah & Jargon Kripto", "dolphin", 6, ""),
    @("investasi-jangka-panjang-dalam-cryptocurrency", "Investasi Jangka Panjang", "dolphin", 6, ""),
    @("pengelolaan-risiko-kerugian-dan-pentingnya-position-sizing", "Pengelolaan Risiko & Position Sizing", "dolphin", 7, ""),
    @("trading-jangka-pendek-vs-jangka-panjang", "Short Term vs Long Term Trading", "dolphin", 7, ""),
    @("menentukan-level-support-dan-resistance", "Menentukan Level Support & Resistance", "dolphin", 7, ""),

    @("cara-menentukan-tren-harga-dengan-trend-line", "Cara Menentukan Tren Harga dengan Trend Line", "dolphin", 6, ""),
    @("pola-siklus", "Pola Siklus", "dolphin", 7, ""),
    @("memahami-siklus-pasar", "Memahami Siklus Pasar", "dolphin", 5, ""),
    @("mengenali-pola-dalam-indikator", "Mengenali Pola dalam Indikator", "dolphin", 7, ""),
    @("price-action-dan-struktur-volume", "Price Action dan Struktur Volume", "dolphin", 6, ""),
    @("ranging-dan-trending-market", "Ranging dan Trending Market", "dolphin", 7, ""),
    @("memahami-false-breakout-penekanan-harga-pump-dump-dan-periode-konsolidasi-dalam-trading-kripto", "False Breakout, Pump & Dump, Konsolidasi", "dolphin", 7, ""),
    @("memahami-pola-trending-dan-Reversal", "Memahami Pola Trending dan Reversal", "dolphin", 6, ""),
    @("pola-candlestick", "Pola Candlestick", "dolphin", 9, ""),
    @("menemukan-pola-tren-dan-memprediksi-breakout-atau-konsolidasi-di-chart", "Pola Tren & Prediksi Breakout", "dolphin", 6, ""),

    @("memahami-volume-pada-fase-siklus-pasar", "Memahami Volume pada Fase Siklus Pasar", "whale", 5, ""),
    @("mengukur-price-action-dan-siklus-waktu", "Mengukur Price Action dan Siklus Waktu", "whale", 5, ""),
    @("menguasai-alat-fibonacci", "Menguasai Alat Fibonacci", "whale", 5, ""),
    @("mengulangi-aturan-pola-tren", "Mengulangi Aturan Pola Tren", "whale", 5, ""),
    @("waktu-terbaik-masuk-dan-keluar-pasar", "Waktu Terbaik Masuk dan Keluar Pasar", "whale", 5, ""),
    @("membedakan-pullback-dan-reversal", "Membedakan Pullback dan Reversal", "whale", 5, ""),
    @("membedakan-koreksi-dan-pemulihan", "Membedakan Koreksi dan Pemulihan", "whale", 5, ""),
    @("forecast-untuk-rencana-trading", "Forecast untuk Rencana Trading", "whale", 5, ""),
    @("zona-akumulasi-ideal", "Zona Akumulasi Ideal", "whale", 5, "")
)

foreach ($module in $modules) {
    $id = $module[0]
    $title = $module[1]
    $level = $module[2]
    $time = $module[3]
    $desc = $module[4]

    $filePath = "app/src/main/assets/modul/$level/$id.md"
    
    if ($desc -eq "") {
        $desc = "Pelajari lebih lanjut tentang $title di modul ini."
    }

    $content = @"
---
title: $title
level: $level
estimatedTime: $time
---
$desc

## Pengantar
Modul **$title** disusun khusus untuk tingkat **$level**. Di sini Anda akan memahami konsep dan langkah praktis yang dapat diterapkan langsung.

### Poin Utama
- Memahami dasar-dasar $title
- Strategi dan implementasi yang relevan
- Manajemen risiko yang wajib diperhatikan

## Rangkuman
Tabel ringkasan berikut menunjukkan matriks konsep ${title}:

| Aspek | Deskripsi | Status |
|---|---|---|
| Konsep | Fundamental $title | Esensial |
| Implementasi | Cara menggunakan $title dalam trading | Praktis |
| Risiko | Mengelola potensi kerugian | Wajib |

*Teruslah berlatih, dan jangan lupa untuk selalu melakukan riset mandiri (DYOR).*
"@

    Set-Content -Path $filePath -Value $content -Encoding UTF8
}
