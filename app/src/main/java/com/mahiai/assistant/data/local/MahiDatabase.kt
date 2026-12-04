package com.mahiai.assistant.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.mahiai.assistant.domain.model.AppLanguage
import com.mahiai.assistant.domain.model.AssistantMode
import com.mahiai.assistant.domain.model.BuilderBuildStatus
import com.mahiai.assistant.domain.model.BuilderHistoryEntry
import com.mahiai.assistant.domain.model.BuilderProject
import com.mahiai.assistant.domain.model.BuilderProjectFile
import com.mahiai.assistant.domain.model.BuilderTargetType
import com.mahiai.assistant.domain.model.ChatMessage
import com.mahiai.assistant.domain.model.CodeLanguage
import com.mahiai.assistant.domain.model.MessageRole
import com.mahiai.assistant.domain.model.OfflineNote
import com.mahiai.assistant.domain.model.SavedCodeSnippet
import com.mahiai.assistant.domain.model.VoiceCommandOutcome
import com.mahiai.assistant.domain.model.VoiceCommandRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey val id: String,
    val role: String,
    val content: String,
    val languageCode: String,
    val modeName: String,
    val timestampMillis: Long,
    val isError: Boolean
) {
    fun toDomain(): ChatMessage = ChatMessage(
        id = id,
        role = if (role == MessageRole.USER.name) MessageRole.USER else MessageRole.ASSISTANT,
        content = content,
        language = AppLanguage.fromCode(languageCode),
        mode = if (modeName == AssistantMode.ONLINE.name) AssistantMode.ONLINE else AssistantMode.OFFLINE,
        timestampMillis = timestampMillis,
        isError = isError
    )

    companion object {
        fun fromDomain(message: ChatMessage): ChatMessageEntity = ChatMessageEntity(
            id = message.id,
            role = message.role.name,
            content = message.content,
            languageCode = message.language.code,
            modeName = message.mode.name,
            timestampMillis = message.timestampMillis,
            isError = message.isError
        )
    }
}

@Entity(tableName = "offline_notes")
data class OfflineNoteEntity(
    @PrimaryKey val id: String,
    val title: String,
    val body: String,
    val updatedAtMillis: Long
) {
    fun toDomain(): OfflineNote = OfflineNote(
        id = id,
        title = title,
        body = body,
        updatedAtMillis = updatedAtMillis
    )

    companion object {
        fun fromDomain(note: OfflineNote): OfflineNoteEntity = OfflineNoteEntity(
            id = note.id,
            title = note.title,
            body = note.body,
            updatedAtMillis = note.updatedAtMillis
        )
    }
}

@Entity(tableName = "voice_commands")
data class VoiceCommandEntity(
    @PrimaryKey val id: String,
    val spokenPhrase: String,
    val actionTitle: String,
    val outcomeName: String,
    val timestampMillis: Long
) {
    fun toDomain(): VoiceCommandRecord = VoiceCommandRecord(
        id = id,
        spokenPhrase = spokenPhrase,
        actionTitle = actionTitle,
        outcome = runCatching { VoiceCommandOutcome.valueOf(outcomeName) }
            .getOrDefault(VoiceCommandOutcome.EXECUTED),
        timestampMillis = timestampMillis
    )

    companion object {
        fun fromDomain(record: VoiceCommandRecord): VoiceCommandEntity = VoiceCommandEntity(
            id = record.id,
            spokenPhrase = record.spokenPhrase,
            actionTitle = record.actionTitle,
            outcomeName = record.outcome.name,
            timestampMillis = record.timestampMillis
        )
    }
}

@Entity(tableName = "saved_code_snippets")
data class SavedCodeSnippetEntity(
    @PrimaryKey val id: String,
    val title: String,
    val languageName: String,
    val code: String,
    val createdAtMillis: Long
) {
    fun toDomain(): SavedCodeSnippet = SavedCodeSnippet(
        id = id,
        title = title,
        language = runCatching { CodeLanguage.valueOf(languageName) }.getOrDefault(CodeLanguage.KOTLIN),
        code = code,
        createdAtMillis = createdAtMillis
    )

    companion object {
        fun fromDomain(snippet: SavedCodeSnippet): SavedCodeSnippetEntity = SavedCodeSnippetEntity(
            id = snippet.id,
            title = snippet.title,
            languageName = snippet.language.name,
            code = snippet.code,
            createdAtMillis = snippet.createdAtMillis
        )
    }
}

