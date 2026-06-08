package com.example.myapplicationar

import com.google.ar.sceneform.math.Quaternion
import com.google.ar.sceneform.math.Vector3
import kotlin.math.acos
import kotlin.math.sqrt

/**
 * Calculates the distance between two Vector3 points.
 */
fun Vector3.distanceTo(other: Vector3): Float {
    val dx = this.x - other.x
    val dy = this.y - other.y
    val dz = this.z - other.z
    return sqrt(dx * dx + dy * dy + dz * dz)
}

/**
 * Calculates the rotation quaternion to align this vector with another vector.
 */
fun Vector3.rotationTo(direction: Vector3): Quaternion {
    val start = this.normalized()
    val end = direction.normalized()

    val cosTheta = Vector3.dot(start, end)
    val rotationAxis = if (cosTheta < -0.9999f) {
        // Vectors are opposite, use a fallback axis
        Vector3.cross(start, Vector3(0.0f, 1.0f, 0.0f))
    } else {
        Vector3.cross(start, end)
    }.normalized()

    val angle = acos(cosTheta)
    return Quaternion.axisAngle(rotationAxis, angle)
}