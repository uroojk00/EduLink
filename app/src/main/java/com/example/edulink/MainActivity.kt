package com.example.edulink
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import android.net.Uri
import android.content.Context
import androidx.compose.ui.platform.LocalContext  // Needed to get context for file access
// --- ICON IMPORTS ---
import com.google.gson.annotations.SerializedName
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Attachment
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.StarBorder

// AutoMirrored Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.LiveHelp
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.outlined.Person
// --- Other Imports ---
import androidx.compose.material3.* // Includes HorizontalDivider and core M3 Composables
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavHostController
import androidx.navigation.compose.*
import kotlinx.coroutines.launch
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Query
import retrofit2.http.DELETE
import retrofit2.http.Path
import retrofit2.Response
import retrofit2.HttpException
import java.io.IOException
// Imports for File Upload (Retrofit Multipart)
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.http.Multipart
import retrofit2.http.Part
import java.io.File
import okio.BufferedSink // For custom RequestBody
import okio.Source // For custom RequestBody
import okio.source // For custom RequestBody
import android.content.ContentResolver
import android.provider.OpenableColumns
import android.annotation.SuppressLint
import android.content.Intent
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
// REQUIRED IMPORT for experimental Material 3 APIs
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.heightIn // For setting max height in LazyColumn
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.style.TextOverflow
import io.socket.client.IO
import io.socket.client.Socket
import org.json.JSONObject

// ********************************************************************
// ********** 1. NETWORK DATA CLASSES (MODELS) ************************
// ********************************************************************
// --- Data class for User Profile (used in /api/users/me) ---
data class UserProfile(
    @SerializedName("_id") val id: String,
    val name: String,
    val email: String,
    val phoneNumber: String? = null,
    val bio: String? = null,
    val institution: String? = null,
    val notificationsEnabled: Boolean = true,
    val uploadedResources: List<ResourceHeader> = emptyList(),
    val bookmarkedResources: List<ResourceHeader> = emptyList()
)

// ResourceHeader used for lists of resources in the profile
data class ResourceHeader(
    @SerializedName("_id") val id: String,
    val title: String,
    @SerializedName("fileType") val fileType: String? = null,
    @SerializedName("fileUrl") val fileUrl: String = "",
    val description: String? = null,
    val subject: String? = null,
    val category: String? = null,
    val type: String? = null
)

data class Resource(
    @SerializedName("id") val id: String,
    val title: String,
    val description: String? = null,
    val subject: String? = null,
    val category: String? = null,
    val uploaderName: String? = null, // To display who uploaded it
    val uploadDate: String? = null,   // Date of upload (nullable)
    val fileType: String? = null,     // e.g., "application/pdf"
    val fileUrl: String = "",
    val downloadCount: Int = 0,
    val rating: Double = 0.0,
    val commentsCount: Int = 0,
    val isBookmarked: Boolean = false
)
// --- Data class for Resource Upload Metadata ---
data class ResourceUploadMetadata(
    val title: String,
    val description: String,
    val subject: String,
    val category: String
)
data class UploadResponse(
    val message: String,
    val resourceId: String
)
// --- Auth Data Classes (kept for context) ---
data class SignupRequest(
    val name: String,
    val email: String,
    val phoneNumber: String?,
    val password: String,
    val notificationsEnabled: Boolean
)

data class LoginRequest(
    @SerializedName("emailOrPhone")
    val emailOrPhone: String,
    val password: String
)

data class AuthResponse(
    val token: String,
    val user: BasicUser
)
data class BasicUser(
    val id: String,
    val name: String,
    val email: String
)

data class MessageResponse(val msg: String)

data class BasicResponse(val msg: String)

data class NewsArticle(
    val title: String,
    val description: String?,
    val url: String,
    val imageUrl: String?,
    val publishedAt: String?,
    val source: String?
)

data class ChatMessage(
    val username: String,
    val message: String,
    val timestamp: String
)

data class NewsUiState(
    val isLoading: Boolean = false,
    val news: List<NewsArticle> = emptyList(),
    val error: String? = null
)

data class ResourceUiState(
    val profile: UserProfile? = null,
    val feedResources: List<Resource> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val uploadSuccess: String? = null
)

// ********************************************************************
// ********** 2. RETROFIT SETUP AND API INTERFACE *********************
// ********************************************************************
interface EduLinkApi {
    @POST("auth/signup")
    suspend fun signup(@Body request: SignupRequest): Response<AuthResponse>

    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): Response<AuthResponse>

    @GET("users/me")
    suspend fun getMyProfile(@Header("x-auth-token") authHeader: String): Response<UserProfile>

    @GET("resources/myuploads")
    suspend fun getMyUploads(@Header("x-auth-token") token: String): Response<List<Resource>>

    @GET("resources/feed")
    suspend fun getResourceFeedFiltered(
        @Header("x-auth-token") token: String,
        @Query("search") search: String,
        @Query("category") category: String
    ): Response<List<Resource>>


    @GET("news")
    suspend fun getEducationalNews(
        @Query("category") category: String
    ): Response<List<NewsArticle>>

    @GET("resources/feed")
    suspend fun getResourceFeed(@Header("x-auth-token") authHeader: String): Response<List<Resource>>

    @Multipart
    @POST("resources/upload")
    suspend fun uploadResource(
        @Header("x-auth-token") authHeader: String,
        @Part("title") title: RequestBody,
        @Part("description") description: RequestBody,
        @Part("subject") subject: RequestBody,
        @Part("category") category: RequestBody,
        @Part file: MultipartBody.Part
    ): Response<UploadResponse>

    // bookmarks
    @POST("resources/bookmark/{id}")
    suspend fun bookmarkResource(
        @Header("x-auth-token") token: String,
        @Path("id") resourceId: String
    ): Response<BasicResponse>

    @DELETE("resources/bookmark/{id}")
    suspend fun unBookmarkResource(
        @Header("x-auth-token") token: String,
        @Path("id") resourceId: String
    ): Response<BasicResponse>
}

object RetrofitClient {
    internal const val BASE_URL = "http://172.16.62.63:5000/api/" // keep API base (with trailing api/)
    internal val FILE_BASE_URL: String = if (BASE_URL.endsWith("/api/")) BASE_URL.removeSuffix("/api/") else BASE_URL.removeSuffix("/") // e.g. http://172.16.62.63:5000

    private val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }
    val apiService: EduLinkApi by lazy {
        retrofit.create(EduLinkApi::class.java)
    }
}

object SocketManager {
    private const val SOCKET_URL = "http://172.16.62.63:5000"  // or your local IP

    private val options = IO.Options().apply {
        reconnection = true
        forceNew = true
    }

    val socket: Socket = IO.socket(SOCKET_URL, options)

    // Connect to the socket
    fun connect() {
        if (!socket.connected()) socket.connect()
    }

    // Disconnect safely
    fun disconnect() {
        if (socket.connected()) socket.disconnect()
    }

    // Listen to socket events
    fun on(event: String, callback: (Array<Any>) -> Unit) {
        socket.on(event) { args ->
            callback(args)
        }
    }
    // Send messages
    fun emit(event: String, data: Any) {
        socket.emit(event, data)
    }
}


class ForumViewModel : ViewModel() {

    private lateinit var socket: Socket

    var messages = mutableListOf<ChatMessage>()
        private set

    var currentMessage = ""

    init {
        connectSocket()
    }

    private fun connectSocket() {
        try {
            socket = IO.socket("http://172.16.62.63:5000")

            socket.on(Socket.EVENT_CONNECT) {
                Log.d("SOCKET", "Connected to chat server")
            }

            socket.on("receive_message") { args ->
                if (args.isNotEmpty()) {
                    val json = args[0] as JSONObject

                    val msg = ChatMessage(
                        username = json.getString("username"),
                        message = json.getString("message"),
                        timestamp = json.getString("timestamp")
                    )

                    viewModelScope.launch {
                        messages.add(msg)
                    }
                }
            }

            socket.connect()

        } catch (e: Exception) {
            Log.e("SOCKET", "Error connecting: ${e.message}")
        }
    }