@Dao
interface ChatDao {
    @Query("SELECT * FROM chat_messages ORDER BY timestampMillis ASC")
    fun observeMessages(): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(entity: ChatMessageEntity)

    @Query("DELETE FROM chat_messages")
    suspend fun clearAll()
}

@Dao
interface NoteDao {
    @Query("SELECT * FROM offline_notes ORDER BY updatedAtMillis DESC")
    fun observeNotes(): Flow<List<OfflineNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNote(entity: OfflineNoteEntity)

    @Query("DELETE FROM offline_notes WHERE id = :noteId")
    suspend fun deleteNote(noteId: String)
}

@Dao
interface VoiceCommandDao {
    @Query("SELECT * FROM voice_commands ORDER BY timestampMillis DESC LIMIT 50")
    fun observeCommands(): Flow<List<VoiceCommandEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCommand(entity: VoiceCommandEntity)

    @Query("DELETE FROM voice_commands")
    suspend fun clearCommands()
}

@Dao
interface SavedCodeSnippetDao {
    @Query("SELECT * FROM saved_code_snippets ORDER BY createdAtMillis DESC")
    fun observeSnippets(): Flow<List<SavedCodeSnippetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSnippet(entity: SavedCodeSnippetEntity)

    @Query("DELETE FROM saved_code_snippets WHERE id = :snippetId")
    suspend fun deleteSnippet(snippetId: String)
}

@Entity(tableName = "builder_projects")
data class BuilderProjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val packageName: String,
    val primaryLanguageName: String,
    val summary: String,
    val filesJson: String,
    val updatedAtMillis: Long
) {
    fun toDomain(): BuilderProject {
        val parsedFiles = mutableListOf<BuilderProjectFile>()
        runCatching {
            val arr = JSONArray(filesJson)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                parsedFiles += BuilderProjectFile(
                    path = obj.optString("path"),
                    content = obj.optString("content"),
                    language = obj.optString("language", "text")
                )
            }
        }
        return BuilderProject(
            id = id,
            name = name,
            packageName = packageName,
            primaryLanguage = runCatching { CodeLanguage.valueOf(primaryLanguageName) }
                .getOrDefault(CodeLanguage.KOTLIN),
            summary = summary,
            files = parsedFiles,
            updatedAtMillis = updatedAtMillis
        )
    }

    companion object {
        fun fromDomain(project: BuilderProject): BuilderProjectEntity {
            val arr = JSONArray()
            project.files.forEach { file ->
                arr.put(
                    JSONObject().apply {
                        put("path", file.path)
                        put("content", file.content)
                        put("language", file.language)
                    }
                )
            }
            return BuilderProjectEntity(
                id = project.id,
                name = project.name,
                packageName = project.packageName,
                primaryLanguageName = project.primaryLanguage.name,
                summary = project.summary,
                filesJson = arr.toString(),
                updatedAtMillis = project.updatedAtMillis
            )
        }
    }
}

@Entity(tableName = "builder_history")
data class BuilderHistoryEntity(
    @PrimaryKey val id: String,
    val projectName: String,
    val targetTypeName: String,
    val statusName: String,
    val summary: String,
    val timestampMillis: Long
) {
    fun toDomain(): BuilderHistoryEntry = BuilderHistoryEntry(
        id = id,
        projectName = projectName,
        targetType = runCatching { BuilderTargetType.valueOf(targetTypeName) }
            .getOrDefault(BuilderTargetType.APK),
        status = runCatching { BuilderBuildStatus.valueOf(statusName) }
            .getOrDefault(BuilderBuildStatus.FAILED),
        summary = summary,
        timestampMillis = timestampMillis
    )

    companion object {
        fun fromDomain(entry: BuilderHistoryEntry): BuilderHistoryEntity = BuilderHistoryEntity(
            id = entry.id,
            projectName = entry.projectName,
            targetTypeName = entry.targetType.name,
            statusName = entry.status.name,
            summary = entry.summary,
            timestampMillis = entry.timestampMillis
        )
    }
}

