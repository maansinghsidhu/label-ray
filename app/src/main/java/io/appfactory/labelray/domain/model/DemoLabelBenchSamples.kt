package io.appfactory.labelray.domain.model

import androidx.annotation.StringRes
import io.appfactory.labelray.R

/**
 * Interactive offline sample labels for the Demo / Photo Bench fallback when camera hardware
 * is unavailable or permission is declined, enabling immediate first-tap exploration.
 */
data class DemoLabelSample(
    val id: String,
    val title: String,
    @StringRes val titleRes: Int,
    val subtitle: String,
    @StringRes val subtitleRes: Int,
    val scanMode: ScanMode,
    val barcode: String?,
    val rawText: String,
    val simulatedTokens: List<OcrTokenBox>,
)

object DemoLabelBenchSamples {
    val samples: List<DemoLabelSample> =
        listOf(
            DemoLabelSample(
                id = "sample_cookie",
                title = "Artisan Oat & Choco Cookie",
                titleRes = R.string.demo_sample_cookie_title,
                subtitle = "Tests E471, whey, soy lecithin, sunflower oil & May Contain nuts",
                subtitleRes = R.string.demo_sample_cookie_subtitle,
                scanMode = ScanMode.FOOD,
                barcode = "5012345678900",
                rawText =
                listOf(
                    "Artisan Oat & Choco Cookie",
                    "Ingredients: Rolled oats, cane sugar, sunflower oil, dark chocolate chips " +
                        "(sugar, cocoa mass, soy lecithin, natural vanilla), whey powder, E471, sea salt.",
                    "May contain: peanuts, tree nuts, sesame.",
                    "Serving Size: 2 cookies (38g)",
                    "Servings Per Container: 6",
                    "Calories: 190 kcal",
                    "Total Fat: 9g",
                    "Saturated Fat: 3g",
                    "Total Carbohydrate: 25g",
                    "Dietary Fiber: 3g",
                    "Total Sugars: 11g",
                    "Protein: 3g",
                    "Sodium: 115mg",
                ).joinToString("\n"),
                simulatedTokens =
                listOf(
                    OcrTokenBox("Rolled oats,", NormalizedBoundingBox(0.08f, 0.22f, 0.36f, 0.30f), 0),
                    OcrTokenBox("cane sugar,", NormalizedBoundingBox(0.38f, 0.22f, 0.64f, 0.30f), 0),
                    OcrTokenBox("sunflower oil,", NormalizedBoundingBox(0.66f, 0.22f, 0.92f, 0.30f), 0),
                    OcrTokenBox("soy lecithin,", NormalizedBoundingBox(0.08f, 0.34f, 0.38f, 0.42f), 1),
                    OcrTokenBox("whey powder,", NormalizedBoundingBox(0.40f, 0.34f, 0.71f, 0.42f), 1),
                    OcrTokenBox("E471,", NormalizedBoundingBox(0.73f, 0.34f, 0.89f, 0.42f), 1),
                    OcrTokenBox(
                        "May contain: peanuts, tree nuts, sesame",
                        NormalizedBoundingBox(0.08f, 0.50f, 0.90f, 0.60f),
                        2,
                    ),
                ),
            ),
            DemoLabelSample(
                id = "sample_broth",
                title = "Savory Pantry Broth Cube",
                titleRes = R.string.demo_sample_broth_title,
                subtitle = "Tests Halal/Vegan ambiguities: E621, E631, gelatin, maltodextrin, carmine",
                subtitleRes = R.string.demo_sample_broth_subtitle,
                scanMode = ScanMode.FOOD,
                barcode = "4009876543211",
                rawText =
                listOf(
                    "Savory Pantry Broth Cube",
                    "Ingredients: Sea salt, maltodextrin, yeast extract, E621, disodium inosinate " +
                        "(E631), beef gelatin, canola oil, onion powder, E120, natural flavors.",
                    "Serving Size: 1 cube (10g)",
                    "Calories: 25 kcal",
                    "Total Fat: 1g",
                    "Total Carbohydrate: 3g",
                    "Protein: 1g",
                    "Sodium: 880mg",
                ).joinToString("\n"),
                simulatedTokens =
                listOf(
                    OcrTokenBox("Sea salt,", NormalizedBoundingBox(0.08f, 0.22f, 0.28f, 0.30f), 0),
                    OcrTokenBox("maltodextrin,", NormalizedBoundingBox(0.30f, 0.22f, 0.62f, 0.30f), 0),
                    OcrTokenBox("E621,", NormalizedBoundingBox(0.64f, 0.22f, 0.80f, 0.30f), 0),
                    OcrTokenBox("E631,", NormalizedBoundingBox(0.08f, 0.35f, 0.24f, 0.43f), 1),
                    OcrTokenBox("gelatin,", NormalizedBoundingBox(0.26f, 0.35f, 0.48f, 0.43f), 1),
                    OcrTokenBox("canola oil,", NormalizedBoundingBox(0.50f, 0.35f, 0.74f, 0.43f), 1),
                    OcrTokenBox("E120", NormalizedBoundingBox(0.76f, 0.35f, 0.91f, 0.43f), 1),
                ),
            ),
            DemoLabelSample(
                id = "sample_clean_bar",
                title = "Organic Olive & Fig Oat Bar",
                titleRes = R.string.demo_sample_clean_bar_title,
                subtitle = "Clean alternative for Shelf A/B comparison (minimal triggers)",
                subtitleRes = R.string.demo_sample_clean_bar_subtitle,
                scanMode = ScanMode.FOOD,
                barcode = "7290011223344",
                rawText =
                """
                    Organic Olive & Fig Oat Bar
                    Ingredients: Rolled oats, dates, extra virgin olive oil, chia seeds, cocoa butter, sea salt.
                    Serving Size: 1 bar (40g)
                    Servings Per Container: 5
                    Calories: 160 kcal
                    Total Fat: 6g
                    Saturated Fat: 1.5g
                    Total Carbohydrate: 24g
                    Dietary Fiber: 5g
                    Total Sugars: 7g
                    Protein: 4g
                    Sodium: 65mg
                """.trimIndent(),
                simulatedTokens =
                listOf(
                    OcrTokenBox("Rolled oats,", NormalizedBoundingBox(0.08f, 0.24f, 0.38f, 0.32f), 0),
                    OcrTokenBox("dates,", NormalizedBoundingBox(0.40f, 0.24f, 0.56f, 0.32f), 0),
                    OcrTokenBox("extra virgin olive oil,", NormalizedBoundingBox(0.58f, 0.24f, 0.92f, 0.32f), 0),
                    OcrTokenBox("chia seeds,", NormalizedBoundingBox(0.08f, 0.37f, 0.35f, 0.45f), 1),
                    OcrTokenBox("cocoa butter,", NormalizedBoundingBox(0.37f, 0.37f, 0.67f, 0.45f), 1),
                    OcrTokenBox("sea salt", NormalizedBoundingBox(0.69f, 0.37f, 0.89f, 0.45f), 1),
                ),
            ),
            DemoLabelSample(
                id = "sample_inci",
                title = "Botanical Barrier Cream INCI",
                titleRes = R.string.demo_sample_inci_title,
                subtitle = "Tests Cosmetic INCI: niacinamide, squalane, parfum, phenoxyethanol, lanolin",
                subtitleRes = R.string.demo_sample_inci_subtitle,
                scanMode = ScanMode.COSMETIC_INCI,
                barcode = "3600550998877",
                rawText =
                listOf(
                    "Botanical Barrier Cream",
                    "INCI: Aqua, Glycerin, Niacinamide, Butyrospermum Parkii Butter, Squalane, " +
                        "Dimethicone, Ceteareth-20, Lanolin, Phenoxyethanol, Parfum, Linalool, " +
                        "Limonene, Methylparaben.",
                ).joinToString("\n"),
                simulatedTokens =
                listOf(
                    OcrTokenBox("Aqua,", NormalizedBoundingBox(0.07f, 0.22f, 0.24f, 0.30f), 0),
                    OcrTokenBox("Niacinamide,", NormalizedBoundingBox(0.26f, 0.22f, 0.58f, 0.30f), 0),
                    OcrTokenBox("Squalane,", NormalizedBoundingBox(0.60f, 0.22f, 0.88f, 0.30f), 0),
                    OcrTokenBox("Lanolin,", NormalizedBoundingBox(0.07f, 0.36f, 0.30f, 0.44f), 1),
                    OcrTokenBox("Phenoxyethanol,", NormalizedBoundingBox(0.32f, 0.36f, 0.70f, 0.44f), 1),
                    OcrTokenBox("Parfum,", NormalizedBoundingBox(0.72f, 0.36f, 0.91f, 0.44f), 1),
                    OcrTokenBox("Linalool,", NormalizedBoundingBox(0.07f, 0.50f, 0.33f, 0.58f), 2),
                    OcrTokenBox("Methylparaben", NormalizedBoundingBox(0.35f, 0.50f, 0.74f, 0.58f), 2),
                ),
            ),
        )
}
