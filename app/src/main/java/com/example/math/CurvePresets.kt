package com.example.math

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.*
import java.util.UUID
import kotlin.math.*

enum class CurveCategory(val displayName: String) {
    ALL("All"),
    HARMONIC("Harmonic"),
    CLASSICAL("Classical"),
    CHAOS("Chaos"),
    GEOMETRY("Geometry")
}

data class CurvePreset(
    val id: String,
    val name: String,
    val subtitle: String,
    val category: CurveCategory,
    val badge: String,
    val formulaPreview: String,
    val accentColor: Color,
    val secondaryColor: Color? = null,
    val viewport: Viewport,
    val preferredDurationMs: Long = 2800L,
    val description: String,
    val keywords: List<String>,
    val previewPoints: List<Pair<Float, Float>>,
    val buildItems: () -> List<GraphItem>
)

object CurvePresets {

    // Cached RK4 trajectories so loading & previewing attractors is instantaneous
    private val lorenzPoints: List<Pair<Double, Double>> by lazy { computeLorenzAttractor() }
    private val rosslerPoints: List<Pair<Double, Double>> by lazy { computeRosslerAttractor() }
    private val aizawaPoints: List<Pair<Double, Double>> by lazy { computeAizawaAttractor() }

    val all: List<CurvePreset> by lazy {
        listOf(
            CurvePreset(
                id = "lissajous_3_2",
                name = "Lissajous Curve (3:2)",
                subtitle = "Harmonic Oscillation Knot",
                category = CurveCategory.HARMONIC,
                badge = "Parametric",
                formulaPreview = "x = 4sin(3t + π/2), y = 4sin(2t)",
                accentColor = CurveCyan,
                viewport = Viewport(-5.5, 5.5, -5.5, 5.5),
                preferredDurationMs = 2800L,
                description = "Studied by Jules Antoine Lissajous in 1857, this curve traces the superposition of two perpendicular harmonic oscillations with a 3:2 frequency ratio and a π/2 phase shift. Widely used on oscilloscopes to measure phase and frequency ratios.",
                keywords = listOf("lissajous", "bowditch", "harmonic knot", "oscilloscope"),
                previewPoints = sampleParametricNormalized(0.0, 2.0 * PI, 140) { t ->
                    4.0 * sin(3.0 * t + PI / 2.0) to 4.0 * sin(2.0 * t)
                },
                buildItems = {
                    listOf(
                        GraphItem.Parametric(
                            id = UUID.randomUUID().toString(),
                            xExpr = "4*sin(3*t + pi/2)",
                            yExpr = "4*sin(2*t)",
                            tMin = 0.0,
                            tMax = 2.0 * PI,
                            label = "Lissajous 3:2",
                            color = CurveCyan,
                            samples = 1400
                        )
                    )
                }
            ),
            CurvePreset(
                id = "cardioid",
                name = "Cardioid",
                subtitle = "Heart-Shaped Epicycloid",
                category = CurveCategory.CLASSICAL,
                badge = "Polar · Parametric",
                formulaPreview = "r = 2(1 − cos θ)",
                accentColor = CurveMagenta,
                viewport = Viewport(-5.0, 2.0, -3.5, 3.5),
                preferredDurationMs = 2600L,
                description = "The cardioid is traced by a point on the circumference of a circle rolling around another circle of equal radius. It naturally appears as the caustic light curve inside a coffee cup and forms the central bulb of the Mandelbrot set.",
                keywords = listOf("cardioid", "epicycloid", "coffee cup caustic"),
                previewPoints = sampleParametricNormalized(0.0, 2.0 * PI, 120) { t ->
                    val r = 2.0 * (1.0 - cos(t))
                    (r * cos(t)) to (r * sin(t))
                },
                buildItems = {
                    listOf(
                        GraphItem.Parametric(
                            id = UUID.randomUUID().toString(),
                            xExpr = "2*(1 - cos(t))*cos(t)",
                            yExpr = "2*(1 - cos(t))*sin(t)",
                            tMin = 0.0,
                            tMax = 2.0 * PI,
                            label = "Cardioid: r = 2(1 - cos t)",
                            color = CurveMagenta,
                            samples = 1200
                        )
                    )
                }
            ),
            CurvePreset(
                id = "lorenz_attractor",
                name = "Lorenz Attractor",
                subtitle = "1963 Chaotic Butterfly System",
                category = CurveCategory.CHAOS,
                badge = "ODE · RK4",
                formulaPreview = "dx/dt = σ(y−x), dy/dt = x(ρ−z)−y, dz/dt = xy−βz",
                accentColor = CurveCyan,
                secondaryColor = CurveMagenta,
                viewport = Viewport(-26.0, 26.0, 0.0, 52.0),
                preferredDurationMs = 4800L,
                description = "Discovered by Edward Lorenz in 1963 while modeling atmospheric convection (σ = 10, ρ = 28, β = 8/3). Integrated here via 4th-order Runge-Kutta and projected onto the (x, z) plane, the trajectory orbits two chaotic lobes forever without repeating.",
                keywords = listOf("lorenz", "attractor", "chaos", "butterfly effect", "strange attractor"),
                previewPoints = downsampleNormalized(lorenzPoints, 260),
                buildItems = {
                    listOf(
                        GraphItem.Trajectory(
                            id = UUID.randomUUID().toString(),
                            points = lorenzPoints,
                            formulaDisplay = "dx/dt = 10(y-x), dy/dt = x(28-z)-y, dz/dt = xy-(8/3)z  [x-z projection]",
                            systemType = "Chaotic ODE System (RK4)",
                            label = "Lorenz Attractor (σ=10, ρ=28, β=8/3)",
                            color = CurveCyan,
                            secondaryColor = CurveMagenta
                        )
                    )
                }
            ),
            CurvePreset(
                id = "butterfly_curve",
                name = "Butterfly Curve",
                subtitle = "Temple H. Fay's Transcendental",
                category = CurveCategory.CLASSICAL,
                badge = "Parametric",
                formulaPreview = "r = e^(cos t) − 2cos(4t) − sin⁵(t/12)",
                accentColor = CurvePurple,
                viewport = Viewport(-4.8, 4.8, -3.6, 5.2),
                preferredDurationMs = 4200L,
                description = "Discovered by Temple H. Fay in 1989 at the University of Southern Mississippi. Combining exponential and multi-frequency trigonometric terms over t ∈ [0, 12π], it weaves intricate nested wings.",
                keywords = listOf("butterfly curve", "temple fay", "fay butterfly"),
                previewPoints = sampleParametricNormalized(0.0, 12.0 * PI, 280) { t ->
                    val r = exp(cos(t)) - 2.0 * cos(4.0 * t) - sin(t / 12.0).pow(5.0)
                    (sin(t) * r) to (cos(t) * r)
                },
                buildItems = {
                    listOf(
                        GraphItem.Parametric(
                            id = UUID.randomUUID().toString(),
                            xExpr = "sin(t)*(exp(cos(t)) - 2*cos(4*t) - (sin(t/12))^5)",
                            yExpr = "cos(t)*(exp(cos(t)) - 2*cos(4*t) - (sin(t/12))^5)",
                            tMin = 0.0,
                            tMax = 12.0 * PI,
                            label = "Butterfly Curve (t ∈ [0, 12π])",
                            color = CurvePurple,
                            samples = 2800
                        )
                    )
                }
            ),
            CurvePreset(
                id = "rossler_attractor",
                name = "Rössler Attractor",
                subtitle = "1976 Folded Chaotic Spiral",
                category = CurveCategory.CHAOS,
                badge = "ODE · RK4",
                formulaPreview = "dx/dt = −y−z, dy/dt = x+ay, dz/dt = b+z(x−c)",
                accentColor = CurveEmerald,
                secondaryColor = CurveCyan,
                viewport = Viewport(-13.0, 14.0, -13.0, 11.0),
                preferredDurationMs = 4500L,
                description = "Designed by Otto Rössler in 1976 as a minimal continuous chaotic system (a = 0.2, b = 0.2, c = 5.7) with a single nonlinear term. Its (x, y) projection spirals outward before folding smoothly back into the inner attractor band.",
                keywords = listOf("rossler", "rössler", "rossler attractor"),
                previewPoints = downsampleNormalized(rosslerPoints, 240),
                buildItems = {
                    listOf(
                        GraphItem.Trajectory(
                            id = UUID.randomUUID().toString(),
                            points = rosslerPoints,
                            formulaDisplay = "dx/dt = -y-z, dy/dt = x+0.2y, dz/dt = 0.2+z(x-5.7)  [x-y projection]",
                            systemType = "Chaotic ODE System (RK4)",
                            label = "Rössler Attractor (a=0.2, b=0.2, c=5.7)",
                            color = CurveEmerald,
                            secondaryColor = CurveCyan
                        )
                    )
                }
            ),
            CurvePreset(
                id = "rose_curve",
                name = "Rose Curve (8-Petal)",
                subtitle = "Rhodonea Polar Sinusoid",
                category = CurveCategory.CLASSICAL,
                badge = "Polar · Parametric",
                formulaPreview = "r = 4cos(4θ)",
                accentColor = CurveAmber,
                viewport = Viewport(-5.5, 5.5, -5.5, 5.5),
                preferredDurationMs = 3000L,
                description = "Named rhodonea by Italian mathematician Guido Grandi in 1723. When the angular multiplier k is even (k = 4), the polar sinusoid r = a·cos(kθ) traces 2k = 8 perfectly symmetrical petals.",
                keywords = listOf("rose curve", "rhodonea", "petal", "grandi"),
                previewPoints = sampleParametricNormalized(0.0, 2.0 * PI, 180) { t ->
                    val r = 4.0 * cos(4.0 * t)
                    (r * cos(t)) to (r * sin(t))
                },
                buildItems = {
                    listOf(
                        GraphItem.Parametric(
                            id = UUID.randomUUID().toString(),
                            xExpr = "4*cos(4*t)*cos(t)",
                            yExpr = "4*cos(4*t)*sin(t)",
                            tMin = 0.0,
                            tMax = 2.0 * PI,
                            label = "Rose Curve: r = 4cos(4t)",
                            color = CurveAmber,
                            samples = 1600
                        )
                    )
                }
            ),
            CurvePreset(
                id = "lissajous_5_4",
                name = "Lissajous Weave (5:4)",
                subtitle = "High-Order Phase Braid",
                category = CurveCategory.HARMONIC,
                badge = "Parametric",
                formulaPreview = "x = 4.5sin(5t + π/4), y = 4.5sin(4t)",
                accentColor = CurveIndigo,
                viewport = Viewport(-6.0, 6.0, -6.0, 6.0),
                preferredDurationMs = 3400L,
                description = "A higher-order Lissajous weave with a 5:4 harmonic ratio and π/4 phase offset. Increasing coprime frequency ratios fills the bounding square with progressively denser geometric braiding.",
                keywords = listOf("lissajous 5:4", "harmonic weave", "braid"),
                previewPoints = sampleParametricNormalized(0.0, 2.0 * PI, 200) { t ->
                    4.5 * sin(5.0 * t + PI / 4.0) to 4.5 * sin(4.0 * t)
                },
                buildItems = {
                    listOf(
                        GraphItem.Parametric(
                            id = UUID.randomUUID().toString(),
                            xExpr = "4.5*sin(5*t + pi/4)",
                            yExpr = "4.5*sin(4*t)",
                            tMin = 0.0,
                            tMax = 2.0 * PI,
                            label = "Lissajous 5:4",
                            color = CurveIndigo,
                            samples = 1800
                        )
                    )
                }
            ),
            CurvePreset(
                id = "aizawa_attractor",
                name = "Aizawa Attractor",
                subtitle = "Chaotic Torus Shell",
                category = CurveCategory.CHAOS,
                badge = "ODE · RK4",
                formulaPreview = "dx/dt = (z−b)x−dy, dz/dt = c+az−z³/3−...",
                accentColor = CurveAmber,
                secondaryColor = CurveMagenta,
                viewport = Viewport(-2.2, 2.2, -1.4, 2.4),
                preferredDurationMs = 4600L,
                description = "The Aizawa dynamical system creates a shimmering spherical torus shell punctured by an axial tube. Trajectories wind rapidly around the outer surface before diving down the central core and looping outward again.",
                keywords = listOf("aizawa", "aizawa attractor", "torus attractor"),
                previewPoints = downsampleNormalized(aizawaPoints, 260),
                buildItems = {
                    listOf(
                        GraphItem.Trajectory(
                            id = UUID.randomUUID().toString(),
                            points = aizawaPoints,
                            formulaDisplay = "Aizawa 3D Chaotic Torus (a=0.95, b=0.7, c=0.6, d=3.5, e=0.25, f=0.1)",
                            systemType = "Chaotic ODE System (RK4)",
                            label = "Aizawa Attractor (Tilted 2D Projection)",
                            color = CurveAmber,
                            secondaryColor = CurveMagenta
                        )
                    )
                }
            ),
            CurvePreset(
                id = "lemniscate",
                name = "Lemniscate of Bernoulli",
                subtitle = "Iconic Infinity Ribbon",
                category = CurveCategory.CLASSICAL,
                badge = "Parametric",
                formulaPreview = "x = a·cos(t)/(1+sin²t), y = a·sin(t)cos(t)/(1+sin²t)",
                accentColor = CurveTeal,
                viewport = Viewport(-6.0, 6.0, -3.5, 3.5),
                preferredDurationMs = 2600L,
                description = "Described by Jakob Bernoulli in 1694 as the locus of points whose product of distances to two foci is constant. Its graceful figure-eight silhouette inspired the modern mathematical infinity symbol (∞).",
                keywords = listOf("lemniscate", "bernoulli", "infinity curve", "figure eight"),
                previewPoints = sampleParametricNormalized(0.0, 2.0 * PI, 140) { t ->
                    val denom = 1.0 + sin(t).pow(2.0)
                    (4.5 * cos(t) / denom) to (4.5 * sin(t) * cos(t) / denom)
                },
                buildItems = {
                    listOf(
                        GraphItem.Parametric(
                            id = UUID.randomUUID().toString(),
                            xExpr = "4.5*cos(t)/(1 + (sin(t))^2)",
                            yExpr = "4.5*sin(t)*cos(t)/(1 + (sin(t))^2)",
                            tMin = 0.0,
                            tMax = 2.0 * PI,
                            label = "Lemniscate of Bernoulli",
                            color = CurveTeal,
                            samples = 1200
                        )
                    )
                }
            ),
            CurvePreset(
                id = "astroid",
                name = "Hypocycloid (Astroid)",
                subtitle = "4-Cusped Star Envelope",
                category = CurveCategory.GEOMETRY,
                badge = "Parametric",
                formulaPreview = "x = 4cos³(t), y = 4sin³(t)",
                accentColor = CurveOrange,
                viewport = Viewport(-5.5, 5.5, -5.5, 5.5),
                preferredDurationMs = 2600L,
                description = "A four-cusped hypocycloid traced by a point on a circle of radius 1 rolling inside a circle of radius 4. It is also the exact envelope formed by a ladder sliding down a vertical wall along a horizontal floor.",
                keywords = listOf("astroid", "hypocycloid", "sliding ladder", "cusp"),
                previewPoints = sampleParametricNormalized(0.0, 2.0 * PI, 120) { t ->
                    (4.0 * cos(t).pow(3.0)) to (4.0 * sin(t).pow(3.0))
                },
                buildItems = {
                    listOf(
                        GraphItem.Parametric(
                            id = UUID.randomUUID().toString(),
                            xExpr = "4*(cos(t))^3",
                            yExpr = "4*(sin(t))^3",
                            tMin = 0.0,
                            tMax = 2.0 * PI,
                            label = "Astroid: x^(2/3) + y^(2/3) = 4^(2/3)",
                            color = CurveOrange,
                            samples = 1200
                        )
                    )
                }
            ),
            CurvePreset(
                id = "epitrochoid",
                name = "Epitrochoid Spirograph",
                subtitle = "Rolling Gear Roulette",
                category = CurveCategory.GEOMETRY,
                badge = "Parametric",
                formulaPreview = "x = 3.2cos(t) − 1.6cos(6t), y = 3.2sin(t) − 1.6sin(6t)",
                accentColor = CurveEmerald,
                viewport = Viewport(-6.0, 6.0, -6.0, 6.0),
                preferredDurationMs = 3200L,
                description = "A roulette curve generated by a point attached to a circle rolling around the outside of a fixed circle — the exact mathematics behind Spirograph gears and the Wankel rotary engine housing.",
                keywords = listOf("epitrochoid", "spirograph", "roulette"),
                previewPoints = sampleParametricNormalized(0.0, 2.0 * PI, 180) { t ->
                    (3.2 * cos(t) - 1.6 * cos(6.0 * t)) to (3.2 * sin(t) - 1.6 * sin(6.0 * t))
                },
                buildItems = {
                    listOf(
                        GraphItem.Parametric(
                            id = UUID.randomUUID().toString(),
                            xExpr = "3.2*cos(t) - 1.6*cos(6*t)",
                            yExpr = "3.2*sin(t) - 1.6*sin(6*t)",
                            tMin = 0.0,
                            tMax = 2.0 * PI,
                            label = "Epitrochoid (5-Loop Spirograph)",
                            color = CurveEmerald,
                            samples = 1600
                        )
                    )
                }
            ),
            CurvePreset(
                id = "heart_curve",
                name = "Parametric Heart",
                subtitle = "Harmonic Trigonometric Heart",
                category = CurveCategory.GEOMETRY,
                badge = "Parametric",
                formulaPreview = "x = 16sin³t, y = 13cos t − 5cos 2t − 2cos 3t − cos 4t",
                accentColor = CurveMagenta,
                viewport = Viewport(-7.5, 7.5, -7.5, 6.5),
                preferredDurationMs = 2600L,
                description = "A classic parametric heart curve formed by pairing a cubed sine wave horizontally with a four-term Fourier cosine series vertically, creating a sharp upper cleft and smooth lower point.",
                keywords = listOf("heart", "heart curve", "valentine"),
                previewPoints = sampleParametricNormalized(0.0, 2.0 * PI, 140) { t ->
                    val x = 0.35 * (16.0 * sin(t).pow(3.0))
                    val y = 0.35 * (13.0 * cos(t) - 5.0 * cos(2.0 * t) - 2.0 * cos(3.0 * t) - cos(4.0 * t))
                    x to y
                },
                buildItems = {
                    listOf(
                        GraphItem.Parametric(
                            id = UUID.randomUUID().toString(),
                            xExpr = "0.35*(16*(sin(t))^3)",
                            yExpr = "0.35*(13*cos(t) - 5*cos(2*t) - 2*cos(3*t) - cos(4*t))",
                            tMin = 0.0,
                            tMax = 2.0 * PI,
                            label = "Parametric Heart Curve",
                            color = CurveMagenta,
                            samples = 1200
                        )
                    )
                }
            ),
            CurvePreset(
                id = "archimedean_spiral",
                name = "Archimedean Spiral",
                subtitle = "Constant-Spacing Polar Coil",
                category = CurveCategory.CLASSICAL,
                badge = "Polar · Parametric",
                formulaPreview = "r = 0.25θ  (θ ∈ [0, 10π])",
                accentColor = CurveCyan,
                viewport = Viewport(-9.5, 9.5, -9.5, 9.5),
                preferredDurationMs = 3400L,
                description = "Analyzed by Archimedes in his treatise On Spirals (c. 225 BC). Unlike a logarithmic spiral, every successive full turn of an Archimedean spiral maintains a constant separation distance of 2πb.",
                keywords = listOf("archimedean", "archimedes spiral", "coil"),
                previewPoints = sampleParametricNormalized(0.0, 10.0 * PI, 180) { t ->
                    (0.25 * t * cos(t)) to (0.25 * t * sin(t))
                },
                buildItems = {
                    listOf(
                        GraphItem.Parametric(
                            id = UUID.randomUUID().toString(),
                            xExpr = "0.25*t*cos(t)",
                            yExpr = "0.25*t*sin(t)",
                            tMin = 0.0,
                            tMax = 10.0 * PI,
                            label = "Archimedean Spiral: r = 0.25t",
                            color = CurveCyan,
                            samples = 1800
                        )
                    )
                }
            ),
            CurvePreset(
                id = "damped_harmonic",
                name = "Damped Wave & Envelope",
                subtitle = "Exponentially Decaying Oscillation",
                category = CurveCategory.HARMONIC,
                badge = "Multi-Curve",
                formulaPreview = "y = 3.5e^(−0.22|x|)cos(3x)  &  ±3.5e^(−0.22|x|)",
                accentColor = CurveCyan,
                secondaryColor = CurveAmber,
                viewport = Viewport(-10.0, 10.0, -4.5, 4.5),
                preferredDurationMs = 3000L,
                description = "Models underdamped mechanical springs, RLC electrical circuits, and acoustic ringing. The amber upper and lower exponential decay envelopes tightly bound every peak of the cyan carrier wave.",
                keywords = listOf("damped", "harmonic oscillator", "envelope", "damped wave"),
                previewPoints = sampleParametricNormalized(-10.0, 10.0, 140) { x ->
                    x to (3.5 * exp(-0.22 * abs(x)) * cos(3.0 * x))
                },
                buildItems = {
                    listOf(
                        GraphItem.Explicit(
                            id = UUID.randomUUID().toString(),
                            expression = "3.5*exp(-0.22*abs(x))*cos(3*x)",
                            label = "y = 3.5e^(-0.22|x|)cos(3x)",
                            color = CurveCyan
                        ),
                        GraphItem.Explicit(
                            id = UUID.randomUUID().toString(),
                            expression = "3.5*exp(-0.22*abs(x))",
                            label = "Upper Envelope: +3.5e^(-0.22|x|)",
                            color = CurveAmber
                        ),
                        GraphItem.Explicit(
                            id = UUID.randomUUID().toString(),
                            expression = "-3.5*exp(-0.22*abs(x))",
                            label = "Lower Envelope: -3.5e^(-0.22|x|)",
                            color = CurveAmber
                        )
                    )
                }
            ),
            CurvePreset(
                id = "fourier_square",
                name = "Fourier Square Wave",
                subtitle = "Odd Harmonic Convergence",
                category = CurveCategory.HARMONIC,
                badge = "Multi-Curve",
                formulaPreview = "(4/π)[sin x + ⅓sin 3x + ⅕sin 5x + ⅐sin 7x]",
                accentColor = CurvePurple,
                secondaryColor = CurveEmerald,
                viewport = Viewport(-6.5, 6.5, -2.0, 2.0),
                preferredDurationMs = 3200L,
                description = "Joseph Fourier proved that discontinuous waveforms can be built by summing pure sine waves. Watch the 1st, 3rd, and 7th-order odd harmonic partial sums converge toward a sharp square wave with Gibbs overshoot near each jump.",
                keywords = listOf("fourier", "square wave", "harmonics", "gibbs"),
                previewPoints = sampleParametricNormalized(-6.5, 6.5, 140) { x ->
                    val y = (4.0 / PI) * (sin(x) + sin(3.0 * x) / 3.0 + sin(5.0 * x) / 5.0 + sin(7.0 * x) / 7.0)
                    x to y
                },
                buildItems = {
                    listOf(
                        GraphItem.Explicit(
                            id = UUID.randomUUID().toString(),
                            expression = "(4/pi)*sin(x)",
                            label = "1st Harmonic: (4/π)sin(x)",
                            color = CurveCyan
                        ),
                        GraphItem.Explicit(
                            id = UUID.randomUUID().toString(),
                            expression = "(4/pi)*(sin(x) + sin(3*x)/3)",
                            label = "3rd Order Sum",
                            color = CurvePurple
                        ),
                        GraphItem.Explicit(
                            id = UUID.randomUUID().toString(),
                            expression = "(4/pi)*(sin(x) + sin(3*x)/3 + sin(5*x)/5 + sin(7*x)/7)",
                            label = "7th Order Square Wave",
                            color = CurveEmerald
                        )
                    )
                }
            )
        )
    }