    fun sendMessage(username: String, text: String) {
        if (text.isNotBlank()) {
            val msg = JSONObject().apply {
                put("username", username)
                put("message", text)
                put("timestamp", System.currentTimeMillis().toString())
            }

            socket?.emit("send_message", msg)
        }
    }

    override fun onCleared() {
        socket.disconnect()
        super.onCleared()
    }
}


// ********************************************************************
// ********** 3. FILE UPLOAD UTILITY CLASSES **************************
// ********************************************************************
// Custom RequestBody to stream data directly from a URI via ContentResolver.
class UriRequestBody(
    private val contentResolver: ContentResolver,
    private val uri: Uri,
    private val contentType: String
) : RequestBody() {
    override fun contentType() = contentType.toMediaTypeOrNull()
    // Required by RequestBody. Streams the data from the URI to the OkHttp sink.
    override fun writeTo(sink: BufferedSink) {
        var source: Source? = null
        try {
            // Open the InputStream and wrap it with Okio Source
            val inputStream = contentResolver.openInputStream(uri)
            source = inputStream?.source() ?: throw IOException("Could not open file stream for URI: $uri")
            // Read source into sink
            sink.writeAll(source)
        } finally {
            source?.close()
        }
    }
}


class NewsViewModel : ViewModel() {

    var uiState by mutableStateOf(NewsUiState())
        private set

    fun fetchNews(category: String = "education") {
        viewModelScope.launch {
            uiState = uiState.copy(isLoading = true, error = null)
            try {
                val response = RetrofitClient.apiService.getEducationalNews(category)
                if (response.isSuccessful && response.body() != null) {
                    uiState = uiState.copy(news = response.body()!!, isLoading = false)
                } else {
                    uiState = uiState.copy(error = "Failed to load news", isLoading = false)
                }
            } catch (e: Exception) {
                uiState = uiState.copy(error = "Network error: ${e.message}", isLoading = false)
            }
        }
    }
}



// Helper function for safely getting the file name from a URI
@SuppressLint("Range")
fun getFileName(context: Context, uri: Uri): String? {
    if (uri.scheme == "content") {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIndex != -1) {
                    return cursor.getString(nameIndex)
                }
            }
        }
    }
    // Fallback for file scheme URIs (less common but safer to include)
    return uri.path?.let { File(it).name }
}

// ********************************************************************
// ********** 4. AUTH AND RESOURCE VIEW MODELS ************************
// ********************************************************************
// --- Auth ViewModel (UPDATED FOR VALIDATION MESSAGES) ---
data class AuthUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val validationMessage: String? = null,
    val isAuthenticated: Boolean = false,
    val token: String? = null,
    val user: BasicUser? = null
)

class AuthViewModel : ViewModel() {
    var uiState by mutableStateOf(AuthUiState())
        private set

    // Function to set local validation error
    fun setValidationMessage(message: String?) {
        // Only set validation message, clear server error
        uiState = uiState.copy(validationMessage = message, errorMessage = null)
    }

    // Function to clear all messages
    fun clearMessages() {
        uiState = uiState.copy(errorMessage = null, validationMessage = null)
    }

    private fun updateState(
        isLoading: Boolean = false,
        errorMessage: String? = null,
        validationMessage: String? = uiState.validationMessage,
        isAuthenticated: Boolean = uiState.isAuthenticated,
        token: String? = uiState.token,
        user: BasicUser? = uiState.user
    ) {
        uiState = AuthUiState(
            isLoading = isLoading,
            errorMessage = errorMessage,
            validationMessage = validationMessage,
            isAuthenticated = isAuthenticated,
            token = token,
            user = user
        )
    }


    fun login(request: LoginRequest, onSuccess: () -> Unit) {
        viewModelScope.launch {
            updateState(isLoading = true, errorMessage = null, validationMessage = null)
            try {
                val response = RetrofitClient.apiService.login(request)
                if (response.isSuccessful && response.body() != null) {
                    val authResponse = response.body()!!
                    updateState(
                        isAuthenticated = true,
                        token = authResponse.token,
                        user = authResponse.user
                    )
                    onSuccess()
                } else {
                    val errorMsg = response.errorBody()?.string()?.takeIf { it.isNotBlank() } ?: "Invalid credentials or API error"
                    updateState(errorMessage = errorMsg.substringAfterLast("msg\":").trimEnd('}', '"'))
                }
            } catch (e: HttpException) {
                updateState(errorMessage = "Server Error: ${e.code()}")
            } catch (e: IOException) {
                updateState(errorMessage = "Connection Error. Is the Node.js server running and reachable at ${RetrofitClient.BASE_URL}?")
            } catch (e: Exception) {
                updateState(errorMessage = "An unexpected error occurred: ${e.message}")
            }
        }
    }

    fun signup(request: SignupRequest, onSuccess: () -> Unit) {
        viewModelScope.launch {
            updateState(isLoading = true, errorMessage = null, validationMessage = null)
            try {
                val response = RetrofitClient.apiService.signup(request)
                if (response.isSuccessful) {
                    updateState()
                    onSuccess()
                } else {
                    val errorMsg = response.errorBody()?.string()?.takeIf { it.isNotBlank() } ?: "Signup failed. Please check details."
                    updateState(errorMessage = errorMsg.substringAfterLast("msg\":").trimEnd('}', '"'))
                }
            } catch (e: Exception) {
                updateState(errorMessage = "Connection Error or Server issue during signup.")
            }
        }
    }

    fun logout() {
        uiState = AuthUiState(isAuthenticated = false, token = null)
    }
}

// --- Resource ViewModel (UPDATED FOR ERROR PARSING) ---

class ResourceViewModel(private val authViewModel: AuthViewModel) : ViewModel() {
    var uiState by mutableStateOf(ResourceUiState())
        private set

    fun fetchProfile() {
        val token = authViewModel.uiState.token
        if (token == null) {
            uiState = uiState.copy(errorMessage = "Authentication token is missing.")
            return
        }
        viewModelScope.launch {
            uiState = uiState.copy(isLoading = true, errorMessage = null)
            try {
                val response = RetrofitClient.apiService.getMyProfile(token)
                if (response.isSuccessful && response.body() != null) {
                    // Simulate adding resource types for display simplicity
                    val profileData = response.body()!!.copy(
                        uploadedResources = response.body()!!.uploadedResources.mapIndexed { index, header ->
                            header.copy(type = if (index % 3 == 0) "PDF" else if (index % 3 == 1) "DOCX" else "PPT")
                        },
                        bookmarkedResources = response.body()!!.bookmarkedResources.mapIndexed { index, header ->
                            header.copy(type = if (index % 2 == 0) "VIDEO" else "NOTES")
                        }
                    )
                    uiState = uiState.copy(profile = profileData, isLoading = false)
                } else {
                    val errorMsg = response.errorBody()?.string() ?: "Failed to fetch profile."
                    uiState = uiState.copy(errorMessage = errorMsg, isLoading = false)
                }
            } catch (e: Exception) {
                uiState =
                    uiState.copy(errorMessage = "Network error: ${e.message}", isLoading = false)
            }
        }
    }
    // NEW: Function to fetch the general resource feed
    fun fetchResourceFeed() {
        val token = authViewModel.uiState.token
        if (token == null) {
            uiState = uiState.copy(errorMessage = "Authentication token is missing.")
            return
        }
        viewModelScope.launch {
            uiState = uiState.copy(isLoading = true, errorMessage = null)
            try {
                val response = RetrofitClient.apiService.getResourceFeed(token
                )
                if (response.isSuccessful && response.body() != null) {
                    uiState = uiState.copy(feedResources = response.body()!!, isLoading = false)
                } else {
                    val errorMsg = response.errorBody()?.string() ?: "Failed to fetch resources."
                    uiState = uiState.copy(errorMessage = errorMsg, isLoading = false)
                }
            } catch (e: Exception) {
                uiState = uiState.copy(
                    errorMessage = "Network error fetching feed: ${e.message}",
                    isLoading = false
                )
            }
        }
    }
    fun fetchMyUploads() {
        val token = authViewModel.uiState.token
        if (token == null) {
            uiState = uiState.copy(errorMessage = "Authentication token is missing.")
            return
        }

        viewModelScope.launch {
            uiState = uiState.copy(isLoading = true, errorMessage = null)
            try {
                val response = RetrofitClient.apiService.getMyUploads(token)
                if (response.isSuccessful && response.body() != null) {
                    uiState = uiState.copy(
                        feedResources = response.body()!!,
                        isLoading = false
                    )
                } else {
                    val errorMsg = response.errorBody()?.string() ?: "Failed to fetch my uploads."
                    uiState = uiState.copy(errorMessage = errorMsg, isLoading = false)
                }
            } catch (e: Exception) {
                uiState = uiState.copy(
                    errorMessage = "Network error fetching uploads: ${e.message}",
                    isLoading = false
                )
            }
        }
    }

