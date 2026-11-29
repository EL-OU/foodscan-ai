package com.foodscan.ai.domain.analysis

import com.foodscan.ai.domain.model.Allergen
import com.foodscan.ai.domain.model.GlutenFlag
import com.foodscan.ai.domain.model.Product
import com.foodscan.ai.domain.model.SafetyLevel
import com.foodscan.ai.domain.model.SafetyLevel.GENERALLY_SAFE as SAFE
import com.foodscan.ai.domain.model.SafetyLevel.SAFE_IN_MODERATION as MODERATION
import com.foodscan.ai.domain.model.SafetyLevel.SENSITIVE_PEOPLE as SENSITIVE
import com.foodscan.ai.domain.model.SafetyLevel.UNDER_REVIEW as REVIEW

/**
 * Curated, plain-language reference for common ingredients and additives.
 * Safety wording follows EFSA / JECFA / IARC positions; nothing is called "dangerous".
 * Ingredients not in this list are shown honestly as "no reference information".
 */
data class KnowledgeEntry(
    val id: String,
    val eNumber: String?,
    val aliases: List<String>,
    val whatItIs: String,
    val purpose: String,
    val safety: SafetyLevel,
    val concerns: String?,
    val gluten: GlutenFlag,
    val allergens: Set<Allergen> = emptySet(),
    val isAdditive: Boolean = eNumber != null,
)

object IngredientKnowledgeBase {

    private fun e(
        id: String, eNumber: String?, aliases: List<String>, what: String, purpose: String,
        safety: SafetyLevel, concerns: String? = null, gluten: GlutenFlag = GlutenFlag.NO,
        allergens: Set<Allergen> = emptySet(),
    ) = KnowledgeEntry(id, eNumber, aliases, what, purpose, safety, concerns, gluten, allergens)