@Dao
interface BuilderProjectDao {
    @Query("SELECT * FROM builder_projects ORDER BY updatedAtMillis DESC")
    fun observeProjects(): Flow<List<BuilderProjectEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProject(entity: BuilderProjectEntity)

    @Query("DELETE FROM builder_projects WHERE id = :projectId")
    suspend fun deleteProject(projectId: String)
}

@Dao
interface BuilderHistoryDao {
    @Query("SELECT * FROM builder_history ORDER BY timestampMillis DESC LIMIT 40")
    fun observeHistory(): Flow<List<BuilderHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(entity: BuilderHistoryEntity)
}

@Database(
    entities = [
        ChatMessageEntity::class,
        OfflineNoteEntity::class,
        VoiceCommandEntity::class,
        SavedCodeSnippetEntity::class,
        BuilderProjectEntity::class,
        BuilderHistoryEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class MahiDatabase : RoomDatabase() {
    abstract fun chatDao(): ChatDao
    abstract fun noteDao(): NoteDao
    abstract fun voiceCommandDao(): VoiceCommandDao
    abstract fun savedCodeSnippetDao(): SavedCodeSnippetDao
    abstract fun builderProjectDao(): BuilderProjectDao
    abstract fun builderHistoryDao(): BuilderHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: MahiDatabase? = null

        fun getInstance(context: Context): MahiDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MahiDatabase::class.java,
                    "mahi_ai_local.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
    }
}

class LocalStorageRepository(private val db: MahiDatabase) {
    fun observeChatHistory(): Flow<List<ChatMessage>> =
        db.chatDao().observeMessages().map { list -> list.map { it.toDomain() } }

    suspend fun saveMessage(message: ChatMessage) {
        db.chatDao().insertMessage(ChatMessageEntity.fromDomain(message))
    }

    suspend fun clearChatHistory() {
        db.chatDao().clearAll()
    }

    fun observeNotes(): Flow<List<OfflineNote>> =
        db.noteDao().observeNotes().map { list -> list.map { it.toDomain() } }

    suspend fun saveNote(note: OfflineNote) {
        db.noteDao().upsertNote(OfflineNoteEntity.fromDomain(note))
    }

    suspend fun deleteNote(noteId: String) {
        db.noteDao().deleteNote(noteId)
    }

    fun observeVoiceCommands(): Flow<List<VoiceCommandRecord>> =
        db.voiceCommandDao().observeCommands().map { list -> list.map { it.toDomain() } }

    suspend fun saveVoiceCommand(record: VoiceCommandRecord) {
        db.voiceCommandDao().insertCommand(VoiceCommandEntity.fromDomain(record))
    }

    suspend fun clearVoiceCommands() {
        db.voiceCommandDao().clearCommands()
    }

    fun observeSavedCodeSnippets(): Flow<List<SavedCodeSnippet>> =
        db.savedCodeSnippetDao().observeSnippets().map { list -> list.map { it.toDomain() } }

    suspend fun saveCodeSnippet(snippet: SavedCodeSnippet) {
        db.savedCodeSnippetDao().insertSnippet(SavedCodeSnippetEntity.fromDomain(snippet))
    }

    suspend fun deleteCodeSnippet(snippetId: String) {
        db.savedCodeSnippetDao().deleteSnippet(snippetId)
    }

    fun observeBuilderProjects(): Flow<List<BuilderProject>> =
        db.builderProjectDao().observeProjects().map { list -> list.map { it.toDomain() } }

    suspend fun saveBuilderProject(project: BuilderProject) {
        db.builderProjectDao().upsertProject(BuilderProjectEntity.fromDomain(project))
    }

    suspend fun deleteBuilderProject(projectId: String) {
        db.builderProjectDao().deleteProject(projectId)
    }

    fun observeBuilderHistory(): Flow<List<BuilderHistoryEntry>> =
        db.builderHistoryDao().observeHistory().map { list -> list.map { it.toDomain() } }

    suspend fun saveBuilderHistory(entry: BuilderHistoryEntry) {
        db.builderHistoryDao().insertHistory(BuilderHistoryEntity.fromDomain(entry))
    }
}
