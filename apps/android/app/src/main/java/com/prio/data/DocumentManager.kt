package com.prio.data

import android.content.Context
import org.automerge.Document
import java.io.File
import java.util.UUID

/**
 * Manages Automerge document persistence and loading
 */
class DocumentManager(private val context: Context) {
    private val documentFile: File = File(context.filesDir, "prio_doc.automerge")
    
    private var _document: Document? = null
    
    /**
     * Get or create the document
     */
    fun getDocument(): Document {
        if (_document == null) {
            _document = if (documentFile.exists()) {
                Document.load(documentFile.readBytes())
            } else {
                val newDoc = Document()
                // Initialize document structure
                AutomergeConverter.initializeDocument(newDoc)
                newDoc
            }
        }
        return _document!!
    }
    
    /**
     * Save the document to disk
     */
    fun save() {
        val doc = _document ?: return
        documentFile.writeBytes(doc.save())
    }
    
    /**
     * Wipe all data and create a fresh empty document
     * This replaces the current document with a new initialized one
     */
    fun wipeAllData() {
        val newDoc = Document()
        AutomergeConverter.initializeDocument(newDoc)
        _document = newDoc
        save()
    }
    
    /**
     * Replace the current document with a new one (used for import)
     */
    fun replaceDocument(newDoc: Document) {
        _document = newDoc
        save()
    }
    
    /**
     * Generate a UUID for new entities
     */
    fun generateId(): String = UUID.randomUUID().toString()
}
