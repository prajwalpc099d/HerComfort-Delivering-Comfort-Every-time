package com.prajwalkulkarni.hercomfortapp

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.ktx.Firebase
import com.prajwalkulkarni.hercomfortapp.databinding.ActivityChatbotBinding
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.*

data class ChatMessage(
    val message: String,
    val isUser: Boolean,
    val timestamp: Date = Date()
)

class ChatbotActivity : AppCompatActivity() {

    private lateinit var binding: ActivityChatbotBinding
    private val auth = Firebase.auth
    private val db = FirebaseFirestore.getInstance()
    private val chatMessages = mutableListOf<ChatMessage>()
    private lateinit var chatAdapter: ChatAdapter
    private val aiService = AIService()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityChatbotBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupUI()
        setupClickListeners()
        setupRecyclerView()
        showWelcomeMessage()
    }

    private fun setupUI() {
        binding.toolbarTitle.text = "🤖 Health Assistant"
    }

    private fun setupClickListeners() {
        binding.backButton.setOnClickListener {
            finish()
        }

        binding.sendButton.setOnClickListener {
            handleChat()
        }

        // Handle Enter key press for sending messages
        binding.messageEditText.setOnKeyListener { _, keyCode, event ->
            if (keyCode == android.view.KeyEvent.KEYCODE_ENTER && event.action == android.view.KeyEvent.ACTION_DOWN) {
                if (!event.isShiftPressed) {
                    handleChat()
                    return@setOnKeyListener true
                }
            }
            false
        }
    }

    private fun setupRecyclerView() {
        chatAdapter = ChatAdapter(chatMessages)
        binding.chatRecyclerView.apply {
            layoutManager = LinearLayoutManager(this@ChatbotActivity)
            adapter = chatAdapter
        }
    }

    private fun showWelcomeMessage() {
        val welcomeMessage = ChatMessage(
            "Hello! I'm your AI Health Assistant. I'm here to help you with questions about menstrual health, reproductive wellness, and general gynecological concerns. I can provide information about:\n\n" +
            "• Menstrual cycle and period tracking\n" +
            "• Common symptoms and their management\n" +
            "• Reproductive health conditions\n" +
            "• Wellness tips and preventive care\n" +
            "• When to seek professional medical help\n\n" +
            "Please note: I'm not a doctor and cannot provide medical diagnoses. For serious concerns, always consult a healthcare professional.\n\n" +
            "How can I help you today?",
            false
        )
        addMessage(welcomeMessage)
    }

    private fun handleChat() {
        val userMessage = binding.messageEditText.text.toString().trim()
        if (userMessage.isEmpty()) return

        // Display user message
        val userChatMessage = ChatMessage(userMessage, true)
        addMessage(userChatMessage)
        binding.messageEditText.text.clear()

        // Show "typing" indicator
        val typingMessage = ChatMessage("...", false)
        addMessage(typingMessage)

        // Generate AI response
        lifecycleScope.launch {
            val aiResponse = aiService.generateResponse(userMessage)
            
            // Remove typing indicator and add actual response
            chatMessages.removeAt(chatMessages.size - 1)
            chatAdapter.notifyItemRemoved(chatMessages.size)
            
            val botMessage = ChatMessage(aiResponse, false)
            addMessage(botMessage)
        }
    }

    private fun addMessage(message: ChatMessage) {
        chatMessages.add(message)
        chatAdapter.notifyItemInserted(chatMessages.size - 1)
        binding.chatRecyclerView.smoothScrollToPosition(chatMessages.size - 1)
    }
}

class ChatAdapter(private val messages: List<ChatMessage>) : 
    androidx.recyclerview.widget.RecyclerView.Adapter<ChatAdapter.ChatViewHolder>() {

    companion object {
        private const val VIEW_TYPE_USER = 1
        private const val VIEW_TYPE_BOT = 2
    }

    override fun onCreateViewHolder(parent: android.view.ViewGroup, viewType: Int): ChatViewHolder {
        val layout = if (viewType == VIEW_TYPE_USER) {
            R.layout.item_chat_user
        } else {
            R.layout.item_chat_bot
        }
        
        val view = android.view.LayoutInflater.from(parent.context)
            .inflate(layout, parent, false)
        return ChatViewHolder(view)
    }

    override fun onBindViewHolder(holder: ChatViewHolder, position: Int) {
        val message = messages[position]
        holder.bind(message)
    }

    override fun getItemCount(): Int = messages.size

    override fun getItemViewType(position: Int): Int {
        return if (messages[position].isUser) VIEW_TYPE_USER else VIEW_TYPE_BOT
    }

    class ChatViewHolder(itemView: android.view.View) : 
        androidx.recyclerview.widget.RecyclerView.ViewHolder(itemView) {
        
        fun bind(message: ChatMessage) {
            val messageText = itemView.findViewById<android.widget.TextView>(R.id.messageText)
            val timeText = itemView.findViewById<android.widget.TextView>(R.id.timeText)
            
            messageText.text = message.message
            
            val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
            timeText.text = timeFormat.format(message.timestamp)
        }
    }
} 