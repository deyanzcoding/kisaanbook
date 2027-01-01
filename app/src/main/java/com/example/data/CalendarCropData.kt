package com.example.data

import com.example.model.CalendarCropGuide
import com.example.model.MonthInfo
import com.example.model.Province

object CalendarCropData {

    private fun guide(
        id: String,
        name: String,
        nameUrdu: String,
        namePashto: String,
        category: String,
        sowingDates: String,
        sowingDatesUrdu: String,
        sowingDatesPashto: String,
        seedWindowDays: Int,
        durationDays: String,
        harvest: String,
        harvestUrdu: String,
        harvestPashto: String,
        seedRate: String,
        varieties: List<String>,
        soilTip: String,
        soilTipUrdu: String,
        soilTipPashto: String,
        fertTip: String,
        fertTipUrdu: String,
        fertTipPashto: String
    ) = CalendarCropGuide(
        id = id,
        name = name,
        nameUrdu = nameUrdu,
        namePashto = namePashto,
        category = category,
        sowingDates = sowingDates,
        sowingDatesUrdu = sowingDatesUrdu,
        sowingDatesPashto = sowingDatesPashto,
        seedSowingWindowDays = seedWindowDays,
        cropDurationDays = durationDays,
        harvestWindow = harvest,
        harvestWindowUrdu = harvestUrdu,
        harvestWindowPashto = harvestPashto,
        seedRatePerAcre = seedRate,
        varieties = varieties,
        soilAndWaterTip = soilTip,
        soilAndWaterTipUrdu = soilTipUrdu,
        soilAndWaterTipPashto = soilTipPashto,
        fertilizerTip = fertTip,
        fertilizerTipUrdu = fertTipUrdu,
        fertilizerTipPashto = fertTipPashto
    )

    // Reusable rich crop templates adjusted with month-specific windows
    private fun wheatLate(m: String) = guide(
        "wheat_$m", "Wheat (Late)", "گندم (پچھیتی)", "غنم (وروستي)", "Cereal",
        "Dec 1 – Dec 20", "1 تا 20 دسمبر", "د دسمبر 1 – 20", 20, "130 – 145 Days",
        "Apr 25 – May 10", "25 اپریل تا 10 مئی", "د اپرېل 25 – مۍ 10", "55–60 kg / Acre",
        listOf("Fakhar-e-Bhakkar", "Akbar-19", "Pirsabak-21"),
        "Increase seed rate to 55–60 kg/acre for late sowing. First irrigation 20–25 days after sowing.",
        "پچھیتی بوائی کے لیے بیج 55 تا 60 کلو فی ایکڑ رکھیں۔ پہلا پانی 20 تا 25 دن بعد لگائیں۔",
        "د وروستي کرلو لپاره 55–60 کیلو تخم په جریب وکاروئ. لومړۍ اوبه 20–25 ورځې وروسته ورکړئ.",
        "Apply 1.5 bags DAP at sowing and split 2 bags Urea across 1st and 2nd irrigation.",
        "بوائی کے وقت 1.5 بوری ڈی اے پی اور پہلے و دوسرے پانی پر 2 بوری یوریا دیں۔",
        "د کرلو پر مهال 1.5 بوجۍ DAP او په لومړي او دویم ځل اوبو 2 بوجۍ یوریا واچوئ."
    )

    private fun wheatMain(dates: String, urDates: String, psDates: String, win: Int) = guide(
        "wheat_main", "Wheat (Main Rabi)", "گندم (موسم ربیع)", "غنم (د مني کر)", "Cereal",
        dates, urDates, psDates, win, "145 – 160 Days",
        "Apr 10 – Apr 30", "10 تا 30 اپریل", "د اپرېل 10 – 30", "50 kg / Acre",
        listOf("Akbar-19", "Dilkhush-20", "Pirsabak-21", "Subhani-21"),
        "Sow in well-prepared Rauni (wattar) soil. Irrigate at crown root (21 days), tillering, booting, and milking.",
        "اچھی وتر زمین میں بوائی کریں۔ 21 دن، شگوفے، گوبھ اور دودھیا حالت پر پانی لگائیں۔",
        "په نرمه او لمده خاوره کې یې وکرئ. په 21 ورځو، غوټه او د دانې په شیدو کې اوبه ورکړئ.",
        "1.5–2 bags DAP + 1 bag SOP at sowing; 1 bag Urea at 1st irrigation and 1 bag at booting.",
        "بوائی پر 1.5 بوری ڈی اے پی، 1 بوری پوٹاش؛ پہلے پانی اور گوبھ پر 1، 1 بوری یوریا۔",
        "په کرلو کې 1.5 بوجۍ DAP او 1 بوجۍ پوټاش؛ وروسته په اوبو کې یوریا ورکړئ."
    )

    private fun barleyCrop(dates: String, urDates: String, psDates: String) = guide(
        "barley", "Barley (Jau)", "جو", "اوربشې", "Cereal",
        dates, urDates, psDates, 25, "120 – 135 Days",
        "Mar 25 – Apr 15", "25 مارچ تا 15 اپریل", "د مارچ 25 – اپرېل 15", "35–40 kg / Acre",
        listOf("Haider-93", "Jau-87", "Sultan-17"),
        "Tolerates light and saline soils; requires only 2–3 irrigations across the season.",
        "ہلکی اور کلراٹھی زمین میں کامیاب؛ پورے سیزن میں صرف 2 سے 3 پانی درکار ہوتے ہیں۔",
        "په سپکه او مالګینه خاوره کې هم وده کوي؛ یوازې 2 تر 3 ځله اوبه غواړي.",
        "1 bag DAP at sowing and 0.5 bag Urea with first irrigation.",
        "بوائی پر 1 بوری ڈی اے پی اور پہلے پانی پر آدھی بوری یوریا۔",
        "د کرلو پر مهال 1 بوجۍ DAP او لومړیو اوبو سره نیمه بوجۍ یوریا."
    )

