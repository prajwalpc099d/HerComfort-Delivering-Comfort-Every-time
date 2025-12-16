package com.prajwalkulkarni.hercomfortapp

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.prajwalkulkarni.hercomfortapp.databinding.ItemProductBinding
import kotlinx.coroutines.launch

class ProductAdapter(
    private val products: List<Product>,
    private val onProductClick: (Product) -> Unit
) : RecyclerView.Adapter<ProductAdapter.ProductViewHolder>() {

    inner class ProductViewHolder(private val binding: ItemProductBinding) : RecyclerView.ViewHolder(binding.root) {
        
        fun bind(product: Product) {
            binding.productName.text = product.name
            binding.productDescription.text = product.description
            binding.productPrice.text = "₹${String.format("%.2f", product.price)}"
            binding.productRating.text = "★ ${product.rating}"
            
            // Load product image using Glide
            if (product.imageUrl.isNotEmpty()) {
                Glide.with(binding.root.context)
                    .load(product.imageUrl)
                    .placeholder(android.R.drawable.ic_menu_gallery)
                    .error(android.R.drawable.ic_menu_gallery)
                    .into(binding.productImage)
            } else {
                // Use placeholder if no image URL
                binding.productImage.setImageResource(android.R.drawable.ic_menu_gallery)
            }
            
            binding.productCard.setOnClickListener {
                onProductClick(product)
            }
            
            binding.addToCartButton.setOnClickListener {
                // Add to cart functionality
                binding.addToCartButton.text = "Added ✓"
                binding.addToCartButton.isEnabled = false
                
                // Add to Firebase cart
                val userId = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
                if (userId != null) {
                    kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                        try {
                            val firebaseManager = FirebaseManager()
                            firebaseManager.addToCart(userId, product.id, 1)
                            
                            // Show success message on main thread
                            android.os.Handler(android.os.Looper.getMainLooper()).post {
                                android.widget.Toast.makeText(
                                    binding.root.context,
                                    "${product.name} added to cart!",
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                            }
                        } catch (e: Exception) {
                            // Show error message on main thread
                            android.os.Handler(android.os.Looper.getMainLooper()).post {
                                android.widget.Toast.makeText(
                                    binding.root.context,
                                    "Error adding to cart: ${e.message}",
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                                // Reset button
                                binding.addToCartButton.text = "Add to Cart"
                                binding.addToCartButton.isEnabled = true
                            }
                        }
                    }
                } else {
                    android.widget.Toast.makeText(
                        binding.root.context,
                        "Please login to add items to cart",
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                    // Reset button
                    binding.addToCartButton.text = "Add to Cart"
                    binding.addToCartButton.isEnabled = true
                }
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProductViewHolder {
        val binding = ItemProductBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ProductViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ProductViewHolder, position: Int) {
        holder.bind(products[position])
    }

    override fun getItemCount(): Int = products.size
} 