    val entries: List<KnowledgeEntry> = listOf(
        // ---------------- staples
        e("wheat_flour", null, listOf("wheat flour", "farine de ble", "harina de trigo", "دقيق القمح", "wheat", "ble", "trigo", "قمح"),
            "Flour milled from wheat grain.", "Main structure-forming ingredient in bread, pasta, biscuits.",
            SAFE, "Contains gluten: not suitable for coeliac disease or wheat allergy.", GlutenFlag.YES, setOf(Allergen.GLUTEN)),
        e("barley", null, listOf("barley", "orge", "cebada", "شعير"), "A cereal grain.", "Texture, flavour, fibre.",
            SAFE, "Contains gluten.", GlutenFlag.YES, setOf(Allergen.GLUTEN)),
        e("rye", null, listOf("rye", "seigle", "centeno", "جاودار"), "A cereal grain.", "Flour for breads and crispbreads.",
            SAFE, "Contains gluten.", GlutenFlag.YES, setOf(Allergen.GLUTEN)),
        e("malt", null, listOf("barley malt", "malt extract", "malt", "extrait de malt", "extracto de malta", "مالت"),
            "Germinated and dried cereal, usually barley.", "Sweetness, colour and flavour.",
            SAFE, "Usually from barley, so it contains gluten.", GlutenFlag.YES, setOf(Allergen.GLUTEN)),
        e("oats", null, listOf("oats", "oat flakes", "rolled oats", "oat", "avoine", "flocons d'avoine", "avena", "شوفان"),
            "A whole-grain cereal.", "Fibre (beta-glucan), texture.", SAFE,
            "Oats are often cross-contaminated with wheat; only certified gluten-free oats suit most people with coeliac disease. A small minority also react to oat protein (avenin).",
            GlutenFlag.DEPENDS_ON_SOURCE),
        e("rice", null, listOf("rice flour", "rice", "farine de riz", "riz", "harina de arroz", "arroz", "ارز", "دقيق الارز"),
            "A naturally gluten-free cereal.", "Base ingredient or flour.", SAFE, null, GlutenFlag.NO),
        e("corn", null, listOf("corn flour", "maize flour", "corn", "maize", "farine de mais", "mais", "harina de maiz", "maiz", "ذره"),
            "Maize, a naturally gluten-free cereal.", "Flour, texture.", SAFE, null, GlutenFlag.NO),
        e("sugar", null, listOf("sugar", "cane sugar", "sucre", "sucre de canne", "azucar", "سكر"),
            "Sucrose extracted from cane or beet.", "Sweetness, texture, preservation.", MODERATION,
            "WHO advises keeping free sugars below 10 % of daily energy (ideally below 5 %).", GlutenFlag.NO),
        e("glucose_syrup", null, listOf("glucose syrup", "glucose-fructose syrup", "sirop de glucose", "sirop de glucose-fructose", "jarabe de glucosa", "شراب الجلوكوز"),
            "A syrup made by breaking down starch.", "Sweetness, softness, prevents crystallisation.", MODERATION,
            "Counts as added sugar. Wheat-based glucose syrup is exempt from gluten labelling in the EU because processing removes gluten.",
            GlutenFlag.NO),
        e("hfcs", null, listOf("high fructose corn syrup", "high-fructose corn syrup", "corn syrup"),
            "Sweetener made from corn starch.", "Sweetness.", MODERATION, "Counts as added sugar.", GlutenFlag.NO),
        e("dextrose", null, listOf("dextrose", "dextrosa", "glucose"), "A simple sugar (glucose) made from starch.",
            "Sweetness, browning, fermentation.", MODERATION, "Counts as added sugar.", GlutenFlag.NO),
        e("maltodextrin", null, listOf("maltodextrin", "maltodextrine", "maltodextrina", "مالتوديكسترين"),
            "A starch-derived carbohydrate powder.", "Bulking agent, texture, carrier for flavours.", SAFE,
            "Raises blood sugar quickly. Wheat-based maltodextrin is considered gluten-free under EU rules.", GlutenFlag.NO),
        e("salt", null, listOf("salt", "sea salt", "sel", "sel de mer", "sal", "ملح"), "Sodium chloride.",
            "Flavour and preservation.", MODERATION, "WHO recommends less than 5 g of salt per day for adults.", GlutenFlag.NO),
        e("palm_oil", null, listOf("palm oil", "palm fat", "huile de palme", "graisse de palme", "aceite de palma", "زيت النخيل"),
            "Vegetable fat from oil palm fruit.", "Texture, shelf stability.", MODERATION,
            "High in saturated fat. EFSA has noted process contaminants (glycidyl esters) at high refining temperatures.", GlutenFlag.NO),
        e("sunflower_oil", null, listOf("sunflower oil", "huile de tournesol", "aceite de girasol", "زيت عباد الشمس"),
            "Oil pressed from sunflower seeds.", "Fat, cooking medium.", SAFE, null, GlutenFlag.NO),
        e("olive_oil", null, listOf("olive oil", "extra virgin olive oil", "huile d'olive", "aceite de oliva", "زيت الزيتون"),
            "Oil pressed from olives.", "Fat and flavour.", SAFE, null, GlutenFlag.NO),
        e("rapeseed_oil", null, listOf("rapeseed oil", "canola oil", "huile de colza", "aceite de colza"),
            "Oil from rapeseed.", "Fat.", SAFE, null, GlutenFlag.NO),
        e("hydrogenated_fat", null, listOf("partially hydrogenated", "hydrogenated vegetable oil", "hydrogenated", "graisse hydrogenee", "huile hydrogenee", "grasa hidrogenada", "مهدرج"),
            "Oil chemically hardened by hydrogenation.", "Solid texture, shelf life.", REVIEW,
            "Partial hydrogenation creates trans fats, linked to heart disease; the EU limits industrial trans fat to 2 g per 100 g fat.", GlutenFlag.NO),
        e("cocoa", null, listOf("cocoa butter", "cocoa mass", "cocoa powder", "cocoa", "beurre de cacao", "pate de cacao", "cacao", "manteca de cacao", "كاكاو"),
            "Products of the cocoa bean.", "Chocolate flavour and texture.", SAFE, null, GlutenFlag.NO),
        e("milk", null, listOf("skimmed milk powder", "whole milk powder", "milk powder", "milk", "lait ecreme en poudre", "lait en poudre", "lait", "leche en polvo", "leche", "حليب", "لبن"),
            "Cow's milk or milk solids.", "Flavour, texture, protein.", SAFE, "Milk allergen; contains lactose.", GlutenFlag.NO, setOf(Allergen.MILK)),
        e("whey", null, listOf("whey powder", "whey", "lactoserum", "petit-lait", "suero de leche", "مصل اللبن"),
            "The liquid part of milk left after cheese making.", "Protein, texture.", SAFE, "Milk allergen; contains lactose.", GlutenFlag.NO, setOf(Allergen.MILK)),
        e("butter", null, listOf("butter", "beurre", "mantequilla", "زبده"), "Milk fat.", "Flavour and texture.", MODERATION,
            "High in saturated fat. Milk allergen.", GlutenFlag.NO, setOf(Allergen.MILK)),
        e("cream", null, listOf("cream", "creme", "nata", "قشده"), "The fat-rich part of milk.", "Richness.", MODERATION,
            "Milk allergen.", GlutenFlag.NO, setOf(Allergen.MILK)),
        e("lactose", null, listOf("lactose", "لاكتوز"), "The natural sugar in milk.", "Sweetness, texture, carrier.", SAFE,
            "Causes symptoms in people with lactose intolerance.", GlutenFlag.NO, setOf(Allergen.MILK)),
        e("egg", null, listOf("whole egg", "egg yolk", "egg white", "eggs", "egg", "oeuf", "oeufs", "jaune d'oeuf", "huevo", "huevos", "بيض"),
            "Hen's egg or its parts.", "Binding, emulsifying, protein.", SAFE, "Egg allergen.", GlutenFlag.NO, setOf(Allergen.EGGS)),
        e("soy", null, listOf("soy protein", "soya protein", "soybeans", "soybean", "soy", "soya", "soja", "proteine de soja", "صويا"),
            "Soybean or soy protein.", "Protein, texture.", SAFE, "Soy allergen.", GlutenFlag.NO, setOf(Allergen.SOY)),
        e("soy_sauce", null, listOf("soy sauce", "soya sauce", "sauce soja", "salsa de soja", "shoyu", "صلصه الصويا"),
            "Fermented soybean sauce.", "Salty, savoury flavour.", MODERATION,
            "Usually brewed with wheat (contains gluten) unless labelled gluten-free tamari. High in salt.", GlutenFlag.DEPENDS_ON_SOURCE, setOf(Allergen.SOY)),
        e("peanut", null, listOf("peanuts", "peanut", "groundnut", "arachide", "arachides", "cacahuete", "cacahuetes", "mani", "فول سوداني"),
            "A legume often eaten as a nut.", "Flavour, protein, fat.", SAFE, "Peanut is a major allergen; reactions can be severe.", GlutenFlag.NO, setOf(Allergen.PEANUTS)),
        e("hazelnut", null, listOf("hazelnuts", "hazelnut", "noisette", "noisettes", "avellana", "avellanas", "بندق"),
            "Tree nut.", "Flavour, texture.", SAFE, "Tree-nut allergen.", GlutenFlag.NO, setOf(Allergen.TREE_NUTS)),
        e("almond", null, listOf("almonds", "almond", "amande", "amandes", "almendra", "almendras", "لوز"),
            "Tree nut.", "Flavour, texture.", SAFE, "Tree-nut allergen.", GlutenFlag.NO, setOf(Allergen.TREE_NUTS)),
        e("sesame", null, listOf("sesame seeds", "sesame", "sesame", "sesamo", "سمسم", "tahini", "طحينه"),
            "Seed of the sesame plant.", "Flavour, texture.", SAFE, "Sesame allergen.", GlutenFlag.NO, setOf(Allergen.SESAME)),
        e("yeast", null, listOf("yeast", "levure", "levadura", "خميره"), "A microorganism.", "Makes dough rise; flavour.",
            SAFE, null, GlutenFlag.NO),
        e("yeast_extract", null, listOf("yeast extract", "extrait de levure", "extracto de levadura", "مستخلص الخميره"),
            "Concentrated yeast flavour.", "Savoury (umami) taste.", SAFE,
            "Naturally contains glutamates. Can be made from brewer's yeast (barley) – check source if avoiding gluten.", GlutenFlag.DEPENDS_ON_SOURCE),
        e("starch", null, listOf("modified starch", "modified food starch", "starch", "amidon modifie", "amidon", "almidon modificado", "almidon", "نشا معدل", "نشا"),
            "Carbohydrate extracted from a plant (corn, potato, wheat, tapioca…).", "Thickening and texture.", SAFE,
            "Gluten depends on the plant source; in the EU a wheat source must be named on the label.", GlutenFlag.DEPENDS_ON_SOURCE),
        e("natural_flavouring", null, listOf("natural flavourings", "natural flavouring", "natural flavors", "natural flavor", "aromes naturels", "arome naturel", "aromas naturales", "aroma natural", "منكهات طبيعيه"),
            "Flavour substances obtained from natural sources.", "Taste.", SAFE, null, GlutenFlag.UNKNOWN),
        e("flavouring", null, listOf("flavourings", "flavouring", "flavors", "flavor", "aromes", "arome", "aromas", "aroma", "منكهات"),
            "Flavour preparations.", "Taste.", SAFE, "Exact composition is not disclosed on the label.", GlutenFlag.UNKNOWN),
        e("vanillin", null, listOf("vanillin", "vanilline", "vainillina", "فانيلين"), "The main flavour compound of vanilla, often synthetic.",
            "Vanilla taste.", SAFE, null, GlutenFlag.NO),

        // ---------------- additives (E-numbers)
        e("e100", "E100", listOf("curcumin", "curcumine", "curcumina"), "Yellow colour from turmeric.", "Colour.", SAFE),
        e("e101", "E101", listOf("riboflavin", "riboflavine"), "Vitamin B2 used as a yellow colour.", "Colour / vitamin.", SAFE),
        e("e102", "E102", listOf("tartrazine", "tartrazina"), "Synthetic yellow azo dye.", "Colour.", REVIEW,
            "EU requires the warning \"may have an adverse effect on activity and attention in children\". Can trigger reactions in some aspirin-sensitive people."),
        e("e104", "E104", listOf("quinoline yellow", "jaune de quinoleine"), "Synthetic yellow dye.", "Colour.", REVIEW,
            "Carries the EU warning on children's activity and attention."),
        e("e110", "E110", listOf("sunset yellow", "jaune orange s"), "Synthetic orange azo dye.", "Colour.", REVIEW,
            "Carries the EU warning on children's activity and attention."),
        e("e120", "E120", listOf("carmine", "cochineal", "carmin", "cochenille"), "Red colour made from cochineal insects.", "Colour.", SENSITIVE,
            "Not vegetarian/vegan; rare allergic reactions."),
        e("e122", "E122", listOf("azorubine", "carmoisine"), "Synthetic red azo dye.", "Colour.", REVIEW, "Carries the EU warning on children's activity and attention."),
        e("e124", "E124", listOf("ponceau 4r", "cochineal red a"), "Synthetic red azo dye.", "Colour.", REVIEW, "Carries the EU warning on children's activity and attention."),
        e("e129", "E129", listOf("allura red"), "Synthetic red azo dye.", "Colour.", REVIEW, "Carries the EU warning on children's activity and attention."),
        e("e150a", "E150A", listOf("plain caramel", "caramel color", "caramel colour"), "Caramel colour made by heating sugar.", "Brown colour.", SAFE),
        e("e150d", "E150D", listOf("sulphite ammonia caramel", "caramel au sulfite d'ammonium"), "Caramel colour made with ammonium sulphite.", "Brown colour (colas, sauces).", MODERATION,
            "May contain 4-MEI; EFSA considers current exposure safe within the ADI."),
        e("e160a", "E160A", listOf("beta-carotene", "carotenes", "beta-carotene", "betacaroteno"), "Orange pigment, provitamin A.", "Colour.", SAFE),
        e("e171", "E171", listOf("titanium dioxide", "dioxyde de titane", "dioxido de titanio"), "White mineral pigment.", "Whitening, opacity.", REVIEW,
            "No longer authorised as a food additive in the EU since 2022: EFSA (2021) could not rule out genotoxicity. Still permitted in some other countries."),
        e("e200", "E200", listOf("sorbic acid", "acide sorbique"), "Preservative.", "Prevents mould and yeast.", SAFE),
        e("e202", "E202", listOf("potassium sorbate", "sorbate de potassium", "sorbato de potasio"), "Preservative.", "Prevents mould and yeast.", SAFE),
        e("e211", "E211", listOf("sodium benzoate", "benzoate de sodium", "benzoato de sodio"), "Preservative.", "Prevents microbial growth in acidic foods.", MODERATION,
            "Can form traces of benzene with vitamin C under heat/light; regulators monitor levels. Some sensitivity reports."),
        e("e220", "E220", listOf("sulphur dioxide", "sulfur dioxide", "anhydride sulfureux"), "Sulphite preservative.", "Prevents browning and microbes.", SENSITIVE,
            "Sulphites are a declared allergen; can trigger asthma in sensitive people.", allergens = setOf(Allergen.SULPHITES)),
        e("e223", "E223", listOf("sodium metabisulphite", "disulfite de sodium", "metabisulfito de sodio"), "Sulphite preservative.", "Preservation, antioxidant.", SENSITIVE,
            "Sulphite allergen; can trigger asthma in sensitive people.", allergens = setOf(Allergen.SULPHITES)),
        e("e250", "E250", listOf("sodium nitrite", "nitrite de sodium", "nitrito de sodio"), "Curing salt.", "Preserves cured meats, prevents botulism, pink colour.", REVIEW,
            "EFSA (2017) confirmed safety within the ADI but noted nitrosamine formation; processed meat is classified by IARC as carcinogenic (Group 1)."),
        e("e252", "E252", listOf("potassium nitrate", "nitrate de potassium"), "Curing salt.", "Meat preservation.", REVIEW,
            "Converted to nitrite; same considerations as E250."),
        e("e270", "E270", listOf("lactic acid", "acide lactique", "acido lactico"), "Natural acid from fermentation.", "Acidity, preservation.", SAFE),
        e("e300", "E300", listOf("ascorbic acid", "acide ascorbique", "acido ascorbico"), "Vitamin C.", "Antioxidant.", SAFE),
        e("e306", "E306", listOf("tocopherols", "tocopherol", "vitamin e"), "Vitamin E.", "Antioxidant (prevents rancidity).", SAFE),
        e("e320", "E320", listOf("butylated hydroxyanisole", "bha"), "Synthetic antioxidant.", "Prevents fat rancidity.", REVIEW,
            "IARC Group 2B (possibly carcinogenic, based on animal data); EFSA maintains an ADI."),
        e("e322", "E322", listOf("lecithins", "lecithin", "soy lecithin", "sunflower lecithin", "lecithine", "lecithine de soja", "lecitina", "ليسيثين"),
            "Emulsifier from soy, sunflower or egg.", "Keeps fat and water mixed.", SAFE, "Soy lecithin: relevant only for highly sensitive soy allergy."),
        e("e330", "E330", listOf("citric acid", "acide citrique", "acido citrico", "حمض الستريك"), "Acid naturally present in citrus.", "Acidity, flavour, preservation.", SAFE),
        e("e407", "E407", listOf("carrageenan", "carraghenanes", "carragenina"), "Seaweed-derived thickener.", "Gel and texture.", MODERATION,
            "EFSA (2018) confirmed safety for the general population but requested more data; not permitted in infant formula in the EU."),
        e("e412", "E412", listOf("guar gum", "gomme de guar", "goma guar"), "Fibre from guar beans.", "Thickener.", SAFE),
        e("e415", "E415", listOf("xanthan gum", "gomme xanthane", "goma xantana"), "Fermentation-derived gum.", "Thickener, gluten replacer.", SAFE),
        e("e420", "E420", listOf("sorbitol"), "Sugar alcohol (polyol).", "Sweetener, humectant.", MODERATION, "Excessive consumption may have a laxative effect."),
        e("e433", "E433", listOf("polysorbate 80"), "Synthetic emulsifier.", "Texture.", MODERATION,
            "Approved within the ADI; some animal studies suggest effects on gut microbiota, human evidence is limited."),
        e("e440", "E440", listOf("pectin", "pectine", "pectina"), "Fruit fibre.", "Gelling agent (jams).", SAFE),
        e("e450", "E450", listOf("diphosphates", "disodium diphosphate", "diphosphate"), "Phosphate salt.", "Raising agent, texture.", MODERATION,
            "Phosphate intake from additives adds up; relevant for people with kidney disease."),
        e("e466", "E466", listOf("carboxymethyl cellulose", "carboxymethylcellulose", "cellulose gum"), "Cellulose-derived thickener.", "Texture.", MODERATION,
            "Approved; some studies suggest effects on gut microbiota, human evidence is limited."),
        e("e471", "E471", listOf("mono- and diglycerides of fatty acids", "mono and diglycerides", "mono- et diglycerides d'acides gras", "mono y digliceridos"),
            "Emulsifier made from fats.", "Texture, shelf life.", SAFE, "May be of animal origin (not always vegetarian)."),
        e("e500", "E500", listOf("sodium bicarbonate", "sodium carbonates", "bicarbonate de sodium", "carbonates de sodium", "bicarbonato de sodio"),
            "Baking soda.", "Raising agent.", SAFE),
        e("e503", "E503", listOf("ammonium carbonates", "carbonates d'ammonium"), "Raising agent.", "Makes biscuits rise.", SAFE),
        e("e621", "E621", listOf("monosodium glutamate", "glutamate monosodique", "glutamato monosodico", "msg"), "Flavour enhancer.", "Savoury taste.", MODERATION,
            "Considered safe by EFSA within an ADI of 30 mg/kg body weight; some people report short-term sensitivity."),
        e("e950", "E950", listOf("acesulfame k", "acesulfame potassium", "acesulfame-k"), "Intense sweetener.", "Sugar-free sweetness.", SAFE,
            "Approved by EFSA. WHO (2023) advises against relying on non-sugar sweeteners for weight control."),
        e("e951", "E951", listOf("aspartame"), "Intense sweetener.", "Sugar-free sweetness.", MODERATION,
            "IARC classified it Group 2B (2023, limited evidence); JECFA kept the ADI of 40 mg/kg. Must be avoided by people with phenylketonuria."),
        e("e954", "E954", listOf("saccharin", "saccharine", "sacarina"), "Intense sweetener.", "Sugar-free sweetness.", SAFE),
        e("e955", "E955", listOf("sucralose"), "Intense sweetener.", "Sugar-free sweetness.", SAFE,
            "Approved; ongoing research on high-temperature use and gut effects."),
        e("e960", "E960", listOf("steviol glycosides", "stevia", "glycosides de steviol"), "Sweetener from the stevia plant.", "Sugar-free sweetness.", SAFE),
    )