    private fun mustardCrop(dates: String, urDates: String, psDates: String) = guide(
        "mustard", "Mustard / Canola", "سرسوں / کینولا", "شړشم / کینولا", "Oilseed",
        dates, urDates, psDates, 25, "130 – 145 Days",
        "Mar 15 – Apr 5", "15 مارچ تا 5 اپریل", "د مارچ 15 – اپرېل 5", "2 – 2.5 kg / Acre",
        listOf("Punjab Sarson", "Faisal Canola", "Super Canola"),
        "Sow in 45 cm rows in fine seedbed. Thin extra plants 20 days after emergence.",
        "باریک تیار زمین میں ڈیڑھ فٹ قطاروں میں کاشت کریں۔ 20 دن بعد چھدرائی کریں۔",
        "په نرمه ځمکه کې په قطارونو کې وکرئ. تر شنه کېدو 20 ورځې وروسته یې خال خال کړئ.",
        "1 bag DAP + 0.5 bag Urea at sowing; Sulphur boosts oil content.",
        "بوائی پر 1 بوری ڈی اے پی اور آدھی بوری یوریا؛ سلفر تیل کی مقدار بڑھاتا ہے۔",
        "د کرلو پر وخت 1 بوجۍ DAP او سلفر د تېلو اندازه زیاتوي."
    )

    private fun peasCrop(dates: String, urDates: String, psDates: String) = guide(
        "peas", "Green Peas", "مٹر", "مټر", "Vegetable / Pulse",
        dates, urDates, psDates, 25, "85 – 105 Days",
        "Jan 20 – Mar 15", "20 جنوری تا 15 مارچ", "د جنوري 20 – مارچ 15", "30–35 kg / Acre",
        listOf("Climax Improved", "Meteor", "Sarsabz"),
        "Sow on both sides of 75 cm ridges. Light irrigation every 10–12 days during pod filling.",
        "ڈھائی فٹ پٹڑیوں کے دونوں کناروں پر کاشت کریں۔ پھلیاں بنتے وقت 10 دن بعد ہلکا پانی دیں۔",
        "د 75 سانتي مترو پټیو دواړو غاړو ته یې وکرئ. په هرو 10 ورځو کې سپکې اوبه ورکړئ.",
        "1 bag DAP + 0.5 bag Urea + 0.5 bag Potash at bed preparation.",
        "تیاری کے وقت 1 بوری ڈی اے پی، آدھی بوری یوریا اور آدھی بوری پوٹاش۔",
        "د پټیو جوړولو پر مهال 1 بوجۍ DAP او نیمه بوجۍ پوټاش وکاروئ."
    )

    private fun onionCrop(dates: String, urDates: String, psDates: String, isNursery: Boolean) = guide(
        "onion_$isNursery", if (isNursery) "Onion (Nursery)" else "Onion (Transplant)", if (isNursery) "پیاز (پنیری)" else "پیاز (منتقلی)", if (isNursery) "پیاز (بزغلی)" else "پیاز (نېال)", "Vegetable",
        dates, urDates, psDates, 25, "125 – 145 Days",
        "Apr 20 – May 30", "20 اپریل تا 30 مئی", "د اپرېل 20 – مۍ 30", "3–4 kg Seed / Acre",
        listOf("Phulkara", "Swat-1", "Desi Red"),
        "Transplant 45–50 day old seedlings at 10 cm spacing on raised beds with frequent light watering.",
        "45 دن کی پنیری 10 سینٹی میٹر فاصلے پر پٹڑیوں پر منتقل کریں اور ہلکا پانی دیتے رہیں۔",
        "45 ورځنی بزغلی په پټیو کې په 10 سانتي واټن کښېږدئ او پرله پسې اوبه ورکړئ.",
        "1.5 bags DAP + 1 bag SOP at transplanting; split Nitrogen in early bulb growth.",
        "منتقلی پر 1.5 بوری ڈی اے پی اور 1 بوری پوٹاش؛ بلب بنتے وقت نائٹروجن دیں۔",
        "د نېال پر وخت DAP او پوټاش ورکړئ."
    )

    private fun cottonCrop(dates: String, urDates: String, psDates: String) = guide(
        "cotton", "Cotton (Kapas)", "کپاس", "پنبه", "Cash Crop",
        dates, urDates, psDates, 30, "165 – 185 Days",
        "Sep 15 – Nov 20", "15 ستمبر تا 20 نومبر", "د سپتمبر 15 – نومبر 20", "6–8 kg Delinted / Acre",
        listOf("IUB-13", "MNH-886", "BS-15", "FH-142"),
        "Sow on ridges 75 cm apart; gap-fill within 7 days. Monitor whitefly and pink bollworm weekly.",
        "75 سینٹی میٹر پٹڑیوں پر کاشت کریں۔ سفید مکھی اور گلابی سنڈی کی ہفتہ وار نگرانی کریں۔",
        "په 75 سانتي پټیو کې یې وکرئ. هره اونۍ د سپینې مچۍ او چینجي څارنه وکړئ.",
        "1.5 bags DAP at sowing; 2.5 bags Urea + 1 bag SOP split during squaring & boll formation.",
        "بوائی پر 1.5 بوری ڈی اے پی؛ ڈوڈی بنتے وقت 2.5 بوری یوریا اور 1 بوری پوٹاش۔",
        "په کرلو کې DAP او د غوټۍ پر وخت یوریا او پوټاش واچوئ."
    )

    private fun sugarcaneCrop(dates: String, urDates: String, psDates: String) = guide(
        "sugarcane", "Sugarcane (Kamad)", "کماد / گنا", "ګني", "Cash Crop",
        dates, urDates, psDates, 30, "300 – 330 Days",
        "Nov 15 – Mar 15", "15 نومبر تا 15 مارچ", "د نومبر 15 – مارچ 15", "80–100 Maunds Setts / Acre",
        listOf("CPF-250", "HSF-240", "CP-77-400", "Mardan-93"),
        "Treat 2–3 bud setts with fungicide before planting in 90–120 cm deep trenches.",
        "2 سے 3 آنکھوں والے ٹکڑوں کو فنجی سائیڈ لگا کر 3 تا 4 فٹ کھیلیوں میں کاشت کریں۔",
        "د ګني قلمې له درملو وروسته په ژورو لښتیو کې کښېږدئ.",
        "2 bags DAP + 1.5 bags SOP basal; 3 bags Urea in 3 splits by June.",
        "بوائی پر 2 بوری ڈی اے پی، 1.5 بوری پوٹاش؛ جون تک 3 قسطوں میں 3 بوری یوریا۔",
        "د کرلو پر مهال DAP او پوټاش او تر جون پورې 3 بوجۍ یوریا."
    )