    fun fetchFilteredFeed(search: String, category: String) {
        val token = authViewModel.uiState.token ?: return

        viewModelScope.launch {
            uiState = uiState.copy(isLoading = true, errorMessage = null)

            try {
                val response = RetrofitClient.apiService.getResourceFeedFiltered(
                    token,
                    search,
                    category
                )

                if (response.isSuccessful && response.body() != null) {
                    uiState = uiState.copy(
                        feedResources = response.body()!!,
                        isLoading = false
                    )
                } else {
                    uiState = uiState.copy(
                        errorMessage = "Failed to load filtered resources.",
                        isLoading = false
                    )
                }
            } catch (e: Exception) {
                uiState = uiState.copy(
                    errorMessage = "Network error: ${e.message}",
                    isLoading = false
                )
            }
        }
    }

    private val bookmarkInProgress = mutableSetOf<String>()

    fun bookmark(resourceId: String) {
        val token = authViewModel.uiState.token ?: run {
            uiState = uiState.copy(errorMessage = "Not authenticated")
            return
        }

        // prevent duplicate taps
        if (!bookmarkInProgress.add(resourceId)) return

        // Optimistic update
        uiState = uiState.copy(
            feedResources = uiState.feedResources.map {
                if (it.id == resourceId) it.copy(isBookmarked = true) else it
            }
        )

        viewModelScope.launch {
            try {
                val response = RetrofitClient.apiService.bookmarkResource(token, resourceId)
                if (!response.isSuccessful) {
                    // rollback optimistic update
                    uiState = uiState.copy(
                        feedResources = uiState.feedResources.map {
                            if (it.id == resourceId) it.copy(isBookmarked = false) else it
                        },
                        errorMessage = response.errorBody()?.string() ?: "Failed to bookmark"
                    )
                } else {
                    // optionally refresh profile/bookmarks
                    fetchProfile()
                }
            } catch (e: Exception) {
                // rollback and show error
                uiState = uiState.copy(
                    feedResources = uiState.feedResources.map {
                        if (it.id == resourceId) it.copy(isBookmarked = false) else it
                    },
                    errorMessage = "Network error: ${e.message}"
                )
            } finally {
                bookmarkInProgress.remove(resourceId)
            }
        }
    }

    fun unBookmark(resourceId: String) {
        val token = authViewModel.uiState.token ?: run {
            uiState = uiState.copy(errorMessage = "Not authenticated")
            return
        }

        if (!bookmarkInProgress.add(resourceId)) return

        // Optimistic removal
        uiState = uiState.copy(
            feedResources = uiState.feedResources.map {
                if (it.id == resourceId) it.copy(isBookmarked = false) else it
            }
        )

        viewModelScope.launch {
            try {
                val response = RetrofitClient.apiService.unBookmarkResource(token, resourceId)
                if (!response.isSuccessful) {
                    // rollback
                    uiState = uiState.copy(
                        feedResources = uiState.feedResources.map {
                            if (it.id == resourceId) it.copy(isBookmarked = true) else it
                        },
                        errorMessage = response.errorBody()?.string() ?: "Failed to remove bookmark"
                    )
                } else {
                    fetchProfile()
                }
            } catch (e: Exception) {
                uiState = uiState.copy(
                    feedResources = uiState.feedResources.map {
                        if (it.id == resourceId) it.copy(isBookmarked = true) else it
                    },
                    errorMessage = "Network error: ${e.message}"
                )
            } finally {
                bookmarkInProgress.remove(resourceId)
            }
        }
    }

    fun isBookmarkInProgress(resourceId: String): Boolean {
        return bookmarkInProgress.contains(resourceId)
    }


    // Function to handle the file upload, now accepting Uri and Context
    fun uploadResource(
        metadata: ResourceUploadMetadata,
        fileUri: Uri, // Changed to accept Uri
        context: Context, // Added Context to access ContentResolver
        onSuccess: () -> Unit
    ) {
        val token = authViewModel.uiState.token
        if (token == null) {
            uiState = uiState.copy(errorMessage = "Authentication token is missing.")
            return
        }
        viewModelScope.launch {
            uiState = uiState.copy(isLoading = true, errorMessage = null, uploadSuccess = null)
            try {
                // 1. Create RequestBody for metadata fields
                val titlePart = metadata.title.trim().toRequestBody("text/plain".toMediaTypeOrNull())
                val descriptionPart =
                    metadata.description.trim().toRequestBody("text/plain".toMediaTypeOrNull())
                val subjectPart = metadata.subject.trim().toRequestBody("text/plain".toMediaTypeOrNull())
                val categoryPart = metadata.category.trim().toRequestBody("text/plain".toMediaTypeOrNull())

                // 2. Determine file metadata and create MultipartBody.Part for the file
                val contentResolver = context.contentResolver
                val mimeType = contentResolver.getType(fileUri) ?: "application/octet-stream"
                val fileName = getFileName(context, fileUri) ?: "uploaded_resource_file"
                // Use the custom UriRequestBody to stream the file content
                val fileRequestBody = UriRequestBody(contentResolver, fileUri, mimeType)
                val filePart = MultipartBody.Part.createFormData(
                    "file", // MUST match the field name expected by the server on the backend
                    fileName,
                    fileRequestBody
                )

                val response = RetrofitClient.apiService.uploadResource(
                    token,   // only the token, no "Bearer "
                    titlePart,
                    descriptionPart,
                    subjectPart,
                    categoryPart,
                    filePart
                )




                if (response.isSuccessful && response.body() != null) {
                    uiState = uiState.copy(
                        isLoading = false,
                        uploadSuccess = "Resource uploaded successfully! Filename: $fileName"
                    )
                    onSuccess()
                } else {
                    // --- REINFORCED ERROR PARSING LOGIC (Handles clean text and HTML) ---
                    val rawErrorBody = response.errorBody()?.string()
                    val detailedError = if (rawErrorBody != null) {

                        // 1. Try to extract clean error message from <pre> tags (for HTML error pages)
                        val preTagContent = rawErrorBody
                            .substringAfter("<pre>", "")
                            .substringBefore("</pre>", "")
                            .trim()
                            .replace("&quot;", "\"") // Decode HTML entities

                        // 2. If <pre> is empty, use the raw body, which will contain the clean validation error text
                        if (preTagContent.isNotBlank()) {
                            preTagContent
                        } else {
                            // Use raw body, truncating for cleaner display if it's unexpected content
                            rawErrorBody.take(250).trim().takeIf { it.isNotBlank() }
                                ?: "Unknown server error. Status: ${response.code()}"
                        }
                    } else {
                        "Upload failed due to server error. Status: ${response.code()}"
                    }

                    // Display the extracted, detailed error message
                    uiState = uiState.copy(
                        isLoading = false,
                        errorMessage = "Server Upload Failed: $detailedError"
                    )
                }
            } catch (e: IOException) {
                uiState = uiState.copy(
                    isLoading = false,
                    errorMessage = "File I/O or Network error: ${e.message}"
                )
            } catch (e: Exception) {
                uiState = uiState.copy(
                    isLoading = false,
                    errorMessage = "An unexpected error occurred during upload: ${e.message}"
                )
            }
        }
    }