    // Featured presets highlighted in the quick showcase carousel on the main screen
    val featured: List<CurvePreset> by lazy {
        val featuredIds = listOf(
            "lissajous_3_2",
            "cardioid",
            "lorenz_attractor",
            "butterfly_curve",
            "rose_curve",
            "rossler_attractor",
            "lemniscate",
            "epitrochoid"
        )
        featuredIds.mapNotNull { id -> all.find { it.id == id } }
    }

    fun findById(id: String): CurvePreset? = all.find { it.id == id }

    fun findByQuery(rawQuery: String): CurvePreset? {
        val lower = rawQuery.trim().lowercase()
        if (lower.isEmpty()) return null
        return all.firstOrNull { preset ->
            lower == preset.name.lowercase() ||
                preset.keywords.any { keyword -> lower.contains(keyword) }
        }
    }

    // ---- 4th-order Runge-Kutta (RK4) Numerical Integrators ----

    private fun computeLorenzAttractor(): List<Pair<Double, Double>> {
        val sigma = 10.0
        val rho = 28.0
        val beta = 8.0 / 3.0
        val dt = 0.008
        var x = 0.1
        var y = 0.0
        var z = 0.0

        fun deriv(px: Double, py: Double, pz: Double): Triple<Double, Double, Double> =
            Triple(
                sigma * (py - px),
                px * (rho - pz) - py,
                px * py - beta * pz
            )

        // Warmup transient steps so trajectory starts directly on the strange attractor
        repeat(300) {
            val next = rk4Step(x, y, z, dt, ::deriv)
            x = next.first; y = next.second; z = next.third
        }

        val points = ArrayList<Pair<Double, Double>>(3600)
        repeat(3600) {
            points.add(x to z)
            val next = rk4Step(x, y, z, dt, ::deriv)
            x = next.first; y = next.second; z = next.third
        }
        return points
    }

