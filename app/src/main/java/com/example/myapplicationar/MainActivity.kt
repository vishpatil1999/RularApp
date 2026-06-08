package com.example.myapplicationar
import com.example.myapplicationar.databinding.ActivityMainBinding // Import the generated binding class
import android.content.Context
import android.os.Bundle
import android.util.Log
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.getSystemService
import androidx.core.view.isInvisible
import com.google.ar.core.*
import com.google.ar.core.exceptions.CameraNotAvailableException
import com.google.ar.sceneform.AnchorNode
import com.google.ar.sceneform.ArSceneView
import com.google.ar.sceneform.FrameTime
import com.google.ar.sceneform.Node
import com.google.ar.sceneform.Scene
import com.google.ar.sceneform.math.Quaternion
import com.google.ar.sceneform.math.Vector3
import com.google.ar.sceneform.rendering.Color
import com.google.ar.sceneform.rendering.MaterialFactory
import com.google.ar.sceneform.rendering.Renderable
import com.google.ar.sceneform.rendering.ShapeFactory
import com.google.ar.sceneform.ux.ArFragment
import com.google.ar.sceneform.ux.TransformableNode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.future.await
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sqrt

class MainActivity : AppCompatActivity(), Scene.OnUpdateListener {

    private lateinit var binding: ActivityMainBinding
    private lateinit var arFragment: ArFragment
    private var arSceneView: ArSceneView? = null

    private var cursorRenderable: Renderable? = null
    private var pointRenderable: Renderable? = null
    private var lineRenderable: Renderable? = null

    private var lineNode: Node? = null
    private var firstNode: AnchorNode? = null
    private var secondNode: Node? = null
    private var cursorNode: AnchorNode? = null

    private var measureVertical: Boolean = false
    private var isFeetInch: Boolean = false
    private var precisionCm: Int = 1
    private var precisionInch: Int = 1

    private var distance: Double = 0.0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Initialize View Binding
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Initialize AR Fragment
        val arFragment = supportFragmentManager.findFragmentById(R.id.arFragment) as ArFragment
        arSceneView = arFragment.arSceneView

        // Set tap listener for placing anchors
        arFragment.setOnTapArPlaneListener { hitResult: HitResult, plane: Plane, _ ->
            if (firstNode == null) {
                // Place the first point
                firstNode = createAnchorNode(hitResult)
                binding.distanceTextView.text = "First point placed. Tap to place the second point."
            } else if (secondNode == null) {
                // Place the second point
                secondNode = createAnchorNode(hitResult)
                //drawLineBetweenPoints()
                calculateDistance()
            }
        }

        // Update distance and line in real-time
        arSceneView?.scene?.addOnUpdateListener(this)
    }
private fun drawPoint(anchorNode: AnchorNode) {
        MaterialFactory.makeOpaqueWithColor(this, Color(android.graphics.Color.RED))
            .thenAccept { material ->
                val sphere = ShapeFactory.makeSphere(0.02f, Vector3.zero(), material)
                val node = AnchorNode().apply {
                    setParent(anchorNode)
                    renderable = sphere
                }
            }
    }

    override fun onResume() {
        super.onResume()
        try {
            arSceneView?.resume()
        } catch (e: CameraNotAvailableException) {
            Toast.makeText(this, "Camera not available", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    override fun onPause() {
        super.onPause()
        arSceneView?.pause()
    }

    override fun onDestroy() {
        super.onDestroy()
        arSceneView?.destroy()
        GlobalScope.launch(Dispatchers.Default) {
            arSceneView?.session?.close()
        }
    }

    private fun createAnchorNode(hitResult: HitResult): AnchorNode {
        val anchor = hitResult.createAnchor()
        val anchorNode = AnchorNode(anchor)
        anchorNode.setParent(arSceneView?.scene)
        drawPoint(anchorNode)
        // Add a visual representation (sphere) for the point
        MaterialFactory.makeOpaqueWithColor(this, Color(android.graphics.Color.RED))
            .thenAccept { material ->
                val sphere = ShapeFactory.makeSphere(0.01f, Vector3.zero(), material)
                val transformableNode = TransformableNode(arFragment.transformationSystem)
                transformableNode.renderable = sphere
                transformableNode.setParent(anchorNode)
                transformableNode.select()
            }

        return anchorNode
    }

    private fun drawLineBetweenPoints() {
        if (firstNode == null || secondNode == null) return

    // Remove previous line if it exists
    lineNode?.setParent(null)

    val firstPosition = firstNode!!.worldPosition
    val secondPosition = secondNode!!.worldPosition

    // Compute the direction vector
    val direction = Vector3.subtract(secondPosition, firstPosition)
    val length = direction.length() // Correct line length

    // Compute the midpoint between the two points
    val midPoint = Vector3(
        (firstPosition.x + secondPosition.x) / 2,
        (firstPosition.y + secondPosition.y) / 2,
        (firstPosition.z + secondPosition.z) / 2
    )

    MaterialFactory.makeOpaqueWithColor(this, Color(android.graphics.Color.BLUE))
        .thenAccept { material ->
            // Create a correctly sized cylinder (line)
            val line = ShapeFactory.makeCylinder(0.005f, length, Vector3.zero(), material)

            // Create a new Node for the line
            lineNode = Node().apply {
                renderable = line
                setParent(arSceneView?.scene)
                worldPosition = midPoint // Set at midpoint
                //worldRotation = getQuaternionFromVector(direction) // Correct rotation
                //worldRotation = getRotationForXAxis(direction)
            }
        }
    }
private fun getQuaternionFromVector(direction: Vector3): Quaternion {
//    val up = Vector3.up()
//    return Quaternion.lookRotation(direction, up)
    val up = Vector3(0f, 1f, 0f) // Default cylinder orientation is Y-axis
    return Quaternion.lookRotation(direction.normalized(), up)
}
    private fun getRotationForXAxis(direction: Vector3): Quaternion {
        val axis = Vector3(1f, 0f, 0f) // X-axis as reference
        return Quaternion.lookRotation(direction.normalized(), axis)
    }
    private fun updateLinePositionAndRotation() {
        val firstPosition = firstNode?.worldPosition
        val secondPosition = secondNode?.worldPosition
        val up = firstNode?.up

        if (firstPosition != null && secondPosition != null && up != null) {
            val difference = Vector3.subtract(firstPosition, secondPosition)
            lineNode?.worldPosition = Vector3.add(firstPosition, secondPosition).scaled(0.5f)
            lineNode?.worldRotation = Quaternion.lookRotation(difference, up)
        }
    }

    private fun calculateDistance() {
        val firstPosition = firstNode?.worldPosition
        val secondPosition = secondNode?.worldPosition

        if (firstPosition != null && secondPosition != null) {
            val dx = firstPosition.x - secondPosition.x
            val dy = firstPosition.y - secondPosition.y
            val dz = firstPosition.z - secondPosition.z

            distance = sqrt((dx * dx + dy * dy + dz * dz).toDouble())
            binding.distanceTextView.text = String.format("Distance: %.2f meters", distance)
        } else {
            binding.distanceTextView.text = "Distance: N/A"
        }
    }

    override fun onUpdate(frameTime: FrameTime) {
        if (firstNode != null && secondNode != null) {
            // Update the line and distance in real-time
            //drawLineBetweenPoints()
            calculateDistance()
        }
    }
}