    private fun maizeCrop(isSpring: Boolean, dates: String, urDates: String, psDates: String) = guide(
        "maize_$isSpring", if (isSpring) "Spring Maize" else "Autumn Maize", if (isSpring) "بہاریہ مکئی" else "موسمی مکئی", if (isSpring) "د پسرلي جوار" else "د مني جوار", "Cereal",
        dates, urDates, psDates, 25, "95 – 110 Days",
        if (isSpring) "May 25 – Jun 20" else "Oct 15 – Nov 10",
        if (isSpring) "25 مئی تا 20 جون" else "15 اکتوبر تا 10 نومبر",
        if (isSpring) "د مۍ 25 – جون 20" else "د اکتوبر 15 – نومبر 10",
        "8–10 kg Hybrid / Acre",
        listOf("Pioneer P1429", "DK-6789", "YH-1898", "Azam"),
        "Plant 20 cm apart on 75 cm ridges. Never allow water stress at tasseling and silking.",
        "پٹڑیوں پر 8 انچ کے فاصلے پر لگائیں۔ سٹہ اور بال نکلتے وقت پانی کی کمی نہ ہونے دیں۔",
        "په پټیو کې په 20 سانتي واټن وکرئ. د ګل پر وخت اوبه مه پرې کوئ.",
        "2 bags DAP + 1 bag SOP + Zinc at sowing; 2.5 bags Urea in 3 splits.",
        "بوائی پر 2 بوری ڈی اے پی، 1 بوری پوٹاش اور زنک؛ 2.5 بوری یوریا 3 قسطوں میں۔",
        "په کرلو کې DAP، پوټاش او زنک؛ او 2.5 بوجۍ یوریا په 3 برخو کې."
    )

    private fun riceCrop(isNursery: Boolean, dates: String, urDates: String, psDates: String) = guide(
        "rice_$isNursery", if (isNursery) "Rice (Nursery)" else "Rice (Transplant)", if (isNursery) "چاول (پنیری)" else "چاول (لوائی)", if (isNursery) "وريجې (بزغلی)" else "وريجې (نېال)", "Cereal",
        dates, urDates, psDates, 25, "115 – 135 Days",
        "Oct 1 – Nov 15", "1 اکتوبر تا 15 نومبر", "د اکتوبر 1 – نومبر 15", "5–6 kg Seed / Acre",
        listOf("Super Basmati", "Kissan Basmati", "Basmati-515", "IRRI-6"),
        "Transplant 25–30 day seedlings at 9×9 inch spacing in puddled standing water (2–3 inches).",
        "25 تا 30 دن کی پنیری 9×9 انچ فاصلے پر کدو کی گئی زمین میں 2 تا 3 انچ پانی میں لگائیں۔",
        "25–30 ورځنی بزغلی په خټه شوې ځمکه کې په 9×9 انچه واټن ولګوئ.",
        "1.5 bags DAP + 1 bag SOP + 5 kg Zinc Sulphate at transplanting; 2 bags Urea split.",
        "لوائی پر 1.5 بوری ڈی اے پی، 1 بوری پوٹاش اور 5 کلو زنک سلفیٹ؛ 2 بوری یوریا۔",
        "د نېال پر مهال DAP، پوټاش او زنک واچوئ."
    )

    private fun potatoCrop(dates: String, urDates: String, psDates: String) = guide(
        "potato", "Potato (Aloo)", "آلو", "کچالو", "Tuber Crop",
        dates, urDates, psDates, 25, "95 – 115 Days",
        "Jan 20 – Feb 25", "20 جنوری تا 25 فروری", "د جنوري 20 – فبروري 25", "1000–1200 kg Seed / Acre",
        listOf("Desiree", "Mozika", "Sante", "Asterix"),
        "Plant whole certified tubers on 75 cm ridges. Earth up at 30 days and protect from late blight.",
        "تصدیق شدہ آلو 75 سینٹی میٹر پٹڑیوں پر لگائیں۔ 30 دن بعد مٹی چڑھائیں۔",
        "باوري تخم په 75 سانتي پټیو کې وکرئ. 30 ورځې وروسته پرې خاوره واړوئ.",
        "2 bags DAP + 2 bags SOP + 2 bags Urea; Potash is vital for tuber size.",
        "2 بوری ڈی اے پی، 2 بوری پوٹاش اور 2 بوری یوریا استعمال کریں۔",
        "2 بوجۍ DAP، 2 بوجۍ پوټاش او 2 بوجۍ یوریا وکاروئ."
    )

    private fun tomatoCrop(dates: String, urDates: String, psDates: String) = guide(
        "tomato", "Tomato", "ٹماٹر", "رومی بانجان", "Vegetable",
        dates, urDates, psDates, 25, "90 – 110 Days",
        "May 1 – Jul 15", "1 مئی تا 15 جولائی", "د مۍ 1 – جولای 15", "150–200 g Seed / Acre",
        listOf("Rio Grande", "Sahil", "Nadir", "Roma"),
        "Transplant nursery seedlings onto raised beds. Stake tall varieties and irrigate evenly.",
        "پنیری پٹڑیوں پر منتقل کریں اور یکساں وقفے سے پانی دیں۔",
        "بزغلی په پټیو کې ولګوئ او په منظمه توګه اوبه ورکړئ.",
        "1.5 bags DAP + 1 bag SOP basal; Calcium Nitrate prevents blossom end rot.",
        "بوائی پر 1.5 بوری ڈی اے پی اور 1 بوری پوٹاش؛ پھل بنتے وقت کیلشیم نائٹریٹ دیں۔",
        "په کرلو کې DAP او پوټاش او د مېوې پر مهال کلسیم نایټرېټ ورکړئ."
    )

    private fun garlicCrop(dates: String, urDates: String, psDates: String) = guide(
        "garlic", "Garlic (Lehsan)", "لہسن", "هوګه", "Spice / Bulb",
        dates, urDates, psDates, 25, "150 – 170 Days",
        "Apr 1 – Apr 25", "1 تا 25 اپریل", "د اپرېل 1 – 25", "250–300 kg Cloves / Acre",
        listOf("NARC-G1", "Lehsan Gulabi", "Swat White"),
        "Plant healthy cloves upright 10 cm apart in well-drained loam. Mulch to suppress weeds.",
        "صحت مند تریاں 10 سینٹی میٹر فاصلے پر سیدھی لگائیں اور جڑی بوٹیاں صاف رکھیں۔",
        "روغې پلې په 10 سانتي واټن نېغې کښېږدئ او واښه یې پاک وساتئ.",
        "1.5 bags DAP + 1 bag SOP + well-rotted FYM at soil prep.",
        "تیاری کے وقت 1.5 بوری ڈی اے پی، 1 بوری پوٹاش اور گلی سڑی گوبر کھاد۔",
        "د ځمکې تیاري پر مهال DAP، پوټاش او حیواني سره واچوئ."
    )

