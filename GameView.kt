package com.example.buzzflight

import android.content.Context
import android.graphics.*
import android.util.Log
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import kotlin.random.Random

class GameView(context: Context, private val screenWidth: Int, private val screenHeight: Int) :
    SurfaceView(context), SurfaceHolder.Callback, Runnable {

    private val TAG = "GameView"
    private var thread: Thread? = null
    private var isPlaying = false
    private val threadLock = Object()

    private var background: Bitmap? = null
    private var beeFrames: Array<Bitmap?> = arrayOfNulls(4)
    private var pipeTop: Bitmap? = null
    private var pipeBottom: Bitmap? = null

    private var beeX = (screenWidth / 3).toFloat()
    private var beeY = (screenHeight / 2).toFloat()
    private var beeVelocity = 0f
    private val gravity = 0.6f
    private val jumpStrength = -15f
    private var frameIndex = 0
    private val beeSize = 100
    private val beeRect = RectF()

    private val pipes = mutableListOf<PipePair>()
    private val pipeWidth = screenWidth / 6
    private val gapHeight = screenHeight / 4
    private val pipeSpeed = 8f
    private var pipeSpawnTimer = 0
    private var score = 0

    private val textPaint = Paint().apply {
        color = Color.WHITE
        textSize = 64f
        isAntiAlias = true
        typeface = Typeface.DEFAULT_BOLD
    }

    private val debugPaint = Paint().apply {
        color = Color.RED
        textSize = 48f
        isAntiAlias = true
    }

    private val beeFallbackPaint = Paint().apply {
        color = Color.YELLOW
        isAntiAlias = true
    }

    private val backgroundFallbackPaint = Paint().apply {
        color = Color.CYAN
    }

    init {
        Log.d(TAG, "Initializing GameView with screen size: ${screenWidth}x${screenHeight}")
        holder.addCallback(this)
        loadResources()
    }

    private fun loadResources() {
        try {
            Log.d(TAG, "Loading background...")
            background = BitmapFactory.decodeResource(resources, R.drawable.background)
            Log.d(TAG, "Background loaded: ${background?.width}x${background?.height}")

            Log.d(TAG, "Loading bee frames...")
            beeFrames[0] = BitmapFactory.decodeResource(resources, R.drawable.bee1)
            beeFrames[1] = BitmapFactory.decodeResource(resources, R.drawable.bee2)
            beeFrames[2] = BitmapFactory.decodeResource(resources, R.drawable.bee3)
            beeFrames[3] = BitmapFactory.decodeResource(resources, R.drawable.bee4)

            for (i in beeFrames.indices) {
                Log.d(TAG, "Bee frame $i loaded: ${beeFrames[i]?.width}x${beeFrames[i]?.height}")
            }

            Log.d(TAG, "Loading pipes...")
            pipeTop = BitmapFactory.decodeResource(resources, R.drawable.pipe_top)
            pipeBottom = BitmapFactory.decodeResource(resources, R.drawable.pipe_bottom)
            Log.d(TAG, "Pipes loaded - Top: ${pipeTop?.width}x${pipeTop?.height}, Bottom: ${pipeBottom?.width}x${pipeBottom?.height}")

            Log.d(TAG, "Resource check - background: ${background != null}, beeFrames[0]: ${beeFrames[0] != null}, pipeTop: ${pipeTop != null}, pipeBottom: ${pipeBottom != null}")

        } catch (e: Exception) {
            Log.e(TAG, "Error loading resources: ${e.message}")
            e.printStackTrace()
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_DOWN) {
            Log.d(TAG, "Touch detected at: ${event.x}, ${event.y}")
            jump()
            return true
        }
        return super.onTouchEvent(event)
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        Log.d(TAG, "Surface created")
        resume()
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        Log.d(TAG, "Surface changed: ${width}x${height}")
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        Log.d(TAG, "Surface destroyed")
        pause()
    }

    override fun run() {
        Log.d(TAG, "Game loop started")
        var frameCount = 0
        while (isPlaying) {
            update()
            draw()
            Thread.sleep(16)

            frameCount++
            if (frameCount % 60 == 0) {
                Log.d(TAG, "Game running - Frame: $frameCount, Score: $score, Pipes: ${pipes.size}")
            }
        }
        Log.d(TAG, "Game loop ended")
    }

    private fun update() {
        beeVelocity += gravity
        beeY += beeVelocity
        if (beeY < 0) beeY = 0f

        val beeHeight = beeFrames[0]?.height?.toFloat() ?: beeSize.toFloat()
        val beeWidth = beeFrames[0]?.width?.toFloat() ?: beeSize.toFloat()

        if (beeY + beeHeight > screenHeight) {
            beeY = (screenHeight - beeHeight)
        }

        beeRect.set(beeX, beeY, beeX + beeWidth, beeY + beeHeight)
        frameIndex = (frameIndex + 1) % beeFrames.size

        pipeSpawnTimer++
        if (pipeSpawnTimer > 90) {
            val gapY = Random.nextInt(200, screenHeight - gapHeight - 200)
            pipes.add(PipePair(screenWidth.toFloat(), pipeWidth, gapY, gapHeight, pipeTop, pipeBottom, screenHeight))
            pipeSpawnTimer = 0
            Log.d(TAG, "Pipe spawned at gapY: $gapY")
        }

        val iterator = pipes.iterator()
        while (iterator.hasNext()) {
            val pipe = iterator.next()
            pipe.update(pipeSpeed)

            if (pipe.collidesWith(beeRect)) {
                Log.d(TAG, "Collision detected! Game over.")
                isPlaying = false
            }

            if (!pipe.scored && pipe.x + pipeWidth < beeX) {
                score++
                pipe.scored = true
                Log.d(TAG, "Score increased: $score")
            }

            if (pipe.isOffScreen()) {
                iterator.remove()
            }
        }
    }

    private fun draw() {
        if (!holder.surface.isValid) {
            Log.w(TAG, "Surface not valid for drawing")
            return
        }

        val canvas = holder.lockCanvas()
        if (canvas == null) {
            Log.w(TAG, "Could not lock canvas")
            return
        }

        Log.d(TAG, "Drawing frame - background null: ${background == null}, beeFrame null: ${beeFrames[frameIndex] == null}")

        try {
            canvas.drawColor(Color.BLACK)

            if (background != null) {
                val dstRect = Rect(0, 0, screenWidth, screenHeight)
                canvas.drawBitmap(background!!, null, dstRect, null)
            } else {
                canvas.drawRect(0f, 0f, screenWidth.toFloat(), screenHeight.toFloat(), backgroundFallbackPaint)
            }

            val currentBeeFrame = beeFrames[frameIndex]
            if (currentBeeFrame != null) {
                canvas.drawBitmap(currentBeeFrame, beeX, beeY, null)
            } else {
                canvas.drawCircle(beeX + beeSize / 2, beeY + beeSize / 2, beeSize / 2f, beeFallbackPaint)
            }

            for (pipe in pipes) {
                pipe.draw(canvas)
            }

            canvas.drawText("Score: $score", 50f, 100f, textPaint)
            canvas.drawText("Tap to jump!", 50f, 200f, textPaint)

            canvas.drawText("FPS: ~60", 50f, screenHeight - 150f, debugPaint)
            canvas.drawText("Pipes: ${pipes.size}", 50f, screenHeight - 100f, debugPaint)
            canvas.drawText("Bee Y: ${beeY.toInt()}", 50f, screenHeight - 50f, debugPaint)

        } catch (e: Exception) {
            Log.e(TAG, "Error during draw: ${e.message}")
            e.printStackTrace()
        } finally {
            holder.unlockCanvasAndPost(canvas)
        }
    }

    fun jump() {
        Log.d(TAG, "Jump! Current velocity: $beeVelocity -> $jumpStrength")
        beeVelocity = jumpStrength
    }

    fun resume() {
        synchronized(threadLock) {
            if (!isPlaying) {
                Log.d(TAG, "Resuming game")
                isPlaying = true
                thread = Thread(this)
                Log.d(TAG, "Game thread starting...")
                thread?.start()
            }
        }
    }

    fun pause() {
        synchronized(threadLock) {
            Log.d(TAG, "Pausing game")
            isPlaying = false
            try {
                thread?.join()
            } catch (e: InterruptedException) {
                Log.e(TAG, "Thread join interrupted: ${e.message}")
            }
        }
    }
}