    fun clearMessages() {
        uiState = uiState.copy(errorMessage = null, uploadSuccess = null)
    }
}

// ********************************************************************
// ********** 5. MAIN ACTIVITY AND COMPOSABLES (UI) *******************
// ********************************************************************
// --- Navigation Destinations ---
object EduLinkDestinations {
    const val LOGIN_ROUTE = "login"
    const val SIGNUP_ROUTE = "signup"
    const val HOME_ROUTE = "home"
    const val PROFILE_ROUTE = "profile"
    const val NOTIFICATIONS_ROUTE = "notifications"
    const val RESOURCE_DETAILS_ROUTE = "resource_details/{resourceId}"
    const val FORGOT_PASSWORD_ROUTE = "forgot_password"
    const val SETTINGS_ROUTE = "settings"
    const val HELP_ROUTE = "help_support"
    const val MY_UPLOADS_ROUTE = "my_uploads"
    const val MY_BOOKMARKS_ROUTE = "my_bookmarks"

}
// --- Bottom Navigation ---
sealed class BottomNavItem(val route: String, val icon: ImageVector, val label: String) {
    object Resources : BottomNavItem("resources", Icons.Default.Home, "Resources")
    object Post : BottomNavItem("post", Icons.Default.Upload, "Upload")
    object Discussion : BottomNavItem("discussion", Icons.Default.Forum, "Forum")
    object News : BottomNavItem("news", Icons.Default.Newspaper, "News")
}
// --- Main Activity ---
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // ⭐ Connect WebSocket for Forum Chat
        SocketManager.connect()

        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    EduLinkApp()
                }
            }
        }
    }
    override fun onDestroy() {
        super.onDestroy()
        // Disconnect socket safely to avoid memory leaks
        SocketManager.disconnect()
    }
}