    private fun chickpeaCrop(dates: String, urDates: String, psDates: String) = guide(
        "chickpea", "Chickpea (Chana)", "چنا", "نخوځ", "Pulse",
        dates, urDates, psDates, 25, "140 – 155 Days",
        "Apr 1 – Apr 20", "1 تا 20 اپریل", "د اپرېل 1 – 20", "30–35 kg / Acre",
        listOf("Bittal-2016", "Noor-2019", "Thal-2020"),
        "Best suited for rainfed (barani) sandy loam soils; avoid excess moisture at flowering.",
        "بارانی ریتلے علاقوں کے لیے بہترین؛ پھول آتے وقت زیادہ پانی سے بچائیں۔",
        "د للمي شګلنو سیمو لپاره غوره ده؛ د ګل پر وخت له ډېرو اوبو یې وساتئ.",
        "1 bag DAP + 0.5 bag SOP at sowing; inoculate seed with Rhizobium.",
        "بوائی پر 1 بوری ڈی اے پی اور آدھی بوری پوٹاش استعمال کریں۔",
        "د کرلو پر وخت 1 بوجۍ DAP او نیمه بوجۍ پوټاش واچوئ."
    )

    private fun okraCrop(dates: String, urDates: String, psDates: String) = guide(
        "okra", "Okra (Bhindi)", "بھنڈی", "بامیه", "Vegetable",
        dates, urDates, psDates, 25, "55 – 75 Days",
        "May 15 – Sep 30", "15 مئی تا 30 ستمبر", "د مۍ 15 – سپتمبر 30", "8–10 kg / Acre",
        listOf("Sabz Pari", "Pusa Sawani", "Anamika"),
        "Soak seed 12 hours before sowing on 60 cm ridges. Pick pods every 2–3 days once bearing starts.",
        "بوائی سے 12 گھنٹے پہلے بیج بھگوئیں۔ پھل شروع ہونے پر ہر 2 سے 3 دن بعد چنائی کریں۔",
        "له کرلو 12 ساعته مخکې تخم لوند کړئ. په هرو 2–3 ورځو کې حاصل راټول کړئ.",
        "1 bag DAP at sowing and 1 bag Urea split after first picking.",
        "بوائی پر 1 بوری ڈی اے پی اور چنائی شروع ہونے پر 1 بوری یوریا۔",
        "د کرلو پر مهال 1 بوجۍ DAP او وروسته 1 بوجۍ یوریا."
    )

    private fun chilliCrop(dates: String, urDates: String, psDates: String) = guide(
        "chilli", "Green Chilli", "سبز مرچ", "شنه مرچ", "Vegetable / Spice",
        dates, urDates, psDates, 25, "110 – 130 Days",
        "Jun 1 – Sep 20", "1 جون تا 20 ستمبر", "د جون 1 – سپتمبر 20", "300–400 g Seed / Acre",
        listOf("Kunri-1", "Ghotki", "Sky Red"),
        "Ensure good drainage to prevent Phytophthora root rot. Irrigate lightly every 6–8 days.",
        "پانی کے نکاس کا خیال رکھیں تاکہ جڑ گلنے کی بیماری نہ لگے۔",
        "د اوبو وتلو لاره سمه وساتئ چې ریښې ونه وراستې شي.",
        "1.5 bags DAP + 1 bag SOP basal; Micronutrients (Boron/Zinc) boost fruit set.",
        "بوائی پر 1.5 بوری ڈی اے پی، 1 بوری پوٹاش؛ بوران اور زنک پھل بڑھاتے ہیں۔",
        "په کرلو کې DAP، پوټاش او زنک/بوران وکاروئ."
    )

    private fun spinachCrop(dates: String, urDates: String, psDates: String) = guide(
        "spinach", "Spinach (Palak)", "پالک", "پالک", "Leafy Vegetable",
        dates, urDates, psDates, 30, "40 – 55 Days",
        "45 Days After Sowing", "بوائی کے 45 دن بعد", "له کرلو 45 ورځې وروسته", "10–12 kg / Acre",
        listOf("Desi Palak", "Lahori Palak", "Kandiari"),
        "Fast-growing multi-cut crop. Harvest leaves every 20–25 days and apply light Nitrogen after each cut.",
        "جلد تیار ہونے والی فصل؛ ہر 20 تا 25 دن بعد کٹائی کریں اور ہلکی یوریا دیں۔",
        "ژر رسېدونکی فصل؛ په هرو 20–25 ورځو کې پرې کول او لږه یوریا ورکول.",
        "1 bag DAP at sowing + 0.5 bag Urea after each cutting.",
        "بوائی پر 1 بوری ڈی اے پی اور ہر کٹائی کے بعد آدھی بوری یوریا۔",
        "په کرلو کې 1 بوجۍ DAP او تر هر پرې کولو وروسته نیمه بوجۍ یوریا."
    )

    private fun cauliflowerCrop(dates: String, urDates: String, psDates: String) = guide(
        "cauliflower", "Cauliflower", "پھول گوبھی", "ګلپي", "Vegetable",
        dates, urDates, psDates, 25, "85 – 105 Days",
        "Nov 15 – Jan 30", "15 نومبر تا 30 جنوری", "د نومبر 15 – جنوري 30", "250 g Seed / Acre",
        listOf("Snowball", "F1-145", "Mehta"),
        "Transplant 30-day nursery seedlings at 45×45 cm spacing. Keep soil consistently moist.",
        "30 دن کی پنیری 45 سینٹی میٹر فاصلے پر لگائیں اور زمین میں ہلکی نمی برقرار رکھیں۔",
        "30 ورځنی بزغلی په 45 سانتي واټن کښېږدئ او خاوره لمده وساتئ.",
        "1.5 bags DAP + 1 bag SOP + Boron at transplanting.",
        "منتقلی پر 1.5 بوری ڈی اے پی، 1 بوری پوٹاش اور بوران۔",
        "د نېال پر مهال DAP، پوټاش او بوران واچوئ."
    )

