package com.example.data.model

import java.util.Locale

/**
 * ساختار درخت تاکسونومی ۶ سطحی — هم‌تراز با صفحه‌ی تاکسونومی سامانه‌ی وب.
 *
 * سطوح درخت: دسته › شاخه › رده › راسته › خانواده › سرده › پاتوژن (گونه).
 * بدون وابستگی به Compose تا منطق گروه‌بندی، جستجو و صاف‌کردن در آزمون واحد قابل‌آزمودن باشد.
 */

/** گره‌ی سرده (Genus) داخل یک خانواده. */
data class TaxGenusNode(
    val key: String,
    val titleFa: String,
    val titleEn: String?,
    val diseases: List<Disease>
)

/** گره‌ی خانواده (Family) داخل یک راسته. */
data class TaxFamilyNode(
    val key: String,
    val titleFa: String,
    val titleEn: String?,
    val genera: List<TaxGenusNode>,
    val diseases: List<Disease>
)

/** گره‌ی راسته (Order) داخل یک رده. */
data class TaxOrderNode(
    val key: String,
    val titleFa: String,
    val titleEn: String?,
    val families: List<TaxFamilyNode>,
    val diseases: List<Disease>
)

/** گره‌ی رده (Class) داخل یک شاخه. */
data class TaxClassNode(
    val key: String,
    val titleFa: String,
    val titleEn: String?,
    val orders: List<TaxOrderNode>,
    val diseases: List<Disease>
)

/** گره‌ی شاخه (Phylum) داخل یک دسته. */
data class TaxPhylumNode(
    val key: String,
    val titleFa: String,
    val titleEn: String?,
    val classes: List<TaxClassNode>,
    val diseases: List<Disease>
)

/** گره‌ی دسته (Category) — ریشه‌ی درخت. */
data class TaxCategoryNode(
    val key: String,
    val title: String,
    val phyla: List<TaxPhylumNode>,
    val diseases: List<Disease>
)

/** یک ردیف صاف‌شده‌ی درخت با عمق، کلید یکتا و نوع گره. */
sealed interface TaxEntry {
    val stableKey: String
    val depth: Int
    val nodeKey: String

    data class Category(val node: TaxCategoryNode, override val depth: Int = 0) : TaxEntry {
        override val stableKey: String get() = "cat:${node.key}"
        override val nodeKey: String get() = node.key
    }

    data class Phylum(val node: TaxPhylumNode, override val depth: Int = 1) : TaxEntry {
        override val stableKey: String get() = "phy:${node.key}"
        override val nodeKey: String get() = node.key
    }

    data class Class(val node: TaxClassNode, override val depth: Int = 2) : TaxEntry {
        override val stableKey: String get() = "cls:${node.key}"
        override val nodeKey: String get() = node.key
    }

    data class Order(val node: TaxOrderNode, override val depth: Int = 3) : TaxEntry {
        override val stableKey: String get() = "ord:${node.key}"
        override val nodeKey: String get() = node.key
    }

    data class Family(val node: TaxFamilyNode, override val depth: Int = 4) : TaxEntry {
        override val stableKey: String get() = "fam:${node.key}"
        override val nodeKey: String get() = node.key
    }

    data class Genus(val node: TaxGenusNode, override val depth: Int = 5) : TaxEntry {
        override val stableKey: String get() = "gen:${node.key}"
        override val nodeKey: String get() = node.key
    }

    data class Pathogen(val disease: Disease, override val depth: Int = 6) : TaxEntry {
        override val stableKey: String get() = "dis:${disease.id}"
        override val nodeKey: String get() = "dis:${disease.id}"
    }
}

/**
 * ساخت درخت ۶ سطحی از فهرست پاتوژن‌ها.
 *
 * هنگام جستجو فقط پاتوژن‌های مطابق در درخت می‌آیند و شاخه‌های خالی حذف می‌شوند.
 */