    private fun computeRosslerAttractor(): List<Pair<Double, Double>> {
        val a = 0.2
        val b = 0.2
        val c = 5.7
        val dt = 0.028
        var x = 0.1
        var y = 0.1
        var z = 0.1

        fun deriv(px: Double, py: Double, pz: Double): Triple<Double, Double, Double> =
            Triple(
                -py - pz,
                px + a * py,
                b + pz * (px - c)
            )

        repeat(450) {
            val next = rk4Step(x, y, z, dt, ::deriv)
            x = next.first; y = next.second; z = next.third
        }

        val points = ArrayList<Pair<Double, Double>>(3400)
        repeat(3400) {
            points.add(x to y)
            val next = rk4Step(x, y, z, dt, ::deriv)
            x = next.first; y = next.second; z = next.third
        }
        return points
    }

    private fun computeAizawaAttractor(): List<Pair<Double, Double>> {
        val a = 0.95
        val b = 0.7
        val c = 0.6
        val d = 3.5
        val e = 0.25
        val f = 0.1
        val dt = 0.012
        var x = 0.1
        var y = 0.0
        var z = 0.0

        fun deriv(px: Double, py: Double, pz: Double): Triple<Double, Double, Double> =
            Triple(
                (pz - b) * px - d * py,
                d * px + (pz - b) * py,
                c + a * pz - (pz * pz * pz) / 3.0 - (px * px + py * py) * (1.0 + e * pz) + f * pz * px * px * px
            )

        repeat(300) {
            val next = rk4Step(x, y, z, dt, ::deriv)
            x = next.first; y = next.second; z = next.third
        }

        val cosYaw = cos(0.55)
        val sinYaw = sin(0.55)
        val points = ArrayList<Pair<Double, Double>>(3600)
        repeat(3600) {
            val rx = x * cosYaw - y * sinYaw
            val ry = x * sinYaw + y * cosYaw
            val projX = rx
            val projY = z * 0.9 + ry * 0.35
            points.add(projX to projY)
            val next = rk4Step(x, y, z, dt, ::deriv)
            x = next.first; y = next.second; z = next.third
        }
        return points
    }

