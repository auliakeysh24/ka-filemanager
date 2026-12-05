
package com.ka.filemanager

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.documentfile.provider.DocumentFile

class MainActivity : Activity() {

    private lateinit var root: LinearLayout
    private var currentFolder: DocumentFile? = null
    private var rootFolder: DocumentFile? = null
    private val requestFolder = 100
    private val bg = Color.rgb(21, 25, 35)
    private val cardColor = Color.rgb(36, 43, 58)
    private val accent = Color.rgb(157, 175, 255)
    private val white = Color.WHITE

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        home()
    }

    private fun home() {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 28, 20, 20)
            setBackgroundColor(bg)
        }

        val title = TextView(this).apply {
            text = "Files"
            textSize = 30f
            setTextColor(white)
            setPadding(0, 0, 0, 18)
        }
        root.addView(title)

        addCard("Internal Storage", "Browse your device files") {
            chooseFolder()
        }

        addCard("SD Card", "Browse external memory") {
            chooseFolder()
        }

        addCard("USB OTG", "Browse USB storage") {
            chooseFolder()
        }

        addCard("Search Files", "Search in the selected folder") {
            if (currentFolder == null) chooseFolder() else searchFiles()
        }

        addCard("Open Storage", "Choose a folder to start browsing") {
            chooseFolder()
        }

        setContentView(root)
    }

    private fun addCard(
        heading: String,
        subtitle: String,
        action: () -> Unit
    ) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 15, 18, 15)
            setBackgroundColor(cardColor)
            isClickable = true
            isFocusable = true
            setOnClickListener { action() }
        }

        val name = TextView(this).apply {
            text = heading
            textSize = 17f
            setTextColor(white)
        }

        val desc = TextView(this).apply {
            text = subtitle
            textSize = 13f
            setTextColor(Color.LTGRAY)
        }

        card.addView(name)
        card.addView(desc)

        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        params.bottomMargin = 12
        root.addView(card, params)
    }

    private fun chooseFolder() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)
        startActivityForResult(intent, requestFolder)
    }

    @Deprecated("Deprecated by Android, retained for compatibility")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == requestFolder && resultCode == RESULT_OK) {
            val uri = data?.data ?: return

            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or
                Intent.FLAG_GRANT_WRITE_URI_PERMISSION

            contentResolver.takePersistableUriPermission(uri, flags)

            rootFolder = DocumentFile.fromTreeUri(this, uri)
            currentFolder = rootFolder

            showFiles()
        }
    }

    private fun showFiles() {
        val folder = currentFolder ?: return

        root.removeAllViews()

        val header = TextView(this).apply {
            text = "‹  ${folder.name ?: "Storage"}"
            textSize = 22f
            setTextColor(accent)
            setPadding(0, 0, 0, 18)
            setOnClickListener { home() }
        }
        root.addView(header)

        val back = Button(this).apply {
            text = "Home"
            setOnClickListener { home() }
        }
        root.addView(back)

        val files = folder.listFiles().sortedWith(
            compareByDescending<DocumentFile> { it.isDirectory }
                .thenBy { it.name?.lowercase() ?: "" }
        )

        if (files.isEmpty()) {
            val empty = TextView(this).apply {
                text = "Folder is empty"
                textSize = 15f
                setTextColor(Color.LTGRAY)
                setPadding(0, 24, 0, 0)
            }
            root.addView(empty)
        }

        for (file in files) {
            val item = TextView(this).apply {
                text = (if (file.isDirectory) "📁  " else "📄  ") +
                    (file.name ?: "Unnamed")
                textSize = 15f
                setTextColor(white)
                setPadding(16, 17, 16, 17)
                setBackgroundColor(cardColor)
                setOnClickListener {
                    if (file.isDirectory) {
                        currentFolder = file
                        showFiles()
                    } else {
                        openFile(file)
                    }
                }
                setOnLongClickListener {
                    fileOptions(file)
                    true
                }
            }

            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            params.bottomMargin = 6
            root.addView(item, params)
        }
    }

    private fun openFile(file: DocumentFile) {
        try {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(file.uri, contentResolver.getType(file.uri))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(this, "No app can open this file", Toast.LENGTH_SHORT).show()
        }
    }

    private fun fileOptions(file: DocumentFile) {
        val options = arrayOf("Rename", "Delete", "Cancel")

        AlertDialog.Builder(this)
            .setTitle(file.name ?: "File options")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> rename(file)
                    1 -> AlertDialog.Builder(this)
                        .setMessage("Delete this item?")
                        .setPositiveButton("Delete") { _, _ ->
                            if (file.delete()) showFiles()
                            else Toast.makeText(this, "Delete failed", Toast.LENGTH_SHORT).show()
                        }
                        .setNegativeButton("Cancel", null)
                        .show()
                }
            }
            .show()
    }

    private fun rename(file: DocumentFile) {
        val input = EditText(this).apply {
            setText(file.name ?: "")
            setSingleLine()
        }

        AlertDialog.Builder(this)
            .setTitle("Rename")
            .setView(input)
            .setPositiveButton("Save") { _, _ ->
                val newName = input.text.toString().trim()
                if (newName.isNotEmpty()) {
                    if (file.renameTo(newName)) showFiles()
                    else Toast.makeText(this, "Rename failed", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun searchFiles() {
        val input = EditText(this).apply {
            hint = "Enter file name"
            setSingleLine()
        }

        AlertDialog.Builder(this)
            .setTitle("Search")
            .setView(input)
            .setPositiveButton("Search") { _, _ ->
                val query = input.text.toString().trim()
                val folder = currentFolder ?: return@setPositiveButton
                val matches = folder.listFiles().filter {
                    it.name?.contains(query, ignoreCase = true) == true
                }

                val names = matches.map { it.name ?: "Unnamed" }
                AlertDialog.Builder(this)
                    .setTitle("Search results")
                    .setItems(names.toTypedArray()) { _, index ->
                        val selected = matches[index]
                        if (selected.isDirectory) {
                            currentFolder = selected
                            showFiles()
                        } else {
                            openFile(selected)
                        }
                    }
                    .setPositiveButton("OK", null)
                    .show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
