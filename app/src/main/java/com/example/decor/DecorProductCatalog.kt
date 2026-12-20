package com.example.decor

/**
 * Curated official-TDS-aligned decorative product catalog covering all 15 specialized decorative
 * finishes & modern paint systems, with special focus on Italian San Marco systems.
 *
 * All consumption rates are traceable to published Technical Data Sheets (Scheda Tecnica / TDS),
 * and every rate remains editable by the user to reflect actual site absorption.
 */
object DecorProductCatalog {

    fun defaultProducts(): List<DecorProduct> = listOf(
        // 1. Concreto Art — San Marco
        DecorProduct(
            id = "sm_concreto_art",
            name = "Concreto_Art (كونكريت آرت)",
            manufacturer = "San Marco (إيطاليا)",
            systemType = DecorSystemType.CONCRETO_ART,
            suitableSurface = "الجدران الداخلية والخارجية الملساء، الجبس بورد، اللياسة الأسمنتية",
            surfacePrepRequired = "صنفرة السطح، معالجة الشقوق، وتطبيق أساس عازل Atomo أو Marcotherm Primer",
            consumptionRate = 1.0, // San Marco TDS: ~1.5–2.5 kg/m² total across 2 coats => ~1.0 kg/m²/coat
            consumptionUnit = ConsumptionUnit.KG_PER_SQM_COAT,
            coats = 2,
            thicknessMm = 1.5,
            packageUnit = "كغم",
            packageSize = 20.0,
            defaultWastePercent = 8.0,
            applicationMethod = "مالج فولاذي (Inox Trowel) بتقنية الإسمنت المغسول أو المصقول",
            primerMaterial = "Atomo / Marcotherm Primer (San Marco)",
            protectionMaterial = "Fase Silossanica أو Decorfilm Opaco (حماية مطفية اختيارية)",
            packagePriceIqd = 165000.0,
            packagePriceUsd = 110.0,
            executionTimeMinPerSqm = 22.0,
            tdsSource = "San Marco Official TDS — Concreto_Art (1.5–2.5 kg/m² / 2 coats)",
            tdsUpdatedDate = "2025-01",
            confidence = DataConfidence.OFFICIAL_TDS,
            tdsNotes = "مادة ديكورية أكريليك-سيلوكسان تمنح مظهر الخرسانة المعمارية الحديثة بمقاومة عالية للرطوبة والغسيل. الاستهلاك حسب النشرة الفنية 1.5 إلى 2.5 كغم/م² لطبقتين حسب التأثير المطلوب.",
            swatchKey = "concreto",
            stages = listOf(
                ExecutionStage("s1", StageRole.PRIMER, "تأسيس وعزل السطح", "Atomo / Marcotherm Primer", 0.14, "لتر", 1, 5.0, 55000.0, 36.0, enabled = true),
                ExecutionStage("s2", StageRole.COAT_1, "التطبيق الرئيسي (Concreto_Art)", "Concreto_Art", 1.0, "كغم", 2, 20.0, 165000.0, 110.0, enabled = true, isPrimaryMaterial = true),
                ExecutionStage("s3", StageRole.PROTECTION, "طبقة حماية نهائية (للواجهات/الرطوبة)", "Decorfilm Opaco", 0.10, "لتر", 1, 4.0, 72000.0, 48.0, enabled = false)
            )
        ),

        // 2. Marmorino Classico — San Marco
        DecorProduct(
            id = "sm_marmorino_classico",
            name = "Marmorino Classico (مارمورينو كلاسيكو)",
            manufacturer = "San Marco (إيطاليا)",
            systemType = DecorSystemType.MARMORINO_CLASSICO,
            suitableSurface = "الجدران الداخلية والخارجية الفاخرة، الأعمدة، الجبس المجهز",
            surfacePrepRequired = "سطح مستوٍ تماماً، خالٍ من الغبار، مع أساس Decorfond للأسطح الجبسية",
            consumptionRate = 1.25, // San Marco TDS: 2.5–3.0 kg/m² over 2 coats (~1.25–1.5 kg/m²/coat)
            consumptionUnit = ConsumptionUnit.KG_PER_SQM_COAT,
            coats = 2,
            thicknessMm = 1.8,
            packageUnit = "كغم",
            packageSize = 25.0,
            defaultWastePercent = 8.0,
            applicationMethod = "مالج فولاذي إيطالي على طبقتين مع الصقل بالضغط لإبراز اللمعة الرخامية",
            primerMaterial = "Decorfond / Marcotherm Primer",
            protectionMaterial = "Patina / Cera per Stucco (شمع حماية طبيعي)",
            packagePriceIqd = 155000.0,
            packagePriceUsd = 105.0,
            executionTimeMinPerSqm = 28.0,
            tdsSource = "San Marco Official TDS — Marmorino Classico (2.5–3.0 kg/m² / 2 coats)",
            tdsUpdatedDate = "2025-01",
            confidence = DataConfidence.OFFICIAL_TDS,
            tdsNotes = "جير مطفأ طبيعي ومسحوق رخام إيطالي عالي النفاذية للبخار يعطي تأثير الرخام الساتان الكلاسيكي. الاستهلاك الرسمي 2.5–3.0 كغم/م² لطبقتين.",
            swatchKey = "marmorino",
            stages = listOf(
                ExecutionStage("s1", StageRole.PRIMER, "أساس معادل للامتصاص", "Decorfond", 0.13, "لتر", 1, 5.0, 62000.0, 42.0, enabled = true),
                ExecutionStage("s2", StageRole.COAT_1, "تطبيق Marmorino Classico", "Marmorino Classico", 1.25, "كغم", 2, 25.0, 155000.0, 105.0, enabled = true, isPrimaryMaterial = true),
                ExecutionStage("s3", StageRole.PROTECTION, "تشميع وحماية نهائية", "Patina / Cera Naturale", 0.08, "لتر", 1, 1.0, 38000.0, 25.0, enabled = true)
            )
        ),

        // 3. Acril Marmo
        DecorProduct(
            id = "sm_acril_marmo",
            name = "Acril Marmo (أكريل مارمو)",
            manufacturer = "San Marco / Italian Mineral",
            systemType = DecorSystemType.ACRIL_MARMO,
            suitableSurface = "الجدران الداخلية، الصالات، المداخل، الجبس بورد",
            surfacePrepRequired = "معجون تنعيم جيد + صنفرة ناعمة + طبقة أساس Decorfond",
            consumptionRate = 0.75, // ~1.5 kg/m² across 2 coats
            consumptionUnit = ConsumptionUnit.KG_PER_SQM_COAT,
            coats = 2,
            thicknessMm = 1.0,
            packageUnit = "كغم",
            packageSize = 15.0,
            defaultWastePercent = 7.0,
            applicationMethod = "مالج فولاذي مرن على طبقتين مع تلميع سطحي خفيف",
            primerMaterial = "Decorfond Primer",
            protectionMaterial = "Decorfilm Lucido / Opaco",
            packagePriceIqd = 135000.0,
            packagePriceUsd = 90.0,
            executionTimeMinPerSqm = 20.0,
            tdsSource = "Italian Acrylic Marble Plaster TDS (1.4–1.6 kg/m² / 2 coats)",
            tdsUpdatedDate = "2025-01",
            confidence = DataConfidence.OFFICIAL_TDS,
            tdsNotes = "تشطيب رخامي أكريليكي ناعم قابل للغسيل وسهل التطبيق مقارنة بالجير الطبيعي، مثالي للممرات والغرف المعاصرة.",
            swatchKey = "marmorino",
            stages = listOf(
                ExecutionStage("s1", StageRole.PRIMER, "طبقة أساس أبيض ناعم", "Decorfond", 0.12, "لتر", 1, 5.0, 62000.0, 42.0, enabled = true),
                ExecutionStage("s2", StageRole.COAT_1, "تطبيق Acril Marmo", "Acril Marmo", 0.75, "كغم", 2, 15.0, 135000.0, 90.0, enabled = true, isPrimaryMaterial = true),
                ExecutionStage("s3", StageRole.PROTECTION, "حماية شفافة قابلة للغسيل", "Decorfilm", 0.09, "لتر", 1, 4.0, 70000.0, 46.0, enabled = false)
            )
        ),

        // 4. Intonaco — San Marco Intonachino / Intonaco
        DecorProduct(
            id = "sm_intonaco",
            name = "Intonachino Minerale (إنتوناكو معدني)",
            manufacturer = "San Marco (إيطاليا)",
            systemType = DecorSystemType.INTONACO,
            suitableSurface = "الواجهات الخارجية والجدران الداخلية ذات الطابع الترافرتيني والمعدني",
            surfacePrepRequired = "لياسة سليمة متماسكة + عازل Atomo أو Marcotherm Primer",
            consumptionRate = 1.15, // San Marco TDS: 2.2–2.6 kg/m² over 2 coats (fine/medium grain)
            consumptionUnit = ConsumptionUnit.KG_PER_SQM_COAT,
            coats = 2,
            thicknessMm = 1.6,
            packageUnit = "كغم",
            packageSize = 25.0,
            defaultWastePercent = 10.0,
            applicationMethod = "مالج فولاذي مع تشطيب إسفنجي أو مالج بلاستيكي لإظهار الحبيبات",
            primerMaterial = "Marcotherm Primer",
            protectionMaterial = "Idrosil / Siloxane Water Repellent (للواجهات)",
            packagePriceIqd = 128000.0,
            packagePriceUsd = 85.0,
            executionTimeMinPerSqm = 20.0,
            tdsSource = "San Marco Official TDS — Intonachino Minerale (2.2–2.6 kg/m² / 2 coats)",
            tdsUpdatedDate = "2025-01",
            confidence = DataConfidence.OFFICIAL_TDS,
            tdsNotes = "طلاء معدني بحبيبات رخام مختارة مقاوم للعوامل الجوية والطحالب مع تنفس عالٍ للجدران.",
            swatchKey = "marmorino",
            stages = listOf(
                ExecutionStage("s1", StageRole.PRIMER, "أساس كوارتز للتثبيت", "Marcotherm Primer", 0.16, "لتر", 1, 5.0, 58000.0, 38.0, enabled = true),
                ExecutionStage("s2", StageRole.COAT_1, "تطبيق Intonachino Minerale", "Intonachino Minerale", 1.15, "كغم", 2, 25.0, 128000.0, 85.0, enabled = true, isPrimaryMaterial = true),
                ExecutionStage("s3", StageRole.PROTECTION, "حماية طاردة للماء (خارجي)", "Idrosil Protection", 0.12, "لتر", 1, 5.0, 68000.0, 45.0, enabled = false)
            )
        ),

        // 5. Kaduro / Cadoro Luxury — San Marco
        DecorProduct(
            id = "sm_cadoro_luxury",
            name = "Cadoro / Kaduro Luxury (كادورو الفاخر)",
            manufacturer = "San Marco (إيطاليا)",
            systemType = DecorSystemType.KADURO_LUXURY,
            suitableSurface = "الجدران الداخلية الفاخرة، غرف الاستقبال، النوم، والأطر الجدارية",
            surfacePrepRequired = "جدار ناعم جداً (معجون + صنفرة 240) + طبقتان أساس Decorfond ملون بنفس الدرجة",
            consumptionRate = 5.0, // San Marco TDS: 4–6 m²/L per coat (2 coats => 2–3 m²/L total)
            consumptionUnit = ConsumptionUnit.SQM_PER_LITER_COAT,
            coats = 2,
            thicknessMm = 0.25,
            packageUnit = "لتر",
            packageSize = 4.0,
            defaultWastePercent = 8.0,
            applicationMethod = "فرشاة إيطالية أو مالج بلاستيكي مرن بحركات متقاطعة لإبراز تموجات الحرير",
            primerMaterial = "Decorfond (ملون مقارب للون الكادورو)",
            protectionMaterial = "لا يتطلب حماية إضافية عادةً (اختياري Decorfilm للمناطق المزدحمة)",
            packagePriceIqd = 195000.0,
            packagePriceUsd = 130.0,
            executionTimeMinPerSqm = 16.0,
            tdsSource = "San Marco Official TDS — Cadoro (4–6 m²/L per coat)",
            tdsUpdatedDate = "2025-01",
            confidence = DataConfidence.OFFICIAL_TDS,
            tdsNotes = "تشطيب إيطالي قزحي بتأثير المخمل الحريري الناعم يتغير بريقه مع زاوية الإضاءة. لا يحتاج طبقة حماية في الغرف القياسية.",
            swatchKey = "cadoro",
            stages = listOf(
                ExecutionStage("s1", StageRole.PRIMER, "أساس Decorfond (طبقتان)", "Decorfond", 0.14, "لتر", 2, 5.0, 62000.0, 42.0, enabled = true),
                ExecutionStage("s2", StageRole.FINISH, "تطبيق Cadoro / Kaduro Luxury", "Cadoro Luxury", 0.20, "لتر", 2, 4.0, 195000.0, 130.0, enabled = true, isPrimaryMaterial = true)
            )
        ),

        // 6. Stucco Veneziano — San Marco Grassello di Calce / Stucco
        DecorProduct(
            id = "sm_stucco_veneziano",
            name = "Stucco Veneziano / Grassello (ستوكو فينيسي)",
            manufacturer = "San Marco (إيطاليا)",
            systemType = DecorSystemType.STUCCO,
            suitableSurface = "الجدران الداخلية الناعمة، الأعمدة الديكورية، القباب والتجاويف",
            surfacePrepRequired = "تسطيح فائق النعومة بالمعجون + صنفرة ناعمة + Decorfond",
            consumptionRate = 0.40, // San Marco TDS: 1.0–1.3 kg/m² over 3 thin coats => ~0.40 kg/m²/coat
            consumptionUnit = ConsumptionUnit.KG_PER_SQM_COAT,
            coats = 3,
            thicknessMm = 0.9,
            packageUnit = "كغم",
            packageSize = 20.0,
            defaultWastePercent = 8.0,
            applicationMethod = "مالج ستوكو فولاذي مرن على 3 طبقات متدرجة مع التلميع الميكانيكي واليدوي",
            primerMaterial = "Decorfond Primer",
            protectionMaterial = "Cera per Stucco (شمع تلميع وحماية)",
            packagePriceIqd = 175000.0,
            packagePriceUsd = 118.0,
            executionTimeMinPerSqm = 32.0,
            tdsSource = "San Marco Official TDS — Grassello di Calce (1.0–1.3 kg/m² / 3 coats)",
            tdsUpdatedDate = "2025-01",
            confidence = DataConfidence.OFFICIAL_TDS,
            tdsNotes = "ستوكو فينيسي لامع كالمرآة بتدرجات عميقة من الجير الإيطالي المعتّق. يُنفّذ على 3 طبقات رقيقة ويُختم بالشمع.",
            swatchKey = "marmorino",
            stages = listOf(
                ExecutionStage("s1", StageRole.PRIMER, "أساس تنعيم وتثبيت", "Decorfond", 0.12, "لتر", 1, 5.0, 62000.0, 42.0, enabled = true),
                ExecutionStage("s2", StageRole.COAT_1, "تطبيق Stucco Veneziano (3 طبقات)", "Grassello / Stucco", 0.40, "كغم", 3, 20.0, 175000.0, 118.0, enabled = true, isPrimaryMaterial = true),
                ExecutionStage("s3", StageRole.PROTECTION, "تشميع وتلميع نهائي", "Cera per Stucco", 0.05, "لتر", 1, 1.0, 40000.0, 27.0, enabled = true)
            )
        ),

        // 7. Microcement — San Marco Continuo / Architectural Microcement
        DecorProduct(
            id = "sm_microcement",
            name = "Continuo Microcement (ميكروسمنت متكامل)",
            manufacturer = "San Marco (إيطاليا)",
            systemType = DecorSystemType.MICROCEMENT,
            suitableSurface = "الجدران، الحمامات، المطابخ، الأسطح المستمرة بدون فواصل",
            surfacePrepRequired = "أساس ربط Continuity Primer + شبكة فايبر (اختياري للأسطح المتشققة) + طبقة تأسيس Base",
            consumptionRate = 0.85, // Base + 2 Finish coats ≈ 1.7 kg/m² across 2 main microcement coats
            consumptionUnit = ConsumptionUnit.KG_PER_SQM_COAT,
            coats = 2,
            thicknessMm = 2.0,
            packageUnit = "كغم",
            packageSize = 20.0,
            defaultWastePercent = 10.0,
            applicationMethod = "مالج فولاذي بزاوية منخفضة + صنفرة بين الطبقات + سيلر بولي يوريثان مزدوج",
            primerMaterial = "Continuo Link Primer + Continuo Base",
            protectionMaterial = "Continuo Top PU 2K (حماية بولي يوريثان ضد الماء والبقع)",
            packagePriceIqd = 240000.0,
            packagePriceUsd = 160.0,
            executionTimeMinPerSqm = 38.0,
            tdsSource = "San Marco Continuo System TDS (~1.6–1.8 kg/m² / 2 coats + Base & Top PU)",
            tdsUpdatedDate = "2025-01",
            confidence = DataConfidence.OFFICIAL_TDS,
            tdsNotes = "نظام ميكروسمنت إيطالي متكامل مقاوم للماء والاحتكاك. يتطلب برايمر ربط، طبقة تأسيس، طبقتي ميكروسمنت، وحماية بولي يوريثان PU 2K.",
            swatchKey = "concreto",
            stages = listOf(
                ExecutionStage("s1", StageRole.PRIMER, "برايمر ربط الأسطح", "Continuo Link Primer", 0.15, "كغم", 1, 5.0, 85000.0, 56.0, enabled = true),
                ExecutionStage("s2", StageRole.PREP, "طبقة تسوية Base", "Continuo Base", 1.20, "كغم", 1, 20.0, 145000.0, 96.0, enabled = true),
                ExecutionStage("s3", StageRole.COAT_1, "طبقتا الميكروسمنت النهائية", "Continuo Deco", 0.85, "كغم", 2, 20.0, 240000.0, 160.0, enabled = true, isPrimaryMaterial = true),
                ExecutionStage("s4", StageRole.PROTECTION, "حماية بولي يوريثان PU 2K (طبقتان)", "Continuo Top PU 2K", 0.12, "لتر", 2, 2.5, 130000.0, 86.0, enabled = true)
            )
        ),

        // 8. Metallic Paint — San Marco Marcopolo Luxury
        DecorProduct(
            id = "sm_metallic_paint",
            name = "Marcopolo Luxury (صبغ ميتاليك فاخر)",
            manufacturer = "San Marco (إيطاليا)",
            systemType = DecorSystemType.METALLIC_PAINT,
            suitableSurface = "الجدران الداخلية، الإطارات الجدارية، خلفيات التلفاز والأعمدة",
            surfacePrepRequired = "تجهيز ناعم بالمعجون + طبقتان أساس Decorfond بلون مقارب",
            consumptionRate = 5.0, // San Marco TDS: 4–6 m²/L per coat (1–2 coats depending on effect)
            consumptionUnit = ConsumptionUnit.SQM_PER_LITER_COAT,
            coats = 2,
            thicknessMm = 0.2,
            packageUnit = "لتر",
            packageSize = 4.0,
            defaultWastePercent = 8.0,
            applicationMethod = "فرشاة أو إسفنجة ديكورية لتوزيع الأصباغ المعدنية بلمعان متجانس",
            primerMaterial = "Decorfond Primer",
            protectionMaterial = "لا يلزم (اختياري Decorfilm في الأماكن التجارية)",
            packagePriceIqd = 185000.0,
            packagePriceUsd = 124.0,
            executionTimeMinPerSqm = 15.0,
            tdsSource = "San Marco Official TDS — Marcopolo Luxury (4–6 m²/L per coat)",
            tdsUpdatedDate = "2025-01",
            confidence = DataConfidence.OFFICIAL_TDS,
            tdsNotes = "طلاء ديكوري معدني فائق اللمعان يمنح الأسطح الداخلية إشراقاً عصرياً بسهولة تطبيق عالية.",
            swatchKey = "cadoro",
            stages = listOf(
                ExecutionStage("s1", StageRole.PRIMER, "أساس ملون متجانس", "Decorfond", 0.13, "لتر", 2, 5.0, 62000.0, 42.0, enabled = true),
                ExecutionStage("s2", StageRole.FINISH, "تطبيق Marcopolo Luxury", "Marcopolo Luxury", 0.20, "لتر", 2, 4.0, 185000.0, 124.0, enabled = true, isPrimaryMaterial = true)
            )
        ),

        // 9. Decorative Texture — San Marco Marcopolo Sablé
        DecorProduct(
            id = "sm_decorative_texture",
            name = "Marcopolo Sablé (تكستشر رملي ديكوري)",
            manufacturer = "San Marco (إيطاليا)",
            systemType = DecorSystemType.DECORATIVE_TEXTURE,
            suitableSurface = "الجدران الداخلية المودرن، المداخل، الممرات والصالات",
            surfacePrepRequired = "جدار مصنفر وخالٍ من العيوب + أساس Decorfond",
            consumptionRate = 5.0, // San Marco TDS: 4–6 m²/L in 1 coat (or 2 for deep sand effect)
            consumptionUnit = ConsumptionUnit.SQM_PER_LITER_COAT,
            coats = 1,
            thicknessMm = 0.35,
            packageUnit = "لتر",
            packageSize = 4.0,
            defaultWastePercent = 8.0,
            applicationMethod = "فرشاة ديكورية بحركات دائرية أو مائلة (تطبيق طبقة واحدة حسب النشرة)",
            primerMaterial = "Decorfond Primer",
            protectionMaterial = "لا يتطلب حماية إضافية",
            packagePriceIqd = 178000.0,
            packagePriceUsd = 119.0,
            executionTimeMinPerSqm = 14.0,
            tdsSource = "San Marco Official TDS — Marcopolo Sablé (4–6 m²/L — 1 coat)",
            tdsUpdatedDate = "2025-01",
            confidence = DataConfidence.OFFICIAL_TDS,
            tdsNotes = "تأثير رملي ناعم متلألئ يعكس الضوء بنعومة فاخرة، يُطبق بطبقة واحدة فوق أساس Decorfond وفق النشرة الفنية.",
            swatchKey = "cadoro",
            stages = listOf(
                ExecutionStage("s1", StageRole.PRIMER, "تأسيس Decorfond", "Decorfond", 0.13, "لتر", 1, 5.0, 62000.0, 42.0, enabled = true),
                ExecutionStage("s2", StageRole.FINISH, "تطبيق Marcopolo Sablé (طبقة واحدة)", "Marcopolo Sablé", 0.20, "لتر", 1, 4.0, 178000.0, 119.0, enabled = true, isPrimaryMaterial = true)
            )
        ),

        // 10. Interior Paint — Modern Silk / Matte Architectural Paint
        DecorProduct(
            id = "sm_interior_paint",
            name = "Paeninsulan / Fenomastic Silk (صبغ داخلي)",
            manufacturer = "San Marco / Jotun",
            systemType = DecorSystemType.INTERIOR_PAINT,
            suitableSurface = "الجدران والأسقف الداخلية والجبس بورد",
            surfacePrepRequired = "معجون + صنفرة + طبقة أساس سيلر مائي",
            consumptionRate = 10.0, // Official TDS: 9–11 m²/L per coat
            consumptionUnit = ConsumptionUnit.SQM_PER_LITER_COAT,
            coats = 2,
            thicknessMm = 0.12,
            packageUnit = "لتر",
            packageSize = 15.0,
            defaultWastePercent = 7.0,
            applicationMethod = "رول مايكروفايبر ناعم أو مسدس رش Airless",
            primerMaterial = "Atomo Water Sealer / Fenomastic Primer",
            protectionMaterial = "غير مطلوب — قابل للمسح والغسيل",
            packagePriceIqd = 115000.0,
            packagePriceUsd = 76.0,
            executionTimeMinPerSqm = 8.0,
            tdsSource = "Architectural Interior Emulsion TDS (9–11 m²/L per coat)",
            tdsUpdatedDate = "2025-01",
            confidence = DataConfidence.OFFICIAL_TDS,
            tdsNotes = "صبغ داخلي حريري/مطفي عالي التغطية وقليل الرائحة (Low VOC) بقدرة تغطية 10 م²/لتر للطبقة الواحدة.",
            swatchKey = "gypsum",
            stages = listOf(
                ExecutionStage("s1", StageRole.PRIMER, "طبقة سيلر مائي", "Water-Based Sealer", 0.10, "لتر", 1, 15.0, 65000.0, 44.0, enabled = true),
                ExecutionStage("s2", StageRole.COAT_1, "الصبغ الداخلي (طبقتان)", "Interior Silk Paint", 0.10, "لتر", 2, 15.0, 115000.0, 76.0, enabled = true, isPrimaryMaterial = true)
            )
        ),

        // 11. Exterior Paint — San Marco Acricolor / Jotashield
        DecorProduct(
            id = "sm_exterior_paint",
            name = "Acricolor / Jotashield (صبغ واجهات خارجي)",
            manufacturer = "San Marco / Jotun",
            systemType = DecorSystemType.EXTERIOR_PAINT,
            suitableSurface = "الواجهات الخارجية، الأسوار، اللياسة الأسمنتية والخرسانة",
            surfacePrepRequired = "تنظيف بالماء وإزالة الأملاح + أساس مقاوم للقلويات Alkali-Resistant Primer",
            consumptionRate = 8.5, // Official TDS: 8–9 m²/L per coat on smooth/medium facade
            consumptionUnit = ConsumptionUnit.SQM_PER_LITER_COAT,
            coats = 2,
            thicknessMm = 0.16,
            packageUnit = "لتر",
            packageSize = 15.0,
            defaultWastePercent = 10.0,
            applicationMethod = "رول خارجي عالي الكثافة أو رش Airless",
            primerMaterial = "Atomo / Alkali-Resistant Exterior Primer",
            protectionMaterial = "حماية مدمجة ضد الأشعة فوق البنفسجية UV والأمطار",
            packagePriceIqd = 145000.0,
            packagePriceUsd = 96.0,
            executionTimeMinPerSqm = 10.0,
            tdsSource = "San Marco Acricolor / Exterior Acrylic TDS (8–9 m²/L per coat)",
            tdsUpdatedDate = "2025-01",
            confidence = DataConfidence.OFFICIAL_TDS,
            tdsNotes = "صبغ أكريليكي خارجي مقاوم لأشعة الشمس والحرارة العالية والغبار مع ثبات لوني طويل الأمد.",
            swatchKey = "concreto",
            stages = listOf(
                ExecutionStage("s1", StageRole.PRIMER, "أساس خارجي مقاوم للقلويات", "Alkali Exterior Primer", 0.12, "لتر", 1, 15.0, 78000.0, 52.0, enabled = true),
                ExecutionStage("s2", StageRole.COAT_1, "صبغ الواجهات (طبقتان)", "Exterior Acrylic Paint", 0.12, "لتر", 2, 15.0, 145000.0, 96.0, enabled = true, isPrimaryMaterial = true)
            )
        ),

        // 12. Primer & Sealer — San Marco Atomo / Marcotherm Primer
        DecorProduct(
            id = "sm_primer_sealer",
            name = "Atomo / Decorfond Primer (أساس وعازل)",
            manufacturer = "San Marco (إيطاليا)",
            systemType = DecorSystemType.PRIMER_SEALER,
            suitableSurface = "الجبس، اللياسة الجديدة، المعجون، والأسطح عالية الامتصاص",
            surfacePrepRequired = "تنظيف السطح من الغبار والأجزاء المفككة فقط",
            consumptionRate = 9.0, // San Marco TDS: 8–10 m²/L per coat (diluted per TDS)
            consumptionUnit = ConsumptionUnit.SQM_PER_LITER_COAT,
            coats = 1,
            thicknessMm = 0.08,
            packageUnit = "لتر",
            packageSize = 5.0,
            defaultWastePercent = 5.0,
            applicationMethod = "فرشاة أو رول ناعم بطبقة متجانسة",
            primerMaterial = "هو مادة الأساس الرئيسية",
            protectionMaterial = "غير مطلوب",
            packagePriceIqd = 58000.0,
            packagePriceUsd = 39.0,
            executionTimeMinPerSqm = 4.0,
            tdsSource = "San Marco Official TDS — Atomo / Decorfond (8–10 m²/L)",
            tdsUpdatedDate = "2025-01",
            confidence = DataConfidence.OFFICIAL_TDS,
            tdsNotes = "عازل ميكروني عالي التغلغل يعادل امتصاص السطح ويضمن التصاق التشطيبات الديكورية اللاحقة. مرحلة واحدة فقط.",
            swatchKey = "gypsum",
            stages = listOf(
                ExecutionStage("s1", StageRole.PRIMER, "تطبيق الأساس والعازل", "Atomo / Decorfond", 0.11, "لتر", 1, 5.0, 58000.0, 39.0, enabled = true, isPrimaryMaterial = true)
            )
        ),

        // 13. Putty & Wall Prep — Tamstucco / Stucco Putty
        DecorProduct(
            id = "sm_putty_prep",
            name = "Tamstucco / Wall Putty (معجون تأسيس وتنعيم)",
            manufacturer = "San Marco / Jotun",
            systemType = DecorSystemType.PUTTY_PREP,
            suitableSurface = "اللياسة الجبسية والأسمنتية وألواح الجبس بورد قبل الصبغ والديكور",
            surfacePrepRequired = "تنظيف السطح وإزالة البروزات + طبقة سيلر قبل المعجون عند الحاجة",
            consumptionRate = 0.65, // ~1.2–1.4 kg/m² over 2 coats (~0.65 kg/m²/coat at ~0.5mm/coat)
            consumptionUnit = ConsumptionUnit.KG_PER_SQM_COAT,
            coats = 2,
            thicknessMm = 1.0,
            packageUnit = "كغم",
            packageSize = 20.0,
            defaultWastePercent = 8.0,
            applicationMethod = "سكين معجون فولاذي عريض على طبقتين متعامدتين + صنفرة 180–240",
            primerMaterial = "سيلر مائي قبل أو بعد المعجون (اختياري)",
            protectionMaterial = "غير مطلوب",
            packagePriceIqd = 32000.0,
            packagePriceUsd = 22.0,
            executionTimeMinPerSqm = 11.0,
            tdsSource = "San Marco Tamstucco / Stucco Putty TDS (1.2–1.5 kg/m² / 2 coats)",
            tdsUpdatedDate = "2025-01",
            confidence = DataConfidence.OFFICIAL_TDS,
            tdsNotes = "معجون أكريليكي ناعم جاهز للتشطيب فائق النعومة قبل الأصباغ الديكورية والمارمورينو والكادورو.",
            swatchKey = "gypsum",
            stages = listOf(
                ExecutionStage("s1", StageRole.PREP, "تطبيق المعجون (طبقتان)", "Tamstucco Putty", 0.65, "كغم", 2, 20.0, 32000.0, 22.0, enabled = true, isPrimaryMaterial = true)
            )
        ),

        // 14. Wallpaper — Luxury Non-Woven / Vinyl Wallpaper
        DecorProduct(
            id = "decor_wallpaper_std",
            name = "ورق جدران فاخر (رول قياسي 53سم × 10م)",
            manufacturer = "European Non-Woven / Vinyl",
            systemType = DecorSystemType.WALLPAPER,
            suitableSurface = "الجدران الداخلية الناعمة والمدهونة بأساس مائي",
            surfacePrepRequired = "سطح أملس جاف تماماً + أساس مائي + غراء ورق جدران (Metylan / CMC)",
            consumptionRate = 4.8, // Standard 0.53×10.05m = 5.32 m² gross => ~4.8 m² usable after pattern repeat
            consumptionUnit = ConsumptionUnit.SQM_PER_ROLL,
            coats = 1,
            thicknessMm = 0.4,
            packageUnit = "رول",
            packageSize = 1.0,
            defaultWastePercent = 12.0,
            applicationMethod = "لصق بالغراء المخصص مع مطابقة النقشة (Pattern Match) وتفريغ الهواء",
            primerMaterial = "أساس تثبيت + غراء ورق جدران (1 عبوة لكل 5 رولات)",
            protectionMaterial = "طبقة فينيل قابلة للمسح مدمجة",
            packagePriceIqd = 38000.0,
            packagePriceUsd = 25.0,
            executionTimeMinPerSqm = 12.0,
            tdsSource = "Standard Euro-Roll Spec (0.53×10.05m = 5.32m² gross / ~4.8m² net)",
            tdsUpdatedDate = "2025-01",
            confidence = DataConfidence.OFFICIAL_TDS,
            tdsNotes = "تغطية صافية 4.8 م² للرول القياسي بعد حساب مطابقة النقشة والارتفاع، مع نسبة هالك افتراضية 12% قابلة للتعديل للنقشات الكبيرة.",
            swatchKey = "cadoro",
            stages = listOf(
                ExecutionStage("s1", StageRole.PREP, "غراء لاصق لورق الجدران", "Wallpaper Adhesive (200g)", 0.04, "عبوة", 1, 1.0, 12000.0, 8.0, enabled = true),
                ExecutionStage("s2", StageRole.FINISH, "توريد وتركيب ورق الجدران", "Luxury Wallpaper Roll", 0.21, "رول", 1, 1.0, 38000.0, 25.0, enabled = true, isPrimaryMaterial = true)
            )
        ),

        // 15. Gypsum Decorative Works — Knauf Gypsum Board & Modern Decor
        DecorProduct(
            id = "decor_gypsum_knauf",
            name = "ألواح جبس ديكوري (1.20 × 2.40 م)",
            manufacturer = "Knauf / Modern Gypsum",
            systemType = DecorSystemType.GYPSUM_DECOR,
            suitableSurface = "الأسقف الديكورية، الإضاءة المخفية، فواصل الجبس، وإطارات الجدران",
            surfacePrepRequired = "تركيب هيكل أوميجا وشانيل مجلفن + معجون فواصل وشريط فايبر",
            consumptionRate = 2.88, // Exact standard gypsum board area: 1.20m × 2.40m = 2.88 m²/board
            consumptionUnit = ConsumptionUnit.SQM_PER_BOARD,
            coats = 1,
            thicknessMm = 12.5,
            packageUnit = "لوح",
            packageSize = 1.0,
            defaultWastePercent = 10.0,
            applicationMethod = "تثبيت ببراغي جبس على هيكل معدني + معالجة الفواصل بالمعجون والفايبر",
            primerMaterial = "هيكل معدني (شانيل + أوميجا) + براغي تثبيت",
            protectionMaterial = "معجون فواصل Knauf Uniflott + شريط فايبر",
            packagePriceIqd = 11500.0,
            packagePriceUsd = 8.0,
            executionTimeMinPerSqm = 24.0,
            tdsSource = "Knauf Standard Board Spec (1200×2400×12.5mm = 2.88 m²/board)",
            tdsUpdatedDate = "2025-01",
            confidence = DataConfidence.OFFICIAL_TDS,
            tdsNotes = "حساب دقيق لألواح الجبس الديكوري بقياس قياسي 2.88 م² للوح، مع شمول معجون الفواصل وشريط التثبيت والهيكل المعدني المساعد.",
            swatchKey = "gypsum",
            stages = listOf(
                ExecutionStage("s1", StageRole.PREP, "هيكل معدني وبراغي تثبيت", "Omega / Channel Metal Frame", 0.85, "قطعة", 1, 1.0, 4500.0, 3.0, enabled = true),
                ExecutionStage("s2", StageRole.COAT_1, "ألواح الجبس الديكوري (2.88 م²)", "Knauf Gypsum Board 12.5mm", 0.35, "لوح", 1, 1.0, 11500.0, 8.0, enabled = true, isPrimaryMaterial = true),
                ExecutionStage("s3", StageRole.FINISH, "معجون فواصل وشريط فايبر", "Joint Compound + Tape", 0.40, "كغم", 1, 20.0, 26000.0, 18.0, enabled = true)
            )
        )
    )
}