    private inline fun rk4Step(
        x: Double,
        y: Double,
        z: Double,
        dt: Double,
        deriv: (Double, Double, Double) -> Triple<Double, Double, Double>
    ): Triple<Double, Double, Double> {
        val (k1x, k1y, k1z) = deriv(x, y, z)
        val (k2x, k2y, k2z) = deriv(x + 0.5 * dt * k1x, y + 0.5 * dt * k1y, z + 0.5 * dt * k1z)
        val (k3x, k3y, k3z) = deriv(x + 0.5 * dt * k2x, y + 0.5 * dt * k2y, z + 0.5 * dt * k2z)
        val (k4x, k4y, k4z) = deriv(x + dt * k3x, y + dt * k3y, z + dt * k3z)

        return Triple(
            x + (dt / 6.0) * (k1x + 2.0 * k2x + 2.0 * k3x + k4x),
            y + (dt / 6.0) * (k1y + 2.0 * k2y + 2.0 * k3y + k4y),
            z + (dt / 6.0) * (k1z + 2.0 * k2z + 2.0 * k3z + k4z)
        )
    }

    // ---- Normalized Preview Sampling for Miniature Preset Thumbnails ----

    private fun sampleParametricNormalized(
        tMin: Double,
        tMax: Double,
        count: Int,
        fn: (Double) -> Pair<Double, Double>
    ): List<Pair<Float, Float>> {
        val raw = List(count + 1) { i ->
            val t = tMin + (tMax - tMin) * (i.toDouble() / count.toDouble())
            fn(t)
        }
        return normalizePoints(raw)
    }