@Composable
fun EduLinkApp() {
    val mainNavController = rememberNavController()
    val authViewModel: AuthViewModel = viewModel()
    // ResourceViewModel depends on AuthViewModel for the token
    val resourceViewModel: ResourceViewModel = viewModel(factory = object : androidx.lifecycle.ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(ResourceViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return ResourceViewModel(authViewModel) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    })
    AppNavHost(
        mainNavController = mainNavController,
        authViewModel = authViewModel,
        resourceViewModel = resourceViewModel
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchAndFilterBar(
    searchText: String,
    onSearchChange: (String) -> Unit,
    selectedCategory: String,
    onCategoryChange: (String) -> Unit
) {
    Column {
        // --- Search Bar ---
        OutlinedTextField(
            value = searchText,
            onValueChange = onSearchChange,
            placeholder = { Text("Search resources...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
        )

        // --- Category Dropdown ---
        var expanded by remember { mutableStateOf(false) }
        val categories = listOf("All", "Notes", "Books", "Projects", "Courses", "Other", "Lecture Notes")

        Box {
            OutlinedButton(
                onClick = { expanded = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = if (selectedCategory.isEmpty()) "Select Category" else selectedCategory)
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                categories.forEach { category ->
                    DropdownMenuItem(
                        text = { Text(category) },
                        onClick = {
                            expanded = false
                            onCategoryChange(if (category == "All") "" else category)
                        }
                    )
                }
            }
        }
    }
}


@Composable
fun AppNavHost(
    mainNavController: NavHostController,
    authViewModel: AuthViewModel,
    resourceViewModel: ResourceViewModel
) {
    val startDestination = if (authViewModel.uiState.isAuthenticated) EduLinkDestinations.HOME_ROUTE else EduLinkDestinations.LOGIN_ROUTE
    NavHost(
        navController = mainNavController,
        startDestination = startDestination
    ) {
        // --- Authentication Flow ---
        composable(EduLinkDestinations.LOGIN_ROUTE) {
            LoginScreen(
                viewModel = authViewModel,
                onLoginSuccess = {
                    mainNavController.navigate(EduLinkDestinations.HOME_ROUTE) {
                        popUpTo(EduLinkDestinations.LOGIN_ROUTE) { inclusive = true }
                    }
                }  ,
                onNavigateToSignup = { mainNavController.navigate(EduLinkDestinations.SIGNUP_ROUTE) }  ,
                onForgotPassword = { mainNavController.navigate(EduLinkDestinations.FORGOT_PASSWORD_ROUTE) }
            )
        }
        composable(EduLinkDestinations.SIGNUP_ROUTE) {
            SignupScreen(
                viewModel = authViewModel,
                onSignupComplete = {
                    mainNavController.navigate(EduLinkDestinations.LOGIN_ROUTE) {
                        popUpTo(EduLinkDestinations.LOGIN_ROUTE) { inclusive = true }
                    }
                }
            )
        }

        composable(EduLinkDestinations.MY_UPLOADS_ROUTE) {
            MyUploadsScreen(resourceViewModel = resourceViewModel, onBack = mainNavController::popBackStack)
        }

        composable(EduLinkDestinations.MY_BOOKMARKS_ROUTE) {
            MyBookmarksScreen(resourceViewModel = resourceViewModel, onBack = mainNavController::popBackStack)
        }


        composable(EduLinkDestinations.FORGOT_PASSWORD_ROUTE) {
            ForgotPasswordScreen(onBack = mainNavController::popBackStack)
        }
        // --- Main App Flow ---
        composable(EduLinkDestinations.HOME_ROUTE) {
            MainScreen(mainNavController = mainNavController, authViewModel = authViewModel, resourceViewModel = resourceViewModel)
        }
        composable(EduLinkDestinations.PROFILE_ROUTE) {
            ProfileScreen(
                onBack = mainNavController::popBackStack,
                resourceViewModel = resourceViewModel,
                onResourceClick = { resourceId ->
                    mainNavController.navigate("resource_details/$resourceId")
                }
            )
        }
        composable(EduLinkDestinations.NOTIFICATIONS_ROUTE) {
            NotificationScreen(onBack = mainNavController::popBackStack)
        }
        composable(EduLinkDestinations.SETTINGS_ROUTE) {
            SettingsScreen(onBack = mainNavController::popBackStack)
        }
        composable(EduLinkDestinations.HELP_ROUTE) {
            HelpSupportScreen(onBack = mainNavController::popBackStack)
        }
        composable(EduLinkDestinations.RESOURCE_DETAILS_ROUTE) { backStackEntry ->
            val resourceId = backStackEntry.arguments?.getString("resourceId") ?: "N/A"
            ResourceDetailsScreen(resourceId = resourceId, onBack = mainNavController::popBackStack)
        }
    }
}
// --- Authentication Screens (implementations for completeness) ---
@Composable
fun LoginScreen(viewModel: AuthViewModel, onLoginSuccess: () -> Unit, onNavigateToSignup: () -> Unit, onForgotPassword: () -> Unit) {
    val uiState = viewModel.uiState
    var emailOrPhone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.isAuthenticated) { if (uiState.isAuthenticated) { onLoginSuccess() } }

    // NEW: Validation flags/state
    val isFormValid = emailOrPhone.isNotBlank() && password.isNotBlank()

    Column(modifier = Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("EduLink Login", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.padding(bottom = 32.dp))

        OutlinedTextField(
            value = emailOrPhone,
            onValueChange = {
                emailOrPhone = it
                viewModel.clearMessages()
            },
            label = { Text("Email or Phone") },
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
            enabled = !uiState.isLoading,
            singleLine = true
        )
        OutlinedTextField(
            value = password,
            onValueChange = {
                password = it
                viewModel.clearMessages()
            },
            label = { Text("Password") },
            modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
            enabled = !uiState.isLoading,
            singleLine = true,
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                val image = if (passwordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff
                IconButton(onClick = { passwordVisible = !passwordVisible } ) {
                    Icon(imageVector = image, contentDescription = "Toggle password visibility")
                }
            }
        )

        // Display validation/error message
        if (uiState.errorMessage != null) { Text(uiState.errorMessage!!, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(bottom = 8.dp)) }
        if (uiState.validationMessage != null) { Text(uiState.validationMessage!!, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(bottom = 8.dp)) }

        Button(
            onClick = {
                val request = LoginRequest(emailOrPhone = emailOrPhone, password = password)
                viewModel.login(request, onLoginSuccess)
            } ,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            enabled = !uiState.isLoading && isFormValid
        ) {
            if (uiState.isLoading) { CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp)) } else { Text("Login") }
        }

        Spacer(modifier = Modifier.height(16.dp))
        TextButton(onClick = onForgotPassword, enabled = !uiState.isLoading) { Text("Forgot Password?") }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(onClick = onNavigateToSignup, modifier = Modifier.fillMaxWidth().height(50.dp)) { Text("Create New Account") }
    }
}

@Composable
fun SignupScreen(viewModel: AuthViewModel, onSignupComplete: () -> Unit) {
    val uiState = viewModel.uiState;
    var name by remember { mutableStateOf("") };
    var email by remember { mutableStateOf("") };
    var phone by remember { mutableStateOf("") };
    var password by remember { mutableStateOf("") };
    var notificationsEnabled by remember { mutableStateOf(true) }

    // Validation flags
    val isFormValid = name.isNotBlank() && email.isNotBlank() && password.isNotBlank()

    LazyColumn(modifier = Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        item { Text("Sign Up", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.padding(bottom = 32.dp)) }
        item { OutlinedTextField(value = name, onValueChange = { name = it; viewModel.clearMessages() }, label = { Text("Full Name") }, modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp), enabled = !uiState.isLoading) }
        item { OutlinedTextField(value = email, onValueChange = { email = it; viewModel.clearMessages() }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp), enabled = !uiState.isLoading) }
        item { OutlinedTextField(
            value = phone.filter { it.isDigit() }.take(10), // Enforce 10 digits in input
            onValueChange = {
                phone = it.filter { it.isDigit() }.take(10) // Update state with filtered value
                viewModel.clearMessages()
            },
            label = { Text("Phone Number (10 digits)") },
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            enabled = !uiState.isLoading,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
        ) }
        item { OutlinedTextField(value = password, onValueChange = { password = it; viewModel.clearMessages() }, label = { Text("Password") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp), enabled = !uiState.isLoading) }

        item { Text("OTP verification placeholder (Sent to Email/Phone)", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(bottom = 16.dp)) }
        item { Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)) { Icon(Icons.Default.Notifications, contentDescription = null, modifier = Modifier.padding(end = 8.dp)); Text("Enable Notifications?", modifier = Modifier.weight(1f)); Switch(checked = notificationsEnabled, onCheckedChange = { notificationsEnabled = it }, enabled = !uiState.isLoading) } }

        // Display validation/error message
        item {
            if (uiState.errorMessage != null) {
                Text(uiState.errorMessage!!, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(bottom = 8.dp))
            }
            if (uiState.validationMessage != null) {
                Text(uiState.validationMessage!!, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(bottom = 8.dp))
            }
        }

        item {
            Button(
                onClick = {
                    // --- Client-Side Validation ---
                    val emailRegex = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")

                    if (!email.matches(emailRegex) || !email.endsWith(".com")) {
                        viewModel.setValidationMessage("Input a **valid gmail ID** (must end with .com and contain @).")
                        return@Button
                    }
                    if (phone.isNotBlank() && phone.length != 10) {
                        viewModel.setValidationMessage("Input a **valid 10-digit phone number**.")
                        return@Button
                    }

                    viewModel.clearMessages() // Clear local message if validation passes

                    val request = SignupRequest(
                        name = name,
                        email = email,
                        phoneNumber = phone.takeIf { it.isNotBlank() },
                        password = password,
                        notificationsEnabled = notificationsEnabled
                    )
                    viewModel.signup(request) { onSignupComplete() }
                },
                modifier = Modifier.fillMaxWidth().height(50.dp).padding(top = 16.dp),
                enabled = isFormValid && !uiState.isLoading // Enable button if basic fields are filled and not loading
            ) {
                if (uiState.isLoading) { CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp)) } else { Text("Complete Sign Up") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ForgotPasswordScreen(onBack: () -> Unit) {
    var emailOrPhone by remember { mutableStateOf("") }
    Scaffold(topBar = { TopAppBar(title = { Text("Forgot Password") }, navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } } ) } ) { paddingValues ->
        Column(modifier = Modifier.padding(paddingValues).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text("Enter your Email or Phone to receive a reset link/code.", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(bottom = 24.dp))
            OutlinedTextField(value = emailOrPhone, onValueChange = { emailOrPhone = it }, label = { Text("Email or Phone") }, modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp))
            Button(onClick = { /* Send reset link/code logic */ }, modifier = Modifier.fillMaxWidth().height(50.dp)) { Text("Send Reset Request") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResourceDetailsScreen(resourceId: String, onBack: () -> Unit) {
    Scaffold(
        topBar = { TopAppBar(title = { Text("Resource: $resourceId") }, navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } } ) }
    ) { paddingValues ->
        Box(modifier = Modifier.padding(paddingValues).fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Details for Resource ID: $resourceId")
        }
    }
}

