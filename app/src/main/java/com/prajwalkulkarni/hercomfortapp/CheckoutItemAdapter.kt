package com.prajwalkulkarni.hercomfortapp

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.prajwalkulkarni.hercomfortapp.databinding.ItemCheckoutBinding

data class CheckoutItem(
    val productId: String,
    val productName: String,
    val productDescription: String,
    val productPrice: Double,
    val quantity: Int,
    val imageUrl: String = ""
)

class CheckoutItemAdapter(
    private val items: List<CheckoutItem>
) : RecyclerView.Adapter<CheckoutItemAdapter.CheckoutItemViewHolder>() {

    inner class CheckoutItemViewHolder(private val binding: ItemCheckoutBinding) : RecyclerView.ViewHolder(binding.root) {
        
        fun bind(item: CheckoutItem) {
            binding.productName.text = item.productName
            binding.productDescription.text = "${item.productDescription} Quantity: ${String.format("%02d", item.quantity)}"
            binding.productPrice.text = "₹ ${item.productPrice.toInt()}.00"
            
            // Load product image with better error handling
            if (item.imageUrl.isNotEmpty()) {
                Glide.with(binding.root.context)
                    .load(item.imageUrl)
                    .placeholder(R.drawable.ic_placeholder_grid)
                    .error(R.drawable.ic_placeholder_grid)
                    .centerCrop()
                    .into(binding.productImage)
            } else {
                // Set placeholder if no image URL
                binding.productImage.setImageResource(R.drawable.ic_placeholder_grid)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CheckoutItemViewHolder {
        val binding = ItemCheckoutBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return CheckoutItemViewHolder(binding)
    }

    override fun onBindViewHolder(holder: CheckoutItemViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size
} 