    private fun downsampleNormalized(
        points: List<Pair<Double, Double>>,
        targetCount: Int
    ): List<Pair<Float, Float>> {
        if (points.isEmpty()) return emptyList()
        val step = max(1, points.size / targetCount)
        val sampled = ArrayList<Pair<Double, Double>>(targetCount + 1)
        var i = 0
        while (i < points.size) {
            sampled.add(points[i])
            i += step
        }
        return normalizePoints(sampled)
    }

    private fun normalizePoints(points: List<Pair<Double, Double>>): List<Pair<Float, Float>> {
        val valid = points.filter { (x, y) -> x.isFinite() && y.isFinite() }
        if (valid.isEmpty()) return emptyList()

        val minX = valid.minOf { it.first }
        val maxX = valid.maxOf { it.first }
        val minY = valid.minOf { it.second }
        val maxY = valid.maxOf { it.second }

        val spanX = max(1e-6, maxX - minX)
        val spanY = max(1e-6, maxY - minY)
        val scale = max(spanX, spanY)
        val centerX = (minX + maxX) / 2.0
        val centerY = (minY + maxY) / 2.0

        // Map into [0.1..0.9] preserving aspect ratio, with y flipped for screen coordinates
        return valid.map { (x, y) ->
            val nx = 0.5 + ((x - centerX) / scale) * 0.82
            val ny = 0.5 - ((y - centerY) / scale) * 0.82
            nx.toFloat() to ny.toFloat()
        }
    }
}
