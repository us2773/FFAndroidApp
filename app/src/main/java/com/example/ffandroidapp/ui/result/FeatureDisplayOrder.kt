package com.example.ffandroidapp.ui.result

/** Presentation order only; feature selection and values remain owned by the API. */
internal val defaultFeatureDisplayOrder = listOf(
    "AU01_peakfreq",
    "AU02_trend_mean",
    "AU04_trend_mean",
    "AU05_trend_mean",
    "AU45_trend_mean",
    "AU14_trend_mean",
    "AU15_trend_mean",
    "AU26_peakfreq",
    "AU17_trend_mean",
)

internal fun orderResultFeatures(features: List<ResultFeature>, order: List<String>): List<ResultFeature> {
    val ranks = order.withIndex().associate { it.value to it.index }
    return features.withIndex()
        .sortedWith(compareBy<IndexedValue<ResultFeature>> { ranks[it.value.id] ?: Int.MAX_VALUE }.thenBy { it.index })
        .map { it.value }
}