    private data class Indexed(val entry: KnowledgeEntry, val regex: Regex, val length: Int)

    private val index: List<Indexed> = entries.flatMap { entry ->
        entry.aliases.map { alias ->
            val norm = TextTools.normalize(alias)
            Indexed(entry, TextTools.termRegex(norm), norm.length)
        }
    }.sortedByDescending { it.length }

    private val byENumber: Map<String, KnowledgeEntry> =
        entries.filter { it.eNumber != null }.associateBy { it.eNumber!!.lowercase() }

    fun byCode(code: String): KnowledgeEntry? = byENumber[code.lowercase()]
        ?: byENumber[code.lowercase().trimEnd { it.isLetter() && it != 'e' }]

    /** Best (longest alias) match for a single ingredient text. */
    fun lookup(ingredient: String): KnowledgeEntry? {
        val norm = TextTools.normalize(ingredient)
        Regex("(?<![\\p{L}\\d])e\\s?-?(\\d{3,4}[a-z]?)").find(norm)?.let { m ->
            byCode("e" + m.groupValues[1])?.let { return it }
        }
        return index.firstOrNull { it.regex.containsMatchIn(norm) }?.entry
    }

    private val sweetenerIds = setOf("e420", "e950", "e951", "e954", "e955", "e960")
    fun mentionsSweetener(product: Product): Boolean {
        val text = TextTools.normalize(product.ingredientsText.orEmpty())
        if (text.isEmpty()) return false
        return index.any { it.entry.id in sweetenerIds && it.regex.containsMatchIn(text) }
    }
}
