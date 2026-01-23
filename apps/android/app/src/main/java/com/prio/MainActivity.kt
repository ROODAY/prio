package com.prio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.prio.data.DocumentManager
import com.prio.domain.store.TaskStore
import com.prio.domain.store.TaskStoreImpl
import com.prio.ui.TaskListScreen
import com.prio.ui.theme.PrioTheme

class MainActivity : ComponentActivity() {
    private lateinit var taskStore: TaskStore
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Initialize TaskStore
        val documentManager = DocumentManager(this)
        taskStore = TaskStoreImpl(documentManager)
        
        setContent {
            PrioTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    TaskListScreen(
                        taskStore = taskStore,
                        documentManager = documentManager
                    )
                }
            }
        }
    }
}
