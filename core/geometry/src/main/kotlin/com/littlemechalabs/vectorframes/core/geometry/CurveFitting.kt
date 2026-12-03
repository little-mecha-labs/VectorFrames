package com.littlemechalabs.vectorframes.core.geometry

import kotlin.math.abs

/**
 * Fits a chain of cubic Béziers to sampled points (pencil strokes, VEC-04), using Philip J.
 * Schneider's algorithm ("An Algorithm for Automatically Fitting Digitized Curves", Graphics
 * Gems, 1990): fit one cubic by least squares, refine the parameterisation with Newton steps,
 * and split at the worst point until every point is within [maxError] of the curve.
 */
@Suppress("MagicNumber") // Bernstein polynomial coefficients
object CurveFitting {
    private const val MAX_NEWTON_ITERATIONS = 20
    private const val REPARAMETERIZE_FACTOR = 20.0
    private const val EPSILON = 1e-12

    fun fit(
        points: List<Vec2>,
        maxError: Double,
    ): List<CubicBezier> {
        require(maxError > 0) { "maxError must be positive" }
        val clean =
            points.zipWithNext().filter { (a, b) -> a.distanceTo(b) > EPSILON }.map { it.first } +
                listOfNotNull(points.lastOrNull())
        if (clean.size < 2) return emptyList()
        val leftTangent = (clean[1] - clean[0]).normalized()
        val rightTangent = (clean[clean.size - 2] - clean.last()).normalized()
        return fitCubic(clean, leftTangent, rightTangent, maxError)
    }

    private fun fitCubic(
        points: List<Vec2>,
        leftTangent: Vec2,
        rightTangent: Vec2,
        maxError: Double,
    ): List<CubicBezier> {
        if (points.size == 2) {
            val distance = points[0].distanceTo(points[1]) / 3
            return listOf(
                CubicBezier(
                    points[0],
                    points[0] + leftTangent * distance,
                    points[1] + rightTangent * distance,
                    points[1],
                ),
            )
        }
        var parameters = chordLengthParameterize(points)
        var curve = generateBezier(points, parameters, leftTangent, rightTangent)
        var (error, splitIndex) = maxDeviation(points, curve, parameters)
        if (error < maxError) return listOf(curve)

        if (error < maxError * REPARAMETERIZE_FACTOR) {
            repeat(MAX_NEWTON_ITERATIONS) {
                parameters = reparameterize(curve, points, parameters)
                curve = generateBezier(points, parameters, leftTangent, rightTangent)
                val result = maxDeviation(points, curve, parameters)
                error = result.first
                splitIndex = result.second
                if (error < maxError) return listOf(curve)
            }
        }

        // Split at the worst point and fit each half, sharing a tangent at the split.
        val center =
            (points[splitIndex - 1] - points[splitIndex + 1]).normalized().let {
                if (it ==
                    Vec2.Zero
                ) {
                    leftTangent
                } else {
                    it
                }
            }
        return fitCubic(points.subList(0, splitIndex + 1), leftTangent, center, maxError) +
            fitCubic(points.subList(splitIndex, points.size), -center, rightTangent, maxError)
    }

    /** Least-squares cubic with fixed end points and end tangent directions. */
    private fun generateBezier(
        points: List<Vec2>,
        parameters: List<Double>,
        leftTangent: Vec2,
        rightTangent: Vec2,
    ): CubicBezier {
        val first = points.first()
        val last = points.last()
        var c00 = 0.0
        var c01 = 0.0
        var c11 = 0.0
        var x0 = 0.0
        var x1 = 0.0
        points.indices.forEach { i ->
            val u = parameters[i]
            val b0 = (1 - u) * (1 - u) * (1 - u)
            val b1 = 3 * u * (1 - u) * (1 - u)
            val b2 = 3 * u * u * (1 - u)
            val b3 = u * u * u
            val a1 = leftTangent * b1
            val a2 = rightTangent * b2
            c00 += a1 dot a1
            c01 += a1 dot a2
            c11 += a2 dot a2
            val residual = points[i] - (first * (b0 + b1) + last * (b2 + b3))
            x0 += a1 dot residual
            x1 += a2 dot residual
        }
        val determinant = c00 * c11 - c01 * c01
        var alphaLeft = if (abs(determinant) > EPSILON) (x0 * c11 - x1 * c01) / determinant else 0.0
        var alphaRight = if (abs(determinant) > EPSILON) (c00 * x1 - c01 * x0) / determinant else 0.0

        // Degenerate or negative tangent lengths: fall back to the Wu/Barsky heuristic.
        val segmentLength = first.distanceTo(last)
        val minimum = EPSILON * segmentLength
        if (alphaLeft < minimum || alphaRight < minimum) {
            alphaLeft = segmentLength / 3
            alphaRight = segmentLength / 3
        }
        return CubicBezier(first, first + leftTangent * alphaLeft, last + rightTangent * alphaRight, last)
    }

    private fun chordLengthParameterize(points: List<Vec2>): List<Double> {
        val cumulative = points.zipWithNext { a, b -> a.distanceTo(b) }.runningFold(0.0, Double::plus)
        val total = cumulative.last()
        return if (total == 0.0) cumulative else cumulative.map { it / total }
    }

    /** One Newton–Raphson step per point towards the parameter of its nearest curve point. */
    private fun reparameterize(
        curve: CubicBezier,
        points: List<Vec2>,
        parameters: List<Double>,
    ): List<Double> =
        points.indices.map { i ->
            val u = parameters[i]
            val difference = curve.pointAt(u) - points[i]
            val first = curve.derivativeAt(u)
            val second = curve.secondDerivativeAt(u)
            val numerator = difference dot first
            val denominator = (first dot first) + (difference dot second)
            if (abs(denominator) < EPSILON) u else (u - numerator / denominator).coerceIn(0.0, 1.0)
        }

    /** Largest squared-free distance from a point to the curve, and the index where it occurs. */
    private fun maxDeviation(
        points: List<Vec2>,
        curve: CubicBezier,
        parameters: List<Double>,
    ): Pair<Double, Int> {
        var worst = 0.0
        var index = points.size / 2
        for (i in 1 until points.size - 1) {
            val distance = curve.pointAt(parameters[i]).distanceTo(points[i])
            if (distance >= worst) {
                worst = distance
                index = i
            }
        }
        return worst to index
    }
}
