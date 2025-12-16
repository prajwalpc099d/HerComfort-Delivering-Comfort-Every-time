package com.prajwalkulkarni.hercomfortapp

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.ktx.Firebase
import com.prajwalkulkarni.hercomfortapp.databinding.ActivityHealthArticlesBinding
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.*

class HealthArticlesActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHealthArticlesBinding
    private val auth = Firebase.auth
    private val db = FirebaseFirestore.getInstance()

    // Articles loaded from Firebase
    private val articles = mutableListOf<Article>()
    private val categories = listOf("All", "Health Tips", "Pain Management", "Nutrition", "Health Conditions", "Mental Health", "Fitness", "Hygiene")
    private var currentCategory = "All"
    private var filteredArticles = mutableListOf<Article>()
    private lateinit var articleAdapter: ArticleAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (auth.currentUser == null) {
            navigateToMainActivity()
            return
        }

        binding = ActivityHealthArticlesBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupUI()
        setupClickListeners()
        setupRecyclerViews()
        loadArticles()
    }

    override fun onResume() {
        super.onResume()
        // Refresh articles when returning to the activity
        loadArticles()
    }

    private fun setupUI() {
        binding.toolbarTitle.text = "📚 Health Articles"
    }

    private fun setupClickListeners() {
        binding.backButton.setOnClickListener {
            finish()
        }

        binding.publishArticleButton.setOnClickListener {
            navigateToPublishArticle()
        }

        binding.searchButton.setOnClickListener {
            val query = binding.searchEditText.text.toString().trim()
            if (query.isNotEmpty()) {
                searchArticles(query)
            } else {
                filterByCategory(currentCategory)
            }
        }

        binding.searchEditText.setOnEditorActionListener { _, _, _ ->
            val query = binding.searchEditText.text.toString().trim()
            if (query.isNotEmpty()) {
                searchArticles(query)
            }
            true
        }
    }

    private fun setupRecyclerViews() {
        // Setup categories recycler view
        val categoryAdapter = ArticleCategoryAdapter(categories) { category ->
            currentCategory = category
            filterByCategory(category)
        }
        binding.categoriesRecyclerView.apply {
            layoutManager = LinearLayoutManager(this@HealthArticlesActivity, LinearLayoutManager.HORIZONTAL, false)
            adapter = categoryAdapter
        }

        // Setup articles recycler view
        articleAdapter = ArticleAdapter(filteredArticles) { article ->
            navigateToArticleDetail(article)
        }
        binding.articlesRecyclerView.apply {
            layoutManager = LinearLayoutManager(this@HealthArticlesActivity)
            adapter = articleAdapter
        }
    }

    private fun loadArticles() {
        lifecycleScope.launch {
            try {
                showLoading(true)
                
                val snapshot = db.collection("articles")
                    .whereEqualTo("isPublished", true) // Changed from status to isPublished
                    .orderBy("publishedAt", com.google.firebase.firestore.Query.Direction.DESCENDING) // Changed from createdAt to publishedAt
                    .get()
                    .await()

                articles.clear()
                for (doc in snapshot.documents) {
                    val data = doc.data ?: continue
                    
                    val article = Article(
                        id = doc.id,
                        title = data["title"]?.toString() ?: "",
                        description = data["description"]?.toString() ?: "",
                        author = data["author"]?.toString() ?: "",
                        readTime = data["readTime"]?.toString() ?: "5 min read",
                        imageUrl = data["imageUrl"]?.toString() ?: "",
                        category = data["category"]?.toString() ?: "Health Tips",
                        status = if (data["isPublished"] == true) "published" else "draft",
                        createdAt = data["publishedAt"]?.let { 
                            if (it is com.google.firebase.Timestamp) it.toDate().time 
                            else if (it is java.util.Date) it.time 
                            else System.currentTimeMillis() 
                        } ?: System.currentTimeMillis()
                    )
                    articles.add(article)
                }
                
                // Apply current filter
                filterByCategory(currentCategory)
                showLoading(false)
                
                if (articles.isEmpty()) {
                    showEmptyState(true)
                } else {
                    showEmptyState(false)
                }
                
            } catch (e: Exception) {
                Toast.makeText(this@HealthArticlesActivity, "Failed to load articles: ${e.message}", Toast.LENGTH_SHORT).show()
                showLoading(false)
                showEmptyState(true)
            }
        }
    }

    private fun searchArticles(query: String) {
        filteredArticles.clear()
        filteredArticles.addAll(articles.filter { article ->
            article.title.contains(query, ignoreCase = true) ||
            article.description.contains(query, ignoreCase = true) ||
            article.author.contains(query, ignoreCase = true) ||
            article.category.contains(query, ignoreCase = true)
        })
        articleAdapter.notifyDataSetChanged()
        
        if (filteredArticles.isEmpty()) {
            Toast.makeText(this, "No articles found for '$query'", Toast.LENGTH_SHORT).show()
        }
    }

    private fun filterByCategory(category: String) {
        filteredArticles.clear()
        if (category == "All") {
            filteredArticles.addAll(articles)
        } else {
            filteredArticles.addAll(articles.filter { it.category == category })
        }
        articleAdapter.notifyDataSetChanged()
    }

    private fun navigateToArticleDetail(article: Article) {
        // TODO: Create ArticleDetailActivity
        Toast.makeText(this, "Opening ${article.title}", Toast.LENGTH_SHORT).show()
        // startActivity(Intent(this, ArticleDetailActivity::class.java).apply {
        //     putExtra("ARTICLE_ID", article.id)
        // })
    }

    private fun navigateToPublishArticle() {
        startActivity(Intent(this, PublishArticleActivity::class.java))
    }

    private fun navigateToMainActivity() {
        startActivity(Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
        finish()
    }

    private fun showLoading(show: Boolean) {
        binding.progressBar?.visibility = if (show) View.VISIBLE else View.GONE
    }

    private fun showEmptyState(show: Boolean) {
        binding.emptyStateLayout?.visibility = if (show) View.VISIBLE else View.GONE
        binding.articlesRecyclerView.visibility = if (show) View.GONE else View.VISIBLE
    }
}

// Data classes
data class Article(
    var id: String = "",
    val title: String = "",
    val description: String = "",
    val author: String = "",
    val readTime: String = "",
    val imageUrl: String = "",
    val category: String = "",
    val status: String = "draft", // Added status field
    val createdAt: Long = System.currentTimeMillis() // Added createdAt field
) 