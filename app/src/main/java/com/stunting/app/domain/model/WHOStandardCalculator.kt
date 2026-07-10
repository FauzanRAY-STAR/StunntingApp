package com.stunting.app.domain.model

/**
 * Kalkulator z-score TB/U berdasarkan WHO Child Growth Standards (2006).
 * Rumus: z = (X - median) / SD
 * Data: anak usia 24-59 bulan, dipisah berdasarkan jenis kelamin.
 */
object WHOStandardCalculator {

    // Pair(median, SD) untuk anak laki-laki usia 24-59 bulan
    private val MALE_HFA: Map<Int, Pair<Double, Double>> = mapOf(
        24 to Pair(87.1161, 3.0551), 25 to Pair(87.9720, 3.1160), 26 to Pair(88.8065, 3.1757),
        27 to Pair(89.6197, 3.2353), 28 to Pair(90.4120, 3.2928), 29 to Pair(91.1828, 3.3501),
        30 to Pair(91.9327, 3.4052), 31 to Pair(92.6631, 3.4591), 32 to Pair(93.3753, 3.5118),
        33 to Pair(94.0711, 3.5625), 34 to Pair(94.7532, 3.6120), 35 to Pair(95.4236, 3.6604),
        36 to Pair(96.0835, 3.7069), 37 to Pair(96.7337, 3.7523), 38 to Pair(97.3749, 3.7976),
        39 to Pair(98.0073, 3.8409), 40 to Pair(98.6310, 3.8831), 41 to Pair(99.2459, 3.9242),
        42 to Pair(99.8515, 3.9651), 43 to Pair(100.4485, 4.0039), 44 to Pair(101.0374, 4.0435),
        45 to Pair(101.6186, 4.0810), 46 to Pair(102.1933, 4.1194), 47 to Pair(102.7625, 4.1567),
        48 to Pair(103.3273, 4.1941), 49 to Pair(103.8886, 4.2314), 50 to Pair(104.4473, 4.2677),
        51 to Pair(105.0041, 4.3052), 52 to Pair(105.5596, 4.3417), 53 to Pair(106.1138, 4.3783),
        54 to Pair(106.6668, 4.4149), 55 to Pair(107.2188, 4.4517), 56 to Pair(107.7697, 4.4886),
        57 to Pair(108.3198, 4.5245), 58 to Pair(108.8689, 4.5616), 59 to Pair(109.4170, 4.5977)
    )

    // Pair(median, SD) untuk anak perempuan usia 24-59 bulan
    private val FEMALE_HFA: Map<Int, Pair<Double, Double>> = mapOf(
        24 to Pair(85.7153, 3.2267), 25 to Pair(86.5904, 3.2783), 26 to Pair(87.4462, 3.3300),
        27 to Pair(88.2830, 3.3812), 28 to Pair(89.1004, 3.4313), 29 to Pair(89.8991, 3.4809),
        30 to Pair(90.6797, 3.5302), 31 to Pair(91.4430, 3.5782), 32 to Pair(92.1906, 3.6259),
        33 to Pair(92.9239, 3.6724), 34 to Pair(93.6444, 3.7186), 35 to Pair(94.3533, 3.7638),
        36 to Pair(95.0515, 3.8078), 37 to Pair(95.7399, 3.8526), 38 to Pair(96.4187, 3.8963),
        39 to Pair(97.0885, 3.9389), 40 to Pair(97.7493, 3.9813), 41 to Pair(98.4015, 4.0236),
        42 to Pair(99.0448, 4.0658), 43 to Pair(99.6795, 4.1068), 44 to Pair(100.3058, 4.1476),
        45 to Pair(100.9238, 4.1883), 46 to Pair(101.5337, 4.2279), 47 to Pair(102.1360, 4.2683),
        48 to Pair(102.7312, 4.3075), 49 to Pair(103.3197, 4.3456), 50 to Pair(103.9021, 4.3847),
        51 to Pair(104.4786, 4.4226), 52 to Pair(105.0494, 4.4604), 53 to Pair(105.6148, 4.4981),
        54 to Pair(106.1748, 4.5358), 55 to Pair(106.7295, 4.5734), 56 to Pair(107.2788, 4.6108),
        57 to Pair(107.8227, 4.6472), 58 to Pair(108.3613, 4.6834), 59 to Pair(108.8948, 4.7195)
    )

    fun calculateZScore(heightCm: Float, ageMonths: Int, gender: Gender): Double? {
        val table = if (gender == Gender.MALE) MALE_HFA else FEMALE_HFA
        val (median, sd) = table[ageMonths] ?: return null
        return (heightCm - median) / sd
    }

    fun buildResult(child: Child, estimatedHeightCm: Float): MeasurementResult? {
        val zScore = calculateZScore(estimatedHeightCm, child.ageMonths, child.gender)
            ?: return null
        return MeasurementResult(
            child = child,
            estimatedHeightCm = estimatedHeightCm,
            zScoreHFA = zScore,
            stuntingStatus = StuntingStatus.fromZScore(zScore)
        )
    }
}
