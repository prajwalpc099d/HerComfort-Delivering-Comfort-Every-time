package com.prajwalkulkarni.hercomfortapp

import android.os.Bundle
import android.text.TextUtils
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.ktx.Firebase
import com.prajwalkulkarni.hercomfortapp.databinding.ActivityPublishArticleBinding
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.*

class PublishArticleActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPublishArticleBinding
    private val auth = Firebase.auth
    private val db = FirebaseFirestore.getInstance()

    private val categories = arrayOf(
        "Health Tips",
        "Pain Management", 
        "Nutrition",
        "Health Conditions",
        "Mental Health",
        "Fitness",
        "Hygiene",
        "Personal Stories",
        "Expert Advice",
        "Research & Studies",
        "Period Health",
        "Pregnancy & Parenting",
        "Women's Health",
        "Wellness & Lifestyle"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        try {
            binding = ActivityPublishArticleBinding.inflate(layoutInflater)
            setContentView(binding.root)

            if (auth.currentUser == null) {
                Toast.makeText(this, "Please login to publish articles", Toast.LENGTH_SHORT).show()
                finish()
                return
            }

            setupUI()
            setupClickListeners()
            setupSpinner()
        } catch (e: Exception) {
            Toast.makeText(this, "Error initializing: ${e.message}", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private fun setupUI() {
        try {
            // Set default author name if available
            auth.currentUser?.displayName?.let { name ->
                binding.authorNameEditText.setText(name)
            }
            
            // Set default read time
            binding.readTimeEditText.setText("5 min read")
        } catch (e: Exception) {
            Toast.makeText(this, "Error setting up UI: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupClickListeners() {
        try {
            binding.backButton.setOnClickListener {
                finish()
            }

            binding.publishButton.setOnClickListener {
                publishArticle()
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Error setting up click listeners: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupSpinner() {
        try {
            val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, categories)
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            binding.categorySpinner.adapter = adapter
        } catch (e: Exception) {
            Toast.makeText(this, "Error setting up category spinner: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun publishArticle() {
        try {
            val title = binding.articleTitleEditText.text.toString().trim()
            val content = binding.articleContentEditText.text.toString().trim()
            val authorName = binding.authorNameEditText.text.toString().trim()
            val readTime = binding.readTimeEditText.text.toString().trim()
            val category = binding.categorySpinner.selectedItem.toString()

            // Enhanced validation
            if (!validateInputs(title, content, authorName, readTime)) {
                return
            }

            // Show loading state
            showLoading(true)

            // Publish article
            lifecycleScope.launch {
                try {
                    val articleId = UUID.randomUUID().toString()
                    val article = hashMapOf(
                        "id" to articleId,
                        "title" to title,
                        "description" to content.take(150) + "...",
                        "content" to content,
                        "author" to authorName,
                        "authorId" to auth.currentUser?.uid,
                        "readTime" to readTime,
                        "category" to category,
                        "imageUrl" to "https://example.com/placeholder.jpg", // Default placeholder
                        "publishedAt" to Date(),
                        "likes" to 0,
                        "views" to 0,
                        "isPublished" to true,
                        "status" to "published",
                        "wordCount" to content.split("\\s+").size,
                        "tags" to listOf(category.lowercase()),
                        "featured" to false,
                        "verified" to false
                    )

                    db.collection("articles")
                        .document(articleId)
                        .set(article)
                        .await()

                    Toast.makeText(this@PublishArticleActivity, "🎉 Article published successfully!", Toast.LENGTH_LONG).show()
                    finish()

                } catch (e: Exception) {
                    Toast.makeText(this@PublishArticleActivity, "❌ Failed to publish article: ${e.message}", Toast.LENGTH_LONG).show()
                    showLoading(false)
                }
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Error publishing article: ${e.message}", Toast.LENGTH_SHORT).show()
            showLoading(false)
        }
    }

    private fun validateInputs(title: String, content: String, authorName: String, readTime: String): Boolean {
        // Title validation
        if (TextUtils.isEmpty(title)) {
            binding.articleTitleEditText.error = "Please enter a title"
            binding.articleTitleEditText.requestFocus()
            return false
        }
        
        if (title.length < 10) {
            binding.articleTitleEditText.error = "Title should be at least 10 characters"
            binding.articleTitleEditText.requestFocus()
            return false
        }
        
        if (title.length > 100) {
            binding.articleTitleEditText.error = "Title should be less than 100 characters"
            binding.articleTitleEditText.requestFocus()
            return false
        }

        // Content validation
        if (TextUtils.isEmpty(content)) {
            binding.articleContentEditText.error = "Please enter article content"
            binding.articleContentEditText.requestFocus()
            return false
        }
        
        if (content.length < 100) {
            binding.articleContentEditText.error = "Article should be at least 100 characters"
            binding.articleContentEditText.requestFocus()
            return false
        }
        
        if (content.length > 10000) {
            binding.articleContentEditText.error = "Article should be less than 10,000 characters"
            binding.articleContentEditText.requestFocus()
            return false
        }

        // Author validation
        if (TextUtils.isEmpty(authorName)) {
            binding.authorNameEditText.error = "Please enter author name"
            binding.authorNameEditText.requestFocus()
            return false
        }
        
        if (authorName.length < 2) {
            binding.authorNameEditText.error = "Author name should be at least 2 characters"
            binding.authorNameEditText.requestFocus()
            return false
        }

        // Read time validation
        if (TextUtils.isEmpty(readTime)) {
            binding.readTimeEditText.error = "Please enter estimated read time"
            binding.readTimeEditText.requestFocus()
            return false
        }

        return true
    }

    private fun showLoading(show: Boolean) {
        try {
            binding.publishButton.isEnabled = !show
            binding.publishButton.text = if (show) "📝 Publishing..." else "🚀 Publish Article"
            
            // Show/hide progress indicator if available
            binding.progressBar?.visibility = if (show) View.VISIBLE else View.GONE
        } catch (e: Exception) {
            // Handle case where progress bar might not exist
        }
    }
} 