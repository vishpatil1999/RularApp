package com.example.myapplicationar

import android.content.Context
import com.google.ar.sceneform.math.Vector3
import com.google.ar.sceneform.rendering.Color
import com.google.ar.sceneform.rendering.MaterialFactory
import com.google.ar.sceneform.rendering.ModelRenderable
import com.google.ar.sceneform.rendering.ShapeFactory
import com.google.ar.sceneform.Node

class LineNode(private val context: Context) : Node() {

    private var lineRenderable: ModelRenderable? = null

    fun setPoints(start: Vector3, end: Vector3) {
        // Create a line renderable between the two points
        MaterialFactory.makeOpaqueWithColor(context, Color(android.graphics.Color.BLUE))
            .thenAccept { material ->
                // Calculate the distance between the two points
                val distance = start.distanceTo(end)

                // Create a cylinder to represent the line
                lineRenderable = ShapeFactory.makeCylinder(
                    0.005f, // Smaller thickness (radius) for the line
                    distance, // Height (length of the line)
                    Vector3.zero(), // Center position
                    material
                )

                // Set the renderable for this node
                renderable = lineRenderable

                // Position the node at the midpoint between the two points
                worldPosition = Vector3.add(start, end).scaled(0.5f)

                // Calculate the direction vector and rotation
                val direction = Vector3.subtract(end, start).normalized()
                val up = Vector3.up() // Default axis of the cylinder
                worldRotation = up.rotationTo(direction)
            }
    }
}