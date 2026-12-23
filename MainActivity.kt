package com.painto.app

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var paintView: PaintoCanvasView
    private lateinit var sizeLabel: TextView
    private lateinit var toolbarPanel: LinearLayout
    private lateinit var showToolbarButton: Button
    private val openRequest = 1001
    private val saveRequest = 1002

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(23, 32, 51)
        window.navigationBarColor = Color.rgb(23, 32, 51)

        val root = FrameLayout(this).apply {
            setBackgroundColor(Color.rgb(210, 215, 224))
        }

        // Keep the canvas as the full-screen base layer. Tool controls float above it.
        paintView = PaintoCanvasView(this).apply { setBackgroundColor(Color.WHITE) }
        root.addView(paintView, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        ))

        toolbarPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(238, 241, 246))
            elevation = dp(8).toFloat()
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), dp(2), dp(8), dp(2))
            setBackgroundColor(Color.rgb(23, 32, 51))
        }
        val brand = TextView(this).apply {
            text = "Painto"
            textSize = 19f
            setTextColor(Color.WHITE)
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
        header.addView(brand, LinearLayout.LayoutParams(0, dp(44), 1f))
        header.addView(actionButton("Open") { chooseImage() })
        header.addView(actionButton("Save PNG") { saveImage() })
        header.addView(actionButton("Hide ✕") { hideToolbar() })
        toolbarPanel.addView(header)

        val tools = horizontalBar(toolbarPanel)
        tools.addView(toolButton("Pencil") { paintView.tool = PaintoCanvasView.Tool.PENCIL })
        tools.addView(toolButton("Eraser") { paintView.tool = PaintoCanvasView.Tool.ERASER })
        tools.addView(toolButton("Line") { paintView.tool = PaintoCanvasView.Tool.LINE })
        tools.addView(toolButton("Rectangle") { paintView.tool = PaintoCanvasView.Tool.RECT })
        tools.addView(toolButton("Oval") { paintView.tool = PaintoCanvasView.Tool.OVAL })
        tools.addView(toolButton("Undo") { paintView.undo() })
        tools.addView(toolButton("Redo") { paintView.redo() })

        val colors = horizontalBar(toolbarPanel)
        listOf(Color.BLACK, Color.WHITE, Color.RED, Color.rgb(255, 145, 0), Color.YELLOW,
            Color.GREEN, Color.CYAN, Color.BLUE, Color.MAGENTA).forEach { color ->
            val swatch = Button(this).apply {
                text = "●"
                textSize = 20f
                setTextColor(color)
                setBackgroundColor(Color.rgb(225, 229, 236))
                setOnClickListener { paintView.brushColor = color }
                contentDescription = "Select color"
            }
            colors.addView(swatch, LinearLayout.LayoutParams(dp(44), dp(42)).apply {
                setMargins(dp(2), 0, dp(2), 0)
            })
        }

        val brushRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), 0, dp(12), 0)
        }
        brushRow.addView(TextView(this).apply {
            text = "Brush size"
            setTextColor(Color.DKGRAY)
        })
        val brush = SeekBar(this).apply {
            max = 99
            progress = 9
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    paintView.brushSize = (progress + 1).toFloat()
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        }
        brushRow.addView(brush, LinearLayout.LayoutParams(0, dp(40), 1f))
        toolbarPanel.addView(brushRow)

        sizeLabel = TextView(this).apply {
            text = "New canvas · 1600 × 1200 px"
            textSize = 11f
            setTextColor(Color.DKGRAY)
            setPadding(dp(12), dp(5), dp(12), dp(5))
            setBackgroundColor(Color.rgb(225, 229, 236))
        }
        toolbarPanel.addView(sizeLabel)

        root.addView(toolbarPanel, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.TOP
        ))

        // A small persistent button gives access to the toolbar while maximizing canvas space.
        showToolbarButton = Button(this).apply {
            text = "☰"
            textSize = 18f
            isAllCaps = false
            contentDescription = "Show Painto toolbar"
            setTextColor(Color.WHITE)
            setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(23, 32, 51)))
            setPadding(0, 0, 0, 0)
            visibility = View.GONE
            setOnClickListener { showToolbar() }
        }
        val menuParams = FrameLayout.LayoutParams(dp(46), dp(42), Gravity.TOP or Gravity.START).apply {
            setMargins(dp(8), dp(8), 0, 0)
        }
        root.addView(showToolbarButton, menuParams)

        setContentView(root)
        paintView.onDocumentChanged = { width, height -> sizeLabel.text = "${width} × ${height} px" }
        // Start with the toolbar open once, then users can hide it for a larger workspace.
    }

    private fun hideToolbar() {
        toolbarPanel.visibility = View.GONE
        showToolbarButton.visibility = View.VISIBLE
    }

    private fun showToolbar() {
        toolbarPanel.visibility = View.VISIBLE
        showToolbarButton.visibility = View.GONE
    }

    private fun horizontalBar(parent: LinearLayout): LinearLayout {
        val scroll = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(6), dp(3), dp(6), dp(3))
            setBackgroundColor(Color.rgb(225, 229, 236))
        }
        scroll.addView(row)
        parent.addView(scroll)
        return row
    }

    private fun actionButton(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        isAllCaps = false
        textSize = 11f
        minHeight = dp(40)
        setPadding(dp(5), 0, dp(5), 0)
        setOnClickListener { action() }
    }

    private fun toolButton(label: String, action: () -> Unit) = actionButton(label, action)

    private fun chooseImage() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "image/*"
        }
        startActivityForResult(intent, openRequest)
    }

    private fun saveImage() {
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "image/png"
            putExtra(Intent.EXTRA_TITLE, "Painto-artwork.png")
        }
        startActivityForResult(intent, saveRequest)
    }

    @Deprecated("Uses the document picker result API for broad Android compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK || data?.data == null) return
        val uri = data.data!!
        try {
            when (requestCode) {
                openRequest -> {
                    contentResolver.openInputStream(uri).use { stream ->
                        val bitmap = BitmapFactory.decodeStream(stream)
                            ?: throw IllegalArgumentException("This image could not be decoded.")
                        paintView.loadBitmap(bitmap)
                    }
                    Toast.makeText(this, "Image opened at its original pixel dimensions", Toast.LENGTH_SHORT).show()
                }
                saveRequest -> {
                    contentResolver.openOutputStream(uri).use { stream ->
                        if (stream == null) throw IllegalStateException("Could not open the destination.")
                        paintView.exportBitmap().compress(Bitmap.CompressFormat.PNG, 100, stream)
                    }
                    Toast.makeText(this, "PNG saved", Toast.LENGTH_SHORT).show()
                }
            }
        } catch (error: Exception) {
            Toast.makeText(this, error.message ?: "File operation failed", Toast.LENGTH_LONG).show()
        }
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