@Composable
fun ProfileDetailRow(icon: ImageVector, label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(8.dp))
        Text("$label: ", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun ResourceListSection(
    title: String,
    resources: List<ResourceHeader>,
    onResourceClick: (String) -> Unit
) {
    val context = LocalContext.current

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
        )
    ) {

        Column(Modifier.padding(16.dp)) {

            Text(
                title,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            HorizontalDivider(Modifier.padding(bottom = 8.dp))

            if (resources.isEmpty()) {

                Text("No resources found.", style = MaterialTheme.typography.bodyMedium)

            } else {

                resources.take(5).forEachIndexed { index, resource ->

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {

                                // OPEN FILE
                                if (resource.fileUrl.isNotEmpty()) {
                                    val url = RetrofitClient.FILE_BASE_URL + "/" + resource.fileUrl.trimStart('/')
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    context.startActivity(intent)
                                } else {
                                    onResourceClick(resource.id)
                                }

                            }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {

                        // USE fileType, NOT type
                        val icon = when {
                            resource.fileType?.contains("pdf", ignoreCase = true) == true ->
                                Icons.Default.PictureAsPdf

                            resource.fileType?.contains("doc", ignoreCase = true) == true ||
                                    resource.fileType?.contains("docx", ignoreCase = true) == true ->
                                Icons.Default.Description

                            resource.fileType?.contains("ppt", ignoreCase = true) == true ||
                                    resource.fileType?.contains("pptx", ignoreCase = true) == true ->
                                Icons.Default.Attachment

                            resource.fileType?.contains("video", ignoreCase = true) == true ||
                                    resource.fileType?.contains("mp4", ignoreCase = true) == true ->
                                Icons.Default.Attachment

                            else -> Icons.Default.Attachment
                        }


                        Icon(
                            icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(24.dp)
                        )

                        Spacer(Modifier.width(8.dp))

                        Text(
                            resource.title,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "View",
                            modifier = Modifier.size(16.dp).rotate(180f)
                        )
                    }

                    if (index < resources.size - 1 && index < 4) {
                        HorizontalDivider(color = Color.Gray.copy(alpha = 0.2f))
                    }
                }

                if (resources.size > 5) {
                    TextButton(
                        onClick = { /* TODO */ },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("View all (${resources.size})")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(onBack: () -> Unit, resourceViewModel: ResourceViewModel, onResourceClick: (String) -> Unit) {
    val uiState = resourceViewModel.uiState
    // Fetch profile data when the screen is first composed
    LaunchedEffect(Unit) {
        resourceViewModel.fetchProfile()
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("My Profile") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            when {
                uiState.isLoading -> {
                    CircularProgressIndicator(Modifier.padding(32.dp));
                    Text("Loading profile...")
                }
                uiState.errorMessage != null -> {
                    Text("Error: ${uiState.errorMessage}", color = MaterialTheme.colorScheme.error);
                    Button(onClick = { resourceViewModel.fetchProfile() } ) {
                        Text("Retry")
                    }
                }
                uiState.profile != null -> {
                    val profile = uiState.profile
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(Modifier.padding(20.dp)) {
                            // User Name/Username
                            Text(
                                profile.name,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(8.dp))
                            ProfileDetailRow(Icons.Default.Attachment, "Email", profile.email)
                            ProfileDetailRow(Icons.Default.Attachment, "Phone", profile.phoneNumber ?: "N/A")
                            ProfileDetailRow(Icons.Default.Info, "Institution", profile.institution ?: "Not set")
                            ProfileDetailRow(Icons.Default.Description, "Bio", profile.bio ?: "Tell us about yourself...")
                        }
                    }
                    // Resources Uploaded
                    ResourceListSection(
                        title = "My Uploaded Resources (${profile.uploadedResources.size})",
                        resources = profile.uploadedResources,
                        onResourceClick = onResourceClick
                    )
                    Spacer(Modifier.height(16.dp))
                    // Resources Bookmarked
                    ResourceListSection(
                        title = "Bookmarked Resources (${profile.bookmarkedResources.size})",
                        resources = profile.bookmarkedResources,
                        onResourceClick = onResourceClick
                    )
                }
            }
        }
    }
}


@Composable
fun CategoryDropdown(
    selectedCategory: String,
    onCategorySelected: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    val categories = listOf(
        "All",
        "Notes",
        "Books",
        "Projects",
        "Courses",
        "Other",
        "Lecture Notes"
    )

    Box {
        OutlinedTextField(
            value = selectedCategory,
            onValueChange = { },
            readOnly = true,
            label = { Text("Category") },
            modifier = Modifier.fillMaxWidth(),
            trailingIcon = {
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = "Dropdown",
                    modifier = Modifier.clickable { expanded = true }
                )
            }
        )

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            categories.forEach { category ->
                DropdownMenuItem(
                    text = { Text(category) },
                    onClick = {
                        onCategorySelected(category)
                        expanded = false
                    }
                )
            }
        }
    }
}


// --- UPDATED POST SCREEN (Real File Picker) ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostScreen(resourceViewModel: ResourceViewModel) {
    val uiState = resourceViewModel.uiState
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Lecture Notes") }
    var selectedFileUri by remember { mutableStateOf<Uri?>(null) }
    var selectedFileName by remember { mutableStateOf("") }

    val isFormValid = title.isNotBlank() && description.isNotBlank() && selectedFileUri != null
    // Get Context for ContentResolver access
    val context = LocalContext.current
    // Activity Result Launcher for picking any content type (e.g., PDF, DOCX, image)
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedFileUri = uri
            // Get the display name from the ContentResolver
            selectedFileName = getFileName(context, uri) ?: uri.lastPathSegment ?: "Selected File"
            resourceViewModel.clearMessages()
        } else {
            selectedFileUri = null
            selectedFileName = ""
        }
    }
    // Reset messages when screen is viewed
    DisposableEffect(Unit) {
        onDispose { resourceViewModel.clearMessages() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            "Upload New Resource",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        // Metadata Fields
        OutlinedTextField(
            value = title, onValueChange = { title = it },
            label = { Text("Resource Title") },
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            enabled = !uiState.isLoading
        )
        OutlinedTextField(
            value = description, onValueChange = { description = it },
            label = { Text("Description") },
            modifier = Modifier.fillMaxWidth().heightIn(min = 100.dp).padding(bottom = 12.dp),
            enabled = !uiState.isLoading
        )
        OutlinedTextField(
            value = subject, onValueChange = { subject = it },
            label = { Text("Subject/Course") },
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            enabled = !uiState.isLoading
        )
        // Dropdown for Category (simulated for simplicity)
        CategoryDropdown(
            selectedCategory = category,
            onCategorySelected = { category = it }
        )
        Spacer(modifier = Modifier.height(24.dp))


        // File Picker/Uploader
        Card(
            modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
            shape = RoundedCornerShape(12.dp),
            onClick = { filePickerLauncher.launch("*/*") } , // Launch file picker
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Attachment, contentDescription = null, modifier = Modifier.size(36.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text("Select File to Upload", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    Text(
                        selectedFileName.ifEmpty { "Tap to choose file (PDF, DOCX, etc.)" },
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Error/Success Message Display
        uiState.errorMessage?.let { error ->
            Text(error, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(bottom = 8.dp))
        }
        uiState.uploadSuccess?.let { message ->
            Text(message, color = MaterialTheme.colorScheme.tertiary, modifier = Modifier.padding(bottom = 8.dp))
        }

        // Upload Button
        Button(
            onClick = {
                if (selectedFileUri != null) {
                    val metadata = ResourceUploadMetadata(title, description, subject, category)
                    // Call ViewModel with the actual Uri and Context
                    resourceViewModel.uploadResource(metadata, selectedFileUri!!, context) {
                        // Clear form fields on successful upload
                        title = ""
                        description = ""
                        subject = ""
                        selectedFileUri = null
                        selectedFileName = ""
                    }
                }
            }  ,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            enabled = isFormValid && !uiState.isLoading
        ) {
            if (uiState.isLoading) {
                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
            } else {
                Text("Start Upload")
            }
        }
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyUploadsScreen(
    onBack: () -> Unit,
    resourceViewModel: ResourceViewModel,
    onResourceClick: (String) -> Unit = {}
) {
    LaunchedEffect(Unit) { resourceViewModel.fetchMyUploads() }
    val uiState = resourceViewModel.uiState

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("My Uploads") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(12.dp)
        ) {
            when {
                uiState.isLoading ->
                    Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }

                uiState.errorMessage != null ->
                    Text("Error: ${uiState.errorMessage}", color = MaterialTheme.colorScheme.error)

                uiState.feedResources.isEmpty() ->
                    Box(Modifier.fillMaxSize(), Alignment.Center) {
                        Text("No uploads yet.")
                    }

                else ->
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(uiState.feedResources) { resource ->
                            ResourceCard(
                                resource = resource,
                                resourceViewModel = resourceViewModel,
                                onClick = onResourceClick
                            )
                        }
                    }
            }
        }
    }
}



@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyBookmarksScreen(
    onBack: () -> Unit,
    resourceViewModel: ResourceViewModel,
    onResourceClick: (String) -> Unit = {}
) {
    LaunchedEffect(Unit) { resourceViewModel.fetchProfile() }

    val uiState = resourceViewModel.uiState
    val bookmarks = uiState.profile?.bookmarkedResources ?: emptyList()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("My Bookmarks") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(12.dp)
        ) {
            when {
                uiState.isLoading ->
                    Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }

                uiState.errorMessage != null ->
                    Text("Error: ${uiState.errorMessage}", color = MaterialTheme.colorScheme.error)

                bookmarks.isEmpty() ->
                    Box(Modifier.fillMaxSize(), Alignment.Center) {
                        Text("No bookmarked resources.")
                    }

                else ->
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(bookmarks) { header ->
                            val resource = Resource(
                                id = header.id,
                                title = header.title ?: "",
                                description = header.description ?: "",
                                subject = header.subject ?: "",
                                category = header.category ?: "",
                                uploaderName =  "Unknown",
                                uploadDate = null,
                                fileType = header.fileType,
                                fileUrl = header.fileUrl ?: "",
                                isBookmarked = true
                            )

                        ResourceCard(
                                resource = resource,
                                resourceViewModel = resourceViewModel,
                                onClick = onResourceClick
                            )
                        }
                    }
            }
        }
    }
}