fun buildTaxonomyTree(all: List<Disease>, query: String): List<TaxCategoryNode> {
    val filtered = if (query.isBlank()) all else all.filter { matchesQuery(it, query) }

    return filtered
        .groupBy { it.category.trim().ifBlank { "سایر" } }
        .map { (category, catDiseases) ->
            val catKey = normalizeTaxonomyKey(category).ifBlank { category }

            val phyla = catDiseases
                .groupBy { phylumKey(it.phylum_fa, it.phylum_en) }
                .map { (phyLocalKey, phyDiseases) ->
                    val phyKey = "$catKey/$phyLocalKey"

                    val classes = phyDiseases
                        .groupBy { classKey(it.class_fa, it.class_en) }
                        .map { (clsLocalKey, clsDiseases) ->
                            val clsKey = "$phyKey/$clsLocalKey"

                            val orders = clsDiseases
                                .groupBy { orderKey(it.order_fa, it.order_en) }
                                .map { (ordLocalKey, ordDiseases) ->
                                    val ordKey = "$clsKey/$ordLocalKey"

                                    val families = ordDiseases
                                        .groupBy { familyKey(it.family_fa, it.family_en) }
                                        .map { (famLocalKey, famDiseases) ->
                                            val famKey = "$ordKey/$famLocalKey"

                                            val genera = famDiseases
                                                .groupBy { genusKey(it.genus_fa, it.genus_en) }
                                                .map { (genLocalKey, genDiseases) ->
                                                    val genKey = "$famKey/$genLocalKey"
                                                    TaxGenusNode(
                                                        key = genKey,
                                                        titleFa = genDiseases.firstOrNull()?.genus_fa?.trim().orEmpty()
                                                            .ifBlank { genDiseases.firstOrNull()?.genus_en?.trim().orEmpty() }
                                                            .ifBlank { "سرده نامشخص" },
                                                        titleEn = genDiseases.firstOrNull()
                                                            ?.genus_en?.trim()?.takeIf { it.isNotBlank() },
                                                        diseases = genDiseases.sortedBy { it.id }
                                                    )
                                                }
                                                .sortedWith(compareByDescending<TaxGenusNode> { it.diseases.size }.thenBy { it.titleFa })

                                            TaxFamilyNode(
                                                key = famKey,
                                                titleFa = famDiseases.firstOrNull()?.family_fa?.trim().orEmpty()
                                                    .ifBlank { famDiseases.firstOrNull()?.family_en?.trim().orEmpty() }
                                                    .ifBlank { "خانواده نامشخص" },
                                                titleEn = famDiseases.firstOrNull()
                                                    ?.family_en?.trim()?.takeIf { it.isNotBlank() },
                                                genera = genera,
                                                diseases = famDiseases.sortedBy { it.id }
                                            )
                                        }
                                        .sortedWith(compareByDescending<TaxFamilyNode> { it.diseases.size }.thenBy { it.titleFa })

                                    TaxOrderNode(
                                        key = ordKey,
                                        titleFa = ordDiseases.firstOrNull()?.order_fa?.trim().orEmpty()
                                            .ifBlank { ordDiseases.firstOrNull()?.order_en?.trim().orEmpty() }
                                            .ifBlank { "راسته نامشخص" },
                                        titleEn = ordDiseases.firstOrNull()
                                            ?.order_en?.trim()?.takeIf { it.isNotBlank() },
                                        families = families,
                                        diseases = ordDiseases
                                    )
                                }
                                .sortedWith(compareByDescending<TaxOrderNode> { it.diseases.size }.thenBy { it.titleFa })

                            TaxClassNode(
                                key = clsKey,
                                titleFa = cleanClassName(clsDiseases.firstOrNull()?.class_fa)
                                    .ifBlank { cleanClassName(clsDiseases.firstOrNull()?.class_en) }
                                    .ifBlank { "رده عمومی" },
                                titleEn = clsDiseases.firstOrNull()
                                    ?.class_en?.trim()?.takeIf { it.isNotBlank() },
                                orders = orders,
                                diseases = clsDiseases
                            )
                        }
                        .sortedWith(compareByDescending<TaxClassNode> { it.diseases.size }.thenBy { it.titleFa })

                    TaxPhylumNode(
                        key = phyKey,
                        titleFa = phyDiseases.firstOrNull()?.phylum_fa?.trim().orEmpty()
                            .ifBlank { phyDiseases.firstOrNull()?.phylum_en?.trim().orEmpty() }
                            .ifBlank { "شاخه نامشخص" },
                        titleEn = phyDiseases.firstOrNull()
                            ?.phylum_en?.trim()?.takeIf { it.isNotBlank() },
                        classes = classes,
                        diseases = phyDiseases
                    )
                }
                .sortedWith(compareByDescending<TaxPhylumNode> { it.diseases.size }.thenBy { it.titleFa })

            TaxCategoryNode(
                key = catKey,
                title = category,
                phyla = phyla,
                diseases = catDiseases
            )
        }
        .sortedWith(compareByDescending<TaxCategoryNode> { it.diseases.size }.thenBy { it.title })
}