    private fun berseemCrop(dates: String, urDates: String, psDates: String) = guide(
        "berseem", "Berseem (Fodder)", "برسیم (چارہ)", "شوتله", "Fodder",
        dates, urDates, psDates, 25, "180 – 210 Days",
        "Dec 1 – May 15 (5–6 Cuts)", "دسمبر تا مئی (5 تا 6 کٹائیاں)", "دسمبر تر مۍ (5–6 پرې)", "8–10 kg / Acre",
        listOf("Agaiti Berseem", "Pachaiti", "Anmol"),
        "Broadcast seed in standing water in evening. Gives 5–6 nutritious fodder cuts through May.",
        "شام کے وقت کھڑے پانی میں چھٹہ دیں۔ مئی تک 5 سے 6 کٹائیاں دیتی ہے۔",
        "د ماښام پر مهال په ولاړو اوبو کې وکرئ. تر مۍ پورې 5–6 پرې ورکوي.",
        "1.5 bags SSP or 1 bag DAP at sowing; minimal Urea needed.",
        "بوائی پر 1.5 بوری ایس ایس پی یا 1 بوری ڈی اے پی کافی ہے۔",
        "د کرلو پر مهال 1 بوجۍ DAP بسنه کوي."
    )

    private fun sunflowerCrop(dates: String, urDates: String, psDates: String) = guide(
        "sunflower", "Sunflower", "سورج مکھی", "لمرګلی", "Oilseed",
        dates, urDates, psDates, 25, "105 – 120 Days",
        "May 15 – Jun 15", "15 مئی تا 15 جون", "د مۍ 15 – جون 15", "2–2.5 kg / Acre",
        listOf("Hysun-33", "NK-Armoni", "S-278"),
        "Plant 22 cm apart on 75 cm ridges. Protect maturing heads from birds.",
        "پٹڑیوں پر 9 انچ کے فاصلے پر کاشت کریں۔ پکنے پر پرندوں سے بچاؤ کریں۔",
        "په پټیو کې په 22 سانتي واټن وکرئ او له مرغانو یې وساتئ.",
        "1.5 bags DAP + 1 bag SOP at sowing; Boron improves seed setting.",
        "بوائی پر 1.5 بوری ڈی اے پی اور 1 بوری پوٹاش؛ بوران دانے بھرنے میں مددگار ہے۔",
        "په کرلو کې DAP، پوټاش او بوران واچوئ."
    )

    private fun mungbeanCrop(dates: String, urDates: String, psDates: String) = guide(
        "mungbean", "Mung Bean (Moong)", "مونگ", "میي", "Pulse",
        dates, urDates, psDates, 25, "65 – 75 Days",
        "Sep 15 – Oct 15", "15 ستمبر تا 15 اکتوبر", "د سپتمبر 15 – اکتوبر 15", "10–12 kg / Acre",
        listOf("NIAB Mung-2016", "AZRI Mung-2018"),
        "Short-duration summer pulse; sow in 30 cm lines and avoid waterlogging.",
        "کم مدت کی دال کی فصل؛ ایک فٹ قطاروں میں کاشت کریں اور کھڑے پانی سے بچائیں۔",
        "د لنډې مودې دال دی؛ په 30 سانتي قطارونو کې وکرئ او له ډېرو اوبو یې وساتئ.",
        "1 bag DAP at sowing; fixes atmospheric nitrogen naturally.",
        "بوائی پر صرف 1 بوری ڈی اے پی کافی ہے۔",
        "د کرلو پر وخت یوازې 1 بوجۍ DAP بسنه کوي."
    )

    private fun gourdsCrop(dates: String, urDates: String, psDates: String) = guide(
        "gourds", "Bitter Gourd & Cucurbits", "کریلا و کدو", "کریلې او کدو", "Vegetable",
        dates, urDates, psDates, 25, "65 – 85 Days",
        "May – Oct", "مئی تا اکتوبر", "مۍ تر اکتوبر", "2 kg / Acre",
        listOf("Jaunpuri", "Faisalabad Long", "Green Wonder"),
        "Sow on edges of 2-meter wide raised beds; trellis support increases yield and quality.",
        "دو میٹر چوڑی پٹڑیوں کے کناروں پر کاشت کریں، جال لگانے سے پیداوار بڑھتی ہے۔",
        "د دوه متره پلنو پټیو غاړو ته یې وکرئ، جال لګول یې حاصل زیاتوي.",
        "1 bag DAP + FYM basal; light Nitrogen & Potash every 20 days.",
        "تیاری پر گوبر کھاد اور 1 بوری ڈی اے پی؛ ہر 20 دن بعد ہلکی نائٹروجن و پوٹاش۔",
        "په تیاري کې DAP او حیواني سره وکاروئ."
    )