@Composable
fun UploadedResourceItem(resource: Resource) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = resource.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = resource.description ?: "No description provided",
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )


            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Subject: ${resource.subject}",
                style = MaterialTheme.typography.bodySmall
            )

            Text(
                text = "Category: ${resource.category}",
                style = MaterialTheme.typography.bodySmall
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "File: ${resource.fileType}",
                color = Color(0xFF5555FF),
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
fun NewsScreen(newsViewModel: NewsViewModel = viewModel()) {

    val uiState = newsViewModel.uiState
    var selectedCategory by remember { mutableStateOf("education") }

    LaunchedEffect(selectedCategory) {
        newsViewModel.fetchNews(selectedCategory)
    }

    Column(Modifier.fillMaxSize().padding(16.dp)) {

        Text("Educational News", style = MaterialTheme.typography.headlineLarge)

        Spacer(Modifier.height(12.dp))

        // CATEGORY FILTER
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val categories = listOf(
                "education" to "All",
                "exams" to "Exams",
                "policy" to "Policy",
                "school" to "School",
            )

            categories.forEach { (key, label) ->
                FilterChip(
                    selected = selectedCategory == key,
                    onClick = { selectedCategory = key },
                    label = { Text(label) }
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        when {
            uiState.isLoading -> {
                Box(Modifier.fillMaxSize(), Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            uiState.error != null -> {
                Text("Error: ${uiState.error}", color = Color.Red)
            }
            uiState.news.isEmpty() -> {
                Text("No news available.")
            }
            else -> {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(uiState.news) { article ->
                        NewsCard(article)
                    }
                }
            }
        }
    }
}


@Composable
fun NewsCard(article: NewsArticle) {

    val context = LocalContext.current

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(article.url))
                context.startActivity(intent)
            },
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(Modifier.padding(16.dp)) {

            article.imageUrl?.let {
                AsyncImage(
                    model = it,
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop
                )
                Spacer(Modifier.height(8.dp))
            }

            Text(article.title, fontWeight = FontWeight.Bold)

            article.description?.let {
                Spacer(Modifier.height(6.dp))
                Text(it, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }

            Spacer(Modifier.height(8.dp))

            Text(
                "Source: ${article.source}",
                style = MaterialTheme.typography.bodySmall,
                color = Color.Gray
            )
        }
    }
}


@Composable
fun EmojiPicker(onEmojiPicked: (EmojiItem) -> Unit) {

    val emojis = listOf(
        EmojiItem("😀"), EmojiItem("😂"), EmojiItem("😍"),
        EmojiItem("👍"), EmojiItem("🎉"), EmojiItem("🙏")
    )

    Row(
        Modifier
            .fillMaxWidth()
            .background(Color(0xFFF3E5F5))
            .padding(8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        emojis.forEach { emoji ->
            Text(
                text = emoji.unicode,
                fontSize = MaterialTheme.typography.headlineMedium.fontSize,
                modifier = Modifier
                    .padding(8.dp)
                    .clickable { onEmojiPicked(emoji) }
            )
        }
    }
}

data class EmojiItem(val unicode: String)


@Composable
fun ForumScreen(viewModel: ForumViewModel = viewModel(), username: String) {

    val messages = viewModel.messages
    var emojiVisible by remember { mutableStateOf(false) }
    var text by remember { mutableStateOf("") }

    Column(Modifier.fillMaxSize()) {

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .padding(12.dp),
            reverseLayout = true
        ) {
            items(messages.reversed()) { msg ->
                ChatBubble(msg, isCurrentUser = msg.username == username)
                Spacer(Modifier.height(8.dp))
            }
        }

        Row(
            Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            IconButton(onClick = { emojiVisible = !emojiVisible }) {
                Icon(Icons.Filled.EmojiEmotions, contentDescription = "Emoji")
            }

            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Type a message") }
            )

            IconButton(
                onClick = {
                    if (text.isNotBlank()) {
                        viewModel.sendMessage(username, text)
                        text = ""
                    }
                }
            ) {
                Icon(Icons.Default.Send, contentDescription = "Send")
            }
        }

        if (emojiVisible) {
            EmojiPicker { emoji ->
                text += emoji.unicode
                emojiVisible = false
            }
        }
    }
}


@Composable
fun ChatBubble(message: ChatMessage, isCurrentUser: Boolean) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = if (isCurrentUser) Arrangement.End else Arrangement.Start
    ) {
        Box(
            Modifier
                .background(
                    if (isCurrentUser) Color(0xFFD1C4E9) else Color(0xFFEDE7F6),
                    shape = RoundedCornerShape(12.dp)
                )
                .padding(12.dp)
        ) {
            Column {
                Text(message.username, fontWeight = FontWeight.Bold)
                Text(message.message)
            }
        }
    }
}



@Composable
fun ResourcesScreen(
    resourceViewModel: ResourceViewModel,
    onResourceClick: (String) -> Unit
) {
    val uiState = resourceViewModel.uiState

    var search by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }

    // Load initial feed
    LaunchedEffect(Unit) { resourceViewModel.fetchFilteredFeed("", "") }

    Column(modifier = Modifier
        .fillMaxSize()
        .padding(16.dp)) {

        Text("Resource Feed", style = MaterialTheme.typography.headlineLarge)

        Spacer(Modifier.height(12.dp))

        // --- Search + Filter UI ---
        SearchAndFilterBar(
            searchText = search,
            onSearchChange = {
                search = it
                resourceViewModel.fetchFilteredFeed(search, category)
            },
            selectedCategory = category,
            onCategoryChange = {
                category = it
                resourceViewModel.fetchFilteredFeed(search, category)
            }
        )

        Spacer(Modifier.height(16.dp))

        when {
            uiState.isLoading -> {
                CircularProgressIndicator()
            }

            uiState.errorMessage != null -> {
                Text("Error: ${uiState.errorMessage}", color = MaterialTheme.colorScheme.error)
            }

            uiState.feedResources.isEmpty() -> {
                Text("No resources found.")
            }

            else -> {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(uiState.feedResources) { resource ->
                        ResourceCard(
                            resource = resource,
                            resourceViewModel = resourceViewModel,   // ⭐ ADD THIS
                            onClick = onResourceClick
                        )
                    }
                }
            }
        }
    }
}