/** صاف کردن درخت به ردیف‌های قابل‌نمایش بر اساس وضعیت باز/بسته‌بودن شاخه‌ها. */
fun flatten(
    tree: List<TaxCategoryNode>,
    expanded: Map<String, Boolean>
): List<TaxEntry> {
    val out = mutableListOf<TaxEntry>()
    tree.forEach { cat ->
        out += TaxEntry.Category(cat)
        if (expanded[cat.key] != true) return@forEach
        cat.phyla.forEach { phy ->
            out += TaxEntry.Phylum(phy)
            if (expanded[phy.key] != true) return@forEach
            phy.classes.forEach { cls ->
                out += TaxEntry.Class(cls)
                if (expanded[cls.key] != true) return@forEach
                cls.orders.forEach { ord ->
                    out += TaxEntry.Order(ord)
                    if (expanded[ord.key] != true) return@forEach
                    ord.families.forEach { fam ->
                        out += TaxEntry.Family(fam)
                        if (expanded[fam.key] != true) return@forEach
                        fam.genera.forEach { gen ->
                            out += TaxEntry.Genus(gen)
                            if (expanded[gen.key] != true) return@forEach
                            gen.diseases.forEach { out += TaxEntry.Pathogen(it) }
                        }
                    }
                }
            }
        }
    }
    return out
}

/** تنظیم وضعیت بازبودن گره‌های درخت تا عمق خواسته‌شده (۰=بستن همه، ۶=باز کردن همه). */
fun expandToDepth(tree: List<TaxCategoryNode>, depth: Int): Map<String, Boolean> {
    val map = mutableMapOf<String, Boolean>()
    tree.forEach { cat ->
        map[cat.key] = depth >= 1
        cat.phyla.forEach { phy ->
            map[phy.key] = depth >= 2
            phy.classes.forEach { cls ->
                map[cls.key] = depth >= 3
                cls.orders.forEach { ord ->
                    map[ord.key] = depth >= 4
                    ord.families.forEach { fam ->
                        map[fam.key] = depth >= 5
                        fam.genera.forEach { gen ->
                            map[gen.key] = depth >= 6
                        }
                    }
                }
            }
        }
    }
    return map
}

/** یکدست‌سازی نام فارسی/انگلیسی برای ادغام گره‌های یکسان (ی/ي، ک/ك، نیم‌فاصله). */
fun normalizeTaxonomyKey(value: String?): String {
    if (value.isNullOrBlank()) return ""
    return value
        .replace('ي', 'ی')
        .replace('ك', 'ک')
        .replace(Regex("[\\u200c\\s\\-_]+"), "")
        .lowercase(Locale.ROOT)
        .trim()
}

fun phylumKey(fa: String?, en: String?): String {
    return normalizeTaxonomyKey((fa?.trim()?.takeIf { it.isNotBlank() }) ?: en?.trim())
        .ifBlank { "general_phylum" }
}

/** کلید رده — نام خالص بدون توضیح «(سرده ...)» داخل پرانتز. */
fun classKey(fa: String?, en: String?): String {
    val cleaned = cleanClassName(fa ?: en)
    return normalizeTaxonomyKey(cleaned).ifBlank { "general_class" }
}

fun orderKey(fa: String?, en: String?): String {
    return normalizeTaxonomyKey((fa?.trim()?.takeIf { it.isNotBlank() }) ?: en?.trim())
        .ifBlank { "general_order" }
}

/** کلید خانواده. */
fun familyKey(fa: String?, en: String?): String {
    return normalizeTaxonomyKey((fa?.trim()?.takeIf { it.isNotBlank() }) ?: en?.trim())
        .ifBlank { "general_family" }
}

fun genusKey(fa: String?, en: String?): String {
    return normalizeTaxonomyKey((fa?.trim()?.takeIf { it.isNotBlank() }) ?: en?.trim())
        .ifBlank { "general_genus" }
}

/** نام خالص رده را از توضیح «(سرده ...)» داخل پرانتز پاک می‌کند — مثل وب. */
fun cleanClassName(raw: String?): String {
    if (raw.isNullOrBlank()) return ""
    return raw
        .replace(
            Regex("\\s*[\\(\\[（][^\\)\\]）]*(?:سرده|جنس|genus)[^\\)\\]）]*[\\)\\]）]", RegexOption.IGNORE_CASE),
            ""
        )
        .replace(
            Regex("\\s*(?:[-–—،,|/]\\s*)?(?:سرده|جنس|genus)\\s*[:：]?\\s.*$", RegexOption.IGNORE_CASE),
            ""
        )
        .replace(Regex("\\s+"), " ")
        .trim()
}

/** تطبیق جستجو روی همه‌ی نام‌های تاکسونومیک و نام پاتوژن — مثل وب. */
fun matchesQuery(d: Disease, query: String): Boolean {
    val prepared = SearchMatcher.prepareQuery(query)
    if (prepared.empty) return true
    val pool = listOf(
        d.category,
        d.phylum_fa, d.phylum_en,
        d.class_fa, d.class_en,
        d.order_fa, d.order_en,
        d.family_fa, d.family_en,
        d.genus_fa, d.genus_en,
        d.name_fa, d.name_en,
        d.agent_fa, d.agent_en
    ).joinToString(" ")
    return SearchMatcher.matchPrepared(prepared, SearchMatcher.indexPool(pool)).match
}