    val allMonthsList: List<MonthInfo> = listOf(
        MonthInfo(
            id = 1, gregorianName = "January", pashtoName = "Ma", pashtoScript = "ما", hijriName = "Muharram / Safar",
            dateRangeLabel = "Jan 1 – Jan 31",
            seasonPhase = "Peak Winter • Late Rabi & Spring Prep",
            seasonPhaseUrdu = "شدید سردی • پچھیتی ربیع و بہاریہ تیاری",
            seasonPhasePashto = "سخته یخني • د مني پای او پسرلي چمتووالی",
            baseCrops = listOf("Late Wheat", "Sunflower", "Spring Potato", "Barley", "Peas", "Spinach", "Onion Transplant", "Citrus Harvest"),
            cropGuides = listOf(
                wheatLate("jan"),
                sunflowerCrop("Jan 15 – Feb 20", "15 جنوری تا 20 فروری", "د جنوري 15 – فبروري 20"),
                potatoCrop("Jan 5 – Jan 31", "5 تا 31 جنوری", "د جنوري 5 – 31"),
                barleyCrop("Jan 1 – Jan 15", "1 تا 15 جنوری", "د جنوري 1 – 15"),
                peasCrop("Jan 1 – Jan 25", "1 تا 25 جنوری", "د جنوري 1 – 25"),
                spinachCrop("Jan 1 – Jan 31", "1 تا 31 جنوری", "د جنوري 1 – 31"),
                onionCrop("Jan 1 – Jan 31", "1 تا 31 جنوری", "د جنوري 1 – 31", isNursery = false),
                tomatoCrop("Jan 10 – Feb 15", "10 جنوری تا 15 فروری", "د جنوري 10 – فبروري 15")
            )
        ),
        MonthInfo(
            id = 2, gregorianName = "February", pashtoName = "Pagan", pashtoScript = "پکڼ", hijriName = "Safar / Rabi-ul-Awwal",
            dateRangeLabel = "Feb 1 – Feb 28",
            seasonPhase = "Early Spring • Spring Sowing Begins",
            seasonPhaseUrdu = "ابتدائے بہار • بہاریہ بوائی کا آغاز",
            seasonPhasePashto = "د پسرلي پیل • د پسرلني فصلونو کر",
            baseCrops = listOf("Spring Maize", "Sugarcane (Spring)", "Sunflower", "Early Cotton (Sindh)", "Tomato", "Okra", "Spinach", "Garlic Care"),
            cropGuides = listOf(
                maizeCrop(true, "Feb 1 – Feb 28", "1 تا 28 فروری", "د فبروري 1 – 28"),
                sugarcaneCrop("Feb 10 – Mar 15", "10 فروری تا 15 مارچ", "د فبروري 10 – مارچ 15"),
                sunflowerCrop("Feb 1 – Feb 25", "1 تا 25 فروری", "د فبروري 1 – 25"),
                cottonCrop("Feb 15 – Mar 25", "15 فروری تا 25 مارچ", "د فبروري 15 – مارچ 25"),
                tomatoCrop("Feb 1 – Feb 28", "1 تا 28 فروری", "د فبروري 1 – 28"),
                okraCrop("Feb 15 – Mar 31", "15 فروری تا 31 مارچ", "د فبروري 15 – مارچ 31"),
                spinachCrop("Feb 1 – Feb 28", "1 تا 28 فروری", "د فبروري 1 – 28"),
                gourdsCrop("Feb 15 – Mar 25", "15 فروری تا 25 مارچ", "د فبروري 15 – مارچ 25")
            )
        ),
        MonthInfo(
            id = 3, gregorianName = "March", pashtoName = "Chetar", pashtoScript = "چېتر", hijriName = "Rabi-ul-Awwal",
            dateRangeLabel = "Mar 1 – Mar 31",
            seasonPhase = "Spring Season • Cash Crops & Vegetables",
            seasonPhaseUrdu = "موسم بہار • نقد آور فصلیں اور سبزیاں",
            seasonPhasePashto = "پسرلی • نغدي فصلونه او سبزيجات",
            baseCrops = listOf("Sugarcane", "Spring Maize", "Early Cotton", "Okra", "Chilli", "Bitter Gourd", "Mung Bean", "Wheat Maturing"),
            cropGuides = listOf(
                sugarcaneCrop("Mar 1 – Mar 25", "1 تا 25 مارچ", "د مارچ 1 – 25"),
                maizeCrop(true, "Mar 1 – Mar 15", "1 تا 15 مارچ", "د مارچ 1 – 15"),
                cottonCrop("Mar 10 – Apr 20", "10 مارچ تا 20 اپریل", "د مارچ 10 – اپرېل 20"),
                okraCrop("Mar 1 – Mar 31", "1 تا 31 مارچ", "د مارچ 1 – 31"),
                chilliCrop("Mar 1 – Mar 31", "1 تا 31 مارچ", "د مارچ 1 – 31"),
                gourdsCrop("Mar 1 – Mar 31", "1 تا 31 مارچ", "د مارچ 1 – 31"),
                mungbeanCrop("Mar 1 – Mar 25", "1 تا 25 مارچ", "د مارچ 1 – 25"),
                tomatoCrop("Mar 1 – Mar 25", "1 تا 25 مارچ", "د مارچ 1 – 25")
            )
        ),
        MonthInfo(
            id = 4, gregorianName = "April", pashtoName = "Besak", pashtoScript = "بېساک", hijriName = "Rabi-us-Sani",
            dateRangeLabel = "Apr 1 – Apr 30",
            seasonPhase = "Wheat Harvest & Cotton Sowing",
            seasonPhaseUrdu = "گندم کی کٹائی اور کپاس کی بوائی",
            seasonPhasePashto = "د غنمو لو او د پنبې کرل",
            baseCrops = listOf("Cotton (Main)", "Rice Nursery (Sindh)", "Sugarcane Care", "Okra", "Chilli", "Gourds", "Garlic Harvest", "Wheat Harvest"),
            cropGuides = listOf(
                cottonCrop("Apr 1 – Apr 30", "1 تا 30 اپریل", "د اپرېل 1 – 30"),
                riceCrop(true, "Apr 15 – May 15", "15 اپریل تا 15 مئی", "د اپرېل 15 – مۍ 15"),
                okraCrop("Apr 1 – Apr 30", "1 تا 30 اپریل", "د اپرېل 1 – 30"),
                chilliCrop("Apr 1 – Apr 25", "1 تا 25 اپریل", "د اپرېل 1 – 25"),
                gourdsCrop("Apr 1 – Apr 30", "1 تا 30 اپریل", "د اپرېل 1 – 30"),
                sugarcaneCrop("Apr 1 – Apr 15", "1 تا 15 اپریل", "د اپرېل 1 – 15"),
                mungbeanCrop("Apr 1 – Apr 20", "1 تا 20 اپریل", "د اپرېل 1 – 20"),
                wheatMain("Harvest: Apr 10 – Apr 30", "کٹائی: 10 تا 30 اپریل", "لو: د اپرېل 10 – 30", 20)
            )
        ),
        MonthInfo(
            id = 5, gregorianName = "May", pashtoName = "Jheet", pashtoScript = "جېټ", hijriName = "Jamadi-ul-Awwal",
            dateRangeLabel = "May 1 – May 31",
            seasonPhase = "Early Summer • Kharif Nursery & Cotton",
            seasonPhaseUrdu = "ابتدائے گرما • خریف پنیری و کپاس",
            seasonPhasePashto = "د دوبي پیل • د خریف بزغلی او پنبه",
            baseCrops = listOf("Cotton", "Rice Nursery", "Mung Bean", "Okra", "Chilli", "Gourds", "Maize (Fodder)", "Sugarcane Hoeing"),
            cropGuides = listOf(
                cottonCrop("May 1 – May 25", "1 تا 25 مئی", "د مۍ 1 – 25"),
                riceCrop(true, "May 10 – Jun 10", "10 مئی تا 10 جون", "د مۍ 10 – جون 10"),
                mungbeanCrop("May 1 – May 31", "1 تا 31 مئی", "د مۍ 1 – 31"),
                okraCrop("May 1 – May 31", "1 تا 31 مئی", "د مۍ 1 – 31"),
                chilliCrop("May 1 – May 20", "1 تا 20 مئی", "د مۍ 1 – 20"),
                gourdsCrop("May 1 – May 31", "1 تا 31 مئی", "د مۍ 1 – 31"),
                maizeCrop(false, "May 15 – Jun 15", "15 مئی تا 15 جون", "د مۍ 15 – جون 15"),
                sugarcaneCrop("May 1 – May 20 (Care)", "نگہداشت: 1 تا 20 مئی", "پالنه: د مۍ 1 – 20")
            )
        ),
        MonthInfo(
            id = 6, gregorianName = "June", pashtoName = "Harh", pashtoScript = "هاړ", hijriName = "Jamadi-us-Sani",
            dateRangeLabel = "Jun 1 – Jun 30",
            seasonPhase = "Pre-Monsoon • Rice Transplanting",
            seasonPhaseUrdu = "موسم گرما • دھان کی منتقلی",
            seasonPhasePashto = "تود موسم • د وریجو نېال لګول",
            baseCrops = listOf("Rice Transplanting", "Cotton Care", "Kharif Maize", "Mung Bean", "Okra", "Gourds", "Chilli", "Sugarcane Earthing"),
            cropGuides = listOf(
                riceCrop(false, "Jun 10 – Jul 15", "10 جون تا 15 جولائی", "د جون 10 – جولای 15"),
                riceCrop(true, "Jun 1 – Jun 20", "1 تا 20 جون", "د جون 1 – 20"),
                maizeCrop(false, "Jun 15 – Jul 25", "15 جون تا 25 جولائی", "د جون 15 – جولای 25"),
                mungbeanCrop("Jun 1 – Jun 30", "1 تا 30 جون", "د جون 1 – 30"),
                okraCrop("Jun 1 – Jun 30", "1 تا 30 جون", "د جون 1 – 30"),
                gourdsCrop("Jun 1 – Jun 30", "1 تا 30 جون", "د جون 1 – 30"),
                cottonCrop("Care: Jun 1 – Jun 30", "نگہداشت: 1 تا 30 جون", "پالنه: د جون 1 – 30"),
                chilliCrop("Jun 1 – Jun 25", "1 تا 25 جون", "د جون 1 – 25")
            )
        ),
        MonthInfo(
            id = 7, gregorianName = "July", pashtoName = "Pashakal", pashtoScript = "پشکال", hijriName = "Rajab / Shaban",
            dateRangeLabel = "Jul 1 – Jul 31",
            seasonPhase = "Monsoon • Peak Kharif Transplanting",
            seasonPhaseUrdu = "برسات • دھان اور مکئی کی بوائی",
            seasonPhasePashto = "پشکال • د وریجو او جوارو کر",
            baseCrops = listOf("Rice Transplanting", "Autumn Maize", "Mung Bean", "Okra", "Gourds", "Cauliflower (Early)", "Tomato (Autumn)", "Cotton Protection"),
            cropGuides = listOf(
                riceCrop(false, "Jul 1 – Jul 25", "1 تا 25 جولائی", "د جولای 1 – 25"),
                maizeCrop(false, "Jul 1 – Aug 10", "1 جولائی تا 10 اگست", "د جولای 1 – اګست 10"),
                mungbeanCrop("Jul 1 – Jul 25", "1 تا 25 جولائی", "د جولای 1 – 25"),
                okraCrop("Jul 1 – Jul 25", "1 تا 25 جولائی", "د جولای 1 – 25"),
                gourdsCrop("Jul 1 – Jul 31", "1 تا 31 جولائی", "د جولای 1 – 31"),
                cauliflowerCrop("Jul 15 – Aug 20", "15 جولائی تا 20 اگست", "د جولای 15 – اګست 20"),
                tomatoCrop("Jul 15 – Aug 25", "15 جولائی تا 25 اگست", "د جولای 15 – اګست 25"),
                cottonCrop("Boll Care: Jul 1 – Jul 31", "ٹینڈا حفاظت: 1 تا 31 جولائی", "د غوټۍ ساتنه: جولای 1–31")
            )
        ),
        MonthInfo(
            id = 8, gregorianName = "August", pashtoName = "Badro", pashtoScript = "بادرو", hijriName = "Shaban / Ramadan",
            dateRangeLabel = "Aug 1 – Aug 31",
            seasonPhase = "Late Monsoon • Autumn Sowing",
            seasonPhaseUrdu = "برسات کا اختتام • خزاں کی بوائی",
            seasonPhasePashto = "د پشکال پای • د مني پیل کر",
            baseCrops = listOf("Autumn Maize", "Cauliflower", "Tomato", "Spinach", "Turnip / Radish", "Onion Nursery (Early)", "Berseem Prep", "Rice Protection"),
            cropGuides = listOf(
                maizeCrop(false, "Aug 1 – Aug 20", "1 تا 20 اگست", "د اګست 1 – 20"),
                cauliflowerCrop("Aug 1 – Aug 31", "1 تا 31 اگست", "د اګست 1 – 31"),
                tomatoCrop("Aug 1 – Aug 31", "1 تا 31 اگست", "د اګست 1 – 31"),
                spinachCrop("Aug 15 – Sep 30", "15 اگست تا 30 ستمبر", "د اګست 15 – سپتمبر 30"),
                onionCrop("Aug 20 – Sep 20", "20 اگست تا 20 ستمبر", "د اګست 20 – سپتمبر 20", isNursery = true),
                gourdsCrop("Aug 1 – Aug 20", "1 تا 20 اگست", "د اګست 1 – 20"),
                berseemCrop("Aug 25 – Sep 25", "25 اگست تا 25 ستمبر", "د اګست 25 – سپتمبر 25"),
                riceCrop(false, "Panicle Care: Aug 1 – Aug 31", "دانہ بھرائی: 1 تا 31 اگست", "د وږي پالنه: اګست 1–31")
            )
        ),
        MonthInfo(
            id = 9, gregorianName = "September", pashtoName = "Asu", pashtoScript = "اسو", hijriName = "Shawwal",
            dateRangeLabel = "Sep 1 – Sep 30",
            seasonPhase = "Early Autumn • Rabi Prep & Winter Veggies",
            seasonPhaseUrdu = "ابتدائے خزاں • ربیع کی تیاری و سبزیاں",
            seasonPhasePashto = "د مني پیل • د ژمنیو سبزیجاتو کر",
            baseCrops = listOf("Sugarcane (Autumn)", "Potato (Autumn)", "Mustard / Canola", "Berseem Fodder", "Cauliflower", "Spinach", "Garlic (Early)", "Peas (Early)"),
            cropGuides = listOf(
                sugarcaneCrop("Sep 1 – Sep 30", "1 تا 30 ستمبر", "د سپتمبر 1 – 30"),
                potatoCrop("Sep 15 – Oct 15", "15 ستمبر تا 15 اکتوبر", "د سپتمبر 15 – اکتوبر 15"),
                mustardCrop("Sep 20 – Oct 25", "20 ستمبر تا 25 اکتوبر", "د سپتمبر 20 – اکتوبر 25"),
                berseemCrop("Sep 15 – Oct 20", "15 ستمبر تا 20 اکتوبر", "د سپتمبر 15 – اکتوبر 20"),
                cauliflowerCrop("Sep 1 – Sep 30", "1 تا 30 ستمبر", "د سپتمبر 1 – 30"),
                spinachCrop("Sep 1 – Sep 30", "1 تا 30 ستمبر", "د سپتمبر 1 – 30"),
                garlicCrop("Sep 20 – Oct 25", "20 ستمبر تا 25 اکتوبر", "د سپتمبر 20 – اکتوبر 25"),
                peasCrop("Sep 20 – Oct 20", "20 ستمبر تا 20 اکتوبر", "د سپتمبر 20 – اکتوبر 20")
            )
        ),
        MonthInfo(
            id = 10, gregorianName = "October", pashtoName = "Katak", pashtoScript = "کتک", hijriName = "Zul-Qadah",
            dateRangeLabel = "Oct 1 – Oct 31",
            seasonPhase = "Rabi Start • Oilseeds, Pulses & Early Wheat",
            seasonPhaseUrdu = "آغاز ربیع • تیل دار اجناس، دالیں اور گندم",
            seasonPhasePashto = "د مني کرکیله • غنم، شړشم او سبزيجات",
            baseCrops = listOf("Early Wheat", "Chickpea (Chana)", "Mustard / Canola", "Potato", "Garlic", "Peas", "Berseem Fodder", "Spinach", "Onion Nursery"),
            cropGuides = listOf(
                wheatMain("Oct 20 – Nov 20", "20 اکتوبر تا 20 نومبر", "د اکتوبر 20 – نومبر 20", 30),
                chickpeaCrop("Oct 10 – Nov 10", "10 اکتوبر تا 10 نومبر", "د اکتوبر 10 – نومبر 10"),
                mustardCrop("Oct 1 – Oct 31", "1 تا 31 اکتوبر", "د اکتوبر 1 – 31"),
                potatoCrop("Oct 1 – Oct 25", "1 تا 25 اکتوبر", "د اکتوبر 1 – 25"),
                garlicCrop("Oct 1 – Oct 31", "1 تا 31 اکتوبر", "د اکتوبر 1 – 31"),
                peasCrop("Oct 1 – Oct 31", "1 تا 31 اکتوبر", "د اکتوبر 1 – 31"),
                berseemCrop("Oct 1 – Oct 31", "1 تا 31 اکتوبر", "د اکتوبر 1 – 31"),
                spinachCrop("Oct 1 – Oct 31", "1 تا 31 اکتوبر", "د اکتوبر 1 – 31"),
                onionCrop("Oct 15 – Nov 15", "15 اکتوبر تا 15 نومبر", "د اکتوبر 15 – نومبر 15", isNursery = true)
            )
        ),
        MonthInfo(
            id = 11, gregorianName = "November", pashtoName = "Magan", pashtoScript = "مګن", hijriName = "Zul-Hijjah",
            dateRangeLabel = "Nov 1 – Nov 30",
            seasonPhase = "Peak Wheat Sowing & Rabi Planting",
            seasonPhaseUrdu = "گندم کی بوائی کا بہترین وقت",
            seasonPhasePashto = "د غنمو د کرلو تر ټولو غوره وخت",
            baseCrops = listOf("Wheat (Optimal)", "Barley", "Chickpea", "Mustard / Canola", "Peas", "Garlic", "Onion Nursery", "Berseem", "Spinach"),
            cropGuides = listOf(
                wheatMain("Nov 1 – Nov 25", "1 تا 25 نومبر", "د نومبر 1 – 25", 25),
                barleyCrop("Nov 1 – Nov 30", "1 تا 30 نومبر", "د نومبر 1 – 30"),
                chickpeaCrop("Nov 1 – Nov 20", "1 تا 20 نومبر", "د نومبر 1 – 20"),
                mustardCrop("Nov 1 – Nov 20", "1 تا 20 نومبر", "د نومبر 1 – 20"),
                peasCrop("Nov 1 – Nov 25", "1 تا 25 نومبر", "د نومبر 1 – 25"),
                garlicCrop("Nov 1 – Nov 15", "1 تا 15 نومبر", "د نومبر 1 – 15"),
                onionCrop("Nov 1 – Nov 30", "1 تا 30 نومبر", "د نومبر 1 – 30", isNursery = true),
                berseemCrop("Nov 1 – Nov 20", "1 تا 20 نومبر", "د نومبر 1 – 20"),
                spinachCrop("Nov 1 – Nov 30", "1 تا 30 نومبر", "د نومبر 1 – 30")
            )
        ),
        MonthInfo(
            id = 12, gregorianName = "December", pashtoName = "Po", pashtoScript = "پوه", hijriName = "Muharram",
            dateRangeLabel = "Dec 1 – Dec 31",
            seasonPhase = "Winter • Late Wheat & Tunnel Prep",
            seasonPhaseUrdu = "موسم سرما • پچھیتی گندم اور سرنگ کاشت",
            seasonPhasePashto = "ژمی • وروستي غنم او د ټنل کر",
            baseCrops = listOf("Late Wheat", "Barley", "Onion Transplant", "Spinach", "Peas", "Tomato (Tunnel)", "Citrus Harvest", "Wheat 1st Irrigation"),
            cropGuides = listOf(
                wheatLate("dec"),
                barleyCrop("Dec 1 – Dec 20", "1 تا 20 دسمبر", "د دسمبر 1 – 20"),
                onionCrop("Dec 15 – Jan 25", "15 دسمبر تا 25 جنوری", "د دسمبر 15 – جنوري 25", isNursery = false),
                spinachCrop("Dec 1 – Dec 31", "1 تا 31 دسمبر", "د دسمبر 1 – 31"),
                peasCrop("Dec 1 – Dec 20", "1 تا 20 دسمبر", "د دسمبر 1 – 20"),
                tomatoCrop("Dec 1 – Dec 31 (Tunnel)", "ٹنل: 1 تا 31 دسمبر", "ټنل: د دسمبر 1 – 31"),
                sunflowerCrop("Dec 25 – Jan 25 (South)", "جنوبی علاقے: 25 دسمبر", "سویل: د دسمبر 25"),
                potatoCrop("Dec 20 – Jan 20 (Spring)", "بہاریہ آلو: 20 دسمبر", "کچالو: د دسمبر 20")
            )
        )
    )
}