@Composable
fun ResourceCard(
    resource: Resource,
    resourceViewModel: ResourceViewModel,
    onClick: (String) -> Unit
) {
    val context = LocalContext.current
    val safeId = resource.id ?: ""   // <- CRASH PROTECTION

    val inProgress by remember {
        derivedStateOf { resourceViewModel.isBookmarkInProgress(safeId) }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                if (safeId.isNotEmpty()) onClick(safeId)
            },
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(Modifier.padding(16.dp)) {

            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {

                Text(
                    resource.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )

                IconButton(
                    onClick = {
                        if (safeId.isNotEmpty()) {
                            if (resource.isBookmarked)
                                resourceViewModel.unBookmark(safeId)
                            else
                                resourceViewModel.bookmark(safeId)
                        }
                    },
                    enabled = !inProgress
                ) {
                    Icon(
                        imageVector = if (resource.isBookmarked)
                            Icons.Filled.Star else Icons.Outlined.StarBorder,
                        contentDescription = "Bookmark"
                    )
                }
            }

            Spacer(Modifier.height(4.dp))
            Text("${resource.fileType} | ${resource.subject}", style = MaterialTheme.typography.bodySmall)

            Spacer(Modifier.height(8.dp))
            resource.description?.let {
                Text(it, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }

            Spacer(Modifier.height(12.dp))
            Button(onClick = {
                val url = RetrofitClient.FILE_BASE_URL + "/" + resource.fileUrl.trimStart('/')
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            }) {
                Text("View File")
            }
        }
    }
}



// --- Main Screen Structure (Updated to include PostScreen) ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(mainNavController: NavHostController, authViewModel: AuthViewModel, resourceViewModel: ResourceViewModel) {
    val bottomNavController = rememberNavController()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(modifier = Modifier.width(300.dp)) {
                DrawerHeader()
                NavigationDrawerItem(
                    label = { Text("Profile") },
                    selected = false,
                    onClick = {
                        mainNavController.navigate(EduLinkDestinations.PROFILE_ROUTE)
                        scope.launch { drawerState.close() }
                    }  ,
                    icon = { Icon(Icons.Outlined.Person, contentDescription = null) }
                )
                NavigationDrawerItem(
                    label = { Text("My Uploads") },
                    selected = false,
                    onClick = {
                        mainNavController.navigate(EduLinkDestinations.MY_UPLOADS_ROUTE)
                        scope.launch { drawerState.close() }
                    },
                    icon = { Icon(Icons.Default.Upload, contentDescription = null) }
                )

                NavigationDrawerItem(
                    label = { Text("My Bookmarks") },
                    selected = false,
                    onClick = {
                        mainNavController.navigate(EduLinkDestinations.MY_BOOKMARKS_ROUTE)
                        scope.launch { drawerState.close() }
                    },
                    icon = { Icon(Icons.Default.Star, contentDescription = null) }
                )
                NavigationDrawerItem(label = { Text("Settings") }, selected = false, onClick = { mainNavController.navigate(EduLinkDestinations.SETTINGS_ROUTE); scope.launch { drawerState.close() } } , icon = { Icon(Icons.Default.Settings, contentDescription = null) } )
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                NavigationDrawerItem(label = { Text("Help & Support") }, selected = false, onClick = { mainNavController.navigate(EduLinkDestinations.HELP_ROUTE); scope.launch { drawerState.close() } } , icon = { Icon(Icons.AutoMirrored.Filled.LiveHelp, contentDescription = null) } )
                NavigationDrawerItem(
                    label = { Text("Logout") },
                    selected = false,
                    onClick = {
                        authViewModel.logout()
                        mainNavController.navigate(EduLinkDestinations.LOGIN_ROUTE) {
                            popUpTo(mainNavController.graph.id) { inclusive = true }
                        }
                        scope.launch { drawerState.close() }
                    }  ,
                    icon = { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null) }
                )
            }
        }
    ) {
        Scaffold(
            topBar = { EduLinkTopBar(onMenuClick = { scope.launch { drawerState.open() } } , onNotificationClick = { mainNavController.navigate(EduLinkDestinations.NOTIFICATIONS_ROUTE) } ) } ,
            bottomBar = { EduLinkBottomBar(bottomNavController) }
        ) { paddingValues ->
            // Content based on bottom navigation
            NavHost(
                navController = bottomNavController,
                startDestination = BottomNavItem.Resources.route,
                modifier = Modifier.padding(paddingValues)
            ) {
                composable (BottomNavItem.Resources.route) {
                    ResourcesScreen(resourceViewModel) { resourceId ->
                        mainNavController.navigate("resource_details/$resourceId")
                    }
                }
                composable (BottomNavItem.Post.route) { PostScreen(resourceViewModel) } // NEW POST SCREEN
                composable (BottomNavItem.Discussion.route) { PlaceholderScreen(BottomNavItem.Discussion.label) }
                composable(BottomNavItem.News.route) {
                    NewsScreen()
                }
                composable(BottomNavItem.Discussion.route) {
                    val username = authViewModel.uiState.user?.name ?: "Guest"
                    ForumScreen(username = username)
                }
            }
        }
    }
}

// --- Utility Composables (implementations for completeness) ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationScreen(onBack: () -> Unit) {
    Scaffold(topBar = { TopAppBar(title = { Text("Notifications") }, navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } } ) } ) { paddingValues ->
        Box(modifier = Modifier.padding(paddingValues).fillMaxSize(), contentAlignment = Alignment.Center) { Text("Notifications List (Icon functional via TopBar)") }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    Scaffold(topBar = { TopAppBar(title = { Text("Settings") }, navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } } ) } ) { paddingValues ->
        Box(modifier = Modifier.padding(paddingValues).fillMaxSize(), contentAlignment = Alignment.Center) { Text("Settings Screen (Icon functional via Drawer)") }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelpSupportScreen(onBack: () -> Unit) {
    Scaffold(topBar = { TopAppBar(title = { Text("Help & Support") }, navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } } ) } ) { paddingValues ->
        Box(modifier = Modifier.padding(paddingValues).fillMaxSize(), contentAlignment = Alignment.Center) { Text("Help/Support Screen (Icon functional via Drawer)") }
    }
}

@Composable
fun DrawerHeader() {
    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Filled.Info, contentDescription = "App Info", modifier = Modifier.size(50.dp), tint = MaterialTheme.colorScheme.primary);
        Spacer(Modifier.height(8.dp));
        Text("EduLink", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold);
        Text("Study & Connect", style = MaterialTheme.typography.bodySmall);
        HorizontalDivider(Modifier.padding(top = 16.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EduLinkTopBar(onMenuClick: () -> Unit, onNotificationClick: () -> Unit) {
    TopAppBar(title = { Text("EduLink") }, navigationIcon = { IconButton(onClick = onMenuClick) { Icon(Icons.Default.Menu, contentDescription = "Menu") } } , actions = { IconButton(onClick = { /* Search functionality */ } ) { Icon(Icons.Default.Search, contentDescription = "Search") } ; IconButton(onClick = onNotificationClick) { Icon(Icons.Default.Notifications, contentDescription = "Notifications") } } )
}

@Composable
fun EduLinkBottomBar(navController: NavHostController) {
    val items = listOf(BottomNavItem.Resources, BottomNavItem.Post, BottomNavItem.Discussion, BottomNavItem.News);
    NavigationBar {
        val navBackStackEntry by navController.currentBackStackEntryAsState();
        val currentRoute = navBackStackEntry?.destination?.route;
        items.forEach { item ->
            NavigationBarItem(icon = { Icon(item.icon, contentDescription = item.label) }, label = { Text(item.label) }, selected = currentRoute == item.route, onClick = { navController.navigate(item.route) { popUpTo(navController.graph.startDestinationId) { saveState = true }; launchSingleTop = true; restoreState = true } } )
        }
    }
}

@Composable
fun PlaceholderScreen(label: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Welcome to the $label Screen!", style = MaterialTheme.typography.headlineMedium) }
}