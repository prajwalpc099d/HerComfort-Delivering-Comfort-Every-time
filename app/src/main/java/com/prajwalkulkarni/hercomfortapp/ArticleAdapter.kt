package com.prajwalkulkarni.hercomfortapp

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.prajwalkulkarni.hercomfortapp.databinding.ItemArticleBinding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class ArticleAdapter(
    private val articles: List<Article>,
    private val onArticleClick: (Article) -> Unit
) : RecyclerView.Adapter<ArticleAdapter.ArticleViewHolder>() {

    inner class ArticleViewHolder(private val binding: ItemArticleBinding) : RecyclerView.ViewHolder(binding.root) {
        
        fun bind(article: Article) {
            binding.articleTitle.text = article.title
            binding.articleDescription.text = article.description
            binding.articleAuthor.text = article.author
            binding.articleReadTime.text = article.readTime
            binding.articleCategory.text = article.category
            
            // TODO: Load article image using Glide or Picasso
            // For now, using placeholder
            binding.articleImage.setImageResource(android.R.drawable.ic_menu_edit)
            
            binding.articleCard.setOnClickListener {
                onArticleClick(article)
            }

            val userId = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
            if (userId != null) {
                var isBookmarked = false
                // Set default icon
                binding.bookmarkButton.setImageResource(R.drawable.ic_bookmark)

                // Check Firestore for bookmark state
                CoroutineScope(Dispatchers.IO).launch {
                    val db = com.google.firebase.firestore.FirebaseFirestore.getInstance()
                    val doc = db.collection("users").document(userId).collection("bookmarks").document(article.id).get().await()
                    isBookmarked = doc.exists()
                    android.os.Handler(android.os.Looper.getMainLooper()).post {
                        binding.bookmarkButton.setImageResource(
                            if (isBookmarked) android.R.drawable.btn_star_big_on else R.drawable.ic_bookmark
                        )
                    }
                }

                binding.bookmarkButton.setOnClickListener {
                    CoroutineScope(Dispatchers.IO).launch {
                        val db = com.google.firebase.firestore.FirebaseFirestore.getInstance()
                        if (isBookmarked) {
                            db.collection("users").document(userId).collection("bookmarks").document(article.id).delete().await()
                            isBookmarked = false
                            android.os.Handler(android.os.Looper.getMainLooper()).post {
                                binding.bookmarkButton.setImageResource(R.drawable.ic_bookmark)
                                android.widget.Toast.makeText(binding.root.context, "Bookmark removed!", android.widget.Toast.LENGTH_SHORT).show()
                            }
                        } else {
                            val bookmarkData = mapOf("articleId" to article.id, "bookmarkedAt" to java.util.Date())
                            db.collection("users").document(userId).collection("bookmarks").document(article.id).set(bookmarkData).await()
                            isBookmarked = true
                            android.os.Handler(android.os.Looper.getMainLooper()).post {
                                binding.bookmarkButton.setImageResource(android.R.drawable.btn_star_big_on)
                                android.widget.Toast.makeText(binding.root.context, "Article bookmarked!", android.widget.Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ArticleViewHolder {
        val binding = ItemArticleBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ArticleViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ArticleViewHolder, position: Int) {
        holder.bind(articles[position])
    }

    override fun getItemCount(): Int = articles.size
} 