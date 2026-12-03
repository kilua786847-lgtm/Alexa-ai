package com.example.data.repository

import com.example.data.local.AlexaDao
import com.example.data.local.ChatMessageEntity
import com.example.data.local.NoteEntity
import com.example.data.local.ReminderEntity
import kotlinx.coroutines.flow.Flow

class AlexaRepository(private val dao: AlexaDao) {

    val allMessages: Flow<List<ChatMessageEntity>> = dao.getAllMessages()
    val allNotes: Flow<List<NoteEntity>> = dao.getAllNotes()
    val allReminders: Flow<List<ReminderEntity>> = dao.getAllReminders()

    fun getRecentMessages(limit: Int): Flow<List<ChatMessageEntity>> {
        return dao.getRecentMessages(limit)
    }

    suspend fun saveMessage(
        sender: String,
        content: String,
        language: String = "en",
        actionType: String? = null,
        actionPayload: String? = null,
        actionSuccess: Boolean = true
    ): Long {
        val entity = ChatMessageEntity(
            sender = sender,
            content = content,
            language = language,
            timestamp = System.currentTimeMillis(),
            actionType = actionType,
            actionPayload = actionPayload,
            actionSuccess = actionSuccess
        )
        return dao.insertMessage(entity)
    }

    suspend fun clearHistory() {
        dao.clearChatHistory()
    }

    suspend fun deleteMessage(id: Long) {
        dao.deleteMessageById(id)
    }

    suspend fun saveNote(title: String, content: String, category: String = "Voice Note"): Long {
        val note = NoteEntity(
            title = title,
            content = content,
            category = category,
            timestamp = System.currentTimeMillis()
        )
        return dao.insertNote(note)
    }

    suspend fun deleteNote(id: Long) {
        dao.deleteNoteById(id)
    }

    suspend fun saveReminder(title: String, dueTime: Long): Long {
        val reminder = ReminderEntity(
            title = title,
            dueTime = dueTime
        )
        return dao.insertReminder(reminder)
    }

    suspend fun completeReminder(reminder: ReminderEntity) {
        dao.updateReminder(reminder.copy(isCompleted = true))
    }

    suspend fun deleteReminder(id: Long) {
        dao.deleteReminderById(id)
    }
}
